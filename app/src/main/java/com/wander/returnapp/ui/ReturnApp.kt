package com.wander.returnapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wander.returnapp.data.model.LevelSummary

private object Routes {
    const val Home = "home"
    const val Levels = "levels"
    const val Game = "game/{levelId}"
    const val Settings = "settings"

    fun game(levelId: String) = "game/$levelId"
}

private enum class LevelFilter(val label: String) {
    Unlocked("已解锁"),
    InProgress("未通关"),
    Completed("已通关"),
    All("全部"),
}

@Composable
fun ReturnApp(viewModel: ReturnViewModel) {
    val navController = rememberNavController()
    val allLevels by viewModel.allLevels.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.Home,
    ) {
        composable(Routes.Home) {
            HomeScreen(
                allLevels = allLevels,
                homeState = homeState,
                onOpenContinue = { levelId -> navController.navigate(Routes.game(levelId)) },
                onOpenLevels = { navController.navigate(Routes.Levels) },
                onOpenSettings = { navController.navigate(Routes.Settings) },
            )
        }
        composable(Routes.Levels) {
            AllLevelsScreen(
                homeState = homeState,
                levels = allLevels,
                onBack = { navController.popBackStack() },
                onOpenLevel = { levelId -> navController.navigate(Routes.game(levelId)) },
            )
        }
        composable(
            route = Routes.Game,
            arguments = listOf(navArgument("levelId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val levelId = backStackEntry.arguments?.getString("levelId").orEmpty()
            GameScreen(
                levelId = levelId,
                playerState = playerState,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Routes.Settings) },
                onOpenLevel = { nextLevelId ->
                    navController.navigate(Routes.game(nextLevelId)) {
                        popUpTo(Routes.game(levelId)) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.Settings) {
            SettingsScreen(
                playerState = playerState,
                onBack = { navController.popBackStack() },
                onMusicChanged = viewModel::setMusicEnabled,
                onSfxChanged = viewModel::setSfxEnabled,
                onVibrationChanged = viewModel::setVibrationEnabled,
                onResetProgress = viewModel::resetProgress,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    allLevels: List<LevelSummary>,
    homeState: HomeUiState,
    onOpenContinue: (String) -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val gradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFF3E1), Color(0xFFFFFAF5), Color(0xFFF1F7F4)),
    )
    val recommendedLevels = remember(allLevels) {
        allLevels.filter { it.isUnlocked && !it.isCompleted }.take(3)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Return") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "设置")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeroCard(homeState = homeState, onOpenContinue = onOpenContinue, onOpenLevels = onOpenLevels)
            Text(
                text = "推荐关卡",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            recommendedLevels.forEach { level ->
                FeaturedLevelCard(
                    level = level,
                    onOpenLevel = onOpenContinue,
                )
            }
            if (recommendedLevels.isEmpty() && allLevels.isNotEmpty()) {
                Card(shape = RoundedCornerShape(24.dp)) {
                    Text(
                        text = "当前可玩关卡都已完成，进入总关卡页查看全部成绩。",
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(
    homeState: HomeUiState,
    onOpenContinue: (String) -> Unit,
    onOpenLevels: () -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = "把每一关做成独立记忆点。",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "当前结构已改为关卡优先，后续扩到 500+ 关时仍沿用同一条顺序关卡主线。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatChip(label = "提示币 ${homeState.hintCoins}", icon = Icons.Rounded.Bolt)
                StatChip(label = "已完成 ${homeState.completedLevels}/${homeState.totalLevels}", icon = Icons.Rounded.PlayArrow)
                StatChip(label = "已解锁 ${homeState.unlockedLevels}", icon = Icons.Rounded.Star)
            }
            when {
                homeState.continueLevelId != null -> {
                    Button(
                        onClick = { onOpenContinue(homeState.continueLevelId) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("继续第 ${homeState.continueLevelNumber ?: "-"} 关")
                    }
                }
                homeState.nextLevelId != null -> {
                    Button(
                        onClick = { onOpenContinue(homeState.nextLevelId) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("开始第 ${homeState.nextLevelNumber ?: "-"} 关")
                    }
                }
            }
            OutlinedButton(
                onClick = onOpenLevels,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("进入总关卡页")
            }
        }
    }
}

@Composable
private fun StatChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FeaturedLevelCard(
    level: LevelSummary,
    onOpenLevel: (String) -> Unit,
) {
    ElevatedCard(
        onClick = { onOpenLevel(level.levelId) },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val preview = remember(level.levelId, level.imageAsset) {
                createLevelSceneBitmap("${level.levelId}:${level.imageAsset}", 240).asImageBitmap()
            }
            Image(
                bitmap = preview,
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("第 ${level.levelNumber} 关", style = MaterialTheme.typography.titleLarge)
                Text(level.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${level.rows} × ${level.cols} · ${level.chapterTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (level.bestTimeSec != null) {
                    Text(
                        text = "最佳用时 ${formatSeconds(level.bestTimeSec)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AllLevelsScreen(
    homeState: HomeUiState,
    levels: List<LevelSummary>,
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(LevelFilter.Unlocked) }
    val visibleLevels = remember(levels, filter) {
        when (filter) {
            LevelFilter.Unlocked -> levels.filter { it.isUnlocked }
            LevelFilter.InProgress -> levels.filter { it.isUnlocked && !it.isCompleted }
            LevelFilter.Completed -> levels.filter { it.isCompleted }
            LevelFilter.All -> levels
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("总关卡") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF9F0), Color(0xFFEFF6F2))))
                .safeDrawingPadding()
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ElevatedCard(shape = RoundedCornerShape(28.dp)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text("关卡进度", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "500+ 关扩展时仍使用这套顺序编号与总关卡入口，不再把章节作为主要导航。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatChip("已解锁 ${homeState.unlockedLevels}", Icons.Rounded.PlayArrow)
                            StatChip("已完成 ${homeState.completedLevels}", Icons.Rounded.Star)
                            StatChip("累计 ${homeState.totalStars} 星", Icons.Rounded.Bolt)
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LevelFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
            items(visibleLevels, key = { it.levelId }) { level ->
                LevelCard(level = level, onOpenLevel = onOpenLevel)
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: LevelSummary,
    onOpenLevel: (String) -> Unit,
) {
    ElevatedCard(
        onClick = { if (level.isUnlocked) onOpenLevel(level.levelId) },
        enabled = level.isUnlocked,
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (level.isUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val preview = remember(level.levelId, level.imageAsset) {
                createLevelSceneBitmap("${level.levelId}:${level.imageAsset}", 240).asImageBitmap()
            }
            Box {
                Image(
                    bitmap = preview,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (level.isUnlocked) 0.18f else 0.42f)),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(levelAccentColor(level.levelId))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("第 ${level.levelNumber} 关", color = Color.White, fontWeight = FontWeight.Bold)
                }
                if (!level.isUnlocked) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.42f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("待解锁", color = Color.White)
                    }
                }
            }
            Text(level.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${level.rows} × ${level.cols} · ${level.chapterTitle}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (level.isUnlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { starIndex ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (starIndex < level.bestStars) Color(0xFFE6A334) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        )
                    }
                }
                Text(
                    text = level.bestTimeSec?.let { "最佳 ${formatSeconds(it)}" } ?: "尚未通关",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    playerState: com.wander.returnapp.data.model.PlayerState,
    onBack: () -> Unit,
    onMusicChanged: (Boolean) -> Unit,
    onSfxChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
) {
    var showResetDialog by remember { mutableStateOf(false) }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("重置进度") },
            text = { Text("这会清空当前关卡进度、未完成局面和提示币，并恢复到初始状态。") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                ) {
                    Text("确认重置")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF9F0), Color(0xFFF1F7F4))))
                .safeDrawingPadding()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingSwitchRow(
                title = "背景音乐",
                subtitle = "预留音乐开关并持久化当前选择",
                checked = playerState.musicEnabled,
                onCheckedChange = onMusicChanged,
            )
            SettingSwitchRow(
                title = "音效反馈",
                subtitle = "控制后续拼块放置和按钮反馈音效",
                checked = playerState.sfxEnabled,
                onCheckedChange = onSfxChanged,
            )
            SettingSwitchRow(
                title = "震动反馈",
                subtitle = "控制拼块交换时的触觉反馈",
                checked = playerState.vibrationEnabled,
                onCheckedChange = onVibrationChanged,
            )
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("提示币", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "当前剩余 ${playerState.hintCoins} 枚。提示仅影响评分，不会阻止通关。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider()
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text("重置全部进度")
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

fun formatSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
