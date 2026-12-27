package com.aerouslabs.opentone.ui.common

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs

data class DynamicArtPalette(
    val primary: Color,
    val secondary: Color,
    val tintBackground: Color,
)

/**
 * Extracts vibrant primary and secondary accent colors from an album artwork URL using Coil and
 * pure-Kotlin HSV saturation weighting, animating smoothly when tracks change.
 */
@Composable
fun rememberDynamicArtworkColors(
    artworkUrl: String?,
    enabled: Boolean,
    fallbackPrimary: Color,
    fallbackSecondary: Color,
    isDark: Boolean,
): DynamicArtPalette {
    val context = LocalContext.current
    var rawPrimary by remember(fallbackPrimary) { mutableStateOf(fallbackPrimary) }
    var rawSecondary by remember(fallbackSecondary) { mutableStateOf(fallbackSecondary) }

    LaunchedEffect(artworkUrl, enabled, fallbackPrimary, fallbackSecondary) {
        if (!enabled || artworkUrl.isNullOrBlank()) {
            rawPrimary = fallbackPrimary
            rawSecondary = fallbackSecondary
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val req = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(48, 48)
                    .allowHardware(false)
                    .build()
                val image = loader.execute(req).image ?: return@runCatching null
                val bmp = image.toBitmap()
                extractDominantColors(bmp, fallbackPrimary, fallbackSecondary)
            }.getOrNull()
        }
        if (extracted != null) {
            rawPrimary = extracted.first
            rawSecondary = extracted.second
        } else {
            rawPrimary = fallbackPrimary
            rawSecondary = fallbackSecondary
        }
    }

    val animPrimary by animateColorAsState(
        targetValue = if (enabled) rawPrimary else fallbackPrimary,
        animationSpec = tween(550),
        label = "dynPrimary",
    )
    val animSecondary by animateColorAsState(
        targetValue = if (enabled) rawSecondary else fallbackSecondary,
        animationSpec = tween(550),
        label = "dynSecondary",
    )
    val bgTint = animPrimary.copy(alpha = if (isDark) 0.14f else 0.08f)
    return DynamicArtPalette(animPrimary, animSecondary, bgTint)
}

private fun extractDominantColors(
    bitmap: Bitmap,
    fallbackPrimary: Color,
    fallbackSecondary: Color,
): Pair<Color, Color> = try {
    val software = if (bitmap.config == Bitmap.Config.HARDWARE || (!bitmap.isMutable && bitmap.config == null)) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        bitmap
    }
    if (software.width <= 0 || software.height <= 0 || software.isRecycled) {
        fallbackPrimary to fallbackSecondary
    } else {
        val scaled = if (software.width > 24 || software.height > 24) {
            Bitmap.createScaledBitmap(software, 24, 24, true)
        } else {
            software
        }
        val pixels = IntArray(scaled.width * scaled.height)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestColor = fallbackPrimary
        var secondScore = -1f
        var secondColor = fallbackSecondary

        for (px in pixels) {
            val alpha = (px ushr 24) and 0xFF
            if (alpha < 180) continue
            android.graphics.Color.colorToHSV(px, hsv)
            val sat = hsv[1]
            val value = hsv[2]
            if (value < 0.16f || value > 0.96f) continue
            val score = sat * 1.8f + (1f - abs(value - 0.58f))
            val c = Color(px)
            if (score > bestScore) {
                if (abs(hsv[0] - hueOf(bestColor)) > 25f) {
                    secondScore = bestScore
                    secondColor = bestColor
                }
                bestScore = score
                bestColor = c
            } else if (score > secondScore && abs(hsv[0] - hueOf(bestColor)) > 25f) {
                secondScore = score
                secondColor = c
            }
        }
        bestColor to secondColor
    }
} catch (_: Throwable) {
    fallbackPrimary to fallbackSecondary
}

private fun hueOf(color: Color): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv[0]
}

/**
 * Hardware-accelerated OpenGL ES 2.0 real-time wave & spectrum shader visualizer reactive to playback state.
 */
@Composable
fun GlAudioVisualizer(
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { GlWaveRenderer() }

    LaunchedEffect(isPlaying, primaryColor, secondaryColor, backgroundColor) {
        renderer.setUniforms(
            playing = isPlaying,
            colorA = primaryColor.toArgb(),
            colorB = secondaryColor.toArgb(),
            bg = backgroundColor.toArgb(),
        )
    }

    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val v = glViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { v.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { v.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewRef = this
            }
        },
        update = { view ->
            runCatching {
                glViewRef = view
                view.renderMode = if (isPlaying) {
                    GLSurfaceView.RENDERMODE_CONTINUOUSLY
                } else {
                    GLSurfaceView.RENDERMODE_WHEN_DIRTY
                }
                if (!isPlaying) view.requestRender()
            }
        },
        onRelease = { view ->
            runCatching { view.onPause() }
            glViewRef = null
        },
    )
}

private class GlWaveRenderer : GLSurfaceView.Renderer {
    @Volatile private var playing = false
    @Volatile private var r1 = 0.0f
    @Volatile private var g1 = 0.72f
    @Volatile private var b1 = 0.96f
    @Volatile private var r2 = 0.49f
    @Volatile private var g2 = 0.23f
    @Volatile private var b2 = 0.93f
    @Volatile private var bgR = 0.08f
    @Volatile private var bgG = 0.09f
    @Volatile private var bgB = 0.13f

    private var program = 0
    private var posAttr = 0
    private var uTime = 0
    private var uAmp = 0
    private var uColorA = 0
    private var uColorB = 0
    private var uBg = 0
    private var startNs = System.nanoTime()
    private var smoothAmp = 0.2f

    private val quadBuffer: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
        .apply { position(0) }

    fun setUniforms(playing: Boolean, colorA: Int, colorB: Int, bg: Int) {
        this.playing = playing
        r1 = android.graphics.Color.red(colorA) / 255f
        g1 = android.graphics.Color.green(colorA) / 255f
        b1 = android.graphics.Color.blue(colorA) / 255f
        r2 = android.graphics.Color.red(colorB) / 255f
        g2 = android.graphics.Color.green(colorB) / 255f
        b2 = android.graphics.Color.blue(colorB) / 255f
        bgR = android.graphics.Color.red(bg) / 255f
        bgG = android.graphics.Color.green(bg) / 255f
        bgB = android.graphics.Color.blue(bg) / 255f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        startNs = System.nanoTime()
        runCatching {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
            program = GLES20.glCreateProgram().also { prog ->
                GLES20.glAttachShader(prog, vs)
                GLES20.glAttachShader(prog, fs)
                GLES20.glLinkProgram(prog)
            }
            posAttr = GLES20.glGetAttribLocation(program, "a_pos")
            uTime = GLES20.glGetUniformLocation(program, "u_time")
            uAmp = GLES20.glGetUniformLocation(program, "u_amp")
            uColorA = GLES20.glGetUniformLocation(program, "u_colorA")
            uColorB = GLES20.glGetUniformLocation(program, "u_colorB")
            uBg = GLES20.glGetUniformLocation(program, "u_bg")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val elapsed = ((System.nanoTime() - startNs) / 1_000_000_000.0).toFloat()
        val target = if (playing) 1.0f else 0.18f
        smoothAmp += (target - smoothAmp) * 0.08f

        GLES20.glClearColor(bgR, bgG, bgB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (program == 0) return

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)
        GLES20.glUniform1f(uTime, elapsed)
        GLES20.glUniform1f(uAmp, smoothAmp)
        GLES20.glUniform3f(uColorA, r1, g1, b1)
        GLES20.glUniform3f(uColorB, r2, g2, b2)
        GLES20.glUniform3f(uBg, bgR, bgG, bgB)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posAttr)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private companion object {
        const val VERTEX_SHADER = """
            attribute vec2 a_pos;
            varying vec2 v_uv;
            void main() {
                v_uv = a_pos * 0.5 + 0.5;
                gl_Position = vec4(a_pos, 0.0, 1.0);
            }
        """

        const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 v_uv;
            uniform float u_time;
            uniform float u_amp;
            uniform vec3 u_colorA;
            uniform vec3 u_colorB;
            uniform vec3 u_bg;

            float waveBand(float x, float freq, float speed, float phase, float thickness) {
                float y = 0.5 + u_amp * 0.22 * sin(x * freq + u_time * speed + phase)
                              + u_amp * 0.10 * sin(x * (freq * 2.1) - u_time * (speed * 1.4) + phase);
                float d = abs(v_uv.y - y);
                return smoothstep(thickness, 0.0, d);
            }

            void main() {
                float x = v_uv.x * 6.28318;
                float w1 = waveBand(x, 1.8, 2.4, 0.0, 0.16);
                float w2 = waveBand(x, 2.7, 3.1, 1.6, 0.14);
                float w3 = waveBand(x, 3.6, 1.9, 3.1, 0.10);

                // Symmetric spectrum bars baseline
                float bucket = floor(v_uv.x * 28.0) / 28.0;
                float h = 0.08 + u_amp * 0.34 * abs(sin(bucket * 14.0 + u_time * 3.8) * cos(bucket * 7.0 - u_time * 2.1));
                float bar = smoothstep(h, h - 0.03, abs(v_uv.y - 0.5)) * smoothstep(0.015, 0.008, abs(fract(v_uv.x * 28.0) - 0.5));

                vec3 col = u_bg;
                col = mix(col, u_colorA, clamp(w1 * 0.65 + bar * 0.55, 0.0, 1.0));
                col = mix(col, u_colorB, clamp(w2 * 0.55 + w3 * 0.45, 0.0, 1.0));
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
