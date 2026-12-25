package com.reewaaz.tilewise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.BuildConfig
import com.reewaaz.tilewise.core.LetterState
import com.reewaaz.tilewise.data.ThemeMode
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SettingsScreen(state: TilewiseState, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val context = LocalContext.current
    var showReset by remember { mutableStateOf(false) }
    var showLicences by remember { mutableStateOf(false) }
    val dictStats = remember(state) { state.repository.statistics() }
    val version = BuildConfig.VERSION_NAME.substringBefore("-debug")

    BackHandler(enabled = !showReset && !showLicences) { state.goBack() }
    val overlayOpen = showReset || showLicences
    Box(modifier = modifier.fillMaxSize()) {
        AppBackground(
            modifier = if (overlayOpen) Modifier.clearAndSetSemantics {} else Modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                SubScreenTopBar(title = "Settings", onBack = { state.goBack() })
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    SectionLabel(text = "Appearance")
                    Spacer(Modifier.height(6.dp))
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Follow your phone or pick a side. Tilewise remembers your choice.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.inkMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        SegmentedControl(
                            options = ThemeMode.entries,
                            selected = state.themeMode,
                            label = { mode ->
                                when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                }
                            },
                            onSelect = { state.updateThemeMode(it) },
                            modifier = Modifier.fillMaxWidth(),
                            activeContainer = colors.ink,
                            activeContent = colors.backgroundTop,
                            height = 42.dp,
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionLabel(text = "Gameplay & accessibility")
                    Spacer(Modifier.height(6.dp))
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Outlined.Vibration,
                            title = "Haptic feedback",
                            subtitle = "Gentle taps on keys, invalid words and wins",
                            checked = state.hapticsEnabled,
                            onCheckedChange = { state.updateHaptics(it) },
                        )
                        DividerLine()
                        SettingSwitchRow(
                            icon = Icons.Outlined.Visibility,
                            title = "Colour-blind assist",
                            subtitle = "Adds tick, diamond and dash markers to coloured tiles",
                            checked = state.colorBlindAssist,
                            onCheckedChange = { state.updateColorBlindAssist(it) },
                        )
                        if (state.colorBlindAssist) {
                            AssistPreview(modifier = Modifier.padding(bottom = 10.dp))
                        }
                        DividerLine()
                        SettingClickRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            title = "How to play",
                            subtitle = "Tile colours, hints, modes and the daily puzzle",
                            onClick = { state.openHowTo() },
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionLabel(text = "Progress")
                    Spacer(Modifier.height(6.dp))
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SettingClickRow(
                            icon = Icons.Outlined.Refresh,
                            title = "Reset all progress",
                            subtitle = "Stats, badges, dailies and saved boards",
                            tint = colors.error,
                            onClick = { showReset = true },
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionLabel(text = "About")
                    Spacer(Modifier.height(6.dp))
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TilewiseMark(size = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tilewise",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 19.sp),
                                    color = colors.ink,
                                )
                                Text(
                                    text = "A calmer word game · Version $version",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = colors.inkMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Three moods, three word lengths, one offline dictionary. No accounts, no ads, no tracking.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                            color = colors.inkMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DictionaryStat(value = dictStats.totalValid, label = "accepted words", modifier = Modifier.weight(1f))
                            DictionaryStat(value = dictStats.totalAnswers, label = "hidden answers", modifier = Modifier.weight(1f))
                            DictionaryStat(value = dictStats.definitions, label = "definitions", modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SettingClickRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            title = "View source on GitHub",
                            subtitle = "github.com/reewaaz/tilewise",
                            onClick = { openUrl(context, REPO_URL) },
                        )
                        DividerLine()
                        SettingClickRow(
                            icon = Icons.Outlined.Share,
                            title = "Share Tilewise",
                            subtitle = "Send the app to a word-loving friend",
                            onClick = {
                                shareText(
                                    context,
                                    "Tilewise — a calmer word game with Easy (4), Medium (5) and Hard (6) words, daily puzzles and a massive offline dictionary. $REPO_URL",
                                    chooserTitle = "Share Tilewise",
                                )
                            },
                        )
                        DividerLine()
                        SettingClickRow(
                            icon = Icons.Outlined.Info,
                            title = "Data & licences",
                            subtitle = "Word lists, WordNet, typefaces and privacy",
                            onClick = { showLicences = true },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Made for word lovers · v$version",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.inkFaint,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (showReset) {
            ResetProgressOverlay(
                onDismiss = { showReset = false },
                onConfirm = {
                    state.resetProgress()
                    showReset = false
                },
            )
        }
        if (showLicences) {
            LicencesOverlay(onDismiss = { showLicences = false })
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalTileColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(icon = icon, tint = colors.inkMuted, container = colors.surfaceMuted)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                color = colors.ink,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.5.sp),
                color = colors.inkMuted,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onBrandAccent,
                checkedTrackColor = colors.brandAccent,
                checkedBorderColor = colors.brandAccent,
                uncheckedThumbColor = colors.inkMuted,
                uncheckedTrackColor = colors.surfaceStrong,
                uncheckedBorderColor = colors.border,
            ),
        )
    }
}

@Composable
private fun SettingClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = LocalTileColors.current.inkMuted,
) {
    val colors = LocalTileColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(icon = icon, tint = tint, container = if (tint == colors.error) colors.errorSoft else colors.surfaceMuted)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                color = if (tint == colors.error) colors.error else colors.ink,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.5.sp),
                color = colors.inkMuted,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.inkFaint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingIcon(icon: ImageVector, tint: Color, container: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DictionaryStat(value: Int, label: String, modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val formatted = NumberFormat.getIntegerInstance(Locale.US).format(value)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceMuted)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
            color = colors.ink,
            maxLines = 1,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.1.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** Small live sample of the shape markers shown when colour-blind assist is on. */
@Composable
private fun AssistPreview(modifier: Modifier = Modifier) {
    val colors = LocalTileColors.current
    val palette = colors.mode(com.reewaaz.tilewise.core.GameMode.EASY)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 50.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val samples = listOf(
            Triple("A", palette.correct, palette.onCorrect) to LetterState.CORRECT,
            Triple("B", palette.present, palette.onPresent) to LetterState.PRESENT,
            Triple("C", palette.absent, palette.onAbsent) to LetterState.ABSENT,
        )
        samples.forEach { (colorsTriple, state) ->
            val (letter, bg, fg) = colorsTriple
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
                    color = fg,
                )
                MiniAssistMarker(
                    state = state,
                    color = fg.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(6.dp),
                )
            }
        }
        Spacer(Modifier.width(2.dp))
        Text(
            text = "right spot · wrong spot · not in word",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = colors.inkMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiniAssistMarker(state: LetterState, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (state) {
            LetterState.CORRECT -> {
                val path = Path().apply {
                    moveTo(w * 0.08f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.84f)
                    lineTo(w * 0.94f, h * 0.18f)
                }
                drawPath(path, color, style = stroke)
            }
            LetterState.PRESENT -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.06f)
                    lineTo(w * 0.94f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.94f)
                    lineTo(w * 0.06f, h * 0.50f)
                    close()
                }
                drawPath(path, color, style = stroke)
            }
            LetterState.ABSENT -> drawLine(
                color = color,
                start = Offset(w * 0.08f, h * 0.50f),
                end = Offset(w * 0.92f, h * 0.50f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Tilewise's five-tile "T" mark, drawn with rounded squares. */
@Composable
fun TilewiseMark(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val colors = LocalTileColors.current
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFFF4EFE5))
            .border(1.dp, colors.border.copy(alpha = 0.9f), shape)
            .semantics { contentDescription = "Tilewise logo" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val unit = this.size.width / 48f
            val tile = 11f * unit
            val gap = 2.5f * unit
            val start = (this.size.width - (3 * tile + 2 * gap)) / 2f
            fun tileAt(col: Int, row: Int, color: Color) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(start + col * (tile + gap), start + row * (tile + gap)),
                    size = Size(tile, tile),
                    cornerRadius = CornerRadius(3.2f * unit, 3.2f * unit),
                )
            }
            tileAt(0, 0, Color(0xFF86B594))
            tileAt(1, 0, Color(0xFFE7BD66))
            tileAt(2, 0, Color(0xFFD66A5C))
            tileAt(1, 1, Color(0xFF2B2E29))
            tileAt(1, 2, Color(0xFF2B2E29))
        }
    }
}
