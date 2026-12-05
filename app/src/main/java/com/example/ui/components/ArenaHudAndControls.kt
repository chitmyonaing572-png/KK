package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.live.LiveConnectionState
import com.example.model.GiftRuleConfig
import com.example.model.GiftType
import com.example.model.LiveChatMessage
import com.example.model.MyanmarCopyrightFreeTracks
import com.example.model.Team
import com.example.ui.theme.ArenaCardBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BoysBright
import com.example.ui.theme.BoysPrimary
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GirlsBright
import com.example.ui.theme.GirlsPrimary
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald
import com.example.ui.viewmodel.BattleUiState

@Composable
fun TopLiveBattleHud(
    uiState: BattleUiState,
    onToggleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenAudioSheet: () -> Unit,
    onOpenRulesSheet: () -> Unit,
    onOpenStreamSheet: () -> Unit,
    onToggleCleanMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTrack = MyanmarCopyrightFreeTracks[uiState.audioSettings.selectedTrackIndex.coerceIn(0, 4)]

    val (badgeText, badgeColor, handleLabel) = when (val conn = uiState.liveConnectionState) {
        is LiveConnectionState.Connected -> Triple("LIVE", Color(0xFFEF4444), conn.target)
        is LiveConnectionState.Connecting -> Triple("SYNC", RoyalGold, conn.target)
        is LiveConnectionState.Offline -> Triple("OFF", Color(0xFF64748B), uiState.tiktokHandle.ifBlank { "Offline" })
        is LiveConnectionState.Error -> Triple("ERR", Color(0xFFFB7185), "ချိတ်မရပါ")
        LiveConnectionState.Disconnected -> Triple(
            "TT",
            Color(0xFF475569),
            uiState.tiktokHandle.ifBlank { "Live ချိတ်ရန်" },
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        // Row 1: Compact, small LIVE pill on left + Non-overlapping compact action circles on right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Compact Small Live Pill (uses weight(1f, fill = false) so it never overlaps right buttons!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaVoid.copy(alpha = 0.80f))
                    .border(1.dp, ArenaCardBorder, RoundedCornerShape(14.dp))
                    .clickable { onOpenStreamSheet() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("live_status_pill"),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = handleLabel,
                    color = TextPrimary,
                    fontFamily = MyanmarFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 88.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.RemoveRedEye,
                    contentDescription = "Real Viewers",
                    tint = if (uiState.viewerCount > 0) VictoryEmerald else TextSecondary,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = "${uiState.viewerCount}",
                    color = TextSecondary,
                    fontSize = 10.sp,
                )
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Real Likes",
                    tint = GirlsPrimary,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = formatCompactCount(uiState.likeCount),
                    color = GirlsBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Cleanly spaced top-right action buttons (zero overlapping!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                QuickCircleAction(
                    icon = if (uiState.isCameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    contentDescription = "Toggle Camera",
                    tint = if (uiState.isCameraEnabled) GirlsBright else TextPrimary,
                    active = uiState.isCameraEnabled,
                    onClick = onToggleCamera,
                    tag = "camera_toggle_button",
                )
                QuickCircleAction(
                    icon = if (uiState.audioSettings.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "Mute or Unmute Audio",
                    tint = if (uiState.audioSettings.isMuted) Color(0xFFFB7185) else RoyalGold,
                    active = !uiState.audioSettings.isMuted,
                    onClick = onToggleMute,
                    tag = "quick_mute_button",
                )
                if (!uiState.isCleanStreamMode) {
                    QuickCircleAction(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Gift Rules & Settings",
                        tint = BoysBright,
                        active = false,
                        onClick = onOpenRulesSheet,
                        tag = "open_rules_button",
                    )
                }
                QuickCircleAction(
                    icon = if (uiState.isCleanStreamMode) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = "Toggle Clean Stream Overlay",
                    tint = TextPrimary,
                    active = uiState.isCleanStreamMode,
                    onClick = onToggleCleanMode,
                    tag = "clean_mode_toggle_button",
                )
            }
        }

        // Row 2: Compact Girls vs Boys Clash Health & Win Scoreboard
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaVoid.copy(alpha = 0.82f))
                .border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "🌸 မိန်းကလေး (${uiState.girlsWins})",
                        color = GirlsBright,
                        fontFamily = MyanmarFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${uiState.girlsBaseHp}",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { (uiState.girlsBaseHp.toFloat() / uiState.baseMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = GirlsPrimary,
                    trackColor = GirlsPrimary.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ArenaSurfaceElevated)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "R${uiState.roundNumber}",
                    color = RoyalGold,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Text(
                    text = "${uiState.roundSecondsElapsed}s",
                    color = TextSecondary,
                    fontSize = 8.sp,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${uiState.boysBaseHp}",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "(${uiState.boysWins}) ယောကျားလေး ⚔️",
                        color = BoysBright,
                        fontFamily = MyanmarFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { (uiState.boysBaseHp.toFloat() / uiState.baseMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = BoysPrimary,
                    trackColor = BoysPrimary.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }
        }

        // Row 3: Compact Copyright-Free Myanmar Music Pill
        if (!uiState.isCleanStreamMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaVoid.copy(alpha = 0.74f))
                    .border(1.dp, ArenaCardBorder, RoundedCornerShape(12.dp))
                    .clickable { onOpenAudioSheet() }
                    .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("music_pill_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = "Music Track",
                    tint = RoyalGold,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "${activeTrack.index + 1}/5: ${activeTrack.titleMm}",
                    color = TextPrimary,
                    fontFamily = MyanmarFontFamily,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onNextTrack)
                        .testTag("next_track_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Myanmar Track",
                        tint = RoyalGold,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format("%.1fK", count / 1_000f)
        else -> count.toString()
    }
}

@Composable
private fun QuickCircleAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (active) tint.copy(alpha = 0.24f) else ArenaVoid.copy(alpha = 0.80f),
            )
            .border(
                width = 1.dp,
                color = if (active) tint.copy(alpha = 0.78f) else ArenaCardBorder,
                shape = CircleShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
fun LiveChatOverlayFeed(
    messages: List<LiveChatMessage>,
    modifier: Modifier = Modifier,
) {
    if (messages.isEmpty()) return

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        reverseLayout = true,
        modifier = modifier
            .widthIn(max = 178.dp)
            .height(92.dp),
    ) {
        items(messages.reversed(), key = { it.id }) { msg ->
            val badgeColor = msg.team?.primaryColor ?: RoyalGold
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (msg.isGift) badgeColor.copy(alpha = 0.30f) else ArenaVoid.copy(alpha = 0.62f),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${msg.sender}: ",
                    color = badgeColor,
                    fontFamily = MyanmarFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                )
                Text(
                    text = msg.message,
                    color = TextPrimary,
                    fontFamily = MyanmarFontFamily,
                    fontSize = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun BottomGiftControlDeck(
    selectedTeam: Team,
    giftRules: Map<GiftType, GiftRuleConfig>,
    isCleanStreamMode: Boolean,
    onSelectTeam: (Team) -> Unit,
    onTriggerGift: (GiftType, Team) -> Unit,
    onOpenAudioSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isCleanStreamMode) return

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ArenaVoid.copy(alpha = 0.90f),
                        ArenaVoid.copy(alpha = 0.98f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
        ) {
            TeamSelectorPill(
                team = Team.GIRLS,
                selected = selectedTeam == Team.GIRLS,
                onClick = { onSelectTeam(Team.GIRLS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_team_girls"),
            )
            TeamSelectorPill(
                team = Team.BOYS,
                selected = selectedTeam == Team.BOYS,
                onClick = { onSelectTeam(Team.BOYS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_team_boys"),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.dp, RoyalGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenAudioSheet)
                    .testTag("open_audio_mixer_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Audio & Tracks",
                    tint = RoyalGold,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(GiftType.entries) { gift ->
                val rule = giftRules[gift] ?: GiftRuleConfig(gift.defaultTroop, gift.defaultCount)
                GiftLaunchCard(
                    gift = gift,
                    rule = rule,
                    team = selectedTeam,
                    onClick = { onTriggerGift(gift, selectedTeam) },
                )
            }
        }
    }
}

@Composable
private fun TeamSelectorPill(
    team: Team,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) team.primaryColor.copy(alpha = 0.28f) else ArenaSurface.copy(alpha = 0.85f)
    val border = if (selected) team.primaryColor else ArenaCardBorder

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(
            text = if (team == Team.GIRLS) "🌸 မိန်းကလေးစခန်း" else "⚔️ ယောကျားလေးစခန်း",
            color = if (selected) Color.White else TextSecondary,
            fontFamily = MyanmarFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GiftLaunchCard(
    gift: GiftType,
    rule: GiftRuleConfig,
    team: Team,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(80.dp)
            .height(70.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        team.primaryColor.copy(alpha = 0.22f),
                        ArenaSurfaceElevated,
                    ),
                ),
            )
            .border(1.2.dp, gift.accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .testTag("gift_card_${gift.id}"),
    ) {
        Text(text = gift.emoji, fontSize = 22.sp)
        Text(
            text = gift.labelMm,
            color = TextPrimary,
            fontFamily = MyanmarFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${rule.troopType.emoji} x${rule.spawnCount}",
            color = RoyalGold,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
