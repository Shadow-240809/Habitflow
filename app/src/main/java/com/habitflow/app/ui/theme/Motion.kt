package com.habitflow.app.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

/**
 * Central Material 3 Expressive Motion controller.
 *
 * Every animation in HabitFlow reads from this object so user Motion Settings
 * (AnimationLevel, Speed Multiplier 0.5x–2.0x, Bounciness, HapticStrength)
 * govern the entire application uniformly.
 */
@Immutable
data class HabitMotion(
    val level: AnimationLevel = AnimationLevel.EXPRESSIVE,
    val speedMultiplier: Float = 1.0f,
    val bounciness: Bounciness = Bounciness.BALANCED,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT
) {
    val isReducedOrOff: Boolean
        get() = level == AnimationLevel.REDUCED || level == AnimationLevel.OFF

    val isOff: Boolean
        get() = level == AnimationLevel.OFF

    private val clampedSpeed: Float
        get() = speedMultiplier.coerceIn(0.5f, 2.0f)

    private val stiffnessScale: Float
        get() = clampedSpeed * clampedSpeed

    private val spatialDamping: Float
        get() = when (level) {
            AnimationLevel.EXPRESSIVE -> when (bounciness) {
                Bounciness.SOFT -> 0.82f
                Bounciness.BALANCED -> 0.65f
                Bounciness.BOUNCY -> 0.50f
            }
            AnimationLevel.STANDARD -> when (bounciness) {
                Bounciness.SOFT -> 0.92f
                Bounciness.BALANCED -> 0.82f
                Bounciness.BOUNCY -> 0.72f
            }
            AnimationLevel.REDUCED -> Spring.DampingRatioNoBouncy
            AnimationLevel.OFF -> Spring.DampingRatioNoBouncy
        }

    /**
     * Spatial spring family (position, size, shape; slight overshoot when Expressive).
     */
    fun <T> spatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (level == AnimationLevel.OFF) return snap()
        val baseStiffness = when (level) {
            AnimationLevel.EXPRESSIVE -> 480f
            AnimationLevel.STANDARD -> 540f
            AnimationLevel.REDUCED -> 820f
            AnimationLevel.OFF -> 1500f
        }
        return spring(
            dampingRatio = spatialDamping,
            stiffness = baseStiffness * stiffnessScale,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> fastSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (level == AnimationLevel.OFF) return snap()
        val baseStiffness = when (level) {
            AnimationLevel.EXPRESSIVE -> 920f
            AnimationLevel.STANDARD -> 1020f
            AnimationLevel.REDUCED -> 1350f
            AnimationLevel.OFF -> 2000f
        }
        return spring(
            dampingRatio = spatialDamping,
            stiffness = baseStiffness * stiffnessScale,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> slowSpatialSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (level == AnimationLevel.OFF) return snap()
        val baseStiffness = when (level) {
            AnimationLevel.EXPRESSIVE -> 220f
            AnimationLevel.STANDARD -> 280f
            AnimationLevel.REDUCED -> 500f
            AnimationLevel.OFF -> 1500f
        }
        return spring(
            dampingRatio = spatialDamping,
            stiffness = baseStiffness * stiffnessScale,
            visibilityThreshold = visibilityThreshold
        )
    }

    /**
     * Effects spring family (color, alpha; critically damped — no overshoot).
     */
    fun <T> effectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (level == AnimationLevel.OFF) return snap()
        val baseStiffness = when (level) {
            AnimationLevel.EXPRESSIVE -> 800f
            AnimationLevel.STANDARD -> 900f
            AnimationLevel.REDUCED -> 1400f
            AnimationLevel.OFF -> 2500f
        }
        return spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = baseStiffness * stiffnessScale,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> fastEffectsSpec(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (level == AnimationLevel.OFF) return snap()
        val baseStiffness = when (level) {
            AnimationLevel.EXPRESSIVE -> 1350f
            AnimationLevel.STANDARD -> 1500f
            AnimationLevel.REDUCED -> 2000f
            AnimationLevel.OFF -> 3000f
        }
        return spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = baseStiffness * stiffnessScale,
            visibilityThreshold = visibilityThreshold
        )
    }

    /**
     * Streak-inspired tactile press spec: crisp ~90ms snap down on touch and elastic bounce back on release.
     */
    fun pressSpec(isPressed: Boolean): FiniteAnimationSpec<Float> {
        if (level == AnimationLevel.OFF) return snap()
        return if (isPressed) {
            tween(
                durationMillis = durationMs(90).coerceIn(24, 140),
                easing = FastOutSlowInEasing
            )
        } else {
            spring(
                dampingRatio = if (level == AnimationLevel.REDUCED) Spring.DampingRatioNoBouncy else 0.56f,
                stiffness = if (level == AnimationLevel.REDUCED) 900f else 520f * stiffnessScale
            )
        }
    }

    /**
     * Scales a base duration in ms by the current animation level and speed multiplier.
     */
    fun durationMs(baseMs: Int): Int {
        if (level == AnimationLevel.OFF) return 0
        val factor = when (level) {
            AnimationLevel.EXPRESSIVE -> 1.0f
            AnimationLevel.STANDARD -> 0.85f
            AnimationLevel.REDUCED -> 0.55f
            AnimationLevel.OFF -> 0f
        }
        return (baseMs * factor / clampedSpeed).toInt().coerceAtLeast(16)
    }

    /**
     * Fires tactile feedback honoring the user's HapticStrength setting.
     */
    fun performHaptic(view: View, isHeroConfirmation: Boolean = false) {
        if (hapticStrength == HapticStrength.OFF) return
        val constant = when {
            isHeroConfirmation && hapticStrength == HapticStrength.STRONG -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.LONG_PRESS
            }
            isHeroConfirmation -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.CONTEXT_CLICK
            }
            hapticStrength == HapticStrength.STRONG -> HapticFeedbackConstants.CONTEXT_CLICK
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        try {
            view.performHapticFeedback(constant)
        } catch (_: Throwable) {
        }
    }

    companion object {
        fun fromConfig(config: ThemeConfig): HabitMotion = HabitMotion(
            level = config.animationLevel,
            speedMultiplier = config.animationSpeed,
            bounciness = config.bounciness,
            hapticStrength = config.hapticStrength
        )
    }
}

val LocalHabitMotion = compositionLocalOf { HabitMotion() }
