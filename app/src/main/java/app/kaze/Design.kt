package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.imageResource
import androidx.compose.animation.core.*

val dark = Color(0xFF091928)
val panel = Color(0xFF132B3C)
val line = Color(0xFF294151)
val gold = Color(0xFFFFD096)
val cream = Color(0xFFFFF6E8)
val muted = Color(0xFFC5D6E1)
val teal = Color(0xFF90DACC)
val serif = FontFamily.Serif
val cardShape = RoundedCornerShape(22.dp)
val clear = Color.Transparent
val Space = Modifier.fillMaxWidth().padding(horizontal = 20.dp)

enum class Charm { LOTUS, MOON, CRANE, SUN, WIND, FUJI, FILTER, BELL, SEARCH }
val Intention.charm get()=when(this) {
    Intention.CALM -> Charm.LOTUS
    Intention.SLEEP -> Charm.MOON
    Intention.FOCUS -> Charm.CRANE
    Intention.ENERGY -> Charm.SUN
}

@Composable
fun CharmIcon(icon:Charm,side:Int=34) {
    val atlas=sheetResource(R.drawable.charms)
    Canvas(Modifier.size(side.dp)) {
        val w=atlas.width/3
        val h=atlas.height/3
        val index=icon.ordinal
        drawImage(atlas,IntOffset(index%3*w,index/3*h),IntSize(w,h),
            IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
    }
}

enum class Mark(val path: String, val solid: Boolean = false) {
    Search("M3 10a7 7 0 1 1 14 0a7 7 0 1 1 -14 0M15 15L21 21"),
    Copy("M9 8H20V21H9ZM5 16H3V3H14V5"),
    Wind("M2 9H13C21 9 18 2 15 3C13 3 12 4 12 5 M4 12H19C24 12 23 6 21 6 M2 15H13C21 15 18 22 15 21C13 21 12 20 12 19"),
    Home("M2 5Q12 8 22 5M3 10H21M7 6L5 21M17 6L19 21M12 7V10M4 13H20M4 21H7M17 21H20"),
    Lotus("M12 19C6 14 8 8 12 3C16 8 18 14 12 19ZM12 19Q2 20 2 9L8 12M12 19Q22 20 22 9L16 12M3 19Q12 24 21 19"),
    Pathway("M1 19L8 7L13 14L16 9L23 19ZM6 11L9 12L10 10M14 5A2 2 0 1 1 18 5A2 2 0 1 1 14 5"),
    Book("M12 6Q7 3 2 5V19Q7 17 12 20Q17 17 22 19V5Q17 3 12 6V20"),
    Plus("M5 12H19M12 5V19"), Minus("M5 12H19"), Back("M14 5L7 12L14 19"),
    Next("M10 6L16 12L10 18"), Down("M6 9L12 15L18 9"),
    Close("M5 5L19 19M5 19L19 5"),
    Play("M6 4Q6 2 8 3L21 11Q22 12 21 13L8 21Q6 22 6 20Z",true),
    Pause("M5 4H10V20H5ZM14 4H19V20H14Z",true),
    Tune("M3 7H8M13 7H21M3 17H13M18 17H21M8 7a2.5 2.5 0 1 1 5 0a2.5 2.5 0 1 1 -5 0M13 17a2.5 2.5 0 1 1 5 0a2.5 2.5 0 1 1 -5 0"),
    Bell("M4 17L6 13V9Q6 3 12 3Q18 3 18 9V13L20 17ZM10 20Q12 23 14 20"),
    Check("M4 13L10 19L21 5"),
    Lock("M5 11H19V21H5ZM8 11V7A4 4 0 0 1 16 7V11M12 15V17"),
    Edit("M4 16L17 3L21 7L8 20L3 21ZM14 6L18 10"),
    Heart("M12 21C-8 9 6 -2 12 7C18 -2 32 9 12 21Z"),
    Sound("M3 9H7L12 4V20L7 15H3ZM16 9Q19 12 16 15M19 5Q26 12 19 19"),
    Mute("M3 9H7L12 4V20L7 15H3ZM16 9L22 15M16 15L22 9"),
    Time("M2 12A10 10 0 1 1 22 12A10 10 0 1 1 2 12M12 6V12L16 15"),
    Gear("M9 3L10 1.8H14L15 4L17 5L19.5 4.8L21.5 8L20 10V14L21.5 16L19.5 19.2L17 19L15 20L14 22H10L9 20L7 19L4.5 19.2L2.5 16L4 14V10L2.5 8L4.5 4.8L7 5L9 4ZM8.5 12A3.5 3.5 0 1 1 15.5 12A3.5 3.5 0 1 1 8.5 12")
}

@Composable
fun Glyph(icon: Mark, tint: Color = cream, size: Int = 24, fill: Boolean = icon.solid) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(Modifier.size(size.dp)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, tint, style = if (fill) Fill else Stroke(1.7f, cap=StrokeCap.Round, join=StrokeJoin.Round))
        }
    }
}

@Composable
fun Round(icon: Mark, label: String, tint: Color = cream, bg: Color = dark.copy(.56f), action: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role=Role.Button, onClick=action)
        .semantics { contentDescription = label }, contentAlignment=Alignment.Center) {
        Box(Modifier.size(40.dp).background(bg,CircleShape), contentAlignment=Alignment.Center) {
            if(icon==Mark.Search) CharmIcon(Charm.SEARCH,29) else Glyph(icon,tint,21)
        }
    }
}

@Composable
fun Title(value: String, size: Int = 27, modifier: Modifier = Modifier) {
    Text(value,modifier,color=cream,fontSize=size.sp,lineHeight=(size+7).sp,fontFamily=serif,textAlign=TextAlign.Center)
}

@Composable
fun Label(value: String, tint: Color = muted, size: Int = 14, modifier: Modifier = Modifier) {
    val readable=when(size){in 0..12->13; 13->14;14->15;else->size}
    Text(value,modifier,color=tint,fontSize=readable.sp,lineHeight=(readable+6).sp)
}

@Composable
fun Action(value: String, icon: Mark? = null, modifier: Modifier = Modifier.fillMaxWidth(), primary: Boolean = true, enabled:Boolean=true, click:()->Unit) {
    Row(modifier.heightIn(min=56.dp).clip(CircleShape)
        .background(if (!enabled) line else if (primary) BrushGold else panel)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).padding(horizontal=14.dp,vertical=10.dp),
        horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
        val fg = if (!enabled) muted else if (primary) dark else cream
        if(icon!=null) {
            if(!primary && icon==Mark.Tune) CharmIcon(Charm.FILTER,27) else Glyph(icon,fg,20)
            Spacer(Modifier.width(10.dp))
        }
        Text(value,fontWeight=FontWeight.SemiBold,fontSize=17.sp,color=fg,textAlign=TextAlign.Center)
    }
}
private val BrushGold = Color(0xFFFFD199)

@Composable
fun Option(value:String, chosen:Boolean, action:()->Unit) {
    Box(Modifier.heightIn(min=48.dp).clip(CircleShape).clickable(role=Role.Button,onClick=action)
        .semantics { selected=chosen },contentAlignment=Alignment.Center) {
        Text(value,Modifier.background(if(chosen) gold else panel,CircleShape).padding(horizontal=13.dp,vertical=10.dp),
            color=if(chosen) dark else cream,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
    }
}

@Composable
fun Top(title:String, back:(()->Unit)?=null, end:@Composable ()->Unit={}) {
    Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        if(back!=null) Round(Mark.Back,"Назад",action=back) else Spacer(Modifier.width(6.dp))
        Text(title,Modifier.weight(1f),fontFamily=serif,color=cream,fontSize=if(back==null) 29.sp else 23.sp,lineHeight=32.sp)
        end()
    }
}

val LocalWoodblock = compositionLocalOf { true }

// A sheet is shared by all visible cells, including the cover picker.
private val sheets=object:android.util.LruCache<Int,ImageBitmap>(40*1024*1024) {
    override fun sizeOf(key:Int,value:ImageBitmap)=value.width*value.height*4
}

@Composable
fun sheetResource(id:Int):ImageBitmap {
    val resources=LocalResources.current
    return remember(id,resources) {
        sheets.get(id) ?: ImageBitmap.imageResource(resources,id).also {sheets.put(id,it)}
    }
}

@Composable
fun NightLake(modifier:Modifier) {
    Image(sheetResource(R.drawable.night_lake),contentDescription=null,modifier=modifier,
        contentScale=androidx.compose.ui.layout.ContentScale.Crop,alignment=Alignment.BottomCenter)
}

@Composable
fun Art(art:Int, modifier:Modifier, woodblock:Boolean = LocalWoodblock.current) {
    val img = sheetResource(when {
        art < 0 && woodblock -> R.drawable.fox_print
        art < 0 -> R.drawable.fox
        art >= 6 && woodblock -> R.drawable.covers_print
        art >= 6 -> R.drawable.covers
        woodblock -> R.drawable.atlas_print
        else -> R.drawable.atlas
    })
    Canvas(modifier) {
        if (size.isEmpty()) return@Canvas
        val cols = if(art>=6) 4 else 3
        val rows = if(art>=6) 4 else 2
        val cell = if(art>=6) art-6 else art
        val w = if (art<0) img.width else img.width/cols-6
        val h = if (art<0) img.height else img.height/rows-6
        val ratio = min(w/size.width,h/size.height)
        val crop = IntSize((size.width*ratio).roundToInt(),(size.height*ratio).roundToInt())
        // Keep the focal point in frame, even in the wide journey banners.
        val focusY = if(art>=6) when(art) {
            6 -> .56f
            8 -> .57f
            10 -> .4f
            11 -> .45f
            13 -> .43f
            16 -> .43f
            19 -> .32f
            else -> .5f
        } else if (woodblock) when(art) {
            -1 -> .46f
            0 -> .56f
            1 -> .64f
            2 -> .32f
            3 -> .43f
            5 -> .33f
            else -> .5f
        } else when(art) {
            -1 -> .46f
            0 -> .35f
            2 -> .29f
            3 -> .43f
            5 -> .34f
            else -> .5f
        }
        val top = (h * focusY - crop.height / 2f).roundToInt().coerceIn(0, h - crop.height)
        val start = IntOffset((if(art<0) 0 else cell%cols*img.width/cols+3)+(w-crop.width)/2,
            (if(art<0) 0 else cell/cols*img.height/rows+3)+top)
        drawImage(img,start,crop,IntOffset.Zero,IntSize(size.width.roundToInt(), size.height.roundToInt()),filterQuality=FilterQuality.Medium)
    }
}

@Composable
fun Fireflies(modifier:Modifier) {
    val t by rememberInfiniteTransition(label="Ветер").animateFloat(0f,1f,infiniteRepeatable(tween(16000,easing=LinearEasing)),label="Светлячки")
    Canvas(modifier) {
        repeat(7) { i ->
            val a = (t*2*PI+i).toFloat()
            val x = size.width*((i*0.618f)%1f)+sin(a)*14.dp.toPx()
            val y = size.height*(.44f+(i*.413f)%0.47f)+cos(a*2)*18.dp.toPx()
            val c = Offset(x,y)
            val alpha = (1+sin(a*3))*.25f
            drawCircle(gold.copy(alpha*.12f),3.dp.toPx(),c)
            drawCircle(gold.copy(alpha),1.dp.toPx(),c)
        }
    }
}
