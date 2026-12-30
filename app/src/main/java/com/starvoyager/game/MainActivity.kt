package com.starvoyager.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.opengl.GLSurfaceView
import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

class MainActivity : Activity() {
    private lateinit var game: SpaceView
    private lateinit var menu: LinearLayout
    private lateinit var hud: TextView
    private lateinit var joystick: JoystickView
    private lateinit var lookPad: LookPad

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        val root = FrameLayout(this)
        root.setBackgroundColor(Color.rgb(3, 7, 20))

        game = SpaceView(this)
        root.addView(game, FrameLayout.LayoutParams(-1, -1))

        hud = TextView(this).apply {
            text = "STARVOYAGER  •  ПОВЕРХНОСТЬ НЕИЗВЕСТНОЙ ПЛАНЕТЫ"
            setTextColor(Color.rgb(190, 225, 255))
            textSize = 12f
            setPadding(20, 14, 20, 14)
            setBackgroundColor(Color.argb(155, 4, 13, 31))
            visibility = View.GONE
        }
        root.addView(hud, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        joystick = JoystickView(this) { x, y -> game.setMovement(x, y) }
        val joyParams = FrameLayout.LayoutParams(190, 190, Gravity.BOTTOM or Gravity.LEFT)
        joyParams.setMargins(24, 0, 0, 22)
        joystick.visibility = View.GONE
        root.addView(joystick, joyParams)

        lookPad = LookPad(this) { dx, dy -> game.look(dx, dy) }
        val lookParams = FrameLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.58f).toInt(), (resources.displayMetrics.heightPixels * 0.72f).toInt(), Gravity.RIGHT or Gravity.BOTTOM)
        lookParams.setMargins(0, 0, 0, 0)
        lookPad.visibility = View.GONE
        root.addView(lookPad, lookParams)

        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(34, 28, 34, 28)
            setBackgroundColor(Color.argb(235, 3, 9, 25))
        }
        val eyebrow = TextView(this).apply {
            text = "КОСМИЧЕСКАЯ ЭКСПЕДИЦИЯ"
            textSize = 12f
            letterSpacing = 0.24f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(87, 181, 255))
        }
        val title = TextView(this).apply {
            text = "STAR\nVOYAGER"
            textSize = 42f
            gravity = Gravity.CENTER
            setLineSpacing(-5f, 1f)
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Неизведанный мир ждёт тебя.\nИсследуй планету и найди свою ракету."
            textSize = 15f
            gravity = Gravity.CENTER
            setLineSpacing(5f, 1f)
            setTextColor(Color.rgb(165, 185, 215))
            setPadding(0, 12, 0, 30)
        }
        val play = Button(this).apply {
            text = "▶   НАЧАТЬ ИССЛЕДОВАНИЕ"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(24, 111, 210))
            setOnClickListener {
                menu.visibility = View.GONE
                hud.visibility = View.VISIBLE
                joystick.visibility = View.VISIBLE
                lookPad.visibility = View.VISIBLE
                game.requestFocus()
            }
        }
        val note = TextView(this).apply {
            text = "ДЖОЙСТИК — ДВИЖЕНИЕ     •     СВАЙП — ОБЗОР"
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(105, 132, 170))
            setPadding(0, 24, 0, 0)
        }
        menu.addView(eyebrow)
        menu.addView(title)
        menu.addView(subtitle)
        menu.addView(play, LinearLayout.LayoutParams(-1, 58))
        menu.addView(note)
        root.addView(menu, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    override fun onPause() { super.onPause(); game.onPause() }
    override fun onResume() { super.onResume(); game.onResume() }
}

private class JoystickView(context: android.content.Context, val changed: (Float, Float) -> Unit) : View(context) {
    private val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(75, 100, 175, 255); style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 125, 195, 255); style = Paint.Style.STROKE; strokeWidth = 3f }
    private val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 225, 242, 255); style = Paint.Style.FILL }
    private var dx = 0f
    private var dy = 0f
    private var active = false
    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) * 0.39f
        canvas.drawCircle(cx, cy, r, base)
        canvas.drawCircle(cx, cy, r, ring)
        canvas.drawCircle(cx + dx * r, cy + dy * r, r * 0.34f, knob)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) * 0.39f
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                active = true
                val x = (event.x - cx) / r
                val y = (event.y - cy) / r
                val len = sqrt(x*x + y*y).coerceAtLeast(1f)
                dx = x / len
                dy = y / len
                changed(dx, -dy)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                active = false
                dx = 0f; dy = 0f
                changed(0f, 0f)
                invalidate()
                return true
            }
        }
        return true
    }
}

private class LookPad(context: android.content.Context, val moved: (Float, Float) -> Unit) : View(context) {
    private var lastX = 0f
    private var lastY = 0f
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { lastX = event.x; lastY = event.y; return true }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                lastX = event.x; lastY = event.y
                moved(dx, dy)
                return true
            }
        }
        return true
    }
}

class SpaceView(ctx: android.content.Context) : GLSurfaceView(ctx) {
    private val renderer = SpaceRenderer()
    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
    }
    fun setMovement(x: Float, y: Float) { renderer.moveX = x; renderer.moveY = y }
    fun look(dx: Float, dy: Float) { renderer.rotateCamera(dx, dy) }
}

private data class Mesh(val buffer: FloatBuffer, val count: Int)

class SpaceRenderer : GLSurfaceView.Renderer {
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f
    private var yaw = 0f
    private var pitch = 0f
    private var camX = 0f
    private var camZ = 8f
    private var program = 0
    private lateinit var stars: FloatBuffer
    private lateinit var sphere: Mesh
    private lateinit var cylinder: Mesh
    private lateinit var cone: Mesh
    private lateinit var ground: Mesh
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val vertexShader = """
        attribute vec4 aPosition;
        uniform mat4 uMVP;
        void main() { gl_Position = uMVP * aPosition; gl_PointSize = 2.0; }
    """
    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        void main() { gl_FragColor = uColor; }
    """

    fun rotateCamera(dx: Float, dy: Float) {
        yaw += dx * 0.0045f
        pitch = (pitch - dy * 0.0045f).coerceIn(-1.25f, 1.25f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.008f, 0.018f, 0.045f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program = link(vertexShader, fragmentShader)
        sphere = makeSphere(1f, 18, 24)
        cylinder = makeCylinder(0.42f, 1.8f, 24)
        cone = makeCone(0.43f, 0.9f, 24)
        ground = makeGround()
        val random = java.util.Random(27)
        val points = FloatArray(1500)
        for (i in 0 until 500) {
            points[i*3] = (random.nextFloat() - 0.5f) * 100f
            points[i*3+1] = random.nextFloat() * 45f - 3f
            points[i*3+2] = -random.nextFloat() * 100f
        }
        stars = ByteBuffer.allocateDirect(points.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        stars.put(points).position(0)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        Matrix.perspectiveM(projection, 0, 68f, w.toFloat() / h.coerceAtLeast(1), 0.1f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val forwardX = -sin(yaw)
        val forwardZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)
        camX += (rightX * moveX + forwardX * moveY) * 0.075f
        camZ += (rightZ * moveX + forwardZ * moveY) * 0.075f
        val eyeY = 1.7f
        val targetX = camX - sin(yaw) * cos(pitch)
        val targetY = eyeY + sin(pitch)
        val targetZ = camZ - cos(yaw) * cos(pitch)
        Matrix.setLookAtM(view, 0, camX, eyeY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        GLES20.glUseProgram(program)
        val pos = GLES20.glGetAttribLocation(program, "aPosition")
        val color = GLES20.glGetUniformLocation(program, "uColor")
        val u = GLES20.glGetUniformLocation(program, "uMVP")

        drawStars(pos, color, u)
        drawMesh(ground, pos, color, u, 0f, -0.08f, -12f, 1f, 1f, 1f, 0.12f, 0.2f, 0.29f)
        // Distant planets are real triangle meshes, not recoloured star points.
        drawMesh(sphere, pos, color, u, -13f, 10f, -42f, 7f, 7f, 7f, 0.12f, 0.38f, 0.9f)
        drawMesh(sphere, pos, color, u, 18f, 5f, -65f, 4f, 4f, 4f, 0.9f, 0.3f, 0.16f)
        drawRocket(pos, color, u)
        GLES20.glDisableVertexAttribArray(pos)
    }

    private fun drawStars(pos: Int, color: Int, u: Int) {
        Matrix.setIdentityM(model, 0)
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0)
        GLES20.glUniformMatrix4fv(u, 1, false, mvp, 0)
        GLES20.glUniform4f(color, 0.72f, 0.84f, 1f, 1f)
        GLES20.glEnableVertexAttribArray(pos)
        stars.position(0)
        GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 0, stars)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 500)
    }

    private fun drawMesh(mesh: Mesh, pos: Int, color: Int, u: Int,
                         x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float,
                         red: Float, green: Float, blue: Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0)
        GLES20.glUniformMatrix4fv(u, 1, false, mvp, 0)
        GLES20.glUniform4f(color, red, green, blue, 1f)
        GLES20.glEnableVertexAttribArray(pos)
        mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 0, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.count)
    }

    private fun drawRocket(pos: Int, color: Int, u: Int) {
        drawMesh(cylinder, pos, color, u, 0f, 0.95f, -7f, 1f, 1f, 1f, 0.72f, 0.79f, 0.9f)
        drawMesh(cone, pos, color, u, 0f, 2.3f, -7f, 1f, 1f, 1f, 0.94f, 0.25f, 0.18f)
        drawMesh(sphere, pos, color, u, 0f, 0.7f, -7f, 0.44f, 0.32f, 0.44f, 0.12f, 0.55f, 0.95f)
        drawMesh(cone, pos, color, u, 0f, -0.35f, -7f, 0.5f, 0.65f, 0.5f, 1f, 0.48f, 0.12f)
        drawMesh(sphere, pos, color, u, -0.48f, 0.2f, -7f, 0.13f, 0.55f, 0.4f, 0.85f, 0.22f, 0.15f)
        drawMesh(sphere, pos, color, u, 0.48f, 0.2f, -7f, 0.13f, 0.55f, 0.4f, 0.85f, 0.22f, 0.15f)
    }

    private fun makeSphere(radius: Float, rings: Int, sectors: Int): Mesh {
        val data = ArrayList<Float>()
        for (r in 0 until rings) {
            val p1 = -Math.PI / 2 + Math.PI * r / rings
            val p2 = -Math.PI / 2 + Math.PI * (r + 1) / rings
            for (s in 0 until sectors) {
                val t1 = 2 * Math.PI * s / sectors
                val t2 = 2 * Math.PI * (s + 1) / sectors
                fun v(p: Double, t: Double) = floatArrayOf(
                    (radius * cos(p) * cos(t)).toFloat(),
                    (radius * sin(p)).toFloat(),
                    (radius * cos(p) * sin(t)).toFloat()
                )
                val a=v(p1,t1); val b=v(p2,t1); val c=v(p2,t2); val d=v(p1,t2)
                for (q in arrayOf(a,b,c,a,c,d)) for (n in q) data.add(n)
            }
        }
        return mesh(data)
    }

    private fun makeCylinder(radius: Float, height: Float, sectors: Int): Mesh {
        val data = ArrayList<Float>()
        for (i in 0 until sectors) {
            val a = 2 * Math.PI * i / sectors
            val b = 2 * Math.PI * (i+1) / sectors
            val x1=(cos(a)*radius).toFloat(); val z1=(sin(a)*radius).toFloat()
            val x2=(cos(b)*radius).toFloat(); val z2=(sin(b)*radius).toFloat()
            val y0=-height/2; val y1=height/2
            for (v in arrayOf(floatArrayOf(x1,y0,z1),floatArrayOf(x1,y1,z1),floatArrayOf(x2,y1,z2),floatArrayOf(x1,y0,z1),floatArrayOf(x2,y1,z2),floatArrayOf(x2,y0,z2))) for(n in v) data.add(n)
        }
        return mesh(data)
    }

    private fun makeCone(radius: Float, height: Float, sectors: Int): Mesh {
        val data = ArrayList<Float>()
        for (i in 0 until sectors) {
            val a=2*Math.PI*i/sectors; val b=2*Math.PI*(i+1)/sectors
            val x1=(cos(a)*radius).toFloat(); val z1=(sin(a)*radius).toFloat()
            val x2=(cos(b)*radius).toFloat(); val z2=(sin(b)*radius).toFloat()
            for(v in arrayOf(floatArrayOf(x1,0f,z1),floatArrayOf(0f,height,0f),floatArrayOf(x2,0f,z2))) for(n in v) data.add(n)
        }
        return mesh(data)
    }

    private fun makeGround(): Mesh {
        val d = arrayListOf(
            -100f,0f,-100f, 100f,0f,-100f, 100f,0f,100f,
            -100f,0f,-100f, 100f,0f,100f, -100f,0f,100f
        )
        return mesh(d)
    }

    private fun mesh(data: List<Float>): Mesh {
        val array = data.toFloatArray()
        val buffer = ByteBuffer.allocateDirect(array.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(array).position(0)
        return Mesh(buffer, array.size/3)
    }

    private fun link(v: String, f: String): Int {
        fun shader(type: Int, source: String): Int {
            val s=GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, source)
            GLES20.glCompileShader(s)
            return s
        }
        val p=GLES20.glCreateProgram()
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER,v))
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER,f))
        GLES20.glLinkProgram(p)
        return p
    }
}
