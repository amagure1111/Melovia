package xyz.amayadori.melovia

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput



@Composable
fun LeftSidePanel(
    isVisible: Boolean,
    progress: Float,
    screenWidthPx: Float,
    status: String,
    filteredSongCount: Int,
    showAiModelSettings: Boolean,
    onToggleAiModelSettings: () -> Unit,
    modelFileStatus: String,
    onSelectModelFile: () -> Unit,
    onInitializeAiEngine: () -> Unit,
    canInitializeAiEngine: Boolean,
    showAnalysisControls: Boolean,
    onToggleAnalysisControls: () -> Unit,
    showFilterSettings: Boolean,
    onToggleFilterSettings: () -> Unit,
    filterContent: @Composable BoxScope.() -> Unit,
    showPlaybackControls: Boolean,
    onTogglePlaybackControls: () -> Unit,
    onClosePanel: () -> Unit,
    onOpenSettings: () -> Unit,
    playbackContent: @Composable BoxScope.() -> Unit,
    analysisContent: @Composable BoxScope.() -> Unit,

) {
    if (isVisible || progress > 0f) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // 背面を薄暗くする
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )

            // 左サイドパネルの外枠
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.8f)
                    .graphicsLayer {
                        translationX =
                            -((1f - progress) * screenWidthPx)
                    }
                    .pointerInput(isVisible) {
                        var totalDrag = 0f

                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                            },
                            onDragEnd = {
                                if (totalDrag < -80f) {
                                    onClosePanel()
                                }
                                totalDrag = 0f
                            },
                            onDragCancel = {
                                totalDrag = 0f
                            }
                        )
                    }
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {

                // スクロールする操作メニュー
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                // 操作パネルの見出し
                Text(
                    text = "操作パネル",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 現在の状態を表示
                Text(
                    text = status,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium
                )

                    Spacer(modifier = Modifier.height(4.dp))

// 絞り込み後の曲数を表示
                    Text(
                        text = "$filteredSongCount 曲表示中",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )



                Spacer(modifier = Modifier.height(20.dp))

                // AIモデル設定の開閉ボタン
                OutlinedButton(
                    onClick = onToggleAiModelSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showAiModelSettings) {
                            "AIモデル設定を閉じる ▲"
                        } else {
                            "AIモデル設定を開く ▼"
                        }
                    )
                }

                // AIモデル設定の内容
                if (showAiModelSettings) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = modelFileStatus,
                            style = MaterialTheme.typography.bodySmall
                        )

                        OutlinedButton(
                            onClick = onSelectModelFile,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("AIモデルファイルを選択")
                        }

                        OutlinedButton(
                            onClick = onInitializeAiEngine,
                            enabled = canInitializeAiEngine,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("AIエンジンを初期化")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 分析機能の開閉ボタン
                OutlinedButton(
                    onClick = onToggleAnalysisControls,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showAnalysisControls) {
                            "分析機能を閉じる ▲"
                        } else {
                            "分析機能を開く ▼"
                        }
                    )
                }

// 分析機能の内容
                if (showAnalysisControls) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        content = analysisContent
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 絞り込み設定の開閉ボタン
                OutlinedButton(
                    onClick = onToggleFilterSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showFilterSettings) {
                            "絞り込み設定を閉じる ▲"
                        } else {
                            "絞り込み設定を開く ▼"
                        }
                    )
                }

                if (showFilterSettings) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        content = filterContent
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 再生・おすすめ操作の開閉ボタン
                OutlinedButton(
                    onClick = onTogglePlaybackControls,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showPlaybackControls) {
                            "再生操作を閉じる ▲"
                        } else {
                            "再生操作を開く ▼"
                        }
                    )
                }

                // 再生・おすすめ操作の内容
                if (showPlaybackControls) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        content = playbackContent
                    )
                }



            }

                Spacer(modifier = Modifier.height(8.dp))

// 左サイドパネル最下部の設定ボタン
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "設定",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

        }

        }
    }
}