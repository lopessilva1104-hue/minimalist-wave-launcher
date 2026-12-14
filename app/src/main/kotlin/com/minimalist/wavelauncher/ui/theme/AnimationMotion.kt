package com.minimalist.wavelauncher.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.minimalist.wavelauncher.domain.model.AnimationSpeed

@Immutable
data class LauncherMotionProfile(
    val speed: AnimationSpeed,
    val systemReducedMotion: Boolean,
    val stiffnessMultiplier: Float,
    val durationMultiplier: Float
) {
    fun <T> bouncySpring(
        dampingRatio: Float = Spring.DampingRatioMediumBouncy,
        baseStiffness: Float = Spring.StiffnessMediumLow
    ): FiniteAnimationSpec<T> {
        if (systemReducedMotion) {
            return tween(durationMillis = 60)
        }
        return spring(
            dampingRatio = dampingRatio,
            stiffness = baseStiffness * stiffnessMultiplier
        )
    }

    fun <T> smoothSpring(
        baseStiffness: Float = Spring.StiffnessMedium
    ): FiniteAnimationSpec<T> {
        if (systemReducedMotion) {
            return tween(durationMillis = 50)
        }
        return spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = baseStiffness * stiffnessMultiplier
        )
    }

    fun scaledDuration(baseMs: Int): Int {
        if (systemReducedMotion) return 40
        return (baseMs * durationMultiplier).toInt().coerceAtLeast(60)
    }
}

@Composable
fun rememberLauncherMotion(speed: AnimationSpeed): LauncherMotionProfile {
    val context = LocalContext.current
    return remember(speed, context) {
        val sysScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        val reduced = sysScale <= 0.05f
        val (stiffMult, durMult) = when (speed) {
            AnimationSpeed.SNAPPY -> 1.65f to 0.65f
            AnimationSpeed.NORMAL -> 1.0f to 1.0f
            AnimationSpeed.RELAXED -> 0.62f to 1.38f
        }
        LauncherMotionProfile(
            speed = speed,
            systemReducedMotion = reduced,
            stiffnessMultiplier = stiffMult,
            durationMultiplier = durMult * sysScale.coerceIn(0.5f, 1.5f)
        )
    }
}
