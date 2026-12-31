package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.PinSkin
import com.example.game.RotationPattern
import com.example.game.StageGenerator
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.LocalOrbitPalette
import com.example.ui.theme.OrbitPalette
import com.example.ui.theme.OrbitPalettes

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOrbitPalette.current
    val context = LocalContext.current

    var showThemeDialog by remember { mutableStateOf(false) }
    var showStageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = (nanos - lastNanos) / 1_000_000_000f
                    viewModel.stepFrame(dt)
                }
                lastNanos = nanos
            }
        }
    }

    BackHandler(enabled = state.phase != GamePhase.HOME) {
        viewModel.goHome()
    }

    val boardCd = stringResource(R.string.cd_game_board)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .testTag("game_board_touch_area")
                        .semantics { contentDescription = boardCd }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { viewModel.onBoardTap() }
                        )
                ) {
                    OrbitPinCanvas(state = state, wheelCenterYFraction = 0.42f)
                }

                Column(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxHeight()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TopUtilityBar(
                        state = state,
                        palette = palette,
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onOpenThemes = { showThemeDialog = true },
                        onOpenStages = { showStageDialog = true },
                        onRestart = viewModel::restartCurrentStage,
                        onHome = viewModel::goHome,
                    )

                    SideAndOverlayContent(
                        state = state,
                        palette = palette,
                        onPlay = viewModel::startFromHome,
                        onRetry = viewModel::retryStage,
                        onNextStage = viewModel::nextStage,
                        onHome = viewModel::goHome,
                        onSelectSkin = viewModel::selectSkin,
                        onSelectTheme = viewModel::selectTheme,
                        onOpenStages = { showStageDialog = true },
                        onShare = { shareScore(context, state) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("game_board_touch_area")
                    .semantics { contentDescription = boardCd }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewModel.onBoardTap() }
                    )
            ) {
                OrbitPinCanvas(
                    state = state,
                    wheelCenterYFraction = if (state.phase == GamePhase.HOME) 0.30f else 0.36f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TopUtilityBar(
                    state = state,
                    palette = palette,
                    onToggleSound = viewModel::toggleSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onOpenThemes = { showThemeDialog = true },
                    onOpenStages = { showStageDialog = true },
                    onRestart = viewModel::restartCurrentStage,
                    onHome = viewModel::goHome,
                )

                if (state.phase == GamePhase.PLAYING) {
                    BottomPlayHud(state = state, palette = palette)
                }

                if (state.phase == GamePhase.HOME) {
                    HomeOverlay(
                        state = state,
                        palette = palette,
                        onPlay = viewModel::startFromHome,
                        onSelectSkin = viewModel::selectSkin,
                        onSelectTheme = viewModel::selectTheme,
                        onOpenStages = { showStageDialog = true },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = state.phase == GamePhase.STAGE_CLEAR,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f)
                ) {
                    StageClearCard(
                        state = state,
                        palette = palette,
                        onNextStage = viewModel::nextStage,
                    )
                }

                AnimatedVisibility(
                    visible = state.phase == GamePhase.GAME_OVER,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f)
                ) {
                    GameOverCard(
                        state = state,
                        palette = palette,
                        onRetry = viewModel::retryStage,
                        onShare = { shareScore(context, state) },
                        onHome = viewModel::goHome,
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            palette = palette,
            selectedTheme = state.selectedTheme,
            onSelectTheme = { theme ->
                viewModel.selectTheme(theme)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showStageDialog) {
        StagePickerDialog(
            palette = palette,
            highestStage = state.highestStage,
            currentStage = state.stage,
            onSelectStage = { stageNum ->
                showStageDialog = false
                viewModel.startStage(stageNum)
            },
            onDismiss = { showStageDialog = false }
        )
    }
}

@Composable
private fun SideAndOverlayContent(
    state: GameUiState,
    palette: OrbitPalette,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onNextStage: () -> Unit,
    onHome: () -> Unit,
    onSelectSkin: (PinSkin) -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onOpenStages: () -> Unit,
    onShare: () -> Unit,
) {
    when (state.phase) {
        GamePhase.HOME -> HomeOverlay(
            state = state,
            palette = palette,
            onPlay = onPlay,
            onSelectSkin = onSelectSkin,
            onSelectTheme = onSelectTheme,
            onOpenStages = onOpenStages
        )
        GamePhase.PLAYING -> PlayingStatsCard(state = state, palette = palette)
        GamePhase.STAGE_CLEAR -> StageClearCard(state = state, palette = palette, onNextStage = onNextStage)
        GamePhase.GAME_OVER -> GameOverCard(
            state = state,
            palette = palette,
            onRetry = onRetry,
            onShare = onShare,
            onHome = onHome
        )
    }
}

@Composable
private fun TopUtilityBar(
    state: GameUiState,
    palette: OrbitPalette,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenStages: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.STAGE_CLEAR) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.wheelCore,
                    contentColor = palette.wheelText,
                    modifier = Modifier
                        .testTag("stage_pill_button")
                        .clickable(role = Role.Button, onClick = onOpenStages)
                ) {
                    Text(
                        text = stringResource(R.string.label_stage, state.stage),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }

                PatternBadge(pattern = state.pattern, palette = palette)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                    Text(
                        text = "${stringResource(R.string.label_best)} ${state.bestScore}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onBackground
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.phase == GamePhase.PLAYING) {
                IconButton(
                    onClick = onOpenThemes,
                    modifier = Modifier.testTag("open_themes_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.cd_theme_picker),
                        tint = palette.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onRestart,
                    modifier = Modifier.testTag("restart_stage_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_restart),
                        tint = palette.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("home_nav_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        tint = palette.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleHaptics,
                modifier = Modifier.testTag("toggle_haptics_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = stringResource(
                        if (state.hapticsEnabled) R.string.cd_haptics_on else R.string.cd_haptics_off
                    ),
                    tint = if (state.hapticsEnabled) palette.secondary else palette.onBackgroundMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("toggle_sound_button")
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(
                        if (state.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                    ),
                    tint = if (state.soundEnabled) palette.primary else palette.onBackgroundMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PatternBadge(pattern: RotationPattern, palette: OrbitPalette) {
    val labelRes = when (pattern) {
        RotationPattern.STEADY -> R.string.pattern_steady
        RotationPattern.PULSE -> R.string.pattern_pulse
        RotationPattern.REVERSE -> R.string.pattern_reverse
        RotationPattern.STUTTER -> R.string.pattern_stutter
        RotationPattern.SWING -> R.string.pattern_swing
        RotationPattern.BURST -> R.string.pattern_burst
    }
    val bgColor = when (pattern) {
        RotationPattern.STEADY -> palette.surface
        RotationPattern.PULSE, RotationPattern.STUTTER -> palette.primaryContainer
        RotationPattern.REVERSE, RotationPattern.SWING, RotationPattern.BURST -> palette.secondaryContainer
    }
    val fgColor = when (pattern) {
        RotationPattern.STEADY -> palette.onBackgroundMuted
        RotationPattern.PULSE, RotationPattern.STUTTER -> palette.onPrimaryContainer
        RotationPattern.REVERSE, RotationPattern.SWING, RotationPattern.BURST -> palette.onSecondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = fgColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun BottomPlayHud(state: GameUiState, palette: OrbitPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = stringResource(R.string.label_score),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onBackgroundMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = state.score.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.onBackground
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.currentCombo >= 2) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.secondary,
                    contentColor = palette.onSecondary
                ) {
                    Text(
                        text = stringResource(R.string.label_combo, state.currentCombo),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.label_tap_to_shoot),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onBackgroundMuted
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.primaryContainer,
            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = stringResource(R.string.label_left),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onPrimaryContainer,
                    fontSize = 10.sp
                )
                Text(
                    text = state.pinsRemaining.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primary
                )
            }
        }
    }
}

@Composable
private fun PlayingStatsCard(state: GameUiState, palette: OrbitPalette) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatBlock(
                label = stringResource(R.string.label_score),
                value = state.score.toString(),
                accent = palette.onBackground,
                labelColor = palette.onBackgroundMuted
            )
            StatBlock(
                label = stringResource(R.string.label_left),
                value = state.pinsRemaining.toString(),
                accent = palette.primary,
                labelColor = palette.onBackgroundMuted
            )
            if (state.currentCombo >= 2) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.secondary,
                    contentColor = palette.onSecondary
                ) {
                    Text(
                        text = stringResource(R.string.label_combo, state.currentCombo),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeOverlay(
    state: GameUiState,
    palette: OrbitPalette,
    onPlay: () -> Unit,
    onSelectSkin: (PinSkin) -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onOpenStages: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bold typographic viral wordmark
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = palette.onBackground, fontWeight = FontWeight.ExtraBold)) {
                        append(stringResource(R.string.title_orbit))
                    }
                    append(" ")
                    withStyle(SpanStyle(color = palette.primary, fontWeight = FontWeight.ExtraBold)) {
                        append(stringResource(R.string.title_pin))
                    }
                    withStyle(SpanStyle(color = palette.secondary, fontWeight = FontWeight.ExtraBold)) {
                        append(".")
                    }
                },
                style = MaterialTheme.typography.displayLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.labelMedium,
                color = palette.onBackgroundMuted,
                letterSpacing = 2.sp
            )
        }

        // Full-screen Theme Swatch Bar (6 vibrant colors: White, Pink, Black, Blue, Yellow, Red)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_select_theme),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onBackgroundMuted
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrbitPalettes.all.forEach { option ->
                        ThemeSwatchDot(
                            option = option,
                            activePalette = palette,
                            selected = state.selectedTheme == option.id,
                            onClick = { onSelectTheme(option.id) }
                        )
                    }
                }
            }
        }

        // Pin style + Stage picker row
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_select_style),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onBackgroundMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.secondaryContainer,
                        modifier = Modifier
                            .testTag("home_stages_button")
                            .clickable(role = Role.Button, onClick = onOpenStages)
                    ) {
                        Text(
                            text = stringResource(R.string.label_stages_progress, state.highestStage),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkinChip(
                        skin = PinSkin.CLASSIC,
                        palette = palette,
                        label = stringResource(R.string.label_skin_classic),
                        primaryDot = palette.starterPin,
                        secondaryDot = palette.primary,
                        selected = state.selectedSkin == PinSkin.CLASSIC,
                        unlocked = state.highestStage >= PinSkin.CLASSIC.unlockStage,
                        onClick = { onSelectSkin(PinSkin.CLASSIC) }
                    )
                    SkinChip(
                        skin = PinSkin.BLAZE,
                        palette = palette,
                        label = stringResource(R.string.label_skin_blaze),
                        primaryDot = palette.primary,
                        secondaryDot = palette.primary,
                        selected = state.selectedSkin == PinSkin.BLAZE,
                        unlocked = state.highestStage >= PinSkin.BLAZE.unlockStage,
                        onClick = { onSelectSkin(PinSkin.BLAZE) }
                    )
                    SkinChip(
                        skin = PinSkin.PULSE,
                        palette = palette,
                        label = stringResource(R.string.label_skin_pulse),
                        primaryDot = palette.secondary,
                        secondaryDot = palette.primary,
                        selected = state.selectedSkin == PinSkin.PULSE,
                        unlocked = state.highestStage >= PinSkin.PULSE.unlockStage,
                        onClick = { onSelectSkin(PinSkin.PULSE) }
                    )
                }
            }
        }

        // Bold primary PLAY button
        Button(
            onClick = onPlay,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(58.dp)
                .testTag("play_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_play),
                style = MaterialTheme.typography.titleMedium,
                letterSpacing = 2.sp,
                fontSize = 18.sp
            )
        }
    }
}

@Composable
private fun ThemeSwatchDot(
    option: OrbitPalette,
    activePalette: OrbitPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(themeNameRes(option.id))
    val cd = stringResource(R.string.cd_theme_swatch, name)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .testTag("theme_swatch_${option.id.id}")
            .semantics { contentDescription = cd }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (selected) 36.dp else 30.dp)
                .clip(CircleShape)
                .background(option.swatchFill)
                .border(
                    width = if (selected) 3.dp else 1.5.dp,
                    color = if (selected) activePalette.onBackground else activePalette.outline,
                    shape = CircleShape
                )
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (option.isLightBg) Color(0xFF0E0E10) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(option.swatchAccent)
                )
            }
        }
    }
}

@Composable
private fun SkinChip(
    skin: PinSkin,
    palette: OrbitPalette,
    label: String,
    primaryDot: Color,
    secondaryDot: Color,
    selected: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> palette.wheelCore
        unlocked -> palette.surfaceElevated
        else -> palette.surface
    }
    val border = when {
        selected -> BorderStroke(2.dp, palette.primary)
        unlocked -> BorderStroke(1.dp, palette.outline)
        else -> BorderStroke(1.dp, palette.outline.copy(alpha = 0.5f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = border,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("skin_chip_${skin.id}")
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (unlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(primaryDot)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(secondaryDot)
                            .border(1.5.dp, bg, CircleShape)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) palette.wheelText else palette.onBackground
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.onBackgroundMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.label_locked_stage, skin.unlockStage),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onBackgroundMuted
                )
            }
        }
    }
}

@Composable
private fun ThemePickerDialog(
    palette: OrbitPalette,
    selectedTheme: AppThemeId,
    onSelectTheme: (AppThemeId) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.modalBg,
            contentColor = palette.modalOnBg,
            border = BorderStroke(2.dp, palette.modalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_select_theme),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.modalOnBg
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    items(OrbitPalettes.all) { option ->
                        val isSelected = option.id == selectedTheme
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = option.swatchFill,
                            border = BorderStroke(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) option.swatchAccent else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .height(68.dp)
                                .testTag("dialog_theme_${option.id.id}")
                                .clickable { onSelectTheme(option.id) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(themeNameRes(option.id)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (option.isLightBg) Color(0xFF16140A) else Color.White
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_theme_dialog_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = palette.modalBorder,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun StagePickerDialog(
    palette: OrbitPalette,
    highestStage: Int,
    currentStage: Int,
    onSelectStage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val stages = remember { (1..StageGenerator.HANDCRAFTED_STAGE_COUNT).toList() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.modalBg,
            contentColor = palette.modalOnBg,
            border = BorderStroke(2.dp, palette.modalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_select_stage),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.modalOnBg
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                ) {
                    items(stages) { stageNum ->
                        val unlocked = stageNum <= highestStage
                        val isCurrent = stageNum == currentStage
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCurrent -> palette.primary
                                unlocked -> Color.White.copy(alpha = 0.14f)
                                else -> Color.White.copy(alpha = 0.05f)
                            },
                            border = if (isCurrent) {
                                BorderStroke(2.dp, palette.secondary)
                            } else null,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .testTag("stage_tile_$stageNum")
                                .clickable(enabled = unlocked) { onSelectStage(stageNum) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (unlocked) {
                                    Text(
                                        text = stageNum.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCurrent) palette.onPrimary else Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_stage_dialog_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = palette.modalBorder,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun StageClearCard(
    state: GameUiState,
    palette: OrbitPalette,
    onNextStage: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(2.dp, palette.wheelCore),
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.secondaryContainer
            ) {
                Text(
                    text = stringResource(R.string.label_stage, state.stage),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = stringResource(R.string.label_stage_cleared),
                style = MaterialTheme.typography.displayMedium,
                color = palette.onBackground
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatBlock(
                    label = stringResource(R.string.label_score),
                    value = state.score.toString(),
                    accent = palette.primary,
                    labelColor = palette.onBackgroundMuted
                )
                StatBlock(
                    label = stringResource(R.string.label_best),
                    value = state.bestScore.toString(),
                    accent = palette.onBackground,
                    labelColor = palette.onBackgroundMuted
                )
            }

            Button(
                onClick = onNextStage,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("next_stage_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_next_stage),
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun GameOverCard(
    state: GameUiState,
    palette: OrbitPalette,
    onRetry: () -> Unit,
    onShare: () -> Unit,
    onHome: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.modalBg,
        contentColor = palette.modalOnBg,
        border = BorderStroke(2.dp, palette.modalBorder),
        shadowElevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.lastRunNewBest) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.secondary,
                    contentColor = palette.onSecondary
                ) {
                    Text(
                        text = stringResource(R.string.label_new_best),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.label_game_over),
                style = MaterialTheme.typography.displayMedium,
                color = palette.modalOnBg
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatBlock(
                    label = stringResource(R.string.label_stage_upper),
                    value = state.stage.toString(),
                    accent = palette.secondary,
                    labelColor = Color.White.copy(alpha = 0.65f)
                )
                StatBlock(
                    label = stringResource(R.string.label_score),
                    value = state.score.toString(),
                    accent = palette.primary,
                    labelColor = Color.White.copy(alpha = 0.65f)
                )
                StatBlock(
                    label = stringResource(R.string.label_best),
                    value = state.bestScore.toString(),
                    accent = Color.White,
                    labelColor = Color.White.copy(alpha = 0.65f)
                )
            }

            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 15.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, palette.modalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.modalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_share),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                OutlinedButton(
                    onClick = onHome,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("game_over_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_home),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBlock(
    label: String,
    value: String,
    accent: Color,
    labelColor: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            fontSize = 11.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun themeNameRes(id: AppThemeId): Int = when (id) {
    AppThemeId.WHITE -> R.string.theme_white
    AppThemeId.PINK -> R.string.theme_pink
    AppThemeId.BLACK -> R.string.theme_black
    AppThemeId.BLUE -> R.string.theme_blue
    AppThemeId.YELLOW -> R.string.theme_yellow
    AppThemeId.RED -> R.string.theme_red
}

private fun shareScore(context: Context, state: GameUiState) {
    val msg = context.getString(
        R.string.share_message,
        state.stage,
        state.score,
        state.bestCombo.coerceAtLeast(1)
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
    }
    val chooser = Intent.createChooser(intent, context.getString(R.string.share_chooser_title))
    context.startActivity(chooser)
}
