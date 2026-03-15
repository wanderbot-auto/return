package com.wander.returnapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wander.returnapp.data.model.CompleteLevelResult
import com.wander.returnapp.data.model.LevelConfig
import com.wander.returnapp.data.model.PlayerState
import com.wander.returnapp.data.model.PuzzleSeed
import com.wander.returnapp.domain.GamePolicies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private data class DragState(
    val sourceIndex: Int,
    val tileId: Int,
    val offsetX: Float,
    val offsetY: Float,
)

private const val SwapAnimationDurationMs = 260

private data class LevelArtBundle(
    val sceneImage: ImageBitmap,
    val tiles: List<ImageBitmap>,
)

@Stable
private class PuzzleSessionState(
    initialOrder: List<Int>,
    initialElapsedSec: Int,
    initialHintUsedCount: Int,
) {
    var tileOrder by mutableStateOf(initialOrder)
    var elapsedSec by mutableIntStateOf(initialElapsedSec)
    var hintUsedCount by mutableIntStateOf(initialHintUsedCount)
    var selectedTileId by mutableStateOf<Int?>(null)
    var interactionLocked by mutableStateOf(false)

    fun reset(order: List<Int>) {
        tileOrder = order
        elapsedSec = 0
        hintUsedCount = 0
        selectedTileId = null
        interactionLocked = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    levelId: String,
    playerState: PlayerState,
    viewModel: ReturnViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    val seedState = produceState<PuzzleSeed?>(initialValue = null, key1 = levelId) {
        value = viewModel.getPuzzleSeed(levelId)
    }
    val seed = seedState.value

    if (seed == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFAF4), Color(0xFFF2F7F4)))),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val level = seed.level
    val tileCount = level.rows * level.cols
    val initialOrder = remember(levelId, seed.activeState?.updatedAt) {
        seed.activeState?.tileOrder?.takeIf { it.size == tileCount }
            ?: GamePolicies.createShuffledOrder(tileCount, levelId.hashCode().toLong())
    }
    val sessionState = remember(levelId, seed.activeState?.updatedAt) {
        PuzzleSessionState(
            initialOrder = initialOrder,
            initialElapsedSec = seed.activeState?.elapsedSec ?: 0,
            initialHintUsedCount = seed.activeState?.hintUsedCount ?: 0,
        )
    }
    var hintHighlightIndex by remember { mutableIntStateOf(-1) }
    var result by remember { mutableStateOf<CompleteLevelResult?>(null) }
    var tutorialVisible by remember(levelId, playerState.tutorialCompleted) {
        mutableStateOf(level.levelNumber == 1 && !playerState.tutorialCompleted)
    }
    var swapAnimationJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(levelId, result) {
        if (result != null) return@LaunchedEffect
        while (true) {
            delay(1_000)
            sessionState.elapsedSec += 1
        }
    }

    LaunchedEffect(hintHighlightIndex) {
        if (hintHighlightIndex >= 0) {
            delay(2_200)
            hintHighlightIndex = -1
        }
    }

    DisposableEffect(levelId, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && result == null) {
                coroutineScope.launch {
                    viewModel.saveActivePuzzle(
                        levelId,
                        sessionState.tileOrder,
                        sessionState.elapsedSec,
                        sessionState.hintUsedCount,
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (result == null) {
                coroutineScope.launch {
                    viewModel.saveActivePuzzle(
                        levelId,
                        sessionState.tileOrder,
                        sessionState.elapsedSec,
                        sessionState.hintUsedCount,
                    )
                }
            }
        }
    }

    val artBundleState = produceState<LevelArtBundle?>(initialValue = null, key1 = level.id) {
        value = withContext(Dispatchers.Default) {
            val sceneBitmap = createLevelSceneBitmap("${level.id}:${level.imageAsset}:${level.levelNumber}", 720)
            LevelArtBundle(
                sceneImage = sceneBitmap.asImageBitmap(),
                tiles = sliceBitmap(sceneBitmap, level.rows, level.cols),
            )
        }
    }
    val artBundle = artBundleState.value

    if (artBundle == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFAF4), Color(0xFFF2F7F4)))),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val sceneImage = artBundle.sceneImage
    val tiles = artBundle.tiles

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("第 ${level.levelNumber} 关")
                        Text(
                            level.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "设置")
                    }
                },
            )
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = sceneImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.32f,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFDF7EF).copy(alpha = 0.9f),
                                Color(0xFFF9F6F0).copy(alpha = 0.84f),
                                Color(0xFFF4F7F3).copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GameStatsRow(
                    level = level,
                    sessionState = sessionState,
                    hintCoins = playerState.hintCoins,
                )

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            bitmap = sceneImage,
                            contentDescription = "本关背景图",
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(20.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(level.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${level.rows} × ${level.cols} 难度 · 目标 ${formatSeconds(level.targetTimeSec)} · 宽限 ${formatSeconds(level.graceTimeSec)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "每关使用独立背景图，方便长线扩展时保持关卡辨识度。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            sessionState.reset(GamePolicies.createShuffledOrder(tileCount, System.currentTimeMillis()))
                            coroutineScope.launch {
                                viewModel.saveActivePuzzle(
                                    levelId,
                                    sessionState.tileOrder,
                                    sessionState.elapsedSec,
                                    sessionState.hintUsedCount,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("重新开始")
                    }
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val consumed = viewModel.consumeHintCoin()
                                if (consumed) {
                                    sessionState.hintUsedCount += 1
                                    hintHighlightIndex = sessionState.tileOrder.withIndex()
                                        .firstOrNull { (index, tileId) -> index != tileId }
                                        ?.value ?: -1
                                    if (hintHighlightIndex == -1) {
                                        snackbarHostState.showSnackbar("当前已经接近完成")
                                    }
                                } else {
                                    snackbarHostState.showSnackbar("提示币不足，继续挑战也能通关")
                                }
                            }
                        },
                        enabled = playerState.hintCoins > 0 && result == null,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Help, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("使用提示")
                    }
                }

                Card(
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        PuzzleBoard(
                            level = level,
                            tiles = tiles,
                            sessionState = sessionState,
                            hintHighlightIndex = hintHighlightIndex,
                            onTileTapped = { tappedIndex ->
                                if (sessionState.interactionLocked || result != null) return@PuzzleBoard
                                val tappedTileId = sessionState.tileOrder[tappedIndex]
                                when {
                                    sessionState.selectedTileId == null -> sessionState.selectedTileId = tappedTileId
                                    sessionState.selectedTileId == tappedTileId -> sessionState.selectedTileId = null
                                    else -> {
                                        val selectedTileId = sessionState.selectedTileId
                                        val sourceIndex = sessionState.tileOrder.indexOf(selectedTileId)
                                        if (sourceIndex == -1 || sourceIndex == tappedIndex) {
                                            sessionState.selectedTileId = null
                                            return@PuzzleBoard
                                        }
                                        val nextOrder = swapTiles(sessionState.tileOrder, sourceIndex, tappedIndex)
                                        sessionState.selectedTileId = null
                                        sessionState.tileOrder = nextOrder
                                        sessionState.interactionLocked = true
                                        swapAnimationJob?.cancel()
                                        swapAnimationJob = coroutineScope.launch {
                                            delay(SwapAnimationDurationMs.toLong())
                                            sessionState.interactionLocked = false
                                            if (GamePolicies.isSolved(nextOrder)) {
                                                result = viewModel.completeLevel(
                                                    levelId,
                                                    sessionState.elapsedSec,
                                                    sessionState.hintUsedCount,
                                                )
                                            }
                                        }
                                        if (playerState.vibrationEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            },
                            onTileOrderChanged = { sessionState.tileOrder = it },
                            canInteract = result == null && !sessionState.interactionLocked,
                            vibrationEnabled = playerState.vibrationEnabled,
                            haptics = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onSwapStarted = { nextOrder ->
                                sessionState.selectedTileId = null
                                sessionState.interactionLocked = true
                                swapAnimationJob?.cancel()
                                swapAnimationJob = coroutineScope.launch {
                                    delay(SwapAnimationDurationMs.toLong())
                                    sessionState.interactionLocked = false
                                    if (GamePolicies.isSolved(nextOrder)) {
                                        result = viewModel.completeLevel(
                                            levelId,
                                            sessionState.elapsedSec,
                                            sessionState.hintUsedCount,
                                        )
                                    }
                                }
                            },
                        )
                        Text(
                            text = "支持两种玩法：按住拖到目标图上松手置换，或先点一张再点另一张直接置换。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (tutorialVisible) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("第 1 关引导", style = MaterialTheme.typography.titleLarge)
                            Text("1. 按住任意拼块拖到另一张图上，松手后会交换位置。")
                            Text("2. 也可以先点选第一张，再点选第二张，直接交换两张图。")
                            Text("3. 提示按钮会消耗 1 枚提示币，并高亮某块的正确位置。")
                            Text("4. 不使用提示且在目标时间内完成，可获得 3 星。")
                            Button(
                                onClick = {
                                    tutorialVisible = false
                                    viewModel.setTutorialCompleted(true)
                                },
                            ) {
                                Text("开始拼图")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (result != null) {
        ResultDialog(
            result = result!!,
            elapsedSec = sessionState.elapsedSec,
            onDismiss = onBack,
            onNextLevel = {
                val nextLevelId = result!!.nextLevelId
                if (nextLevelId != null) onOpenLevel(nextLevelId) else onBack()
            },
        )
    }
}

@Composable
private fun PuzzleBoard(
    level: LevelConfig,
    tiles: List<ImageBitmap>,
    sessionState: PuzzleSessionState,
    hintHighlightIndex: Int,
    onTileTapped: (Int) -> Unit,
    onTileOrderChanged: (List<Int>) -> Unit,
    canInteract: Boolean,
    vibrationEnabled: Boolean,
    haptics: () -> Unit,
    onSwapStarted: (List<Int>) -> Unit,
) {
    var dragState by remember { mutableStateOf<DragState?>(null) }
    val tileOrder = sessionState.tileOrder
    val selectedTileId = sessionState.selectedTileId
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val tileCount = level.rows * level.cols
        val cellSize = maxWidth / level.cols
        val cellSizePx = with(LocalDensity.current) { cellSize.toPx() }
        val dragTargetIndex = dragState?.let {
            findSwapTargetIndex(
                dragState = it,
                cellSizePx = cellSizePx,
                rows = level.rows,
                cols = level.cols,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFFF2DFC7)),
        ) {
            for (index in 0 until tileCount) {
                val row = index / level.cols
                val col = index % level.cols
                Box(
                    modifier = Modifier
                        .padding(1.dp)
                        .offset(x = cellSize * col, y = cellSize * row)
                        .size(cellSize)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                dragState?.sourceIndex == index -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                index == hintHighlightIndex -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.36f)
                                index == dragTargetIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                        ),
                )
            }

            tileOrder.forEachIndexed { index, tileId ->
                if (dragState?.sourceIndex == index) return@forEachIndexed
                key(tileId) {
                    val animatedOffsetX by animateDpAsState(
                        targetValue = cellSize * (index % level.cols),
                        animationSpec = tween(durationMillis = SwapAnimationDurationMs),
                        label = "tileOffsetX",
                    )
                    val animatedOffsetY by animateDpAsState(
                        targetValue = cellSize * (index / level.cols),
                        animationSpec = tween(durationMillis = SwapAnimationDurationMs),
                        label = "tileOffsetY",
                    )
                    PuzzleTile(
                        tile = tiles[tileId],
                        correct = index == tileId,
                        isSelected = selectedTileId == tileId,
                        isSwapTarget = index == dragTargetIndex,
                        isHintHighlighted = index == hintHighlightIndex,
                        size = cellSize,
                        modifier = Modifier
                            .offset(x = animatedOffsetX, y = animatedOffsetY)
                            .pointerInput(index, tileId, canInteract) {
                                handleTileGesture(
                                    tileIndex = index,
                                    tileId = tileId,
                                    canInteract = canInteract,
                                    currentTileOrder = { sessionState.tileOrder },
                                    cellSizePx = cellSizePx,
                                    rows = level.rows,
                                    cols = level.cols,
                                    onTap = { onTileTapped(index) },
                                    onDragStateChanged = { dragState = it },
                                    onSwap = { sourceIndex, targetIndex ->
                                        val nextOrder = swapTiles(sessionState.tileOrder, sourceIndex, targetIndex)
                                        onTileOrderChanged(nextOrder)
                                        onSwapStarted(nextOrder)
                                        if (vibrationEnabled) haptics()
                                    },
                                )
                            },
                    )
                }
            }

            val activeDrag = dragState
            if (activeDrag != null) {
                PuzzleTile(
                    tile = tiles[activeDrag.tileId],
                    correct = false,
                    isSelected = true,
                    isSwapTarget = dragTargetIndex != null,
                    size = cellSize,
                    modifier = Modifier
                        .offset(
                            x = cellSize * (activeDrag.sourceIndex % level.cols),
                            y = cellSize * (activeDrag.sourceIndex / level.cols),
                        )
                        .graphicsLayer {
                            translationX = activeDrag.offsetX
                            translationY = activeDrag.offsetY
                            shadowElevation = if (dragTargetIndex != null) 28f else 20f
                        },
                )
            }
        }
    }
}

private suspend fun PointerInputScope.handleTileGesture(
    tileIndex: Int,
    tileId: Int,
    canInteract: Boolean,
    currentTileOrder: () -> List<Int>,
    cellSizePx: Float,
    rows: Int,
    cols: Int,
    onTap: () -> Unit,
    onDragStateChanged: (DragState?) -> Unit,
    onSwap: (Int, Int) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!canInteract) return@awaitEachGesture

        var dragState: DragState? = null
        var dragStarted = false
        val drag = awaitTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            dragStarted = true
            dragState = DragState(
                sourceIndex = tileIndex,
                tileId = tileId,
                offsetX = over.x,
                offsetY = over.y,
            )
            onDragStateChanged(dragState)
        }

        if (!dragStarted) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed()) {
                    onTap()
                    break
                }
                if (!change.pressed) break
            }
            return@awaitEachGesture
        }

        var pointer = drag ?: return@awaitEachGesture
        while (pointer.pressed) {
            val delta = pointer.positionChange()
            if (delta != androidx.compose.ui.geometry.Offset.Zero) {
                pointer.consume()
                dragState = (dragState ?: DragState(tileIndex, tileId, 0f, 0f)).copy(
                    offsetX = (dragState?.offsetX ?: 0f) + delta.x,
                    offsetY = (dragState?.offsetY ?: 0f) + delta.y,
                )
                onDragStateChanged(dragState)
            }
            val event = awaitPointerEvent()
            pointer = event.changes.firstOrNull { it.id == down.id } ?: break
        }

        val finalDragState = dragState
        onDragStateChanged(null)
        val targetIndex = finalDragState?.let {
            findSwapTargetIndex(
                dragState = it,
                cellSizePx = cellSizePx,
                rows = rows,
                cols = cols,
            )
        }
        if (finalDragState != null && targetIndex != null) {
            onSwap(finalDragState.sourceIndex, targetIndex)
        }
    }
}

@Composable
private fun PuzzleTile(
    tile: ImageBitmap,
    correct: Boolean,
    isSelected: Boolean = false,
    isSwapTarget: Boolean = false,
    isHintHighlighted: Boolean = false,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val highlightColor = when {
        isSelected -> MaterialTheme.colorScheme.secondary
        isSwapTarget -> MaterialTheme.colorScheme.primary
        isHintHighlighted -> MaterialTheme.colorScheme.tertiary
        else -> Color.Transparent
    }
    Surface(
        modifier = modifier
            .size(size)
            .padding(1.dp)
            .border(
                width = if (isSelected || isSwapTarget || isHintHighlighted) 3.dp else 0.dp,
                color = highlightColor,
                shape = RoundedCornerShape(12.dp),
            ),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = when {
            isSelected -> 18.dp
            isSwapTarget -> 12.dp
            correct -> 2.dp
            else -> 4.dp
        },
    ) {
        Box {
            Image(
                bitmap = tile,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (correct) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                )
            }
            if (isSelected || isSwapTarget || isHintHighlighted) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(highlightColor.copy(alpha = if (isSelected) 0.16f else 0.1f)),
                )
            }
        }
    }
}

@Composable
private fun GameStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun GameStatsRow(
    level: LevelConfig,
    sessionState: PuzzleSessionState,
    hintCoins: Int,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GameStatCard(
            label = "用时",
            value = formatSeconds(sessionState.elapsedSec),
            modifier = Modifier.weight(1f),
        )
        GameStatCard(
            label = "提示币",
            value = hintCoins.toString(),
            modifier = Modifier.weight(1f),
        )
        GameStatCard(
            label = "评分",
            value = "${previewStars(level, sessionState.elapsedSec, sessionState.hintUsedCount)} 星",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResultDialog(
    result: CompleteLevelResult,
    elapsedSec: Int,
    onDismiss: () -> Unit,
    onNextLevel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("关卡完成") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { index ->
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (index < result.stars) Color(0xFFE6A334) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        )
                    }
                }
                Text("完成用时 ${formatSeconds(elapsedSec)}")
                if (result.firstClearReward > 0) {
                    Text("首次通关奖励 +${result.firstClearReward} 提示币")
                } else {
                    Text("本次通关已更新最佳成绩")
                }
            }
        },
        confirmButton = {
            Button(onClick = onNextLevel) {
                Text(if (result.nextLevelId != null) "下一关" else "返回总关卡页")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("返回")
            }
        },
    )
}

private fun previewStars(level: LevelConfig, elapsedSec: Int, hintUsedCount: Int): Int {
    return GamePolicies.calculateStars(
        elapsedSec = elapsedSec,
        hintUsedCount = hintUsedCount,
        targetTimeSec = level.targetTimeSec,
        graceTimeSec = level.graceTimeSec,
    )
}

private fun findSwapTargetIndex(
    dragState: DragState,
    cellSizePx: Float,
    rows: Int,
    cols: Int,
) : Int? {
    val sourceRow = dragState.sourceIndex / cols
    val sourceCol = dragState.sourceIndex % cols
    val draggedLeft = (sourceCol * cellSizePx) + dragState.offsetX
    val draggedTop = (sourceRow * cellSizePx) + dragState.offsetY
    val draggedRight = draggedLeft + cellSizePx
    val draggedBottom = draggedTop + cellSizePx
    val centerX = draggedLeft + (cellSizePx / 2f)
    val centerY = draggedTop + (cellSizePx / 2f)
    val zonePadding = cellSizePx * 0.18f
    val minimumOverlapRatio = 0.18f
    val tileArea = cellSizePx * cellSizePx

    var bestTarget: Int? = null
    var bestScore = 0f

    repeat(rows * cols) { index ->
        if (index == dragState.sourceIndex) return@repeat

        val row = index / cols
        val col = index % cols
        val left = col * cellSizePx
        val top = row * cellSizePx
        val right = left + cellSizePx
        val bottom = top + cellSizePx

        val overlapWidth = max(0f, min(draggedRight, right) - max(draggedLeft, left))
        val overlapHeight = max(0f, min(draggedBottom, bottom) - max(draggedTop, top))
        val overlapRatio = (overlapWidth * overlapHeight) / tileArea
        val centerInZone =
            centerX in (left - zonePadding)..(right + zonePadding) &&
            centerY in (top - zonePadding)..(bottom + zonePadding)

        if (!centerInZone && overlapRatio < minimumOverlapRatio) return@repeat

        val distancePenalty =
            (kotlin.math.abs(centerX - (left + right) / 2f) + kotlin.math.abs(centerY - (top + bottom) / 2f)) / cellSizePx
        val score = overlapRatio + if (centerInZone) 0.4f else 0f - (distancePenalty * 0.08f)
        if (score > bestScore) {
            bestScore = score
            bestTarget = index
        }
    }

    return bestTarget
}

private fun swapTiles(tileOrder: List<Int>, sourceIndex: Int, targetIndex: Int): List<Int> {
    return tileOrder.toMutableList().apply {
        val sourceTile = this[sourceIndex]
        this[sourceIndex] = this[targetIndex]
        this[targetIndex] = sourceTile
    }
}

private fun sliceBitmap(bitmap: android.graphics.Bitmap, rows: Int, cols: Int): List<ImageBitmap> {
    val tileWidth = bitmap.width / cols
    val tileHeight = bitmap.height / rows
    return buildList {
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                add(
                    android.graphics.Bitmap.createBitmap(
                        bitmap,
                        col * tileWidth,
                        row * tileHeight,
                        tileWidth,
                        tileHeight,
                    ).asImageBitmap(),
                )
            }
        }
    }
}
