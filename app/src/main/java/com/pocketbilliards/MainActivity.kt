package com.pocketbilliards

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.MotionEvent
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.SoundPool
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512 or 4096
        setContentView(PoolView(this))
    }
}
private data class Ball(var x:Float,var y:Float,var vx:Float=0f,var vy:Float=0f,val n:Int,val cue:Boolean=false,var live:Boolean=true) {
    val group get()=if(n==0)0 else if(n==8)8 else if(n<8)1 else 2
}
private class PoolView(context: Context):View(context) {
    private val paint=Paint(3)
    private val sound=ToneGenerator(AudioManager.STREAM_MUSIC,75)
    private var uiPool:SoundPool?=null
    private var clickId=0
    private val balls= mutableListOf<Ball>()
    private val pockets=arrayOf(floatArrayOf(75f,95f),floatArrayOf(500f,82f),floatArrayOf(925f,95f),floatArrayOf(75f,495f),floatArrayOf(500f,508f),floatArrayOf(925f,495f))
    private val colors=intArrayOf(-1,0xFFFFD33D.toInt(),0xFF2476D2.toInt(),0xFFD94141.toInt(),0xFF7542A8.toInt(),0xFFFF8A24.toInt(),0xFF239A62.toInt(),0xFF8C2636.toInt(),0xFF171717.toInt(),0xFFFFD33D.toInt(),0xFF2476D2.toInt(),0xFFD94141.toInt(),0xFF7542A8.toInt(),0xFFFF8A24.toInt(),0xFF239A62.toInt(),0xFF8C2636.toInt())
    private var turn=0; private var groups=intArrayOf(0,0); private var score=intArrayOf(0,0)
    private var moving=false; private var dragging=false; private var muted=false; private var foul=false; private var pocketed=0; private var winner=-1
    private var dx=0f; private var dy=0f; private var power=0f; private var last=System.nanoTime()
    private val table=RectF(70f,90f,930f,500f)
    init {
        isFocusable=true
        uiPool=SoundPool.Builder().setMaxStreams(3).build()
        try { val names=context.assets.list("sfx") ?: emptyArray(); val file=names.firstOrNull{it.startsWith("ui-click.")}; if(file!=null) clickId=uiPool!!.load(context.assets.openFd("sfx/$file"),1) } catch(_:Exception){}
        rack()
    }
    private fun rack() {
        balls.clear(); balls.add(Ball(260f,295f,n=0,cue=true))
        val order=intArrayOf(1,9,2,10,8,3,11,4,12,5,13,6,14,7,15); var k=0
        for(row in 0..4) for(col in 0..row) balls.add(Ball(720f+row*23f,295f+(col-row/2f)*27f,n=order[k++]))
        turn=0; groups=intArrayOf(0,0); score=intArrayOf(0,0); winner=-1; moving=false; dragging=false
        invalidate()
    }
    private fun tone(t:Int) { if(!muted) try { sound.startTone(t,55) } catch(_:Exception){} }
    private fun click() { if(!muted && clickId!=0) try { uiPool?.play(clickId,0.75f,0.75f,1,0,1f) } catch(_:Exception){} }
    override fun onDraw(c:Canvas) {
        super.onDraw(c); c.drawColor(0xFF0B1216.toInt())
        val s=min(width/1000f,height/600f); c.save(); c.translate((width-1000*s)/2,(height-600*s)/2); c.scale(s,s)
        paint.shader=LinearGradient(0f,0f,1000f,600f,0xFF101B20.toInt(),0xFF1D2A2D.toInt(),Shader.TileMode.CLAMP); c.drawRect(0f,0f,1000f,600f,paint); paint.shader=null
        panel(c,25f,16f,350f,74f,18f,if(turn==0)0xFF25463C.toInt() else 0xFF19272D.toInt())
        panel(c,650f,16f,975f,74f,18f,if(turn==1)0xFF25463C.toInt() else 0xFF19272D.toInt())
        label(c,"PLAYER 1",48f,42f,13f,0xFF9DB6AA.toInt()); label(c,groupName(0),48f,64f,16f,-1)
        label(c,"PLAYER 2",675f,42f,13f,0xFF9DB6AA.toInt()); label(c,groupName(1),675f,64f,16f,-1)
        label(c,score[0].toString(),330f,60f,23f,-1,Paint.Align.RIGHT); label(c,score[1].toString(),950f,60f,23f,-1,Paint.Align.RIGHT)
        panel(c,405f,17f,595f,72f,18f,0xFF24363A.toInt()); label(c,"POCKET",500f,42f,13f,0xFFB9C9C8.toInt(),Paint.Align.CENTER); label(c,"BILLIARDS",500f,63f,17f,-1,Paint.Align.CENTER)
        paint.shader=LinearGradient(0f,65f,0f,530f,0xFF705337.toInt(),0xFF302116.toInt(),Shader.TileMode.CLAMP); c.drawRoundRect(48f,68f,952f,522f,28f,28f,paint); paint.shader=null
        paint.color=0xFF14533F.toInt(); c.drawRoundRect(table,15f,15f,paint)
        paint.color=0xFF2A805D.toInt(); paint.style=Paint.Style.STROKE; paint.strokeWidth=2f; c.drawRoundRect(table,15f,15f,paint); paint.style=Paint.Style.FILL
        paint.color=0x4479D7A7; paint.style=Paint.Style.STROKE; c.drawLine(330f,90f,330f,500f,paint); paint.style=Paint.Style.FILL
        for(pt in pockets) { paint.color=0xFF070B0B.toInt(); c.drawCircle(pt[0],pt[1],29f,paint); paint.color=0xFF020404.toInt(); c.drawCircle(pt[0],pt[1],24f,paint) }
        for(b in balls) if(b.live) drawBall(c,b)
        val cue=balls.firstOrNull{it.cue&&it.live}
        if(dragging&&cue!=null) {
            val ax=cue.x-dx; val ay=cue.y-dy; val len=max(1f,hypot(ax,ay)); val ux=ax/len; val uy=ay/len
            paint.color=0xCCF4E6C6.toInt(); paint.strokeWidth=2f; paint.pathEffect=DashPathEffect(floatArrayOf(8f,7f),0f); c.drawLine(cue.x,cue.y,cue.x+ux*200,cue.y+uy*200,paint); paint.pathEffect=null
            paint.color=0xFFD9C29A.toInt(); paint.strokeWidth=7f; c.drawLine(cue.x-ux*(35+power*110),cue.y-uy*(35+power*110),cue.x-ux*24,cue.y-uy*24,paint); paint.strokeWidth=1f
            panel(c,425f,470f,575f,483f,6f,0xFF15221E.toInt()); panel(c,427f,472f,427f+146f*power,480f,4f,0xFFB9D79C.toInt())
        } else if(!moving&&winner<0) label(c,"PULL BACK FROM THE CUE BALL TO AIM",500f,552f,12f,0xFFB5C5BE.toInt(),Paint.Align.CENTER)
        panel(c,28f,535f,190f,578f,12f,0xFF1B2A30.toInt()); label(c,"PLAYER ${turn+1} • YOUR TURN",109f,562f,11f,-1,Paint.Align.CENTER)
        panel(c,810f,535f,972f,578f,12f,0xFF1B2A30.toInt()); label(c,if(muted)"SOUND OFF" else "SOUND ON",891f,562f,11f,0xFFD8E4DF.toInt(),Paint.Align.CENTER)
        if(winner>=0) { paint.color=0xDD07110F.toInt(); c.drawRect(0f,0f,1000f,600f,paint); panel(c,300f,205f,700f,395f,28f,0xFF20352F.toInt()); label(c,"MATCH COMPLETE",500f,255f,15f,0xFFA9C5B4.toInt(),Paint.Align.CENTER); label(c,"PLAYER ${winner+1} WINS",500f,310f,34f,-1,Paint.Align.CENTER); label(c,"TAP TO PLAY AGAIN",500f,355f,13f,0xFFB8C9C0.toInt(),Paint.Align.CENTER) }
        c.restore()
        if(moving) step()
        postInvalidateDelayed(16)
    }
    private fun groupName(i:Int)=when(groups[i]){1->"SOLIDS";2->"STRIPES";else->"OPEN TABLE"}
    private fun panel(c:Canvas,l:Float,t:Float,r:Float,b:Float,rad:Float,col:Int) { paint.color=col; paint.style=Paint.Style.FILL; c.drawRoundRect(l,t,r,b,rad,rad,paint) }
    private fun label(c:Canvas,str:String,x:Float,y:Float,size:Float,col:Int,align:Paint.Align=Paint.Align.LEFT) { paint.color=col; paint.textSize=size; paint.textAlign=align; paint.typeface=Typeface.create("sans-serif",Typeface.BOLD); c.drawText(str,x,y,paint) }
    private fun drawBall(c:Canvas,b:Ball) {
        paint.setShadowLayer(4f,2f,4f,0x99000000.toInt()); paint.color=colors[b.n]; c.drawCircle(b.x,b.y,13f,paint); paint.clearShadowLayer()
        if(b.n in 9..15) { paint.color=-1; c.drawRect(b.x-13,b.y-5,b.x+13,b.y+5,paint) }
        if(!b.cue) { paint.color=-1; c.drawCircle(b.x,b.y,6.3f,paint); label(c,b.n.toString(),b.x,b.y+3f,8f,0xFF101416.toInt(),Paint.Align.CENTER) }
        else { paint.color=0xFFBFCBC5.toInt(); paint.style=Paint.Style.STROKE; c.drawCircle(b.x,b.y,12f,paint); paint.style=Paint.Style.FILL }
        paint.color=0x66FFFFFF; c.drawCircle(b.x-4,b.y-5,3f,paint)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val s=min(width/1000f,height/600f); val x=(e.x-(width-1000*s)/2)/s; val y=(e.y-(height-600*s)/2)/s
        when(e.action) {
            MotionEvent.ACTION_DOWN -> {
                if(winner>=0) { rack(); return true }
                if(x>800&&y>520) { muted=!muted; click(); invalidate(); return true }
                val cue=balls.firstOrNull{it.cue&&it.live}
                if(!moving&&cue!=null&&hypot(cue.x-x,cue.y-y)<75) { dragging=true; dx=x; dy=y; power=0f; return true }
            }
            MotionEvent.ACTION_MOVE -> if(dragging) { dx=x; dy=y; val cue=balls.first{it.cue&&it.live}; power=(hypot(cue.x-x,cue.y-y)/170).coerceIn(0f,1f); invalidate(); return true }
            MotionEvent.ACTION_UP -> if(dragging) {
                val cue=balls.first{it.cue&&it.live}; val vx=cue.x-x; val vy=cue.y-y; val len=max(1f,hypot(vx,vy))
                if(len>8) { val force=4f+power*18f; cue.vx=vx/len*force; cue.vy=vy/len*force; moving=true; foul=false; pocketed=0; click(); tone(ToneGenerator.TONE_PROP_BEEP) }
                dragging=false; invalidate(); return true
            }
        }
        return true
    }
    private fun step() {
        val now=System.nanoTime(); val dt=((now-last)/1e9).toFloat().coerceIn(.008f,.025f); last=now; val friction=.986f.pow(dt*60)
        for(b in balls) if(b.live) {
            b.x+=b.vx*dt*60; b.y+=b.vy*dt*60; b.vx*=friction; b.vy*=friction
            if(abs(b.vx)+abs(b.vy)<.055f) { b.vx=0f; b.vy=0f }
            if(b.x<83) { b.x=83f; b.vx=abs(b.vx)*.82f }; if(b.x>917) { b.x=917f; b.vx=-abs(b.vx)*.82f }
            if(b.y<103) { b.y=103f; b.vy=abs(b.vy)*.82f }; if(b.y>487) { b.y=487f; b.vy=-abs(b.vy)*.82f }
            for(pt in pockets) if(hypot(b.x-pt[0],b.y-pt[1])<28) {
                b.live=false
                if(b.cue) foul=true else {
                    pocketed++
                    if(groups[turn]==0&&b.n!=8) { groups[turn]=b.group; groups[1-turn]=if(b.group==1)2 else 1 }
                    if(b.group==groups[turn]||groups[turn]==0) score[turn]++
                    if(b.n==8) winner=if(remaining(turn)==0&&!foul)turn else 1-turn
                }
                tone(ToneGenerator.TONE_PROP_ACK); break
            }
        }
        for(i in balls.indices) for(j in i+1 until balls.size) {
            val a=balls[i]; val b=balls[j]; if(!a.live||!b.live) continue
            val x=b.x-a.x; val y=b.y-a.y; val d=hypot(x,y)
            if(d>0&&d<26) { val nx=x/d; val ny=y/d; val overlap=26-d; a.x-=nx*overlap/2; a.y-=ny*overlap/2; b.x+=nx*overlap/2; b.y+=ny*overlap/2; val rel=(b.vx-a.vx)*nx+(b.vy-a.vy)*ny
                if(rel<0) { val impulse=rel*.96f; a.vx+=impulse*nx; a.vy+=impulse*ny; b.vx-=impulse*nx; b.vy-=impulse*ny; tone(ToneGenerator.TONE_PROP_BEEP) }
            }
        }
        if(balls.none{it.live&&(abs(it.vx)+abs(it.vy)>.08f)}) {
            moving=false
            if(foul) { val cue=balls.first{it.cue}; cue.live=true; cue.x=260f; cue.y=295f; cue.vx=0f; cue.vy=0f; turn=1-turn }
            else if(pocketed==0) turn=1-turn
            invalidate()
        }
    }
    private fun remaining(i:Int):Int=balls.count{it.live&&!it.cue&&it.n!=8&&(groups[i]==0||it.group==groups[i])}
}
