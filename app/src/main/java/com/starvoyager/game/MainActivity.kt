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
    private lateinit var flight: Button
    private lateinit var speedText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        val root = FrameLayout(this)
        game = SpaceView(this)
        root.addView(game, FrameLayout.LayoutParams(-1, -1))

        hud = TextView(this).apply {
            text = "STARVOYAGER  •  ЗЕМЛЯ  •  ИССЛЕДОВАНИЕ"
            textSize = 12f
            setTextColor(Color.rgb(205, 230, 255))
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.argb(175, 3, 12, 30))
            visibility = View.GONE
        }
        root.addView(hud, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        speedText = TextView(this).apply {
            text = "СКОРОСТЬ  0 км/ч"
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding(14, 10, 14, 10)
            setBackgroundColor(Color.argb(155, 4, 17, 38))
            visibility = View.GONE
        }
        val speedParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.RIGHT)
        speedParams.setMargins(0, 62, 14, 0)
        root.addView(speedText, speedParams)

        val joystick = JoystickView(this) { x, y -> game.setMovement(x, y) }
        val jp = FrameLayout.LayoutParams(184, 184, Gravity.BOTTOM or Gravity.LEFT)
        jp.setMargins(20, 0, 0, 18)
        joystick.visibility = View.GONE
        root.addView(joystick, jp)

        val look = LookPad(this) { dx, dy -> game.look(dx, dy) }
        val lp = FrameLayout.LayoutParams((resources.displayMetrics.widthPixels * .58f).toInt(),
            (resources.displayMetrics.heightPixels * .72f).toInt(), Gravity.RIGHT or Gravity.BOTTOM)
        look.visibility = View.GONE
        root.addView(look, lp)

        flight = Button(this).apply {
            text = "✦  ПОЛЁТ"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(24, 111, 210))
            visibility = View.GONE
            setOnClickListener {
                val enabled = game.toggleFlight()
                text = if (enabled) "◉  ВЕРНУТЬСЯ" else "✦  ПОЛЁТ"
                speedText.text = if (enabled) "ПОЛЁТ АКТИВЕН  •  РАЗГОН" else "РЕЖИМ: ПОВЕРХНОСТЬ"
            }
        }
        val fp = FrameLayout.LayoutParams(150, 54, Gravity.BOTTOM or Gravity.RIGHT)
        fp.setMargins(0, 0, 22, 24)
        root.addView(flight, fp)

        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(34, 28, 34, 28)
            setBackgroundColor(Color.argb(242, 2, 7, 20))
        }
        val eyebrow = TextView(this).apply {
            text = "КОСМИЧЕСКАЯ ЭКСПЕДИЦИЯ"
            textSize = 12f
            letterSpacing = .25f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(89, 190, 255))
        }
        val title = TextView(this).apply {
            text = "STAR\nVOYAGER"
            textSize = 44f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Твоя экспедиция начинается на Земле.\nИсследуй мир. Поднимись в космос."
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(165, 190, 220))
            setPadding(0, 12, 0, 28)
        }
        val play = Button(this).apply {
            text = "▶   ИГРАТЬ"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 112, 220))
            setOnClickListener {
                menu.visibility = View.GONE
                hud.visibility = View.VISIBLE
                speedText.visibility = View.VISIBLE
                joystick.visibility = View.VISIBLE
                look.visibility = View.VISIBLE
                flight.visibility = View.VISIBLE
            }
        }
        val hint = TextView(this).apply {
            text = "ДЖОЙСТИК — ХОДЬБА  •  СВАЙП — ОБЗОР"
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(105, 140, 180))
            setPadding(0, 22, 0, 0)
        }
        menu.addView(eyebrow)
        menu.addView(title)
        menu.addView(subtitle)
        menu.addView(play, LinearLayout.LayoutParams(-1, 58))
        menu.addView(hint)
        root.addView(menu, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    override fun onPause() { super.onPause(); game.onPause() }
    override fun onResume() { super.onResume(); game.onResume() }
}

private class JoystickView(context: android.content.Context, val changed: (Float, Float) -> Unit) : View(context) {
    private val base = Paint(3).apply { color = Color.argb(75, 100, 175, 255) }
    private val ring = Paint(3).apply { color = Color.argb(190, 125, 195, 255); style = Paint.Style.STROKE; strokeWidth = 3f }
    private val knob = Paint(3).apply { color = Color.argb(225, 225, 242, 255) }
    private var dx = 0f
    private var dy = 0f
    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f; val cy = height / 2f; val r = min(width, height) * .39f
        canvas.drawCircle(cx, cy, r, base); canvas.drawCircle(cx, cy, r, ring)
        canvas.drawCircle(cx + dx*r, cy + dy*r, r*.34f, knob)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = min(width, height) * .39f
        when (e.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val x=(e.x-width/2f)/r; val y=(e.y-height/2f)/r
                val len=sqrt(x*x+y*y).coerceAtLeast(1f)
                dx=x/len; dy=y/len; changed(dx,-dy); invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dx=0f; dy=0f; changed(0f,0f); invalidate(); return true
            }
        }
        return true
    }
}

private class LookPad(context: android.content.Context, val moved: (Float, Float) -> Unit) : View(context) {
    private var px=0f; private var py=0f
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when(e.action) {
            MotionEvent.ACTION_DOWN -> { px=e.x; py=e.y; return true }
            MotionEvent.ACTION_MOVE -> { val dx=e.x-px; val dy=e.y-py; px=e.x; py=e.y; moved(dx,dy); return true }
        }
        return true
    }
}

class SpaceView(ctx: android.content.Context) : GLSurfaceView(ctx) {
    private val renderer = SpaceRenderer()
    init { setEGLContextClientVersion(2); setRenderer(renderer); renderMode=RENDERMODE_CONTINUOUSLY }
    fun setMovement(x:Float,y:Float) { renderer.moveX=x; renderer.moveY=y }
    fun look(dx:Float,dy:Float) { renderer.rotateCamera(dx,dy) }
    fun toggleFlight():Boolean { renderer.flying=!renderer.flying; return renderer.flying }
}

private data class Mesh(val buffer:FloatBuffer,val count:Int)

class SpaceRenderer : GLSurfaceView.Renderer {
    @Volatile var moveX=0f
    @Volatile var moveY=0f
    @Volatile var flying=false
    private var yaw=0f
    private var pitch=0f
    private var camX=0f
    private var camY=1.7f
    private var camZ=0f
    private val earthRadius=24f
    private var speed=0f
    private var time=0f
    private var program=0
    private lateinit var stars:FloatBuffer
    private lateinit var sphere:Mesh
    private lateinit var ground:Mesh
    private val projection=FloatArray(16)
    private val view=FloatArray(16)
    private val model=FloatArray(16)
    private val mvp=FloatArray(16)
    private val vs="""
        attribute vec3 aPosition;
        uniform mat4 uMVP;
        varying vec3 vLocal;
        void main(){ vLocal=aPosition; gl_Position=uMVP*vec4(aPosition,1.0); }
    """
    private val fs="""
        precision highp float;
        varying vec3 vLocal;
        uniform vec4 uColor;
        uniform float uKind;
        uniform float uTime;
        float hash(vec3 p){ return fract(sin(dot(p,vec3(127.1,311.7,74.7)))*43758.5453); }
        float noise(vec3 p){
          vec3 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f);
          return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x),
                         mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),
                     mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),
                         mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y),f.z);
        }
        float fbm(vec3 p){ float v=0.0; float a=.5; for(int i=0;i<5;i++){v+=noise(p)*a;p*=2.03;a*=.5;} return v; }
        void main(){
          vec3 n=normalize(vLocal);
          float light=max(.18,dot(n,normalize(vec3(-.5,.7,.8)))*.82+.18);
          vec3 c=uColor.rgb;
          float d=fbm(n*17.0);
          if(uKind<.5){
            float land=fbm(n*5.0+vec3(2.0,0.0,1.0));
            float detail=fbm(n*70.0);
            float ocean=smoothstep(.43,.57,land);
            vec3 sea=mix(vec3(.008,.055,.18),vec3(.015,.22,.42),d);
            vec3 earth=mix(vec3(.10,.19,.075),vec3(.42,.34,.19),detail);
            c=mix(sea,earth,ocean);
            float clouds=smoothstep(.69,.78,fbm(n*32.0+vec3(uTime*.002,0.0,0.0)));
            c=mix(c,vec3(.88,.93,.98),clouds*.65);
            float polar= smoothstep(.78,.96,abs(n.y));
            c=mix(c,vec3(.82,.9,.98),polar*.8);
          } else if(uKind<1.5){
            c=mix(vec3(.32,.08,.035),vec3(.82,.34,.12),d);
            c*=.75+.35*fbm(n*85.0);
          } else if(uKind<2.5){
            float bands=sin(n.y*85.0+fbm(n*12.0)*7.0)*.5+.5;
            c=mix(vec3(.45,.27,.15),vec3(.9,.72,.48),bands);
            c+=smoothstep(.72,.9,fbm(n*23.0))*vec3(.18,.12,.07);
          } else if(uKind<3.5){
            c=mix(vec3(.25,.20,.14),vec3(.72,.62,.47),d);
          } else if(uKind<4.5){
            c=vec3(.28,.14,.055);
          } else {
            c=mix(vec3(.025,.16,.055),vec3(.10,.42,.16),d);
          }
          gl_FragColor=vec4(c*light,1.0);
        }
    """

    fun rotateCamera(dx:Float,dy:Float){ yaw+=dx*.0045f; pitch=(pitch-dy*.0045f).coerceIn(-1.48f,1.48f) }

    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?){
        GLES20.glClearColor(.002f,.006f,.02f,1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program=link(vs,fs)
        sphere=makeSphere(1f,72,96)
        ground=makeGround()
        val rnd=java.util.Random(43)
        val p=FloatArray(6000)
        for(i in 0 until 2000){ p[i*3]=(rnd.nextFloat()-.5f)*180f; p[i*3+1]=(rnd.nextFloat()-.5f)*100f; p[i*3+2]=-rnd.nextFloat()*180f }
        stars=ByteBuffer.allocateDirect(p.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        stars.put(p).position(0)
    }

    override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int){
        GLES20.glViewport(0,0,w,h)
        Matrix.perspectiveM(projection,0,68f,w.toFloat()/h.coerceAtLeast(1),.05f,500f)
    }

    override fun onDrawFrame(gl:GL10?){
        time+=.016f
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val fx=-sin(yaw)*cos(pitch); val fy=sin(pitch); val fz=-cos(yaw)*cos(pitch)
        val rx=cos(yaw); val rz=-sin(yaw)
        if(flying){
            speed=(speed+0.0015f).coerceAtMost(1f)
            val factor=.10f+speed*2.8f
            camX+=(rx*moveX+fx*moveY)*factor
            camY+=(moveY*fy)*factor
            camZ+=(rz*moveX+fz*moveY)*factor
        }else{
            speed=0f
            // Spherical surface movement; keep the camera 1.7 m above local terrain.
            val step=.10f
            camX+=(rx*moveX+fx*moveY)*step
            camZ+=(rz*moveX+fz*moveY)*step
            val radial2=(camX*camX+camZ*camZ).coerceAtMost(earthRadius*earthRadius*.92f)
            camY=-earthRadius+sqrt(earthRadius*earthRadius-radial2)+1.7f
        }
        val upY=if(flying) 1f else ((camY-1.7f+earthRadius)/earthRadius).coerceIn(.05f,1f)
        Matrix.setLookAtM(view,0,camX,camY,camZ,camX+fx,camY+fy,camZ+fz,0f,upY,0f)
        GLES20.glUseProgram(program)
        val pos=GLES20.glGetAttribLocation(program,"aPosition")
        val col=GLES20.glGetUniformLocation(program,"uColor")
        val m=GLES20.glGetUniformLocation(program,"uMVP")
        val kind=GLES20.glGetUniformLocation(program,"uKind")
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program,"uTime"),time)
        drawStars(pos,col,m)
        // Spherical Earth: the starting position is on the surface, not a flat plane.
        draw(sphere,pos,col,m,kind,0f,-earthRadius,0f,earthRadius,earthRadius,earthRadius,.1f,.25f,.65f,0f)
        // Small landing-site grove: trunks and leafy crowns.
        for(i in 0 until 9){
            val a=i*0.72f+0.35f
            val d=5.0f+(i%3)*1.8f
            val tx=cos(a)*d; val tz=sin(a)*d
            val surfaceY=-earthRadius+sqrt((earthRadius*earthRadius-tx*tx-tz*tz).coerceAtLeast(1f))
            draw(sphere,pos,col,m,kind,tx,surfaceY+0.75f,tz,.22f,.9f,.22f,.30f,.19f,.09f,4f)
            draw(sphere,pos,col,m,kind,tx,surfaceY+1.75f,tz,1.05f,1.25f,1.05f,.08f,.32f,.14f,5f)
        }
        // Planet positions remain a compressed visual navigation view; physical data is SI-based.
        draw(sphere,pos,col,m,kind,-18f,10f,-75f,9f,9f,9f,.1f,.25f,.65f,0f)
        draw(sphere,pos,col,m,kind,23f,7f,-115f,5f,5f,5f,.8f,.25f,.1f,1f)
        draw(sphere,pos,col,m,kind,0f,18f,-175f,18f,18f,18f,.8f,.55f,.25f,2f)
        draw(sphere,pos,col,m,kind,36f,20f,-230f,12f,12f,12f,.6f,.55f,.45f,3f)
        GLES20.glDisableVertexAttribArray(pos)
    }

    private fun drawStars(pos:Int,col:Int,m:Int){
        Matrix.setIdentityM(model,0); Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(m,1,false,mvp,0); GLES20.glUniform4f(col,.78f,.86f,1f,1f)
        GLES20.glEnableVertexAttribArray(pos); stars.position(0)
        GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,stars)
        GLES20.glDrawArrays(GLES20.GL_POINTS,0,2000)
    }

    private fun draw(mesh:Mesh,pos:Int,col:Int,m:Int,k:Int,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,
                     r:Float,g:Float,b:Float,type:Float){
        Matrix.setIdentityM(model,0); Matrix.translateM(model,0,x,y,z); Matrix.scaleM(model,0,sx,sy,sz)
        Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(m,1,false,mvp,0); GLES20.glUniform4f(col,r,g,b,1f); GLES20.glUniform1f(k,type)
        GLES20.glEnableVertexAttribArray(pos); mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,mesh.count)
    }

    private fun makeSphere(radius:Float,rings:Int,sectors:Int):Mesh{
        val d=ArrayList<Float>()
        for(y in 0 until rings){ val p1=-Math.PI/2+Math.PI*y/rings; val p2=-Math.PI/2+Math.PI*(y+1)/rings
            for(x in 0 until sectors){ val t1=2*Math.PI*x/sectors; val t2=2*Math.PI*(x+1)/sectors
                fun v(p:Double,t:Double)=floatArrayOf((radius*cos(p)*cos(t)).toFloat(),(radius*sin(p)).toFloat(),(radius*cos(p)*sin(t)).toFloat())
                val a=v(p1,t1);val b=v(p2,t1);val c=v(p2,t2);val e=v(p1,t2)
                for(q in arrayOf(a,b,c,a,c,e)) for(n in q)d.add(n)
            }
        }
        return mesh(d)
    }

    private fun makeGround():Mesh{
        val d=ArrayList<Float>(); val size=100; val extent=180f
        for(z in 0 until size)for(x in 0 until size){
            val x0=-extent/2+extent*x/size; val x1=-extent/2+extent*(x+1)/size
            val z0=-extent/2+extent*z/size; val z1=-extent/2+extent*(z+1)/size
            fun h(a:Float,b:Float):Float = (sin(a*.13f)*cos(b*.11f)*.16f+sin(a*.47f+b*.2f)*.045f)
            val a=floatArrayOf(x0,h(x0,z0),z0);val b=floatArrayOf(x1,h(x1,z0),z0)
            val c=floatArrayOf(x1,h(x1,z1),z1);val e=floatArrayOf(x0,h(x0,z1),z1)
            for(q in arrayOf(a,b,c,a,c,e))for(n in q)d.add(n)
        }
        return mesh(d)
    }

    private fun mesh(d:List<Float>):Mesh{
        val a=d.toFloatArray();val b=ByteBuffer.allocateDirect(a.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        b.put(a).position(0);return Mesh(b,a.size/3)
    }

    private fun link(v:String,f:String):Int{
        fun compile(type:Int,src:String):Int{val s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s}
        val p=GLES20.glCreateProgram();GLES20.glAttachShader(p,compile(GLES20.GL_VERTEX_SHADER,v))
        GLES20.glAttachShader(p,compile(GLES20.GL_FRAGMENT_SHADER,f));GLES20.glLinkProgram(p);return p
    }
}
