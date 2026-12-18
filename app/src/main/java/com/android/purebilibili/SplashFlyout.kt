package com.android.purebilibili

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Outline
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.core.view.doOnPreDraw
import com.android.purebilibili.core.ui.performance.AppRuntimeVisualGuardTracker
import com.android.purebilibili.core.util.Logger
import kotlin.math.roundToInt

private const val TAG = "SplashFlyout"

private fun applySplashFlyoutRoundedClip(view: View) {
    view.outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val sizePx = minOf(view.width, view.height)
            outline.setRoundRect(
                0,
                0,
                view.width,
                view.height,
                splashFlyoutCornerRadiusPx(sizePx)
            )
        }
    }
    view.clipToOutline = true
    view.invalidateOutline()
}

internal fun Context.exitSplash(
    provider: SplashScreenViewProvider,
    animate: Boolean,
    iconResId: Int,
    onBackgroundFade: () -> Unit,
    onRemoved: () -> Unit,
) {
    var finished = false
    fun finish() {
        if (finished) return
        finished = true
        try {
            provider.remove()
        } catch (error: RuntimeException) {
            Logger.w(TAG, "Unable to remove system splash", error)
            provider.view.visibility = View.GONE
        } finally {
            onRemoved()
        }
    }
    if (!animate) return finish()
    try {
        startSplashFlyout(provider, iconResId, onBackgroundFade, ::finish)
    } catch (error: RuntimeException) {
        Logger.w(TAG, "Splash setup failed", error)
        finish()
    }
}

private fun Context.startSplashFlyout(
    provider: SplashScreenViewProvider,
    iconResId: Int,
    onBackgroundFade: () -> Unit,
    finish: () -> Unit,
) {
    val splashView = provider.view
    val systemIconView = provider.iconView
    val frameContainer = splashView as? FrameLayout
        ?: error("Splash root is not a FrameLayout")
    val systemIconDrawable = (systemIconView as? ImageView)?.drawable
    val density = resources.displayMetrics.density
    // Native, offline particle-to-logo reveal for the personal BiliPai build.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) {
        finish()
        return
    }
    startParticleConvergenceReveal(
        provider, frameContainer, systemIconView, systemIconDrawable, iconResId,
        density, onBackgroundFade, finish,
    )
    return
    val useSystemIcon = systemIconDrawable != null && systemIconView.parent === frameContainer &&
        hasSplashFlyoutIconSize(systemIconView.width, systemIconView.height, density)
    val targetSizePx = resolveSplashFlyoutTargetSizePx(
        systemIconWidthPx = systemIconView.width,
        systemIconHeightPx = systemIconView.height,
        density = density,
    )
    val rootLocation = IntArray(2).also(splashView::getLocationInWindow)
    val iconLocation = IntArray(2).also(systemIconView::getLocationInWindow)
    val iconCenterX = if (systemIconView.width > 0) {
        iconLocation[0] - rootLocation[0] + systemIconView.width / 2f
    } else splashView.width / 2f
    val iconCenterY = if (systemIconView.height > 0) {
        iconLocation[1] - rootLocation[1] + systemIconView.height / 2f
    } else splashView.height / 2f
    val systemIconIndex = frameContainer.indexOfChild(systemIconView)
    var nextInsertIndex = when {
        useSystemIcon -> systemIconIndex
        systemIconIndex >= 0 -> systemIconIndex + 1
        else -> frameContainer.childCount
    }
    fun createFlyoutIconView(): ImageView? {
        val drawable = systemIconDrawable?.constantState?.takeIf { useSystemIcon }
            ?.newDrawable(resources)
            ?: iconResId.takeIf { it != 0 }
                ?.let { AppCompatResources.getDrawable(this@startSplashFlyout, it) }
            ?: systemIconDrawable?.constantState?.newDrawable(resources)
            ?: return null
        return ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            alpha = 0f
            applySplashFlyoutRoundedClip(this)
            setImageDrawable(drawable.mutate())
            frameContainer.addView(
                this,
                nextInsertIndex++,
                FrameLayout.LayoutParams(
                    targetSizePx,
                    targetSizePx,
                    Gravity.TOP or Gravity.LEFT,
                ).apply {
                    leftMargin = (iconCenterX - targetSizePx / 2f).roundToInt() - frameContainer.paddingLeft
                    topMargin = (iconCenterY - targetSizePx / 2f).roundToInt() - frameContainer.paddingTop
                },
            )
        }
    }
    val mode = resolveSplashBlurMode(
        sdkInt = Build.VERSION.SDK_INT,
        manufacturer = Build.MANUFACTURER.orEmpty(),
        hardwareAccelerated = splashView.isHardwareAccelerated,
        lowBudget = AppRuntimeVisualGuardTracker.decision.value.forceLowBlurBudget,
    )
    val useTrails = mode == SplashBlurMode.TRAILS
    val secondaryTrailView = if (useTrails) createFlyoutIconView() else null
    val primaryTrailView = if (useTrails) createFlyoutIconView() else null
    val replacementIcon = when {
        !useSystemIcon -> createFlyoutIconView() ?: error("Unable to create a square splash flyout icon")
        mode == SplashBlurMode.DEDICATED_ICON -> createFlyoutIconView()
        else -> null
    }
    val animatedTarget = replacementIcon ?: systemIconView
    val blurTarget = when (mode) {
        SplashBlurMode.DEDICATED_ICON -> replacementIcon
        SplashBlurMode.ICON -> animatedTarget
        else -> null
    }
    val targetType = resolveSplashFlyoutTargetType(animatedTarget === systemIconView, replacementIcon != null)
    Logger.d(TAG, "Splash flyout target=$targetType, mode=$mode, blur=${blurTarget != null}")
    val travel = splashExitTravelDistancePx(iconCenterY, targetSizePx, splashExitTranslateYDp() * density)
    val icon = FlightLayer(animatedTarget, targetSizePx, travel)
    val near = primaryTrailView?.let { FlightLayer(it, targetSizePx, travel) }
    val far = secondaryTrailView?.let { FlightLayer(it, targetSizePx, travel) }
    val initialAlpha = systemIconView.alpha
    val blur = if (blurTarget != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        FlightBlur(blurTarget, targetSizePx)
    } else null
    val handoffEnd = if (replacementIcon == null) 0f else 0.14f
    var fadeStarted = false
    val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = splashExitDurationMs()
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            val progress = animation.animatedFraction
            // 使用独立图标时先在原位交接，再起飞。
            val handoff = if (handoffEnd == 0f) 1f else (progress / handoffEnd).coerceAtMost(1f)
            if (replacementIcon != null) systemIconView.alpha = initialAlpha * (1f - handoff)
            val t = splashProgressAfter(progress, handoffEnd)
            icon.draw(t, initialAlpha * handoff * splashExitIconAlpha(t))
            near?.draw(splashProgressAfter(t, 0.08f), splashTrailPrimaryAlpha(t))
            far?.draw(splashProgressAfter(t, 0.16f), splashTrailSecondaryAlpha(t))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blur?.update(t)
            splashView.alpha = splashExitBackgroundAlpha(progress)
            if (!fadeStarted && splashView.alpha < 1f) {
                fadeStarted = true
                onBackgroundFade()
            }
        }
    }
    // 首次绘制前窗口也可能被移除，此时 doOnPreDraw 不会再运行。
    val mainHandler = Handler(Looper.getMainLooper())
    val detachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) {
            v.removeOnAttachStateChangeListener(this)
            animator.cancel()
            mainHandler.post { finish() }
        }
    }
    fun complete() {
        frameContainer.removeOnAttachStateChangeListener(detachListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blur?.clear()
        // 临时图标随整个开屏视图一同释放，避免在绘制或分离回调中逐个修改子视图。
        finish()
    }
    fun start() {
        try {
            animator.start()
        } catch (error: RuntimeException) {
            Logger.w(TAG, "Splash animation failed to start", error)
            mainHandler.post { complete() }
        }
    }
    if (!frameContainer.isAttachedToWindow) return finish()
    frameContainer.addOnAttachStateChangeListener(detachListener)
    animator.doOnEnd {
        mainHandler.post { complete() }
    }
    if (replacementIcon == null) start() else frameContainer.doOnPreDraw { start() }
}

private class FlightLayer(private val view: View, private val size: Int, private val travel: Float) {
    private val startX = view.translationX
    private val startY = view.translationY
    private val scaleX = view.scaleX
    private val scaleY = view.scaleY

    init {
        view.cameraDistance = size * 5f
    }

    fun draw(t: Float, opacity: Float) {
        val tilt = splashFlightTilt(t)
        val scale = splashFlightScale(t)
        view.translationX = startX + size * 0.12f * tilt
        view.translationY = startY - travel * splashFlightDistance(t)
        view.rotationX = -55f * tilt
        view.rotationY = 18f * tilt
        view.rotation = 6f * tilt
        view.scaleX = scaleX * scale
        view.scaleY = scaleY * scale
        view.alpha = opacity
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private class FlightBlur(private val view: View, size: Int) {
    private val maxRadius = splashExitBlurRadiusPx(size)
    private var level = 0
    private var disabled = false

    fun update(t: Float) {
        if (disabled || !view.isAttachedToWindow) return
        if (AppRuntimeVisualGuardTracker.decision.value.forceLowBlurBudget) {
            clear()
            return
        }
        // 纵向拉长，横向保留轮廓。进度单调递增，整段最多创建八次效果。
        val next = splashBlurLevel(t)
        if (next <= level) return
        val radius = maxRadius * next / SPLASH_BLUR_STEPS
        try {
            view.setRenderEffect(RenderEffect.createBlurEffect(radius * 0.38f, radius, Shader.TileMode.DECAL))
            level = next
        } catch (error: RuntimeException) {
            clear()
            Logger.w(TAG, "Splash blur unavailable", error)
        }
    }

    fun clear() {
        disabled = true
        if (level == 0 || !view.isAttachedToWindow) return
        level = 0
        try {
            view.setRenderEffect(null)
        } catch (error: RuntimeException) {
            Logger.w(TAG, "Unable to clear splash blur", error)
        }
    }
}


/** Blue-violet particles orbit, spiral into the app mark, then reveal the real launcher drawable. */
private fun Context.startParticleConvergenceReveal(
    provider: SplashScreenViewProvider,
    frameContainer: FrameLayout,
    iconView: View,
    iconDrawable: android.graphics.drawable.Drawable?,
    iconResId: Int,
    density: Float,
    onBackgroundFade: () -> Unit,
    finish: () -> Unit,
) {
    val splashView = provider.view
    val targetSize = resolveSplashFlyoutTargetSizePx(
        (iconView as? ImageView)?.width ?: 0,
        (iconView as? ImageView)?.height ?: 0,
        density,
    )
    val rootLocation = IntArray(2).also(splashView::getLocationInWindow)
    val iconLocation = IntArray(2).also(iconView::getLocationInWindow)
    val centerX = if (iconView.width > 0) iconLocation[0] - rootLocation[0] + iconView.width / 2f else splashView.width / 2f
    val centerY = if (iconView.height > 0) iconLocation[1] - rootLocation[1] + iconView.height / 2f else splashView.height / 2f
    val drawable = iconDrawable?.constantState?.newDrawable(resources)?.mutate()
        ?: iconResId.takeIf { it != 0 }?.let { AppCompatResources.getDrawable(this, it)?.mutate() }
    if (drawable == null) {
        finish()
        return
    }
    val params = FrameLayout.LayoutParams(targetSize, targetSize, Gravity.TOP or Gravity.LEFT).apply {
        leftMargin = (centerX - targetSize / 2f).roundToInt() - frameContainer.paddingLeft
        topMargin = (centerY - targetSize / 2f).roundToInt() - frameContainer.paddingTop
    }
    val logo = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE; alpha = 0f; setImageDrawable(drawable) }
    val particles = ParticleConvergenceView(this).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    iconView.alpha = 0f
    frameContainer.addView(logo, params)
    frameContainer.addView(particles, FrameLayout.LayoutParams(params))
    var fadeStarted = false
    val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1_500L
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            val p = animation.animatedFraction
            particles.progress = p
            logo.alpha = ((p - 0.68f) / 0.24f).coerceIn(0f, 1f)
            val backgroundAlpha = if (p < 0.84f) 1f else (1f - (p - 0.84f) / 0.16f).coerceIn(0f, 1f)
            splashView.alpha = backgroundAlpha
            if (!fadeStarted && backgroundAlpha < 1f) {
                fadeStarted = true
                onBackgroundFade()
            }
        }
    }
    val handler = Handler(Looper.getMainLooper())
    val detachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) {
            v.removeOnAttachStateChangeListener(this)
            animator.cancel()
            handler.post { finish() }
        }
    }
    frameContainer.addOnAttachStateChangeListener(detachListener)
    animator.doOnEnd {
        frameContainer.removeOnAttachStateChangeListener(detachListener)
        handler.post { finish() }
    }
    if (frameContainer.isAttachedToWindow) animator.start() else finish()
}

private class ParticleConvergenceView(context: Context) : View(context) {
    private data class Particle(val angle: Float, val orbit: Float, val targetX: Float, val targetY: Float, val phase: Float)
    private val particles = List(76) { index ->
        val angle = index * 2.3999632f
        val orbit = 0.25f + ((index * 37 % 100) / 100f) * 0.18f
        val targetRadius = 0.025f + ((index * 17 % 100) / 100f) * 0.17f
        val targetAngle = index * 2.3999632f
        Particle(angle, orbit, kotlin.math.cos(targetAngle) * targetRadius,
            kotlin.math.sin(targetAngle) * targetRadius, (index % 9) / 9f)
    }
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    var progress = 0f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val unit = minOf(width, height).toFloat()
        if (unit <= 0f) return
        val p = progress
        val eased = p * p * (3f - 2f * p)
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = unit * 0.012f
        paint.color = android.graphics.Color.argb((48f * (1f - p * 0.82f)).toInt(), 65, 135, 255)
        canvas.drawCircle(cx, cy, unit * (0.34f - 0.16f * eased), paint)
        paint.style = android.graphics.Paint.Style.FILL
        particles.forEachIndexed { index, particle ->
            val angle = particle.angle + (1f - eased) * 1.15f + particle.phase * 0.5f
            val sx = kotlin.math.cos(angle) * particle.orbit
            val sy = kotlin.math.sin(angle) * particle.orbit
            val local = ((p - particle.phase * 0.12f) / 0.88f).coerceIn(0f, 1f)
            val x = sx * (1f - local) + particle.targetX * local
            val y = sy * (1f - local) + particle.targetY * local
            val color = if (index % 3 == 0) android.graphics.Color.rgb(153, 111, 255)
                else android.graphics.Color.rgb(75, 164, 255)
            val alpha = (235f * (1f - p * 0.52f)).toInt().coerceIn(0, 255)
            paint.color = android.graphics.Color.argb(alpha, android.graphics.Color.red(color),
                android.graphics.Color.green(color), android.graphics.Color.blue(color))
            val radius = unit * (0.008f + (index % 4) * 0.0018f) * (1f - p * 0.18f)
            canvas.drawCircle(cx + x * unit, cy + y * unit, radius, paint)
            if (p < 0.72f) {
                paint.color = android.graphics.Color.argb((alpha * 0.28f).toInt(), 70, 125, 255)
                paint.strokeWidth = radius * 0.9f
                canvas.drawLine(cx + x * unit, cy + y * unit,
                    cx + (x - kotlin.math.cos(angle) * 0.035f) * unit,
                    cy + (y - kotlin.math.sin(angle) * 0.035f) * unit, paint)
            }
        }
    }
}
