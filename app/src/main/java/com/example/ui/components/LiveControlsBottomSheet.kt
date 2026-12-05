package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.live.LiveConnectionState
import com.example.model.AudioSettings
import com.example.model.GiftRuleConfig
import com.example.model.GiftType
import com.example.model.MyanmarCopyrightFreeTracks
import com.example.model.TroopType
import com.example.ui.theme.ArenaCardBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BoysPrimary
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GirlsPrimary
import com.example.ui.theme.MyanmarFontFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald
import com.example.ui.viewmodel.BattleUiState
import kotlin.math.roundToInt

enum class SheetTab { AUDIO, GIFTS, STREAM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveControlsBottomSheet(
    uiState: BattleUiState,
    initialTab: SheetTab,
    onDismiss: () -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onTestBurmeseVoice: () -> Unit,
    onUpdateGiftRule: (GiftType, TroopType, Int) -> Unit,
    onResetGiftRules: () -> Unit,
    onUpdateStreamConfig: (String, String, Boolean, Int, Boolean) -> Unit,
    onDisconnectLive: () -> Unit,
    onToggleCleanMode: () -> Unit,
    onResetRound: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.ordinal) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArenaSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ArenaSurface,
                contentColor = RoyalGold,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = RoyalGold,
                    )
                },
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "🎵 သီချင်းနှင့်အသံ",
                            fontFamily = MyanmarFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.testTag("tab_audio"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "🎁 လက်ဆောင်စည်းမျဉ်း",
                            fontFamily = MyanmarFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.testTag("tab_gifts"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = "📡 TikTok Live ချိတ်ရန်",
                            fontFamily = MyanmarFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.testTag("tab_stream"),
                )
            }

            when (selectedTab) {
                0 -> AudioAndMusicTab(
                    audio = uiState.audioSettings,
                    isMyanmarTtsReady = uiState.isMyanmarTtsReady,
                    onUpdateAudio = onUpdateAudio,
                    onTestBurmeseVoice = onTestBurmeseVoice,
                )
                1 -> GiftRulesTab(
                    rules = uiState.giftRules,
                    onUpdateGiftRule = onUpdateGiftRule,
                    onResetGiftRules = onResetGiftRules,
                )
                else -> StreamSetupTab(
                    uiState = uiState,
                    onUpdateStreamConfig = onUpdateStreamConfig,
                    onDisconnectLive = onDisconnectLive,
                    onToggleCleanMode = onToggleCleanMode,
                    onResetRound = {
                        onResetRound()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun AudioAndMusicTab(
    audio: AudioSettings,
    isMyanmarTtsReady: Boolean,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onTestBurmeseVoice: () -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Copyright-Free မြန်မာနောက်ခံသီချင်း (၅ ပုဒ်)",
                        fontFamily = MyanmarFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RoyalGold,
                    )
                    Text(
                        text = "TikTok Live တွင် Copyright မမိစေရန် သီးသန့်ဖန်တီးထားသည်",
                        fontFamily = MyanmarFontFamily,
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                IconButton(
                    onClick = { onUpdateAudio { it.copy(isMuted = !it.isMuted) } },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (audio.isMuted) GirlsPrimary.copy(alpha = 0.25f) else ArenaSurfaceElevated)
                        .testTag("sheet_mute_toggle"),
                ) {
                    Icon(
                        imageVector = if (audio.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Mute all",
                        tint = if (audio.isMuted) GirlsPrimary else RoyalGold,
                    )
                }
            }
        }

        items(MyanmarCopyrightFreeTracks) { track ->
            val selected = track.index == audio.selectedTrackIndex
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) RoyalGold.copy(alpha = 0.14f) else ArenaSurfaceElevated)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) RoyalGold else ArenaCardBorder,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                        onUpdateAudio {
                            if (it.selectedTrackIndex == track.index) {
                                it.copy(isMusicPlaying = !it.isMusicPlaying)
                            } else {
                                it.copy(selectedTrackIndex = track.index, isMusicPlaying = true)
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("track_item_${track.index}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (selected) RoyalGold else ArenaVoid),
                ) {
                    Icon(
                        imageVector = when {
                            selected && audio.isMusicPlaying -> Icons.Rounded.Pause
                            selected -> Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.MusicNote
                        },
                        contentDescription = track.titleEn,
                        tint = if (selected) ArenaVoid else RoyalGold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${track.index + 1}. ${track.titleMm}",
                        fontFamily = MyanmarFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (selected) RoyalGold else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.subtitleMm,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                if (selected && audio.isMusicPlaying) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = VictoryEmerald,
                    )
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ArenaSurfaceElevated)
                    .padding(14.dp),
            ) {
                VolumeSliderRow(
                    label = "🎵 နောက်ခံသီချင်း အသံ (Music)",
                    value = audio.musicVolume,
                    onValueChange = { v -> onUpdateAudio { it.copy(musicVolume = v) } },
                    sliderTag = "music_volume_slider",
                )
                VolumeSliderRow(
                    label = "⚔️ ဂိမ်းတိုက်ပွဲ အသံ (SFX)",
                    value = audio.sfxVolume,
                    onValueChange = { v -> onUpdateAudio { it.copy(sfxVolume = v) } },
                    sliderTag = "sfx_volume_slider",
                )
                VolumeSliderRow(
                    label = "🎙️ မြန်မာအသံ ကြေညာချက် (Voice)",
                    value = audio.voiceVolume,
                    onValueChange = { v -> onUpdateAudio { it.copy(voiceVolume = v) } },
                    sliderTag = "voice_volume_slider",
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isMyanmarTtsReady) {
                            "မြန်မာ TTS Voice: အသင့်ဖြစ်ပါပြီ ✓"
                        } else {
                            "မြန်မာစာသား Ticker + Chime ဖြင့် အလုပ်လုပ်နေသည်"
                        },
                        fontFamily = MyanmarFontFamily,
                        fontSize = 11.sp,
                        color = if (isMyanmarTtsReady) VictoryEmerald else TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = onTestBurmeseVoice,
                        modifier = Modifier.testTag("test_voice_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("အသံစမ်းမည်", fontFamily = MyanmarFontFamily, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    sliderTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                fontFamily = MyanmarFontFamily,
                fontSize = 13.sp,
                color = TextPrimary,
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RoyalGold,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = RoyalGold,
                activeTrackColor = RoyalGold,
                inactiveTrackColor = ArenaCardBorder,
            ),
            modifier = Modifier.testTag(sliderTag),
        )
    }
}

@Composable
private fun GiftRulesTab(
    rules: Map<GiftType, GiftRuleConfig>,
    onUpdateGiftRule: (GiftType, TroopType, Int) -> Unit,
    onResetGiftRules: () -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "လက်ဆောင်ပေးရင် ထွက်လာမည့် တပ်ဖွဲ့များ",
                        fontFamily = MyanmarFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RoyalGold,
                    )
                    Text(
                        text = "Viewer များ Chat တွင် g (မိန်းကလေး) / b (ယောကျားလေး) ရိုက်ပြီး ပန်းပေးနိုင်ပါသည်",
                        fontFamily = MyanmarFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onResetGiftRules,
                    modifier = Modifier.testTag("reset_gift_rules_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("မူလ", fontFamily = MyanmarFontFamily, fontSize = 12.sp)
                }
            }
        }

        items(GiftType.entries) { gift ->
            val current = rules[gift] ?: GiftRuleConfig(gift.defaultTroop, gift.defaultCount)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.dp, gift.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text = gift.emoji, fontSize = 24.sp)
                        Column {
                            Text(
                                text = "${gift.labelMm} (${gift.labelEn})",
                                fontFamily = MyanmarFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${gift.coinCost} Coins • ${current.troopType.labelMm} x${current.spawnCount}",
                                fontFamily = MyanmarFontFamily,
                                fontSize = 11.sp,
                                color = gift.accentColor,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onUpdateGiftRule(gift, current.troopType, (current.spawnCount - 1).coerceAtLeast(1))
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease count", tint = TextPrimary)
                        }
                        Text(
                            text = "x${current.spawnCount}",
                            fontWeight = FontWeight.Bold,
                            color = RoyalGold,
                            fontSize = 14.sp,
                        )
                        IconButton(
                            onClick = {
                                onUpdateGiftRule(gift, current.troopType, (current.spawnCount + 1).coerceAtMost(10))
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase count", tint = TextPrimary)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TroopType.entries) { troop ->
                        val isSelected = troop == current.troopType
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateGiftRule(gift, troop, current.spawnCount) },
                            label = {
                                Text(
                                    text = "${troop.emoji} ${troop.labelMm}",
                                    fontFamily = MyanmarFontFamily,
                                    fontSize = 11.sp,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ArenaVoid,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamSetupTab(
    uiState: BattleUiState,
    onUpdateStreamConfig: (String, String, Boolean, Int, Boolean) -> Unit,
    onDisconnectLive: () -> Unit,
    onToggleCleanMode: () -> Unit,
    onResetRound: () -> Unit,
) {
    var handleInput by remember(uiState.tiktokHandle) { mutableStateOf(uiState.tiktokHandle) }
    var bridgeInput by remember(uiState.bridgeWsUrl) { mutableStateOf(uiState.bridgeWsUrl) }
    var autoDemo by remember(uiState.autoLiveEnabled) { mutableStateOf(uiState.autoLiveEnabled) }
    var maxHpSlider by remember(uiState.baseMaxHp) { mutableIntStateOf(uiState.baseMaxHp) }

    val (statusText, statusColor) = when (val s = uiState.liveConnectionState) {
        is LiveConnectionState.Connected -> "ချိတ်ဆက်ပြီး: ${s.target} (${s.modeLabel}) ✓" to VictoryEmerald
        is LiveConnectionState.Connecting -> "${s.target} သို့ ချိတ်ဆက်နေသည်..." to RoyalGold
        is LiveConnectionState.Offline -> s.reasonMm to TextSecondary
        is LiveConnectionState.Error -> s.reasonMm to DangerCrimson
        LiveConnectionState.Disconnected -> "TikTok Live မချိတ်ဆက်ရသေးပါ (အကောင့်နာမည်ထည့်ပြီး ချိတ်ဆက်ပါ)" to TextMuted
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = "TikTok Live အစစ်နှင့် ချိတ်ဆက်ရန်",
            fontFamily = MyanmarFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = RoyalGold,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(statusColor.copy(alpha = 0.14f))
                .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(10.dp),
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontFamily = MyanmarFontFamily,
                fontSize = 12.sp,
            )
        }

        OutlinedTextField(
            value = handleInput,
            onValueChange = { handleInput = it },
            label = { Text("TikTok @Username (ဥပမာ @chitkoko92338)", fontFamily = MyanmarFontFamily, fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalGold,
                unfocusedBorderColor = ArenaCardBorder,
                focusedLabelColor = RoyalGold,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tiktok_handle_input"),
        )

        OutlinedTextField(
            value = bridgeInput,
            onValueChange = { bridgeInput = it },
            label = { Text("TikFinity / Bridge WS URL (ချန်လှပ်နိုင်သည်)", fontFamily = MyanmarFontFamily, fontSize = 12.sp) },
            placeholder = { Text("ws://192.168.1.10:21213/", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BoysPrimary,
                unfocusedBorderColor = ArenaCardBorder,
                focusedLabelColor = BoysPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bridge_ws_input"),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    onUpdateStreamConfig(handleInput, bridgeInput, autoDemo, maxHpSlider, true)
                },
                colors = ButtonDefaults.buttonColors(containerColor = VictoryEmerald, contentColor = ArenaVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("connect_live_button"),
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Live ချိတ်ဆက်မည်", fontFamily = MyanmarFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            if (uiState.liveConnectionState is LiveConnectionState.Connected ||
                uiState.liveConnectionState is LiveConnectionState.Connecting
            ) {
                OutlinedButton(
                    onClick = onDisconnectLive,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("disconnect_live_button"),
                ) {
                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ဖြုတ်မည်", fontFamily = MyanmarFontFamily, fontSize = 12.sp)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaSurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "စမ်းသပ်မုဒ် (Demo Auto-Gift)",
                    fontFamily = MyanmarFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                )
                Text(
                    text = "ပိတ်ထားပါက TikTok Live Viewer ပန်းပေးမှသာ တပ်ထွက်မည်",
                    fontFamily = MyanmarFontFamily,
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = autoDemo,
                onCheckedChange = {
                    autoDemo = it
                    onUpdateStreamConfig(handleInput, bridgeInput, autoDemo, maxHpSlider, false)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = ArenaVoid, checkedTrackColor = RoyalGold),
                modifier = Modifier.testTag("auto_live_switch"),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaSurfaceElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Clean Stream Overlay Mode",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                )
                Text(
                    text = "Live လွှင့်ရန် အောက်ခြေခလုတ်များကို ဖျောက်ထားမည်",
                    fontFamily = MyanmarFontFamily,
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = uiState.isCleanStreamMode,
                onCheckedChange = { onToggleCleanMode() },
                colors = SwitchDefaults.colors(checkedThumbColor = ArenaVoid, checkedTrackColor = BoysPrimary),
                modifier = Modifier.testTag("clean_mode_switch"),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaSurfaceElevated)
                .padding(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("စခန်း HP အမြင့်ဆုံး (Base Max HP)", fontFamily = MyanmarFontFamily, fontSize = 12.sp)
                Text("$maxHpSlider HP", fontWeight = FontWeight.Bold, color = RoyalGold, fontSize = 12.sp)
            }
            Slider(
                value = maxHpSlider.toFloat(),
                onValueChange = { maxHpSlider = ((it / 500f).roundToInt() * 500).coerceIn(1500, 10000) },
                valueRange = 1500f..10000f,
                colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold),
            )
        }

        OutlinedButton(
            onClick = onResetRound,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("reset_round_button"),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ပွဲသစ် ပြန်စမည်", fontFamily = MyanmarFontFamily)
        }
    }
}
