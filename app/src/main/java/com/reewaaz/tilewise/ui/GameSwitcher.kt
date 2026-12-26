package com.reewaaz.tilewise.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tilewise.core.GameMode
import com.reewaaz.tilewise.core.MiniGame

/** Overlay for jumping between Word Guess (three lengths) and the five extra puzzles. */
@Composable
fun GameSwitcherOverlay(state: TilewiseState) {
    val colors = LocalTileColors.current
    ModalOverlay(onDismiss = { state.dismissGameSwitcher() }) {
        SectionLabel(text = "Game switcher", color = colors.brandText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pick your next puzzle",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            color = colors.ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Three lengths of Word Guess, plus five different ways to play with words.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(14.dp))

        SectionLabel(text = "Word Guess")
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GameMode.entries.forEach { mode ->
                val palette = colors.mode(mode)
                val active = state.currentMode == mode && state.screen == AppScreen.GAME
                val shape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp)
                        .clip(shape)
                        .background(palette.accentSoft)
                        .border(if (active) 2.dp else 1.dp, if (active) palette.accent else colors.border.copy(alpha = 0.7f), shape)
                        .clickable(role = Role.Button) { state.goToWordGuess(mode) }
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "${mode.length}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 24.sp),
                        color = palette.accentText,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                        color = colors.ink,
                        maxLines = 1,
                    )
                    Text(
                        text = if (active) "playing" else "letters",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.5.sp, letterSpacing = 0.3.sp),
                        color = if (active) palette.accentText else colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel(text = "More puzzles")
        Spacer(Modifier.height(7.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniGame.entries.forEach { game ->
                val palette = colors.mode(game.accentMode)
                val active = state.screen == AppScreen.MINIGAME && state.activeMiniGame == game
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(19.dp),
                    borderColor = if (active) palette.accent.copy(alpha = 0.55f) else colors.border,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { state.switchToMini(game) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = miniGameIcon(game),
                                contentDescription = null,
                                tint = palette.accentText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp),
                                color = colors.ink,
                                maxLines = 1,
                            )
                            Text(
                                text = game.tagline,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = colors.inkMuted,
                                maxLines = 1,
                            )
                        }
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "PLAYING",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 8.5.sp, letterSpacing = 0.5.sp),
                                    color = palette.accentText,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = colors.inkFaint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Every puzzle works offline, keeps its own board while you hop around, and has a fresh daily challenge.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = colors.inkFaint,
            textAlign = TextAlign.Center,
        )
    }
}
