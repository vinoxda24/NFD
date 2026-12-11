/*
 * Ported from himanshu-lal4/react-native-liquid-glassmorphism
 * (MIT License, Copyright (c) 2026 Himanshu Lal) — Android AGSL Liquid Glass.
 * React Native dependencies removed; adapted for NFD native Jetpack Compose.
 * Custom shapes, glass merging and frame-stats events dropped (NFD uses
 * pill/rounded-rect only). Shader text lives in res/raw/liquid_glass.agsl.
 * Original: android/src/main/java/com/liquidglassmorphism/LiquidGlassmorphismView.kt
 */

package com.nfd.multi.ui.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import com.nfd.multi.R
import kotlin.math.max
import kotlin.math.min

/**
 * Android Liquid Glass surface — a faithful reproduction of the iOS 26
 * `UIGlassEffect` GPU pipeline, since Android has no equivalent system effect.
 *
 * iOS composites glass back-to-front each frame: capture backdrop → Gaussian
 * blur → vibrancy (saturation + luminance lift) → edge refraction → tint →
 * specular highlight → crisp content on top. We mirror that exactly:
 *
 *  1. **Capture** the hierarchy behind us into a downscaled [Bitmap] via a
 *     software canvas (we skip ourselves while capturing, so no feedback). This
 *     rasterizes immediately — unlike recording the live tree into a RenderNode,
 *     which keeps references back to our own node and stack-overflows HWUI.
 *  2. Draw that bitmap into a hardware [RenderNode] (a plain bitmap, no tree
 *     reference) and attach a [RenderEffect] chain: Gaussian **blur** →
 *  3. **Material shader** (AGSL, API 33+): vibrancy + refraction + tint +
 *     specular — the same per-pixel work iOS does.
 *  4. Compose children draw crisply on top (they're our ViewGroup children).
 *
 * Degrades gracefully: API 31–32 → blur + Canvas tint/specular; < API 31 →
 * translucent tint + rim only.
 */
class LiquidGlassView(context: Context) : ViewGroup(context),
  ViewTreeObserver.OnPreDrawListener, SensorEventListener {

  // --- Props ---
  private var variantClear = false
  private var intensity = 60
  // Explicit blur radius in dp. Negative means "derive it from `intensity`",
  // which is the default and what every existing app gets.
  private var blurRadiusDp = GlassParams.UNSET_BLUR_DP
  private var tintColor: Int? = null
  private var interactive = false
  // Gyro/accelerometer specular is now its own toggle (fix #3), decoupled from
  // `interactive` (touch). Off by default: no always-on motion sensor unless the
  // integrator explicitly opts in.
  private var tilt = false
  private var refractionEnabled = false
  private var thickness = 1f
  private var cornerRadiusPx = 0f

  /**
   * The corner radius actually usable at this size.
   *
   * A radius larger than half the shorter side is not a rounder rectangle, it
   * is a malformed one: `Outline.setRoundRect` rejects it, and `sdRoundRect`
   * computes `length(max(q,0)) - r` as POSITIVE everywhere, so the whole view
   * reads as OUTSIDE the glass and blows out to a flat fill. `borderRadius:
   * 999` — the ordinary way to ask for a pill — hit exactly that.
   *
   * Half the shorter side IS the pill, so clamping loses nothing.
   */
  /** The clamped corner radius, exposed so a container can merge our shape. */
  fun effectiveCornerRadiusPx(w: Int, h: Int): Float = cornerFor(w, h)

  private fun cornerFor(w: Int, h: Int): Float =
    GlassParams.effectiveCornerPx(cornerRadiusPx, w, h)
  // Edge-reflection band strength (#5), 0 (off) → 1 (default). Independent of
  // `thickness` so the upside-down rim echo can be calmed over text.
  private var edgeReflectionStrength = 1f
  // Look-shaping uniforms (#45). All default to "no change", so an untouched
  // view renders exactly as before and the shader branches stay cold.
  private var iridescence = 0f
  private var grain = 0f
  private var lightAngle = 0f
  private var specularSharpness = 1f
  private var saturation = 1f
  private var brightness = 1f
  private var magnification = 1f
  // Window glass. Chosen as the default because it reproduces the tuned lens
  // exactly, so adding the prop changed nothing for existing views.
  private var ior = 1.5f

  // Legibility floor (#2), 0 → 1: an adaptive surface drawn UNDER the foreground
  // children so chrome (icons/labels) stays readable over clear glass.
  private var legibilityFloor = 0f
  // Composition primitives: switch the glass's decorative layers off so the
  // same view can serve as a plain blur pane, a scrim, or a modal backdrop.
  private var rimEnabled = true
  private var specularEnabled = true
  private var dim = 0f

  // Suspend the backdrop capture without unmounting. The glass holds its last
  // frame; only the per-frame `root.draw()` into our bitmap stops.
  private var pausedProp = false

  // Android's own answer to "is this view actually on screen", accounting for
  // the view, every ancestor, and the window — so it covers a pushed navigation
  // screen, an inactive tab, and the app being backgrounded, all at once.
  private var aggregatedVisible = true

  /** Capture work is skipped when the view is paused or not actually visible. */
  private val captureSuspended: Boolean
    get() = pausedProp || !aggregatedVisible


  private val density = resources.displayMetrics.density

  // 1×1 stand-in so the shader's `sdf` input is always bound, even in the
  // analytic rounded-rect path where the SDF branch is never taken.
  private val dummyShader: BitmapShader by lazy {
    val b = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    b.eraseColor(Color.argb(255, 128, 128, 128))
    BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
  }

  // --- Backdrop capture (software bitmap → GPU effect) ---
  // The backdrop is now owned per-ROOT and shared by every glass view under it
  // (#38). This view holds a reference and a sub-rectangle into it; it no
  // longer allocates or draws a bitmap of its own.
  private var shared: SharedBackdrop? = null
  private var sharedRoot: View? = null
  private val captured: Bitmap? get() = shared?.bitmap
  private var shaderActive = false
  // Dirty-tracking (fix #1): a cheap sampled hash of the last captured backdrop
  // plus a "have we ever drawn a good frame" flag. We only re-draw the glass
  // when the backdrop actually changed, instead of self-invalidating every
  // frame. This also self-heals a stale/black first capture (taken mid-layout):
  // the next real change re-captures and repaints, so it can't stick as a ghost
  // overlay the way the old unconditional path did.
  private var lastBackdropHash = 0
  private var haveGoodCapture = false
  // #6 (observability): report the rendered tier once, so QA can confirm from
  // logcat which path actually ran on a given device (agsl / blur / tint) —
  // "flat because fallback" vs "flat because misconfigured".
  private var reportedTier = false
  // Draws waited so far for the effect path to settle before reporting a tier.
  // See [emitPipelineReady] — the first draw usually precedes the first
  // backdrop capture, so `shaderActive` is not yet meaningful there.
  private var tierReportDeferrals = 0
  private val locThis = IntArray(2)
  private val locRoot = IntArray(2)
  private val effectNode = if (supportsBlur()) RenderNode("liquidGlass") else null
  private val srcRect = Rect()
  private val hashRect = Rect()
  private val dstRect = Rect()

  // Downscale for the captured backdrop: cheaper to draw and pre-softens the
  // blur. 2 keeps enough detail for vibrancy to read (larger factors looked muddy).
  private val captureScale = 2

  // Compiled once and reused; recompiling per frame would stutter. Null on
  // < API 33 or if the AGSL fails to compile (→ Canvas fallback).
  // Shader text lives in res/raw/liquid_glass.agsl (ported from the repo).
  private val glassShader: RuntimeShader? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val agsl = context.resources.openRawResource(R.raw.liquid_glass)
        .bufferedReader().use { it.readText() }
      RuntimeShader(agsl)
    } else null
  } catch (_: Throwable) {
    null
  }

  // --- Canvas fallback paints (used only when the shader isn't available) ---
  private val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  // Legibility floor (#2) — a neutral veil under the foreground children.
  private val legibilityPaint = Paint(Paint.ANTI_ALIAS_FLAG)

  // --- Gyroscope tilt ---
  private var sensorManager: SensorManager? = null
  private var tiltX = 0f
  private var tiltY = 0f

  // --- Touch response (interactive) ---
  private var touchX = 0f
  private var touchY = 0f
  private var touchAmt = 0f      // eased current press strength, 0–1
  private var touchTarget = 0f   // 1 while pressed, 0 on release
  private var touchVel = 0f      // spring velocity for the press animation

  init {
    setWillNotDraw(false)
    clipToOutline = true
    outlineProvider = object : ViewOutlineProvider() {
      override fun getOutline(view: View, outline: Outline) {
        outline.setRoundRect(0, 0, view.width, view.height, cornerFor(view.width, view.height))
      }
    }
    refreshPaints()
  }

  // ---- Props API (called by the ViewManager) ----

  fun setVariantClear(clear: Boolean) {
    if (variantClear != clear) { variantClear = clear; refreshPaints(); invalidate() }
  }

  fun setIntensityValue(value: Int) {
    if (intensity != value) { intensity = value; invalidate() }
  }

  fun setBlurRadiusDpValue(value: Float) {
    if (blurRadiusDp != value) { blurRadiusDp = value; invalidate() }
  }

  fun setTint(color: Int?) {
    if (tintColor != color) { tintColor = color; refreshPaints(); invalidate() }
  }

  fun setInteractiveValue(value: Boolean) {
    // Touch-magnify only now — the motion sensor is governed by `tilt` (#3).
    if (interactive == value) return
    interactive = value
    invalidate()
  }

  /** Gyro/accelerometer specular (#3). Registers the sensor only while on. */
  fun setTiltValue(value: Boolean) {
    if (tilt == value) return
    tilt = value
    if (isAttachedToWindow) {
      if (tilt) registerSensor() else unregisterSensor()
    }
    if (!tilt) {
      // Recenter the specular when tilt is switched off.
      tiltX = 0f
      tiltY = 0f
      invalidate()
    }
  }

  fun setRefractionValue(value: Boolean) {
    if (refractionEnabled != value) { refractionEnabled = value; invalidate() }
  }

  /** "Liquid volume" — scales refraction/lens depth. 0 = flat pane, 1 = default. */
  fun setThicknessValue(value: Float) {
    val v = value.coerceIn(0f, 2f)
    if (thickness != v) { thickness = v; invalidate() }
  }

  /** Edge-reflection strength (#5), 0 (off) → 1 (default), clamped. */
  fun setEdgeReflectionStrengthValue(value: Float) {
    val v = value.coerceIn(0f, 1f)
    if (edgeReflectionStrength != v) { edgeReflectionStrength = v; invalidate() }
  }

  /** Rim iridescence (#45), 0 (off) → 1, clamped. */
  fun setIridescenceValue(value: Float) {
    val v = value.coerceIn(0f, 1f)
    if (iridescence != v) { iridescence = v; invalidate() }
  }

  /** Film grain (#45), 0 (off) → 0.15, clamped. */
  fun setGrainValue(value: Float) {
    val v = value.coerceIn(0f, 0.15f)
    if (grain != v) { grain = v; invalidate() }
  }

  /** Light-direction rotation (#45), in radians. Unclamped — angles wrap. */
  fun setLightAngleValue(value: Float) {
    val v = if (value.isFinite()) value else 0f
    if (lightAngle != v) { lightAngle = v; invalidate() }
  }

  /** Specular exponent multiplier (#45); 1 is the default hotspot. */
  fun setSpecularSharpnessValue(value: Float) {
    val v = value.coerceIn(0.25f, 4f)
    if (specularSharpness != v) { specularSharpness = v; invalidate() }
  }

  /** Backdrop vibrancy multiplier (#45); 1 is the default over-saturation. */
  fun setSaturationValue(value: Float) {
    val v = value.coerceIn(0f, 2f)
    if (saturation != v) { saturation = v; invalidate() }
  }

  /** Backdrop luminance multiplier (#45); 1 is unchanged. */
  fun setBrightnessValue(value: Float) {
    val v = value.coerceIn(0.5f, 1.5f)
    if (brightness != v) { brightness = v; invalidate() }
  }

  /** Centre lens magnification (#45); 1 samples the backdrop 1:1. */
  fun setMagnificationValue(value: Float) {
    val v = value.coerceIn(0.5f, 2f)
    if (magnification != v) { magnification = v; invalidate() }
  }

  /** Index of refraction (#45); 1.5 is window glass and the default look. */
  fun setIorValue(value: Float) {
    val v = value.coerceIn(1f, 2.5f)
    if (ior != v) { ior = v; invalidate() }
  }


  /** Legibility floor (#2), 0 (off) → 1 (max), clamped. */
  fun setPausedValue(value: Boolean) {
    if (pausedProp == value) return
    pausedProp = value
    // Resuming has to force a fresh capture: whatever is behind the glass moved
    // while we were not looking, so the held frame is stale by definition.
    if (!captureSuspended) resumeCapture()
  }

  fun setRimValue(value: Boolean) {
    if (rimEnabled != value) { rimEnabled = value; refreshPaints(); invalidate() }
  }

  fun setSpecularValue(value: Boolean) {
    if (specularEnabled != value) { specularEnabled = value; invalidate() }
  }

  fun setDimValue(value: Float) {
    val v = value.coerceIn(0f, 1f)
    if (dim != v) { dim = v; invalidate() }
  }

  fun setLegibilityFloorValue(value: Float) {
    val v = value.coerceIn(0f, 1f)
    if (legibilityFloor != v) { legibilityFloor = v; invalidate() }
  }

  fun setCornerRadiusDp(dp: Int) {
    val px = dp * density
    if (cornerRadiusPx != px) {
      cornerRadiusPx = px
      invalidateOutline()
      invalidate()
    }
  }


  // Plain ViewGroup lays out no children by itself: the single child
  // (the ComposeView hosting the dock icons) fills this view, and this view
  // sizes itself to that child.
  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    if (childCount > 0) {
      val child = getChildAt(0)
      measureChild(child, widthMeasureSpec, heightMeasureSpec)
      setMeasuredDimension(child.measuredWidth, child.measuredHeight)
    } else {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
  }

  override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
    for (i in 0 until childCount) {
      getChildAt(i).layout(0, 0, r - l, b - t)
    }
  }

  // ---- Lifecycle ----

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    // Join (or start) this root's shared backdrop. Ref-counted, so the bitmap
    // outlives individual views but not the last one.
    // Hand back any reference we are still holding before taking another.
    // Attach/detach is not guaranteed to alternate cleanly — a re-attach while
    // `rootView` is momentarily null used to skip the acquire but keep the old
    // handle, so the next detach released a second time. Measured as 342
    // releases against 336 acquires under churn, and every unmatched release
    // walks refCount toward zero, at which point the shared bitmap is disposed
    // while live views are still drawing from it.
    if (shared != null) {
      SharedBackdrop.release(sharedRoot, shared)
      shared = null
      sharedRoot = null
    }
    val root = rootView
    if (root != null) {
      sharedRoot = root
      shared = SharedBackdrop.acquire(root, captureScale)
    }
    viewTreeObserver.addOnPreDrawListener(this)
    if (tilt) registerSensor()
    maybeWarnNoChildren()
  }

  /**
   * Android's aggregate visibility signal: false whenever this view, any
   * ancestor, or the window is not visible.
   *
   * That single callback covers a screen pushed on top of this one, an inactive
   * tab, and the app being backgrounded — all cases where the glass stays
   * mounted and would otherwise keep capturing a backdrop nobody can see.
   */
  override fun onVisibilityAggregated(isVisible: Boolean) {
    super.onVisibilityAggregated(isVisible)
    if (aggregatedVisible == isVisible) return
    aggregatedVisible = isVisible
    if (isVisible && !captureSuspended) resumeCapture()
    // The motion sensor is pure cost while off-screen: it cannot move a
    // specular highlight nobody is looking at.
    if (tilt) {
      if (isVisible) registerSensor() else unregisterSensor()
    }
  }

  /**
   * Drop the held frame and repaint from a fresh capture.
   *
   * Clearing [haveGoodCapture] is what forces [onPreDraw] to repaint even if the
   * backdrop hash happens to match the frame we froze on.
   */
  private fun resumeCapture() {
    haveGoodCapture = false
    lastBackdropHash = 0
    // The shared holder may already have "captured" this frame for a sibling
    // before we resumed; drop that so we get a genuinely fresh backdrop.
    shared?.invalidateFrame()
    postInvalidateOnAnimation()
  }

  // Dev warning (#8): touch/tilt effects are driven by this view's own
  // dispatchTouchEvent, so they're a silent no-op unless foreground content is
  // a CHILD of the glass (not a sibling overlay). Warn once so the footgun is
  // visible instead of costing debugging time.
  private var warnedNoChildren = false
  private fun maybeWarnNoChildren() {
    if (warnedNoChildren || childCount > 0) return
    if (interactive || tilt) {
      warnedNoChildren = true
      android.util.Log.w(
        "LiquidGlass",
        "interactive/tilt is set but the glass has no children — touch & tilt " +
          "effects are driven by the view's own touches, so they do nothing " +
          "unless foreground content is rendered as a CHILD of <LiquidGlassView>."
      )
    }
  }

  // ---- Events ----

  // Codes already reported for this view. A failure inside onDraw repeats every
  // frame, so without this the bridge would carry the same error at 60fps.
  private val reportedErrors = HashSet<String>()

  /**
   * Report that the view is not doing what its props asked for.
   *
   * Always logged, whether or not JS attached a handler — the logcat line is
   * what makes this debuggable on a device with no debugger attached.
   */
  private fun emitError(code: String, message: String, fatal: Boolean = false) {
    if (!reportedErrors.add(code)) return
    android.util.Log.w("LiquidGlass", "$code: $message")
  }

  /**
   * Report the tier that actually rendered, once per view.
   *
   * Fires from [onDraw] for **every** tier, including the ones that never reach
   * the RenderNode path — a report that only arrives on capable devices is the
   * opposite of what this is for.
   */
  /** The tier this view is actually rendering right now. */
  private fun currentTier(): String = when {
    shaderActive -> "refraction"
    supportsBlur() -> "blur"
    else -> "tint"
  }

  private fun emitPipelineReady() {
    if (reportedTier) return

    // `shaderActive` is only assigned inside `buildEffect`, which is called from
    // the render-node branch of `onDraw` — and that branch needs a captured
    // backdrop. The FIRST draw almost never has one: the first `onPreDraw` bails
    // out while width/height are still 0, so nothing has been captured yet, the
    // branch is skipped, and `shaderActive` is still its initial `false`.
    //
    // Reporting there latched `blur` on devices that render `refraction` on
    // every subsequent frame, permanently — the report is the library's
    // observability contract, so it was lying about the one thing it exists to
    // answer, and it disagreed with `onFrameStats`, which computes the tier live.
    //
    // The caller already guarantees this is a hardware draw. Even so, the first
    // one can land before the first backdrop capture, so wait a few frames for
    // the effect path to run. Bounded, because a shader that genuinely never
    // applies must still report rather than going silent forever.
    if (
      !shaderActive &&
      glassShader != null &&
      tierReportDeferrals < MAX_TIER_REPORT_DEFERRALS
    ) {
      tierReportDeferrals++
      // Guarantee there IS a next draw. On a static screen the capture loop
      // settles and stops invalidating, so without this a deferred report could
      // wait for a frame that never comes.
      postInvalidateOnAnimation()
      return
    }

    reportedTier = true

    val tier = currentTier()
    val compiled = glassShader != null

    // Kept alongside the event: QA can confirm the tier from a device build
    // with no JS handler wired up.
    android.util.Log.i(
      "LiquidGlass",
      "render tier=$tier shaderCompiled=$compiled sdk=${Build.VERSION.SDK_INT}"
    )

    // The AGSL is expected to compile on API 33+; if it did not, the view is
    // silently a tier lower than the device can do, which is worth an error and
    // not just a tier report.
    if (!compiled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      emitError(
        "SHADER_COMPILE_FAILED",
        "The AGSL glass shader did not compile on API ${Build.VERSION.SDK_INT}; " +
          "falling back to blur + tint."
      )
    }

  }

  override fun onDetachedFromWindow() {
    super.onDetachedFromWindow()
    viewTreeObserver.removeOnPreDrawListener(this)
    unregisterSensor()
    // The bitmap belongs to the root, not to us — hand back our reference and
    // let the holder free it if we were the last glass view under it.
    SharedBackdrop.release(sharedRoot, shared)
    shared = null
    sharedRoot = null
    // Force a fresh capture + repaint on the next attach (fix #1).
    haveGoodCapture = false
    lastBackdropHash = 0
  }

  // ---- Backdrop capture (once per frame, before drawing) ----

  override fun onPreDraw(): Boolean {
    if (SharedBackdrop.capturing || width == 0 || height == 0) return true
    // A paused or off-screen view keeps its last frame and stops doing the one
    // expensive thing here: a full software `root.draw()` into our bitmap, every
    // frame, for as long as the view exists.
    if (captureSuspended) return true
    // Timed only when someone asked for stats — System.nanoTime() twice a frame
    // is cheap, but "cheap" is not "free" and this runs on every glass view.
    captureBackdrop()
    // Only repaint when the backdrop actually changed (fix #1). Comparing a
    // cheap sampled hash breaks the old self-sustaining 60fps capture→invalidate
    // loop: on a static screen the hash settles and we stop; when content
    // behind scrolls/animates, onPreDraw fires from THAT invalidation, the hash
    // differs, and we repaint one fresh frame.
    val hash = backdropHash()
    if (!haveGoodCapture || hash != lastBackdropHash) {
      lastBackdropHash = hash
      haveGoodCapture = true
      // Schedule the repaint OUTSIDE this draw pass. invalidate() issued from
      // within onPreDraw is unreliably coalesced by HWUI — that dropped repaint
      // is what let a stale/black first capture stick as a full-screen ghost.
      // postInvalidateOnAnimation() reliably lands on the next frame.
      postInvalidateOnAnimation()
    }
    return true
  }

  // A sparse sampled hash of the captured backdrop — enough to notice a scroll
  // or content change without the cost of comparing every pixel each frame.
  /**
   * A cheap sampled hash of *this view's* region of the shared backdrop.
   *
   * Deliberately not a hash of the whole shared bitmap: that would repaint
   * every glass view whenever anything anywhere moved, throwing away the
   * per-view dirty detection that stopped the self-sustaining 60fps loop.
   */
  private fun backdropHash(): Int {
    val bmp = captured ?: return 0
    if (!sharedSrcRect(bmp, hashRect)) return 0
    var hash = 1
    val cols = 6
    val rows = 5
    for (r in 0 until rows) {
      val y = hashRect.top + if (rows == 1) 0 else (hashRect.height() - 1) * r / (rows - 1)
      for (c in 0 until cols) {
        val x = hashRect.left + if (cols == 1) 0 else (hashRect.width() - 1) * c / (cols - 1)
        hash = hash * 31 + bmp.getPixel(
          x.coerceIn(0, bmp.width - 1),
          y.coerceIn(0, bmp.height - 1)
        )
      }
    }
    return hash
  }

  private fun captureBackdrop() {
    val root = rootView ?: return
    val cap = shared ?: return
    if (width <= 0 || height <= 0) return

    // getDrawingTime() is identical for every view drawn in the same frame, so
    // the first glass view to arrive does the work and the rest no-op.
    val failure = cap.captureIfNeeded(root, root.drawingTime)
    if (failure != null) {
      emitError(
        "BACKDROP_CAPTURE_FAILED",
        "A view behind the glass could not be drawn to a software canvas " +
          "(${failure.javaClass.simpleName}), so the previous backdrop is being " +
          "reused. SurfaceView, TextureView and some video/map views cannot " +
          "be captured this way."
      )
    }
  }

  /**
   * This view's rectangle inside the shared, root-sized backdrop bitmap.
   *
   * Replaces the per-view canvas translation the old capture did: instead of
   * every view drawing the root at its own offset, everyone reads one bitmap
   * and differs only in where they read from.
   */
  private fun sharedSrcRect(bmp: Bitmap, out: Rect): Boolean {
    val root = rootView ?: return false
    getLocationInWindow(locThis)
    root.getLocationInWindow(locRoot)
    val left = (locThis[0] - locRoot[0]) / captureScale
    val top = (locThis[1] - locRoot[1]) / captureScale
    val right = left + width / captureScale
    val bottom = top + height / captureScale
    if (right <= 0 || bottom <= 0 || left >= bmp.width || top >= bmp.height) return false
    out.set(
      left.coerceIn(0, bmp.width),
      top.coerceIn(0, bmp.height),
      right.coerceIn(0, bmp.width),
      bottom.coerceIn(0, bmp.height)
    )
    return out.width() > 0 && out.height() > 0
  }

  override fun draw(canvas: Canvas) {
    // Skipped for ANY shared capture, not just one this view triggered. The
    // bitmap is shared, so it must contain no glass at all — see SharedBackdrop.
    if (SharedBackdrop.capturing) return
    super.draw(canvas)
  }

  // Observe touches to drive the interactive press bloom WITHOUT consuming them,
  // so Compose touch handling still works. Coordinates are in
  // this view's space, which matches the shader's pixel space.
  override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    if (interactive) {
      when (ev.actionMasked) {
        MotionEvent.ACTION_DOWN,
        MotionEvent.ACTION_POINTER_DOWN,
        MotionEvent.ACTION_MOVE -> {
          touchX = ev.x
          touchY = ev.y
          touchTarget = 1f
          invalidate()
        }
        MotionEvent.ACTION_UP,
        MotionEvent.ACTION_POINTER_UP,
        MotionEvent.ACTION_CANCEL -> {
          touchTarget = 0f
          invalidate()
        }
      }
    }
    return super.dispatchTouchEvent(ev)
  }

  // ---- Glass rendering (under children) ----

  override fun onDraw(canvas: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0 || h <= 0) return

    // Ease the press strength toward its target and keep animating until settled.
    // The press effect is an OPTICAL magnification in the shader (below) — the
    // element keeps its size; only the glass lenses harder under the finger.
    // Spring, not an exponential ease. A `+= delta * 0.2` approach is always
    // decelerating: it leaves fastest at the start and crawls into the target,
    // which reads as soft and laggy next to iOS. A lightly under-damped spring
    // arrives quickly and settles with a small overshoot, which is what a
    // physical material does and what UIKit animates with.
    if (interactive &&
      (kotlin.math.abs(touchTarget - touchAmt) > 0.002f ||
        kotlin.math.abs(touchVel) > 0.01f)
    ) {
      val dt = 1f / 60f
      val accel = SPRING_K * (touchTarget - touchAmt) - SPRING_C * touchVel
      touchVel += accel * dt
      touchAmt = (touchAmt + touchVel * dt).coerceIn(0f, 1.15f)
      postInvalidateOnAnimation()
    }

    val bmp = captured
    val node = effectNode
    if (bmp != null && !bmp.isRecycled && node != null && canvas.isHardwareAccelerated) {
      node.setPosition(0, 0, width, height)
      val rec = node.beginRecording()
      if (!sharedSrcRect(bmp, srcRect)) srcRect.set(0, 0, bmp.width, bmp.height)
      dstRect.set(0, 0, width, height)
      rec.drawBitmap(bmp, srcRect, dstRect, null)
      node.endRecording()
      node.setRenderEffect(buildEffect(width, height))
      // Analytic path: clipToOutline rounds it.
      canvas.drawRenderNode(node)
    }

    if (!shaderActive) {
      val cr = cornerFor(width, height)
      canvas.drawRoundRect(0f, 0f, w, h, cr, cr, frostPaint)
      canvas.drawRoundRect(0f, 0f, w, h, cr, cr, tintPaint)
      drawCanvasSpecular(canvas, w, h)
    }

    // Legibility floor (#2): a neutral veil laid over the glass but UNDER the
    // React children (they draw later in dispatchDraw), so foreground chrome
    // stays readable over `clear` glass without darkening the whole pane. We
    // adapt the veil to the captured backdrop's average luminance — darker over
    // bright backdrops, near-black stays subtle over dark ones — and let the
    // tint colour hue it so it coheres with the glass.
    if (legibilityFloor > 0f) {
      legibilityPaint.color = legibilityVeilColor()
      val cr = cornerFor(width, height)
      canvas.drawRoundRect(0f, 0f, w, h, cr, cr, legibilityPaint)
    }

    // Crisp bright rim outline — only where the shader is NOT drawing one.
    //
    // Both were drawing it, which is the double edge Android had and iOS did
    // not: a Canvas stroke sitting on the outer boundary plus the shader's own
    // `rimLine` a pixel or two inside it, reading as a sticker outline rather
    // than a single glass edge. The shader's line is the better one now that
    // `d` is precise on both paths, so it owns the rim and this stroke is the
    // fallback for the tiers that have no shader.
    if (shaderActive || !rimEnabled) {
      // Shader owns the rim, or the caller turned it off.
    } else {
      val inset = rimPaint.strokeWidth / 2f
      val cr = cornerFor(width, height)
      canvas.drawRoundRect(inset, inset, w - inset, h - inset, cr, cr, rimPaint)
    }

    // Last thing in the first draw: `shaderActive` is settled by now, and every
    // tier reaches this point — the previous report sat inside the RenderNode
    // branch, so a device on the tint tier never reported at all.
    // ONLY from a hardware draw. `captureBackdrop` renders the whole root into a
    // software canvas, and that traversal re-enters every OTHER glass view's
    // `onDraw` — where the render-node branch is skipped and `shaderActive` is
    // false. Reporting from one of those passes is what latched `blur` on
    // devices that refract on every real frame (#74).
    if (canvas.isHardwareAccelerated) emitPipelineReady()
  }

  // Colour of the legibility veil: a dark scrim whose opacity scales with
  // `legibilityFloor` AND with the backdrop brightness (a bright backdrop needs
  // more veil to keep light chrome readable). Hued toward the tint when one is
  // set so it doesn't fight the glass colour.
  private fun legibilityVeilColor(): Int {
    val floor = legibilityFloor.coerceIn(0f, 1f)
    val lum = backdropLuminance() // 0 (dark) → 1 (bright)
    // Lift the veil up to ~1.4× over a fully bright backdrop, cap at 0.62 alpha.
    val alpha = (floor * (0.7f + 0.7f * lum) * 255f).toInt().coerceIn(0, 158)
    val tint = tintColor
    return if (tint != null && Color.alpha(tint) > 0) {
      // Darkened tint hue.
      Color.argb(alpha, Color.red(tint) / 3, Color.green(tint) / 3, Color.blue(tint) / 3)
    } else {
      Color.argb(alpha, 0, 0, 0)
    }
  }

  // Average luminance of the captured backdrop from the same sparse grid the
  // dirty-hash uses — cheap, and only read when a legibility veil is active.
  private fun backdropLuminance(): Float {
    val bmp = captured ?: return 0.5f
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return 0.5f
    var sum = 0f
    var count = 0
    val cols = 6
    val rows = 5
    for (r in 0 until rows) {
      val y = if (rows == 1) 0 else (h - 1) * r / (rows - 1)
      for (c in 0 until cols) {
        val x = if (cols == 1) 0 else (w - 1) * c / (cols - 1)
        val px = bmp.getPixel(x, y)
        sum += (0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)) / 255f
        count++
      }
    }
    return if (count == 0) 0.5f else sum / count
  }

  private fun buildEffect(w: Int, h: Int): RenderEffect {
    val radius = GlassParams.blurRadiusPx(intensity, variantClear, density, blurRadiusDp)
    val blur = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)

    val shader = glassShader
    if (shader == null) {
      shaderActive = false
      return blur
    }
    // Analytic rounded-rect path only (NFD uses pill/rounded-rect): bind the
    // 1x1 dummy to the SDF inputs; the SDF branch in the shader stays cold.
    return try {
      shader.setInputShader("sdf", dummyShader)
      shader.setInputShader("mask", dummyShader)
      shader.setInputShader("grad", dummyShader)
      shader.setFloatUniform("iUseSdf", 0f)
      shader.setFloatUniform("iSdfRange", 1f)
      shader.setFloatUniform("iResolution", w.toFloat(), h.toFloat())
      shader.setFloatUniform("iCorner", cornerFor(w, h))
      // Lensing is intrinsic to glass (always on); the `refraction` prop only
      // dials it up. This is what makes the backdrop bend around the edges.
      // `ior` scales the lens on the CPU rather than as another per-pixel
      // uniform. Normalised so 1.5 (window glass) is exactly 1.0x — the tuned
      // look — and 1.0 (vacuum) is 0.0x, i.e. no bending at all.
      shader.setFloatUniform(
        "iLens",
        GlassParams.lensStrengthPx(variantClear, refractionEnabled, density) *
          thickness * ((ior - 1f) / 0.5f)
      )
      // Measured against iOS 26 over the same wallpaper: with the blur
      // matched, clear glass was holding sat 0.721x its backdrop where iOS
      // holds 0.656x. The old 1.55 only looked right while the heavier blur
      // was washing saturation out for it.
      shader.setFloatUniform("iSat", (if (variantClear) 1.32f else 1.3f) * saturation)
      shader.setFloatUniform("iLift", GlassParams.frostFloorAlpha(variantClear))
      shader.setFloatUniform("iAdapt", GlassParams.adaptiveLift(variantClear))
      shader.setFloatUniform("iSpecular", if (specularEnabled) GlassParams.specularAlpha(variantClear) else 0f)
      // Broad glassy face reflection. Kept subtle on clear — a big milky sheen
      // band is exactly what makes clear glass read as frosted rather than clear.
      shader.setFloatUniform("iSheen", if (!specularEnabled) 0f else if (variantClear) 0.07f else 0.10f)
      shader.setFloatUniform("iRim", if (rimEnabled) 1f else 0f)
      shader.setFloatUniform("iDim", dim)
      shader.setFloatUniform("iTilt", tiltX, tiltY)
      shader.setFloatUniform("iTouch", touchX, touchY)
      shader.setFloatUniform("iTouchAmt", if (interactive) touchAmt else 0f)
      shader.setFloatUniform("iRefl", edgeReflectionStrength)
      shader.setFloatUniform("iIrid", iridescence)
      shader.setFloatUniform("iGrain", grain)
      shader.setFloatUniform("iLightAngle", lightAngle)
      shader.setFloatUniform("iSpecSharp", specularSharpness)
      shader.setFloatUniform("iBright", brightness)
      shader.setFloatUniform("iMag", magnification)
      // No glass merging in NFD (dock does not touch other glass): the merge
      // branch in the shader stays dead.
      shader.setFloatUniform("iBodyCount", 0f)
      shader.setFloatUniform("iMergeK", 1f)
      shader.setFloatUniform("iBodies", FloatArray(32))
      shader.setFloatUniform("iBodyR", FloatArray(8))
      setTintUniform(shader)
      val material = RenderEffect.createRuntimeShaderEffect(shader, "content")
      shaderActive = true
      RenderEffect.createChainEffect(material, blur)
    } catch (t: Throwable) {
      // Was swallowed entirely. If applying the RenderEffect throws, the view
      // loses the whole refraction tier while `shaderCompiled` still reports
      // true (the shader object exists) — so the only outward sign was the tier
      // quietly reading `blur`, with nothing in logcat to explain it. Every
      // other degradation in this file is reported; this one is now too.
      shaderActive = false
      android.util.Log.w(
        "LiquidGlass",
        "The AGSL shader compiled but could not be applied as a RenderEffect on " +
          "API ${Build.VERSION.SDK_INT} (${t.javaClass.simpleName}: ${t.message}); " +
          "falling back to blur.",
        t
      )
      emitError(
        "SHADER_COMPILE_FAILED",
        "The AGSL glass shader compiled but could not be applied as a " +
          "RenderEffect on API ${Build.VERSION.SDK_INT} " +
          "(${t.javaClass.simpleName}); falling back to blur + tint."
      )
      blur
    }
  }

  private fun setTintUniform(shader: RuntimeShader) {
    val c = GlassParams.resolveTintArgb(tintColor, variantClear)
    shader.setFloatUniform(
      "iTint",
      Color.red(c) / 255f,
      Color.green(c) / 255f,
      Color.blue(c) / 255f,
      Color.alpha(c) / 255f
    )
  }

  private fun drawCanvasSpecular(canvas: Canvas, w: Float, h: Float) {
    val shiftX = tiltX * w * 0.25f
    val shiftY = tiltY * h * 0.25f
    val gradient = LinearGradient(
      shiftX, shiftY, w * 0.5f + shiftX, h * 0.5f + shiftY,
      intArrayOf(specularPaint.color, Color.TRANSPARENT),
      floatArrayOf(0f, 0.55f),
      Shader.TileMode.CLAMP
    )
    specularPaint.shader = gradient
    val cr = cornerFor(width, height)
    canvas.drawRoundRect(0f, 0f, w, h, cr, cr, specularPaint)
    specularPaint.shader = null
  }

  private fun refreshPaints() {
    val frostA = (GlassParams.frostFloorAlpha(variantClear) * 255).toInt()
    frostPaint.color = Color.argb(frostA, 255, 255, 255)
    tintPaint.color = GlassParams.resolveTintArgb(tintColor, variantClear)
    val specA = (GlassParams.specularAlpha(variantClear) * 255).toInt()
    specularPaint.color = Color.argb(specA, 255, 255, 255)
    rimPaint.color = Color.argb(if (variantClear) 56 else 82, 255, 255, 255)
    rimPaint.strokeWidth = max(1f, density)
  }

  // ---- Gyroscope ----

  private fun registerSensor() {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
    sensorManager = sm
    val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
      ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
    sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
  }

  private fun unregisterSensor() {
    sensorManager?.unregisterListener(this)
    sensorManager = null
  }

  override fun onSensorChanged(event: SensorEvent) {
    val nx = (event.values.getOrElse(0) { 0f } / 9.81f).coerceIn(-1f, 1f)
    val ny = (event.values.getOrElse(1) { 0f } / 9.81f).coerceIn(-1f, 1f)
    tiltX += (nx - tiltX) * 0.12f
    tiltY += (ny - tiltY) * 0.12f
    invalidate()
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

  companion object {
    // Lightly under-damped: omega = sqrt(K) ~ 16 rad/s, critical damping would
    // be 2*sqrt(K) ~ 32, so C = 26 settles fast with a small overshoot.
    private const val SPRING_K = 260f
    private const val SPRING_C = 26f

    /**
     * Draws to wait for `shaderActive` to settle before reporting a tier.
     *
     * In practice the effect path is reached on the second draw; a handful of
     * frames is generous enough to cover a slow first layout without leaving a
     * genuinely-failing view unreported for a visible length of time.
     */
    private const val MAX_TIER_REPORT_DEFERRALS = 5

    private fun supportsBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // Refractive glass lozenge, per pixel. This is a LENS, not a blur panel —
    // the defining difference between iOS 26 Liquid Glass and old frosted
    // "glassmorphism". We treat the view as a rounded-rect slab of glass with a
    // domed edge: nearly flat (clear) in the centre, curving down steeply at the
    // rounded rim. From the SDF we build that lens profile, tilt the surface
    // normal along it, and REFRACT the backdrop through it — displacing the
    // sample hard at the edges so the content behind visibly bends and magnifies
    // around the rim (like the edge of a water droplet), while the centre stays
    // clear. RGB are split at the rim (prismatic dispersion), then a thin
    // adaptive frost + vibrant tint + Fresnel rim + tilt specular finish it.
    // `content` is a LIGHTLY-frosted backdrop (kept crisp enough to refract).
  }
}
