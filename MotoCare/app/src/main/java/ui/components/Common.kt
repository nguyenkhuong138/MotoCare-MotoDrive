package com.example.motocare.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motocare.R
import com.example.motocare.ui.theme.*

// ===================== Icon =====================

@Composable
fun Ic(@DrawableRes id: Int, tint: Color = Ink, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Icon(painter = painterResource(id), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** Icon nằm trong hình tròn có nền màu */
@Composable
fun IconCircle(
    @DrawableRes id: Int,
    bg: Color,
    tint: Color,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) { Ic(id, tint, iconSize) }
}

/** Icon nằm trong ô vuông bo góc */
@Composable
fun IconBox(@DrawableRes id: Int, bg: Color, tint: Color, size: Dp = 40.dp, iconSize: Dp = 20.dp, radius: Dp = 12.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg),
        contentAlignment = Alignment.Center
    ) { Ic(id, tint, iconSize) }
}

// ===================== Khung màn hình =====================

/** Khung chung của một màn hình */
@Composable
fun Page(bg: Color = Bg, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(bg), content = content)
}

/** Thanh tiêu đề có nút quay lại */
@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(White)
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Bg).clickable { onBack() },
            contentAlignment = Alignment.Center
        ) { Ic(R.drawable.ic_back, size = 22.dp) }
        Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Vùng nút cố định ở dưới cùng màn hình */
@Composable
fun BottomBar(showLine: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column {
        if (showLine) HorizontalDivider(color = Line)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(White)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

// ===================== Nút =====================

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Brand,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = White,
            disabledContainerColor = Line,
            disabledContentColor = Ink3
        )
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = Ink,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = White,
            contentColor = textColor,
            disabledContentColor = Ink3
        )
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun SmallButton(text: String, onClick: () -> Unit, bg: Color = Brand, fg: Color = White) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(bg).clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

// ===================== Thẻ, nhãn =====================

@Composable
fun MotoCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    spacing: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

@Composable
fun Pill(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Chip chọn / bỏ chọn */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, dark: Boolean = false) {
    val bg = when {
        selected && dark -> Ink
        selected -> BrandSoft
        else -> White
    }
    val fg = when {
        selected && dark -> White
        selected -> Brand
        else -> Ink2
    }
    val border = if (selected && !dark) Brand else if (selected) Ink else Line
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = fg, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

/** Ảnh đại diện bằng chữ cái đầu */
@Composable
fun Avatar(initials: String, size: Dp = 48.dp, colorIndex: Int = 0) {
    val (bg, fg) = avatarColors(colorIndex)
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(initials, color = fg, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
    }
}

fun avatarColors(index: Int): Pair<Color, Color> = when (index % 3) {
    0 -> BlueSoft to Blue
    1 -> GreenSoft to Green
    else -> BrandSoft to Brand
}

/** Hàng sao. Nếu có onRate thì bấm để chấm điểm */
@Composable
fun Stars(value: Int, size: Dp = 16.dp, gap: Dp = 3.dp, onRate: ((Int) -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        for (i in 1..5) {
            Ic(
                R.drawable.ic_star_fill,
                tint = if (i <= value) Yellow else Line,
                size = size,
                modifier = if (onRate != null) Modifier.clickable { onRate(i) } else Modifier
            )
        }
    }
}

@Composable
fun RatingText(rating: Double, reviews: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Ic(R.drawable.ic_star_fill, Yellow, 14.dp)
        Text(rating.toString(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        if (reviews != null) Text("($reviews)", fontSize = 13.sp, color = Ink3)
    }
}

/** Ô ghi chú màu */
@Composable
fun NoteBox(text: String, @DrawableRes icon: Int = R.drawable.ic_shield, bg: Color = BlueSoft, fg: Color = Blue) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Ic(icon, fg, 18.dp)
        Text(text, color = fg, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (action != null) {
            Text(action, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Brand, modifier = Modifier.clickable { onAction() })
        }
    }
}

/** Một dòng "tên – giá trị" */
@Composable
fun KeyValue(
    key: String,
    value: String,
    big: Boolean = false,
    valueColor: Color = Ink
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            key,
            fontSize = if (big) 16.sp else 14.sp,
            fontWeight = if (big) FontWeight.Bold else FontWeight.Normal,
            color = if (big) Ink else Ink2,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            fontSize = if (big) 22.sp else 14.sp,
            fontWeight = if (big) FontWeight.Bold else FontWeight.SemiBold,
            color = if (big) Brand else valueColor
        )
    }
}

/** Ô nhập liệu có nhãn ở trên */
@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink2)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Ink3) },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand,
    unfocusedBorderColor = Line,
    cursorColor = Brand,
    focusedContainerColor = White,
    unfocusedContainerColor = White
)

/** Dòng menu trong màn Tài khoản, Hỗ trợ */
@Composable
fun MenuRow(@DrawableRes icon: Int, title: String, value: String? = null, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBox(icon, if (danger) RedSoft else Bg, if (danger) Red else Ink2, size = 36.dp, iconSize = 18.dp, radius = 10.dp)
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (danger) Red else Ink, modifier = Modifier.weight(1f))
        if (value != null) Text(value, fontSize = 13.sp, color = Ink3)
        if (!danger) Ic(R.drawable.ic_chevron_right, Ink3, 18.dp)
    }
}

// ===================== Bản đồ giả lập =====================

enum class MapMode { PICK, NEARBY, SEARCH, TRACK }

/**
 * Bản đồ vẽ bằng Canvas để chạy được ngay, không cần API key.
 * Sau này có thể thay bằng Google Maps (thư viện maps-compose).
 */
@Composable
fun FakeMap(modifier: Modifier = Modifier, mode: MapMode = MapMode.PICK) {
    BoxWithConstraints(modifier.clip(RoundedCornerShape(0.dp))) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.matchParentSize()) {
            val cw = size.width
            val ch = size.height
            drawRect(MapBg)
            drawRoundRect(MapBlock, Offset(cw * .05f, ch * .08f), Size(cw * .28f, ch * .22f), CornerRadius(18f))
            drawRoundRect(MapBlock, Offset(cw * .55f, ch * .05f), Size(cw * .35f, ch * .18f), CornerRadius(18f))
            drawRoundRect(MapPark, Offset(cw * .08f, ch * .55f), Size(cw * .25f, ch * .25f), CornerRadius(18f))
            drawRoundRect(MapBlock, Offset(cw * .62f, ch * .48f), Size(cw * .30f, ch * .20f), CornerRadius(18f))
            val river = Path().apply {
                moveTo(cw * .75f, ch + 40f)
                cubicTo(cw * .70f, ch * .6f, cw * .95f, ch * .4f, cw + 40f, ch * .35f)
            }
            drawPath(river, MapRiver, style = Stroke(width = 60f))
            drawLine(White, Offset(-20f, ch * .40f), Offset(cw + 20f, ch * .36f), strokeWidth = 36f)
            drawLine(White, Offset(cw * .42f, -20f), Offset(cw * .48f, ch + 20f), strokeWidth = 30f)
            drawLine(White, Offset(cw * .20f, -20f), Offset(cw * .12f, ch + 20f), strokeWidth = 18f)
            val road = Path().apply {
                moveTo(-20f, ch * .85f)
                cubicTo(cw * .3f, ch * .78f, cw * .6f, ch * .92f, cw + 20f, ch * .80f)
            }
            drawPath(road, White, style = Stroke(width = 22f))

            if (mode == MapMode.SEARCH) {
                val c = Offset(cw * .5f, ch * .42f)
                drawCircle(Brand.copy(alpha = .06f), radius = cw * .42f, center = c)
                drawCircle(Brand.copy(alpha = .10f), radius = cw * .30f, center = c)
                drawCircle(Brand.copy(alpha = .16f), radius = cw * .18f, center = c)
            }
            if (mode == MapMode.TRACK) {
                val route = Path().apply {
                    moveTo(cw * .77f, ch * .25f)
                    cubicTo(cw * .70f, ch * .40f, cw * .50f, ch * .38f, cw * .48f, ch * .50f)
                    cubicTo(cw * .45f, ch * .62f, cw * .30f, ch * .60f, cw * .28f, ch * .68f)
                }
                drawPath(
                    route, Brand,
                    style = Stroke(width = 12f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 26f)))
                )
            }
        }

        when (mode) {
            MapMode.PICK -> CustomerPin(Modifier.offset(x = w * .5f - 22.dp, y = h * .5f - 52.dp))
            MapMode.NEARBY -> {
                MeDot(Modifier.offset(x = w * .5f - 14.dp, y = h * .45f - 14.dp))
                listOf(.22f to .25f, .72f to .60f, .63f to .18f, .15f to .72f).forEach { (fx, fy) ->
                    SmallTechPin(Modifier.offset(x = w * fx - 15.dp, y = h * fy - 15.dp))
                }
            }
            MapMode.SEARCH -> {
                listOf(.18f to .26f, .78f to .30f, .65f to .55f, .28f to .58f, .82f to .14f).forEach { (fx, fy) ->
                    SmallTechPin(Modifier.offset(x = w * fx - 15.dp, y = h * fy - 15.dp))
                }
                CustomerPin(Modifier.offset(x = w * .5f - 22.dp, y = h * .42f - 52.dp))
            }
            MapMode.TRACK -> {
                TechPin(Modifier.offset(x = w * .77f - 23.dp, y = h * .25f - 23.dp))
                CustomerPin(Modifier.offset(x = w * .28f - 22.dp, y = h * .68f - 52.dp))
            }
        }
    }
}

/** Ghim vị trí xe của khách */
@Composable
fun CustomerPin(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(44.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Brand)
                .border(4.dp, White, CircleShape),
            contentAlignment = Alignment.Center
        ) { Ic(R.drawable.ic_pin, White, 20.dp) }
        Box(Modifier.width(4.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(Brand))
    }
}

@Composable
fun TechPin(modifier: Modifier = Modifier) {
    Box(
        modifier.size(46.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(White),
        contentAlignment = Alignment.Center
    ) {
        IconCircle(R.drawable.ic_moto, Ink, White, size = 36.dp, iconSize = 20.dp)
    }
}

@Composable
fun SmallTechPin(modifier: Modifier = Modifier) {
    Box(
        modifier.size(30.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(White),
        contentAlignment = Alignment.Center
    ) { Ic(R.drawable.ic_wrench, Brand, 16.dp) }
}

@Composable
fun MeDot(modifier: Modifier = Modifier) {
    Box(modifier.size(28.dp).clip(CircleShape).background(Blue.copy(alpha = .2f)), contentAlignment = Alignment.Center) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(Blue).border(3.dp, White, CircleShape))
    }
}

// ===================== Tiện ích =====================

fun toast(context: Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

/** Mở màn hình gọi điện (không cần xin quyền CALL_PHONE) */
fun dial(context: Context, phone: String) {
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
}

/** Mở Zalo theo số điện thoại */
fun openZalo(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/$phone")))
    } catch (e: Exception) {
        toast(context, "Không mở được Zalo")
    }
}
