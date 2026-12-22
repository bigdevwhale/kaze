package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

enum class Motif(val title:String) {
    SAKURA("Сакура"), SQUARE("Бамбук"), MOON("Лунный свет"), TRIANGLE("Оригами"),
    FAN("Веер"), PEAK("Сияние"), LAKE("Рябь"), KOI("Карпы"), STAIRS("Ступени"),
    LOTUS("Лотос"), WIND("Ветер"), WINGS("Крылья"), SEEDS("Одуванчик"),
    SUN("Солнце"), STARS("Звёзды"), KNOT("Узел"), WAVE("Волна"), SNOW("Снег"),
    CIRCLE("Кольцо"), INK("Мой узор")
}

private val byCover=listOf(Motif.SAKURA,Motif.SQUARE,Motif.MOON,Motif.TRIANGLE,Motif.FAN,Motif.PEAK,
    Motif.LAKE,Motif.KOI,Motif.STAIRS,Motif.LOTUS,Motif.WIND,Motif.WINGS,Motif.SEEDS,Motif.SUN,
    Motif.STARS,Motif.KNOT,Motif.WAVE,Motif.SNOW)
fun motifFor(art:Int)=byCover.getOrNull(art) ?: Motif.LOTUS

data class AnimationStyle(val motif:Motif,val palette:Int=0,val turn:Int=1,
    val ink:List<Int> = emptyList(),val petals:Int=8)

fun AnimationStyle.effective(setting:String) = when(setting) {
    "ring" -> AnimationStyle(Motif.CIRCLE,turn=0)
    "lotus" -> AnimationStyle(Motif.LOTUS)
    else -> this
}

val palettes=listOf(gold to teal,Color(0xFFFFB8CC) to Color(0xFFFFE6AC),
    Color(0xFF92F0DA) to Color(0xFF84BAFF),Color(0xFFE0C0FF) to Color(0xFFADAFFF),
    cream to Color(0xFFFFAD66))


// One unit equals the current breath radius. Phase progress opens the design,
// while the independent playhead drives highlights and flowing details.
private val zero=Offset.Zero
private const val tau=6.2831855f
private val pearl=Color(0xFFFFF2CE)
private val night=Color(0xFF061523)
private fun polar(r:Float,degrees:Float):Offset {
    val a=degrees*tau/360
    return Offset(cos(a)*r,sin(a)*r)
}
private fun outline(w:Float)=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round)
private fun DrawScope.rays(n:Int,angle:Float=0f,block:DrawScope.(Int)->Unit) {
    repeat(n){i -> rotate(angle+360f*i/n,zero){block(i)}}
}
private fun DrawScope.halo(p:Offset,r:Float,c:Color) {
    drawCircle(Brush.radialGradient(listOf(c,c.copy(alpha=0f)),p,r),r,p)
}
private fun DrawScope.sparkle(p:Offset,r:Float,c:Color) {
    halo(p,r*1.5f,c.copy(.38f))
    drawLine(c.copy(.84f),p-Offset(0f,r),p+Offset(0f,r),r*.105f)
    drawLine(c.copy(.84f),p-Offset(r*.68f,0f),p+Offset(r*.68f,0f),r*.105f)
    drawCircle(cream,.19f*r,p)
}
private fun DrawScope.silk(p:Path,color:Color,width:Float=.008f) {
    drawPath(p,color.copy(.12f),style=outline(width*4))
    drawPath(p,color,style=outline(width))
}
private fun DrawScope.polygon(ps:List<Offset>,c:Color,edge:Color) {
    val path=Path()
    ps.forEachIndexed {i,p->if(i==0)path.moveTo(p.x,p.y) else path.lineTo(p.x,p.y)}
    path.close()
    drawPath(path,c)
    drawPath(path,edge,style=outline(.005f))
}

private class Scene(val style:AnimationStyle,val g:Float,val clock:Float,val large:Boolean) {
    val motif=style.motif
    val a=palettes[style.palette].first
    val b=palettes[style.palette].second
    val light=lerp(a,Color.White,.53f)
    val wave=sin(clock*tau)
    val spin=style.turn*(g*9f+clock*210f)
    val turn=style.turn*g
    val fine=outline(.005f)

    fun DrawScope.render() {
        when(motif) {
            Motif.SAKURA,Motif.LOTUS -> bloom()
            Motif.SQUARE,Motif.KNOT,Motif.STARS -> brocade()
            Motif.TRIANGLE -> crane()
            Motif.FAN -> fan()
            Motif.MOON -> moonlight()
            Motif.SUN -> sunrise()
            Motif.PEAK -> aurora()
            Motif.LAKE,Motif.WIND,Motif.WAVE,Motif.STAIRS -> currents()
            Motif.KOI -> fish()
            Motif.WINGS -> wings()
            Motif.SEEDS -> seeds()
            Motif.SNOW -> ice()
            Motif.CIRCLE -> {
                drawCircle(Brush.radialGradient(listOf(b.copy(.07f),b.copy(.33f)),zero,1f),.99f,zero)
                drawCircle(light.copy(.65f),.95f,zero,style=fine)
            }
            Motif.INK -> hand()
        }
        if(!large || motif==Motif.CIRCLE || motif==Motif.MOON || motif==Motif.PEAK) return
        // Golden dust, tied to the current radius so no specks linger on exhale.
        repeat(if(motif==Motif.SEEDS || motif==Motif.STARS) 8 else 23){i ->
            val t=(clock*2+i*.618034f)%1f
            val p=polar(.64f+.42f*t,i*137.5f+spin*.85f)
            val pulse=sin(t*PI).toFloat()
            if(i%9==0) sparkle(p,.003f+pulse*.032f,light)
            else drawCircle(light.copy(pulse*.92f),.002f+pulse*.006f,p)
        }
    }

    private fun DrawScope.bloom() {
        val cherry=motif==Motif.SAKURA
        val pink=if(cherry && style.palette==0) Color(0xFFFFA8BA) else a
        val count=if(cherry)5 else 10
        val layers=if(cherry)2 else 3
        val w=if(cherry) .35f+.27f*g else .22f+.19f*g
        val petal=Path().apply {
            moveTo(0f,0f)
            if(cherry) {
                cubicTo(-w,-.3f,-w,-.94f,-.11f,-.956f)
                quadraticTo(-.06f,-.97f,0f,-.859f)
                quadraticTo(.065f,-.968f,.11f,-.956f)
                cubicTo(w,-.94f,w,-.3f,0f,0f)
            } else {
                cubicTo(-w,-.18f,-w,-.61f,0f,-1f)
                cubicTo(w,-.61f,w,-.18f,0f,0f)
            }
            close()
        }
        repeat(layers) {layer ->
            val base=if(layer==0) b else pink
            val glaze=Brush.linearGradient(0f to light.copy(.94f),.13f to base.copy(.85f),
                .5f to base.copy(.38f),.88f to lerp(base,Color(0xFF815075),.54f).copy(.64f),1f to base, start=Offset(0f,-1f),end=zero)
            val radius=when(layer){0->.98f;1->if(cherry).72f+g*.18f else .61f+.17f*g;else->.52f-.09f*g}
            scale(radius,radius,zero) {
                rays(count,spin*(if(layer==1)-.2f else .22f)+180f*layer/count+layer*turn*10) {
                    drawPath(petal,glaze,alpha=.84f+.15f*g)
                    drawPath(petal,light.copy(.91f),style=outline(.007f))
                    if(large) for(j in -2..2) {
                        val x=w*j*.20f
                        drawPath(Path().apply {
                            moveTo(0f,-.05f)
                            cubicTo(x,-.34f,x*1.48f,-.58f,x*.7f,-.84f+abs(j)*.04f)
                        },light.copy(.46f),style=outline(.0038f))
                    }
                    drawCircle(light,.012f,Offset(0f,-.79f))
                }
            }
        }
        halo(zero,.3f,pink.copy(.82f))
        rays(if(large) 25 else 10,-spin) {i->
            val tip=Offset(.035f,-(.16f+i%4*.041f))
            drawLine(pearl.copy(.88f),zero,tip,.005f)
            drawCircle(pearl,.014f,tip)
        }
        halo(zero,.135f,pearl)
        sparkle(zero,.078f,pearl)
    }

    private fun DrawScope.brocade() {
        val n=when(motif){Motif.SQUARE->4;Motif.KNOT->3;else->8}
        val ct=if(n==4)4 else 3
        repeat(ct){k->
            val r=.96f-k*(if(n==4).174f else .112f)
            val angle=when(n) {
                4 -> 45f+turn*5f+style.turn*k*(1-g)*17f+wave*2
                3 -> -90f+120f*k/3+spin*.32f+k*turn*19f
                else -> spin*.25f+k*22.5f
            }
            val color=if(k%2==0)a else b
            rays(n,angle) {
                val p=polar(r,0f)
                val q=polar(r,360f/n)
                val mid=if(n==8) polar(r*.51f,180f/n) else (p+q)*.5f
                polygon(listOf(p,mid,q,q*.87f,mid*.87f,p*.87f),c=color.copy(.21f+.14f*g),edge=color.copy(.93f))
                drawLine(light,p*.963f,mid*.963f,.004f)
                drawLine(light,mid*.963f,q*.963f,.004f)
                if(large) repeat(5) {i->
                    val f=.09f+i*.17f
                    drawCircle(light,.006f,(p*(1-f)+mid*f)*.93f)
                }
                halo(p,.065f,color.copy(.58f))
                drawCircle(light,.025f,p,style=fine)
                if(k==0) sparkle(p,.042f,light)
                if(n==4 && k==0) {
                    val corner=p*.81f
                    drawLine(light,corner,corner+Offset(-.13f,.13f),.01f)
                    drawLine(light,corner,corner+Offset(-.13f,-.13f),.01f)
                }
            }
        }
        rays(n*2,-spin*.5f) {
            polygon(listOf(zero,Offset(.056f,-.16f),Offset(0f,-.36f),Offset(-.056f,-.16f)),c=a.copy(.24f),edge=light)
        }
        sparkle(zero,.1f,light)
    }

    private fun DrawScope.crane() {
        rotate(turn*7,zero) {
            val left=Offset(-.97f,-.08f-g*.19f)
            val right=Offset(.98f,-.06f-.13f*g)
            val top=Offset(.04f,-.35f-.54f*g)
            val base=Offset(-.03f,.25f)
            val fold=Offset(-.39f,-.06f)
            val tail=Offset(.44f,-.06f)
            polygon(listOf(top,base,fold),c=a.copy(.88f),edge=pearl)
            polygon(listOf(top,base,tail),c=b.copy(.74f),edge=light)
            polygon(listOf(tail,right,base),c=light.copy(.94f),edge=light)
            polygon(listOf(right,Offset(.29f,.22f),base),c=a.copy(.72f),edge=light)
            val neck=Offset(-.63f,-.46f)
            polygon(listOf(neck,left,Offset(-.56f,-.31f)),c=a,edge=light)
            polygon(listOf(neck,fold,base,Offset(-.53f,-.19f)),c=light,edge=a)
            drawLine(a,neck,base,.012f)
            polygon(listOf(fold,tail,base),c=light.copy(.91f),edge=a)
            val front=Offset(.13f,.4f+g*.49f)
            polygon(listOf(front,fold,base),c=b.copy(.83f),edge=light)
            polygon(listOf(front,tail,base),c=a.copy(.95f),edge=light)
            repeat(6){i ->
                drawLine(light.copy(.55f),front,Offset(-.18f+.061f*i,.12f),.004f)
            }
            drawLine(pearl.copy(.65f),top,base,.007f)
            sparkle(top,.045f,pearl)
            sparkle(front,.06f,pearl)
        }
    }

    private fun DrawScope.fan() {
        val spread=29f+49f*g
        rotate(turn*7-4,zero) {
            translate(0f,.35f) {
                val parts=16
                repeat(parts){i ->
                    val start=-90f-spread+i*spread*2/parts
                    val end=start+spread*2/parts
                    val color=if(i%2==0)a else b
                    val p=polar(1.02f,start)
                    val q=polar(1.02f,end)
                    polygon(listOf(p,q,q*.38f,p*.38f),c=color.copy(if(i%2==0).64f else .38f),edge=light)
                    drawLine(light,zero,p,.008f)
                    for(f in listOf(.47f,.89f,.94f)) drawLine(pearl,p*f,q*f,.009f)
                    if(i%2==0) sparkle((p+q)*.35f,.036f,light)
                }
                drawLine(a,zero,polar(1.02f,-90f+spread),.012f)
                drawCircle(a,.046f,zero)
                drawLine(a,zero,Offset(-.12f,.31f),.009f)
                for(i in -3..3) drawLine(a,Offset(-.12f,.31f),Offset(-.13f+.02f*i,.51f),.011f)
                drawCircle(light,.038f,Offset(-.12f,.31f))
            }
        }
    }

    // A translucent pearl with an open crescent. The background stays visible through the moon.
    private fun DrawScope.moonlight() {
        val mist=if(style.palette==0) Color(0xFF98D6EE) else b
        val ivory=if(style.palette==0) Color(0xFFFFE6B7) else light
        val phase=clock*tau
        val r=.69f+.055f*g
        val haze=Brush.radialGradient(0f to mist.copy(.06f),.59f to mist.copy(.11f),
            .71f to ivory.copy(.21f),1f to mist.copy(0f),center=zero,radius=1.04f)
        drawCircle(haze,1.04f,zero)
        drawCircle(mist.copy(.36f),.98f,zero,style=fine)
        rotate(-27f+style.turn*wave*2.5f,zero) {
            val crescent=Path().apply {
                moveTo(0f,-r)
                cubicTo(-1.33333f*r,-r,-1.33333f*r,r,0f,r)
                val bow=(.99f-.23f*g)*r
                cubicTo(-bow,.70f*r,-bow,-.70f*r,0f,-r)
                close()
            }
            val glow=Brush.linearGradient(listOf(pearl,ivory,a,ivory,pearl),start=Offset(0f,-r),end=Offset(0f,r))
            drawPath(crescent,ivory.copy(.12f),style=outline(.062f))
            drawPath(crescent,glow)
            drawPath(crescent,pearl,style=outline(.006f))
            drawCircle(ivory.copy(.47f),r,zero,style=fine)
            halo(Offset(0f,r),.115f,ivory.copy(.64f))
        }
        val count=if(large) 12 else 4
        val ink=Brush.linearGradient(0f to clear,.17f to mist.copy(.65f),.46f to pearl.copy(.68f),
            .77f to mist.copy(.88f),1f to clear,start=Offset(-.91f,0f),end=Offset(.94f,0f))
        repeat(count) { i ->
            val t=i.toFloat()/count
            val h=.39f+.19f*t
            val d=.073f*sin(phase+t*1.65f)
            val path=Path().apply {
                moveTo(-.91f,.27f+.055f*t)
                cubicTo(-.53f,.09f+2*d,-.40f,h+.24f,.06f,h+d)
                cubicTo(.46f,h-.04f+d,.49f,-.05f+.17f*t,.94f,.03f+t*.11f)
            }
            drawPath(path,ink,style=outline(if(i%5==0).011f else .004f))
        }
        repeat(if(large) 15 else 3) { i ->
            val p=polar(.21f+.45f*((i*.618f)%1f),i*137.5f+6f*style.turn*wave)
            val dot=.004f+.003f*(1+sin(phase+i*2.4f))
            if(i%6==0) sparkle(p,dot*5,pearl) else drawCircle(mist.copy(.8f),dot,p)
        }
        val star=polar(.98f,304f+style.turn*6f*wave)
        halo(star,.11f,ivory.copy(.58f))
        sparkle(star,.055f,pearl)
    }

    private fun DrawScope.sunrise() {
        val sun=if(style.palette==0)Color(0xFFFF9860) else a
        halo(zero,1.08f,sun.copy(.52f))
        rays(if(large) 60 else 24,spin*.35f) {i->
            val r=.76f+.08f*g+sin(i*47f+clock*tau)*.045f+(if(i%5==0).1f else 0f)
            drawLine(a.copy(.86f),Offset(.66f,0f),Offset(r,0f),if(i%5==0).014f else .005f,StrokeCap.Round)
            if(i%5==0) drawCircle(light,.012f,Offset(r+.034f,0f))
        }
        drawCircle(Brush.radialGradient(listOf(pearl,sun,a),Offset(-.38f,-.2f),1.02f),.61f,zero)
        drawCircle(light,.625f,zero,style=fine)
        repeat(10) {i ->
            val y=.09f+i*.054f
            val w=sqrt(.61f*.61f-y*y)
            val shift=sin(clock*tau+i*.84f)*.075f
            drawLine(b.copy(.68f),Offset(-w+shift,y),Offset(w+shift,y),.006f+.003f*i,StrokeCap.Round)
        }
    }

    // PEAK is the persistent identifier of the old Fuji motif in saved practices.
    private fun DrawScope.aurora() {
        val blade=Path()
        val drift=style.turn*clock*tau
        val glow=Brush.radialGradient(0f to light.copy(.18f),.50f to b.copy(.06f),
            .77f to b.copy(.35f),.87f to light.copy(.28f),1f to a.copy(0f),center=zero,radius=1.04f)
        drawCircle(glow,1.04f,zero)
        val strands=if(large) 12 else 5
        val steps=if(large) 84 else 44
        repeat(2) { band ->
            val dir=if(band==0)1 else -1
            val base=if(band==0)b else a
            val phase=dir*drift*2+band*2f
            val ink=Brush.sweepGradient(listOf(base,light,base.copy(.14f),base,pearl,base.copy(.22f),base),zero)
            for(j in 0..strands) {
                val u=j.toFloat()/strands
                blade.reset()
                for(i in 0 until steps) {
                    val t=tau*i/steps
                    val curtain=sin(3*t+phase+u*1.35f+dir*g)
                    val w=.11f+.045f*cos(2*t-phase+u)
                    val r=.83f+w*(u-.5f)*1.45f+(.04f+.045f*g)*curtain+.019f*sin(t*5-phase)
                    val x=r*cos(t)
                    val y=r*sin(t)
                    if(i==0) blade.moveTo(x,y) else blade.lineTo(x,y)
                }
                blade.close()
                val edge=j==strands || j==0
                drawPath(blade,ink,alpha=if(edge) .91f else .31f,style=outline(if(edge).009f else .0045f))
            }
        }
        drawCircle(light.copy(.58f),.97f,zero,style=fine)
        rays(3,style.turn*clock*360f*2) {
            val p=Offset(.97f,0f)
            halo(p,.118f,pearl.copy(.75f))
            sparkle(p,.055f,pearl)
        }
        halo(zero,.22f,light.copy(.62f))
        drawCircle(pearl,.032f,zero)
    }

    private fun DrawScope.currents() {
        val lake=motif==Motif.LAKE
        val stairs=motif==Motif.STAIRS
        val crest=motif==Motif.WAVE
        val n=if(large) 15 else 7
        val samples=if(large) 74 else 36
        repeat(n) {i ->
            val f=i.toFloat()/n
            val ripples=(f+clock*2)%1f
            val r=if(lake) .14f+.8f*ripples else .21f+.72f*f
            val p=Path()
            val color=lerp(b,a,.5f+.5f*sin(f*tau+clock*tau))
            for(j in 0..samples) {
                val u=j.toFloat()/samples
                val t=when {
                    lake -> tau*u
                    stairs -> tau*(u*.69f+f*.85f)
                    crest -> tau*(u*.86f+f*.27f)
                    else -> tau*(u*.78f+f*.9f)
                }+spin*tau/360
                val radial=when {
                    lake -> r+sin(t*3+f*7+clock*tau)*.037f+sin(t*7+clock*tau)*.016f
                    stairs -> r
                    crest -> (.17f+.78f*u)*(.64f+.39f*f)+.054f*sin(t*4+clock*tau+f*7)
                    else -> (.25f+.57f*u)+.14f*sin(t*3+clock*tau*2+f*5)
                }
                val x=cos(t)*radial
                val y=sin(t)*radial
                if(j==0) p.moveTo(x,y) else p.lineTo(x,y)
                if(large && crest && j>samples-11 && j%2==0) drawCircle(light,.005f+.009f*u,Offset(x,y))
                if(j==samples && !lake) drawCircle(light,if(stairs).019f else .012f,Offset(x,y))
                if(!lake && j==samples/2 && i%4==0) sparkle(Offset(x,y),.046f,light)
            }
            if(lake) {
                p.close()
                drawPath(p,color.copy(.026f*sin(ripples*tau*.5f)))
            }
            val stroke=if(stairs).026f else if(i%4==0).012f else .005f
            if(lake) drawPath(p,color.copy(.86f*sin(ripples*tau*.5f)),style=outline(stroke))
            else silk(p,color.copy(.87f),stroke)
        }
        halo(zero,.29f,b.copy(.86f))
        sparkle(zero,.085f,pearl)
    }

    private fun DrawScope.fish() {
        repeat(3){i->drawCircle(b.copy(.35f),.83f+.06f*i,zero,style=fine)}
        rays(2,spin*1.35f) {i->
            val color=if(i==0)a else b
            val tail=sin(clock*tau*4+i)*.086f
            val fins=Path().apply{
                moveTo(-.27f,.58f)
                quadraticTo(-.75f,.39f,-.86f,.1f+tail)
                quadraticTo(-.6f,.68f,-.49f,.57f)
                quadraticTo(-.68f,.65f,-.78f,.51f+tail)
                quadraticTo(-.64f,.8f,-.27f,.64f)
                close()
                moveTo(.51f,.28f)
                quadraticTo(.27f,.01f,.22f,.13f)
                lineTo(.42f,.42f)
                moveTo(.61f,.41f)
                quadraticTo(.91f,.65f,.73f,.67f)
                lineTo(.44f,.56f)
            }
            drawPath(fins,color.copy(.57f))
            drawPath(fins,light,style=fine)
            val body=Path().apply{
                moveTo(.71f,-.1f)
                cubicTo(.99f,.4f,.42f,.97f,-.47f,.59f)
                cubicTo(.36f,.71f,.22f,-.04f,.6f,-.14f)
                quadraticTo(.69f,-.16f,.71f,-.1f)
            }
            drawPath(body,Brush.linearGradient(listOf(pearl,color,lerp(color,b,.6f).copy(.54f)),Offset(.69f,0f),Offset(.03f,.67f)))
            drawPath(body,light,style=fine)
            drawCircle(night,.029f,Offset(.56f,.01f))
            drawCircle(light,.011f,Offset(.55f,0f))
            drawCircle(night,.026f,Offset(.718f,.053f))
            repeat(6){j->
                val p=polar(.61f,15f+j*10f)
                drawArc(light.copy(.84f),15f+j*10,143f,false,p-Offset(.067f,.058f),Size(.16f,.15f),style=fine)
            }
            repeat(4){j->drawCircle(a.copy(.8f),.02f+.008f*j,polar(.64f+.09f*sin(j*8f),-22f-j*9f),style=fine)}
        }
        sparkle(zero,.08f,light)
    }

    private fun DrawScope.wings() {
        for(side in listOf(-1f,1f)) scale(side,1f,zero) {
            repeat(11) {i ->
                val r=1f-i*.039f
                rotate(-65f+i*(8f+4f*g)+wave*4,zero) {
                    scale(r,r,zero) {
                        val feather=Path().apply{
                            moveTo(0f,0f)
                            cubicTo(.46f,-.21f,.85f,-.13f,1f,-.21f)
                            quadraticTo(.63f,.2f,0f,0f)
                        }
                        drawPath(feather,Brush.linearGradient(listOf(b.copy(.18f),b.copy(.65f),light),zero,Offset(1f,0f)))
                        drawPath(feather,light,style=fine)
                        drawLine(light,zero,Offset(.88f,-.13f),.005f)
                        if(large) repeat(6){j->
                            val x=.25f+.076f*j
                            drawLine(light.copy(.49f),Offset(x,-x*.144f),Offset(x+.13f,-x*.14f+.053f),.004f)
                        }
                    }
                }
            }
        }
        sparkle(zero,.09f,light)
    }

    private fun DrawScope.seeds() {
        rays(if(large)28 else 14,spin*.46f) {i ->
            val t=.5f+.5f*sin(clock*tau*2+i*2.4f)
            val radius=.49f+.32f*t+.05f*sin(i*7f+clock*tau)
            val tip=Offset(.08f*wave,-radius)
            drawLine(b.copy(.74f),zero,tip,.004f)
            for(k in -3..3) {
                val end=tip+polar(.14f,-90f+k*20f)
                drawLine(pearl.copy(.88f),tip,end,.004f)
                drawCircle(light,.009f,end)
            }
        }
        halo(zero,.27f,a)
        sparkle(zero,.09f,light)
    }

    private fun DrawScope.ice() {
        rays(6,spin*.46f) {
            polygon(listOf(zero,Offset(.066f,-.36f),Offset(0f,-1f),Offset(-.066f,-.36f)),c=b.copy(.57f),edge=light)
            for(j in 1..4) for(k in listOf(-1f,1f)) {
                val y=-j*.18f
                val end=Offset(k*(.1f+.034f*j)*(.64f+.36f*g),y-.18f)
                drawLine(b,Offset(0f,y),end,.018f)
                drawCircle(light,.023f,end)
                if(large) repeat(3){i->
                    val base=Offset(0f,y)+(end-Offset(0f,y))*(.2f+.2f*i)
                    drawLine(light,base,base+Offset(0f,-.07f),.007f)
                }
            }
            sparkle(Offset(0f,-.96f),.066f,light)
        }
    }

    private fun DrawScope.hand() {
        val path=Path()
        var last=zero
        for(i in 0 until style.ink.size-1 step 2) {
            val x=(style.ink[i]-500)/720f
            val y=(style.ink[i+1]-500)/720f
            if(i==0)path.moveTo(x,y)
            else {
                path.lineTo(x,y)
            }
            last=Offset(x,y)
        }
        rays(style.petals,spin*.7f) {i ->
            silk(path,if(i%2==0)a else b,.014f)
            rotate(-turn*22f,zero) {
                scale(.78f,.78f,zero) {silk(path,b.copy(.64f))}
            }
            sparkle(last,.037f,pearl)
        }
        halo(zero,.16f,a)
    }
}

@Composable
fun BreathArt(style:AnimationStyle,phase:Int,progress:Float,timed:Boolean,modifier:Modifier) {
    MovingArt(style,{phase},{progress},timed,modifier){0f}
}

@Composable
fun MovingArt(style:AnimationStyle,phase:()->Int,fraction:()->Float,timed:Boolean,modifier:Modifier,rotation:()->Float) {
    Canvas(modifier.graphicsLayer()) {
        val progress=fraction()
        val drift=rotation()
        val step=phase()
        val g=if(timed && step!=4) breathScale(step,progress) else .91f
        val radius=size.minDimension*.434f*g
        if(radius<=0f) return@Canvas
        val (a,b)=palettes[style.palette]
        val large=size.minDimension>90.dp.toPx()
        val detail=((g-.033f)/.117f).coerceIn(0f,1f)
        if(detail<1f) {
            drawCircle(a.copy(1f-detail),radius*(1f-.66f*detail))
            if(detail==0f) return@Canvas
            drawContext.canvas.saveLayer(Rect(center,radius*1.16f),Paint().apply{alpha=detail})
        }
        translate(center.x,center.y) {
            scale(radius,radius,zero) {
                if(large && style.motif!=Motif.CIRCLE){
                    halo(zero,.85f,b.copy(.13f))
                }
                with(Scene(style,g,drift/360f,large)){render()}
            }
        }
        if(style.motif==Motif.CIRCLE || !timed && progress>0f) {
            drawCircle(a.copy(.62f),radius,style=outline(1.dp.toPx()))
            drawArc(a,-90f,progress*360f,false,Offset(center.x-radius,center.y-radius),Size(radius*2,radius*2),
                style=outline(2.dp.toPx()))
        }
        if(detail<1f) drawContext.canvas.restore()
    }
}
