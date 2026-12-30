package com.starvoyager.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.widget.*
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
    private lateinit var scene: SpaceView
    private var fuel = 100
    private var hull = 100
    private var distance = 0
    private var broken = false
    private lateinit var status: TextView
    private lateinit var repair: Button
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        val root = FrameLayout(this)
        root.setBackgroundColor(Color.rgb(3,8,22))
        scene = SpaceView(this)
        root.addView(scene)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22,14,22,14)
            setBackgroundColor(Color.argb(190,5,14,35))
        }
        val title = TextView(this).apply { text="STARVOYAGER  •  ЭКСПЕДИЦИЯ"; setTextColor(Color.rgb(100,190,255)); textSize=20f; setTypeface(null,1) }
        status = TextView(this).apply { setTextColor(Color.WHITE); textSize=14f; setPadding(0,8,0,8) }
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val thrust = Button(this).apply { text="ТЯГА +"; setOnClickListener { if (!broken && fuel>0) { distance+=5; fuel=(fuel-2).coerceAtLeast(0); scene.boost() ; update() } } }
        val stop = Button(this).apply { text="ДРЕЙФ"; setOnClickListener { scene.coast() } }
        repair = Button(this).apply { text="РЕМОНТ"; isEnabled=false; setOnClickListener { broken=false; hull=100; repair.isEnabled=false; update() } }
        row.addView(thrust); row.addView(stop); row.addView(repair)
        panel.addView(title); panel.addView(status); panel.addView(row)
        val top = FrameLayout.LayoutParams(-1,-2,Gravity.TOP)
        root.addView(panel,top)
        val hint = TextView(this).apply { text="Исследуй систему • При поломке двигателя нажми РЕМОНТ"; setTextColor(Color.LTGRAY); textSize=12f; setPadding(14,8,14,8); setBackgroundColor(Color.argb(150,0,0,0)) }
        root.addView(hint,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        setContentView(root)
        update()
    }
    private fun update() {
        status.text="ТОПЛИВО  $fuel%     КОРПУС  $hull%     ДИСТАНЦИЯ  $distance км     ДВИГАТЕЛЬ  "+if(broken) "НЕИСПРАВЕН" else "НОРМА"
        if (distance>0 && distance%100==0 && !broken) { broken=true; hull=65; repair.isEnabled=true; status.text=status.text.toString()+"  •  АВАРИЯ!" }
    }
}
class SpaceView(ctx: android.content.Context) : GLSurfaceView(ctx) {
    private val renderer = SpaceRenderer()
    init { setEGLContextClientVersion(2); setRenderer(renderer); renderMode=RENDERMODE_CONTINUOUSLY }
    fun boost() { renderer.speed=0.055f }
    fun coast() { renderer.speed=0.012f }
}
class SpaceRenderer : GLSurfaceView.Renderer {
    @Volatile var speed=0.012f
    private var angle=0f
    private var program=0
    private lateinit var vertices: FloatBuffer
    private lateinit var shipVertices: FloatBuffer
    private val projection=FloatArray(16)
    private val view=FloatArray(16)
    private val model=FloatArray(16)
    private val mvp=FloatArray(16)
    private val vertexShader="""attribute vec4 aPosition; uniform mat4 uMVP; void main(){ gl_Position=uMVP*aPosition; gl_PointSize=2.2; }"""
    private val fragmentShader="""precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }"""
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.01f,0.025f,0.07f,1f)
        program=link(vertexShader,fragmentShader)
        val points=FloatArray(900)
        val rnd=java.util.Random(19)
        for(i in 0 until 300){ points[i*3]=(rnd.nextFloat()-0.5f)*18f; points[i*3+1]=(rnd.nextFloat()-0.5f)*10f; points[i*3+2]=-rnd.nextFloat()*18f }
        vertices=ByteBuffer.allocateDirect(points.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.put(points).position(0)
        val ship = floatArrayOf(
            -0.85f,0f,0f, 0.35f,0.22f,0f, 0.35f,-0.22f,0f,
            0.35f,0.22f,0f, 0.85f,0f,0f, 0.35f,-0.22f,0f,
            -0.85f,0f,0f, -0.35f,0.28f,0f, -0.35f,-0.28f,0f,
            0.3f,0.12f,0f, 0.65f,0f,0f, 0.3f,-0.12f,0f
        )
        shipVertices=ByteBuffer.allocateDirect(ship.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        shipVertices.put(ship).position(0)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }
    override fun onSurfaceChanged(gl: GL10?, w:Int,h:Int) { GLES20.glViewport(0,0,w,h); Matrix.perspectiveM(projection,0,60f,w.toFloat()/h,0.1f,100f) }
    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        angle+=speed
        Matrix.setLookAtM(view,0,0f,0f,5f,0f,0f,0f,0f,1f,0f)
        GLES20.glUseProgram(program)
        val pos=GLES20.glGetAttribLocation(program,"aPosition")
        val color=GLES20.glGetUniformLocation(program,"uColor")
        val u=GLES20.glGetUniformLocation(program,"uMVP")
        GLES20.glEnableVertexAttribArray(pos); vertices.position(0); GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,vertices)
        Matrix.setIdentityM(model,0); Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(u,1,false,mvp,0); GLES20.glUniform4f(color,0.65f,0.82f,1f,1f); GLES20.glDrawArrays(GLES20.GL_POINTS,0,300)
        drawSphere(pos,color,u,0f,0f,-5f,1.35f,0.12f,0.48f,1f)
        drawSphere(pos,color,u,3f,1.4f,-9f,0.55f,0.9f,0.32f,0.22f)
        drawShip(pos,color,u)
        GLES20.glDisableVertexAttribArray(pos)
    }
    private fun drawSphere(pos:Int,col:Int,u:Int,x:Float,y:Float,z:Float,r:Float,red:Float,green:Float,blue:Float) {
        Matrix.setIdentityM(model,0); Matrix.translateM(model,0,x,y,z); Matrix.rotateM(model,0,angle*35,0f,1f,0f); Matrix.scaleM(model,0,r,r,r)
        Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(u,1,false,mvp,0); GLES20.glUniform4f(col,red,green,blue,1f)
        GLES20.glDrawArrays(GLES20.GL_POINTS,0,300)
    }
    private fun drawShip(pos:Int,col:Int,u:Int) {
        Matrix.setIdentityM(model,0); Matrix.translateM(model,0,0f,-0.6f,1f); Matrix.rotateM(model,0,-12f,0f,1f,0f); Matrix.scaleM(model,0,0.7f,0.22f,0.25f)
        Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(u,1,false,mvp,0); GLES20.glUniform4f(col,0.7f,0.85f,0.95f,1f)
        shipVertices.position(0); GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,shipVertices)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,12)
    }
    private fun link(v:String,f:String):Int {
        fun shader(type:Int,src:String):Int { val s=GLES20.glCreateShader(type); GLES20.glShaderSource(s,src); GLES20.glCompileShader(s); return s }
        val p=GLES20.glCreateProgram(); GLES20.glAttachShader(p,shader(GLES20.GL_VERTEX_SHADER,v)); GLES20.glAttachShader(p,shader(GLES20.GL_FRAGMENT_SHADER,f)); GLES20.glLinkProgram(p); return p
    }
}
