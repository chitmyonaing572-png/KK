package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Team
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BoysBright
import com.example.ui.theme.BoysPrimary
import com.example.ui.theme.GirlsBright
import com.example.ui.theme.GirlsPrimary
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.viewmodel.BattleUiState
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BattleArenaCanvas(
    uiState: BattleUiState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val shakeX = if (uiState.screenShake > 0.2f) {
        ((Random.nextFloat() - 0.5f) * uiState.screenShake).roundToInt()
    } else 0
    val shakeY = if (uiState.screenShake > 0.2f) {
        ((Random.nextFloat() - 0.5f) * uiState.screenShake).roundToInt()
    } else 0

    val emojiPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 18.sp.toPx() }
        }
    }
    val dmgPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(shakeX, shakeY) }
            .background(ArenaVoid),
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // 1. Pre-bundled Top-Down Battle Arena Art
        Image(
            painter = painterResource(id = R.drawable.img_battle_arena_bg),
            contentDescription = "Battlefield Arena",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmospheric contrast scrim so HUD, troops, and effects pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ArenaVoid.copy(alpha = 0.62f),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to ArenaVoid.copy(alpha = 0.72f),
                    ),
                ),
        )

        // 2. Top Citadel: Girls' Base (မိန်းကလေးစခန်း)
        val girlsHpRatio = (uiState.girlsBaseHp.toFloat() / uiState.baseMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
        BaseFortressNode(
            team = Team.GIRLS,
            drawableRes = R.drawable.img_girls_citadel,
            hpRatio = girlsHpRatio,
            hitFlash = uiState.girlsBaseHitFlash,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = with(density) { (heightPx * 0.11f).toDp() }),
        )

        // 3. Bottom Citadel: Boys' Base (ယောကျားလေးစခန်း)
        val boysHpRatio = (uiState.boysBaseHp.toFloat() / uiState.baseMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
        BaseFortressNode(
            team = Team.BOYS,
            drawableRes = R.drawable.img_boys_fortress,
            hpRatio = boysHpRatio,
            hitFlash = uiState.boysBaseHitFlash,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = with(density) { (heightPx * 0.14f).toDp() }),
        )

        // 4. Real-Time Troops, Projectiles, Shockwaves, Particles & Floating Combat Text
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Shockwave rings
            uiState.shockwaves.forEach { ring ->
                drawCircle(
                    color = ring.color.copy(alpha = ring.alpha * 0.78f),
                    radius = ring.radius * minOf(w, h),
                    center = Offset(ring.x * w, ring.y * h),
                    style = Stroke(width = 6.dp.toPx() * ring.alpha + 2f),
                )
            }

            // Troops
            uiState.troops.forEach { troop ->
                val cx = troop.x * w
                val bob = sin(troop.stridePhase) * 3.dp.toPx()
                val cy = troop.y * h + bob
                val baseRadius = 15.dp.toPx() * troop.type.radiusScale

                // Ground shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(cx - baseRadius * 0.85f, cy + baseRadius * 0.45f),
                    size = Size(baseRadius * 1.7f, baseRadius * 0.7f),
                )

                // Team aura ring
                val auraColor = if (troop.hitFlash > 0.1f) Color.White else troop.team.primaryColor
                drawCircle(
                    color = auraColor.copy(alpha = 0.35f),
                    radius = baseRadius * 1.18f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = if (troop.hitFlash > 0.1f) Color.White else troop.team.primaryColor,
                    radius = baseRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5.dp.toPx()),
                )
                drawCircle(
                    color = ArenaVoid.copy(alpha = 0.86f),
                    radius = baseRadius * 0.92f,
                    center = Offset(cx, cy),
                )

                // Emoji icon centered
                emojiPaint.textSize = (15.sp.toPx() * troop.type.radiusScale).coerceAtLeast(13.sp.toPx())
                val baselineOffset = (emojiPaint.descent() + emojiPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(
                    troop.type.emoji,
                    cx,
                    cy - baselineOffset,
                    emojiPaint,
                )

                // Micro HP Bar above troop
                val hpPct = (troop.hp.toFloat() / troop.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                val barW = baseRadius * 1.9f
                val barH = 4.dp.toPx()
                val barLeft = cx - barW / 2f
                val barTop = cy - baseRadius - 8.dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.7f),
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                drawRoundRect(
                    color = troop.team.glowColor,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barW * hpPct, barH),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }

            // Flying Projectiles
            uiState.projectiles.forEach { proj ->
                val px = proj.x * w
                val py = proj.y * h
                val radius = if (proj.isCannonBall) 6.5.dp.toPx() else 4.dp.toPx()
                drawCircle(
                    color = proj.color.copy(alpha = 0.40f),
                    radius = radius * 1.9f,
                    center = Offset(px, py),
                )
                drawCircle(
                    color = proj.color,
                    radius = radius,
                    center = Offset(px, py),
                )
            }

            // VFX Particles (Gift bursts, battle sparks, victory confetti)
            uiState.particles.forEach { p ->
                val px = p.x * w
                val py = p.y * h
                if (p.symbol != null) {
                    emojiPaint.textSize = (p.radius * 2.6f).coerceIn(14f, 44f)
                    emojiPaint.alpha = (p.alpha * 255).toInt().coerceIn(0, 255)
                    drawContext.canvas.nativeCanvas.drawText(p.symbol, px, py, emojiPaint)
                    emojiPaint.alpha = 255
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = p.alpha),
                        radius = p.radius,
                        center = Offset(px, py),
                    )
                }
            }

            // Floating Damage / Heal Numbers
            uiState.floatingTexts.forEach { ft ->
                dmgPaint.textSize = if (ft.isLarge) 18.sp.toPx() else 13.sp.toPx()
                dmgPaint.color = ft.color.copy(alpha = ft.life.coerceIn(0f, 1f)).toArgb()
                dmgPaint.setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
                drawContext.canvas.nativeCanvas.drawText(
                    ft.text,
                    ft.x * w,
                    ft.y * h,
                    dmgPaint,
                )
            }
        }
    }
}

@Composable
private fun BaseFortressNode(
    team: Team,
    drawableRes: Int,
    hpRatio: Float,
    hitFlash: Float,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (hitFlash > 0.15f) Color.White else team.primaryColor
    val glowColor = if (team == Team.GIRLS) GirlsPrimary else BoysPrimary
    val brightColor = if (team == Team.GIRLS) GirlsBright else BoysBright

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.55f + hitFlash * 0.35f),
                            ArenaVoid.copy(alpha = 0.85f),
                        ),
                    ),
                )
                .border(
                    width = if (hitFlash > 0.15f) 4.dp else 2.5.dp,
                    color = borderColor,
                    shape = CircleShape,
                )
                .padding(5.dp),
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = team.displayNameMm,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .alpha(if (hpRatio <= 0f) 0.45f else 1f),
            )
            if (hpRatio < 0.35f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color.Red.copy(alpha = 0.22f)),
                )
            }
        }

        Text(
            text = if (team == Team.GIRLS) "🌸 ${team.displayNameMm}" else "⚔️ ${team.displayNameMm}",
            color = brightColor,
            fontFamily = MyanmarFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            modifier = Modifier
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ArenaVoid.copy(alpha = 0.82f))
                .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
