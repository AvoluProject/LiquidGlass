package com.forreal.liquidglass

import android.animation.ValueAnimator
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.ViewTreeObserver
import android.view.animation.OvershootInterpolator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * 12. OpenGL ES 2.0 / GLSL refraction lens.
 * EN: True per-pixel refraction: SDF rounded-box normal → bends the backdrop texture, chromatic
 *     dispersion (RGB split), frosted 5-tap blur, specular rim, wobble. GLES 2.0 = Android 2.2+,
 *     so it works on Android 12 and below.
 * ID: Refraksi per-piksel asli: normal dari SDF rounded-box → membelokkan tekstur backdrop,
 *     dispersi kromatik (RGB split), blur 5-tap, rim specular, efek bergelombang. GLES 2.0 jalan
 *     di semua Android 12 ke bawah.
 *
 * Note: it is a SurfaceView, so it can lag slightly while scrolling.
 * Catatan: ini SurfaceView, jadi bisa sedikit tertinggal saat scroll.
 */
class GlassLensView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    @Volatile var strength = 1f
    @Volatile var dispersion = 1f
    @Volatile var frost = 2.5f
    @Volatile var autoMove = true

    @Volatile private var lensX = 0f
    @Volatile private var lensY = 0f
    @Volatile private var lensScale = 1f
    @Volatile private var offX = 0f
    @Volatile private var offY = 0f
    @Volatile private var backW = 1f
    @Volatile private var backH = 1f

    private val halfW = context.dp(104f)
    private val halfH = context.dp(58f)
    private var scaleAnim: ValueAnimator? = null
    private val loc = IntArray(2)
    private val aloc = IntArray(2)
    private var observer: ViewTreeObserver? = null

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        val a = GlassBackdrop.anchor
        if (a != null && isShown) {
            getLocationOnScreen(loc); a.getLocationOnScreen(aloc)
            offX = (loc[0] - aloc[0]).toFloat(); offY = (loc[1] - aloc[1]).toFloat()
            backW = a.width.toFloat().coerceAtLeast(1f); backH = a.height.toFloat().coerceAtLeast(1f)
        }
        true
    }

    private val lensRenderer = LensRenderer()

    init {
        setEGLContextClientVersion(2)
        setRenderer(lensRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        observer = viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
    }

    override fun onDetachedFromWindow() {
        observer?.let { if (it.isAlive) it.removeOnPreDrawListener(preDraw) }
        observer = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        lensX = w / 2f; lensY = h / 2f
    }

    private fun grow(big: Boolean) {
        scaleAnim?.cancel()
        scaleAnim = animateFloat(lensScale, if (big) 1.18f else 1f, 240L, OvershootInterpolator(1.6f)) { lensScale = it }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                autoMove = false; lensX = e.x; lensY = e.y; grow(true)
            }
            MotionEvent.ACTION_MOVE -> { lensX = e.x; lensY = e.y }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> grow(false)
        }
        return true
    }

    private inner class LensRenderer : GLSurfaceView.Renderer {
        private var program = 0
        private var ok = false
        private var tex = 0
        private var texVer = -1
        private var w = 1
        private var h = 1
        private var aPos = 0
        private val u = HashMap<String, Int>()
        private val t0 = System.nanoTime()
        private val quad = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0)
        }

        private fun compile(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            val st = IntArray(1)
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, st, 0)
            if (st[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(s)
                GLES20.glDeleteShader(s)
                throw RuntimeException("Shader compile failed: $log")
            }
            return s
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            try {
                val vs = compile(GLES20.GL_VERTEX_SHADER, VERT)
                val fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAG)
                program = GLES20.glCreateProgram()
                GLES20.glAttachShader(program, vs)
                GLES20.glAttachShader(program, fs)
                GLES20.glLinkProgram(program)
                val st = IntArray(1)
                GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, st, 0)
                if (st[0] == 0) throw RuntimeException("Link failed: " + GLES20.glGetProgramInfoLog(program))
                aPos = GLES20.glGetAttribLocation(program, "aPos")
                for (n in listOf("uTex", "uRes", "uOffset", "uBack", "uLens", "uHalf", "uRadius",
                    "uStrength", "uDisp", "uTime", "uFrost")) {
                    u[n] = GLES20.glGetUniformLocation(program, n)
                }
                val t = IntArray(1)
                GLES20.glGenTextures(1, t, 0)
                tex = t[0]
                texVer = -1
                ok = true
            } catch (ex: Exception) {
                Log.e("GlassLensView", "GL init failed", ex)
                ok = false
            }
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            w = width; h = height
            GLES20.glViewport(0, 0, width, height)
        }

        private fun loc(n: String) = u[n] ?: -1

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClearColor(0.05f, 0.05f, 0.12f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            if (!ok) return
            val bmp = GlassBackdrop.sharp
            if (bmp == null || bmp.isRecycled) return

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
            if (texVer != GlassBackdrop.version) {
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
                texVer = GlassBackdrop.version
            }

            GLES20.glUseProgram(program)
            val t = (System.nanoTime() - t0) / 1e9f
            var cx = lensX
            var cy = lensY
            if (autoMove) {
                cx = w * 0.5f + sin(t * 0.7f) * w * 0.30f
                cy = h * 0.5f + cos(t * 0.9f) * h * 0.16f
            }
            val sc = lensScale
            val hw = halfW * sc
            val hh = halfH * sc

            GLES20.glUniform1i(loc("uTex"), 0)
            GLES20.glUniform2f(loc("uRes"), w.toFloat(), h.toFloat())
            GLES20.glUniform2f(loc("uOffset"), offX, offY)
            GLES20.glUniform2f(loc("uBack"), backW, backH)
            GLES20.glUniform2f(loc("uLens"), cx, cy)
            GLES20.glUniform2f(loc("uHalf"), hw, hh)
            GLES20.glUniform1f(loc("uRadius"), hh)
            GLES20.glUniform1f(loc("uStrength"), strength)
            GLES20.glUniform1f(loc("uDisp"), dispersion)
            GLES20.glUniform1f(loc("uTime"), t)
            GLES20.glUniform1f(loc("uFrost"), frost)

            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, quad)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(aPos)
        }
    }

    companion object {
        private const val VERT = """
attribute vec2 aPos;
void main() { gl_Position = vec4(aPos, 0.0, 1.0); }
"""
        private const val FRAG = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform sampler2D uTex;
uniform vec2 uRes;
uniform vec2 uOffset;
uniform vec2 uBack;
uniform vec2 uLens;
uniform vec2 uHalf;
uniform float uRadius;
uniform float uStrength;
uniform float uDisp;
uniform float uTime;
uniform float uFrost;

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

vec3 bg(vec2 px) {
    vec2 uv = (px + uOffset) / uBack;
    return texture2D(uTex, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

vec3 frosted(vec2 px, float r) {
    vec3 c = bg(px) * 0.36;
    c += bg(px + vec2( r,  r)) * 0.16;
    c += bg(px + vec2(-r,  r)) * 0.16;
    c += bg(px + vec2( r, -r)) * 0.16;
    c += bg(px + vec2(-r, -r)) * 0.16;
    return c;
}

void main() {
    vec2 px = vec2(gl_FragCoord.x, uRes.y - gl_FragCoord.y);
    vec2 p = px - uLens;
    p += vec2(sin(uTime * 1.7 + p.y * 0.045), cos(uTime * 1.3 + p.x * 0.045)) * 1.6;
    float d = sdRoundBox(p, uHalf, uRadius);

    vec3 outside = bg(px);
    outside *= 1.0 - 0.28 * exp(-max(d, 0.0) / 24.0);

    float inside = 1.0 - smoothstep(-1.2, 1.2, d);
    vec3 col = outside;
    if (inside > 0.0) {
        vec2 e = vec2(1.0, 0.0);
        vec2 n = vec2(
            sdRoundBox(p + e.xy, uHalf, uRadius) - sdRoundBox(p - e.xy, uHalf, uRadius),
            sdRoundBox(p + e.yx, uHalf, uRadius) - sdRoundBox(p - e.yx, uHalf, uRadius));
        n = normalize(n + vec2(1e-5));

        float depth = clamp(-d / (uRadius * 0.85), 0.0, 1.0);
        float bend = pow(1.0 - depth, 2.6);

        vec2 sp = px + n * bend * uStrength * 62.0;
        sp = uLens + (sp - uLens) * (1.0 - 0.08 * uStrength);
        vec2 ch = n * bend * uDisp * 7.0;

        float cr = frosted(sp + ch, uFrost).r;
        float cg = frosted(sp, uFrost).g;
        float cb = frosted(sp - ch, uFrost).b;
        vec3 lens = vec3(cr, cg, cb);

        float luma = dot(lens, vec3(0.299, 0.587, 0.114));
        lens = mix(vec3(luma), lens, 1.35);
        lens = mix(lens, vec3(1.0), 0.10 + 0.08 * (1.0 - depth));

        float rim = pow(1.0 - depth, 5.0);
        vec2 L = normalize(vec2(-0.55, -0.83));
        float spec  = pow(max(dot(n,  L), 0.0), 2.5) * rim * 1.1;
        float spec2 = pow(max(dot(n, -L), 0.0), 2.5) * rim * 0.5;
        lens += vec3(spec + spec2);
        lens += vec3(0.10) * (1.0 - smoothstep(0.0, 2.2, -d));

        col = mix(outside, lens, inside);
    }
    gl_FragColor = vec4(col, 1.0);
}
"""
    }
}
