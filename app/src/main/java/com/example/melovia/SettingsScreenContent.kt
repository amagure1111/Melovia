package xyz.amayadori.melovia

import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext

@Composable
fun SettingsScreenContent(
    showSettingsScreen: Boolean,
    onShowSettingsScreenChange: (Boolean) -> Unit,
    considerKeyCompatibilityForShuffle: Boolean,
    onConsiderKeyCompatibilityChange: (Boolean) -> Unit,
    shuffleKeyPreferences: android.content.SharedPreferences,
    colorThemeMenuExpanded: Boolean,
    onColorThemeMenuExpandedChange: (Boolean) -> Unit,
    selectedColorTheme: String,
    onColorThemeChange: (String) -> Unit,
    showSongBpm: Boolean,
    onShowSongBpmChange: (Boolean) -> Unit,
    showSongAverageVolume: Boolean,
    onShowSongAverageVolumeChange: (Boolean) -> Unit,
    showSongVolumeVariation: Boolean,
    onShowSongVolumeVariationChange: (Boolean) -> Unit,
    showSongBrightness: Boolean,
    onShowSongBrightnessChange: (Boolean) -> Unit,
    showSongKey: Boolean,
    onShowSongKeyChange: (Boolean) -> Unit,
    showSongMood: Boolean,
    onShowSongMoodChange: (Boolean) -> Unit,
    showSongPlayCount: Boolean,
    onShowSongPlayCountChange: (Boolean) -> Unit,
    songDisplayPreferences: android.content.SharedPreferences,
    libraryTabs: androidx.compose.runtime.snapshots.SnapshotStateList<String>,
    libraryTabRowTops: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Float>,
    libraryTabRowCenters: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Float>,
    draggedLibraryTab: String?,
    onDraggedLibraryTabChange: (String?) -> Unit,
    libraryTabDragPointerY: Float,
    onLibraryTabDragPointerYChange: (Float) -> Unit,
    libraryTabDragStartPointerY: Float,
    onLibraryTabDragStartPointerYChange: (Float) -> Unit,
    saveLibraryTabOrder: () -> Unit,
    showVisualizer: Boolean,
    onShowVisualizerChange: (Boolean) -> Unit,
    visualizerPreferences: android.content.SharedPreferences,
    audioCapturePermissionGranted: Boolean,
    visualizerPermissionLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    visualizerStyle: String,
    onVisualizerStyleChange: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var showLicenseScreen by remember { mutableStateOf(false) }

    if (showSettingsScreen) {
        Dialog(
            onDismissRequest = {
                onShowSettingsScreenChange(false)
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Text(
                        text = "設定",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 再生設定
                    Text(
                        text = "再生設定",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // シャッフル時にキーの相性を考慮する設定
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "シャッフル時にキーの相性を考慮する"
                            )

                            Text(
                                text = "ONにすると、曲のキーを考慮して再生順を決めます。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = considerKeyCompatibilityForShuffle,
                            onCheckedChange = { checked ->
                                onConsiderKeyCompatibilityChange(checked)

                                shuffleKeyPreferences.edit()
                                    .putBoolean(
                                        "considerKeyCompatibilityForShuffle",
                                        checked
                                    )
                                    .apply()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "楽曲一覧の表示設定",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(12.dp))

// BPM
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BPM")
                        Switch(
                            checked = showSongBpm,
                            onCheckedChange = { checked ->
                                onShowSongBpmChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongBpm", checked)
                                    .apply()
                            }
                        )
                    }

// 平均音量
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("音量")
                        Switch(
                            checked = showSongAverageVolume,
                            onCheckedChange = { checked ->
                                onShowSongAverageVolumeChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongAverageVolume", checked)
                                    .apply()
                            }
                        )
                    }

// 音量の変化
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("音量の変化")
                        Switch(
                            checked = showSongVolumeVariation,
                            onCheckedChange = { checked ->
                                onShowSongVolumeVariationChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongVolumeVariation", checked)
                                    .apply()
                            }
                        )
                    }

// 音の明るさ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("音の明るさ")
                        Switch(
                            checked = showSongBrightness,
                            onCheckedChange = { checked ->
                                onShowSongBrightnessChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongBrightness", checked)
                                    .apply()
                            }
                        )
                    }

                    // キーの表示設定
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("キー")

                        Switch(
                            checked = showSongKey,
                            onCheckedChange = { checked ->
                                onShowSongKeyChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongKey", checked)
                                    .apply()
                            }
                        )
                    }

// 雰囲気
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("雰囲気")
                        Switch(
                            checked = showSongMood,
                            onCheckedChange = { checked ->
                                onShowSongMoodChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongMood", checked)
                                    .apply()
                            }
                        )
                    }

// 再生回数
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("再生回数")
                        Switch(
                            checked = showSongPlayCount,
                            onCheckedChange = { checked ->
                                onShowSongPlayCountChange(checked)
                                songDisplayPreferences.edit()
                                    .putBoolean("showSongPlayCount", checked)
                                    .apply()
                            }
                        )
                    }

                    // タブの並び順設定
                    Text(
                        text = "タブの並び順",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "項目を長押しして上下にドラッグしてください。",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    libraryTabs.forEach { tab ->
                        Row(
                            Modifier
                                .onGloballyPositioned { coordinates ->
                                    val top = coordinates.positionInRoot().y

                                    libraryTabRowTops[tab] = top
                                    libraryTabRowCenters[tab] =
                                        top + coordinates.size.height / 2f
                                }
                                .offset {
                                    IntOffset(
                                        x = 0,
                                        y = if (draggedLibraryTab == tab) {
                                            (
                                                    libraryTabDragPointerY -
                                                            libraryTabDragStartPointerY
                                                    ).roundToInt()
                                        } else {
                                            0
                                        }
                                    )
                                }
                                .zIndex(
                                    if (draggedLibraryTab == tab) 1f else 0f
                                )
                                .shadow(
                                    if (draggedLibraryTab == tab) 8.dp else 0.dp
                                )
                                .fillMaxWidth()
                                .background(
                                    if (draggedLibraryTab == tab) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                                .pointerInput(tab) {
                                    var currentPointerY = 0f

                                    detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        val top = libraryTabRowTops[tab] ?: 0f

                                        currentPointerY = top + offset.y

                                        onDraggedLibraryTabChange(tab)
                                        onLibraryTabDragPointerYChange(currentPointerY)
                                        onLibraryTabDragStartPointerYChange(currentPointerY)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()

                                        // ローカル変数で指の位置を累積する
                                        currentPointerY += dragAmount.y

                                        onLibraryTabDragPointerYChange(currentPointerY)
                                    },
                                        onDragEnd = {
                                            val targetTab =
                                                libraryTabs
                                                    .filter { it != tab }
                                                    .minByOrNull { candidate ->
                                                        kotlin.math.abs(
                                                            (
                                                                    libraryTabRowCenters[candidate]
                                                                        ?: Float.MAX_VALUE
                                                                    ) - currentPointerY
                                                        )
                                                    }

                                            val fromIndex = libraryTabs.indexOf(tab)
                                            val toIndex =
                                                targetTab?.let {
                                                    libraryTabs.indexOf(it)
                                                } ?: -1

                                            // 指を離した位置に合わせて一度だけ並べ替える。
                                            if (
                                                fromIndex >= 0 &&
                                                toIndex >= 0 &&
                                                fromIndex != toIndex
                                            ) {
                                                val movedTab =
                                                    libraryTabs.removeAt(fromIndex)

                                                libraryTabs.add(
                                                    toIndex.coerceIn(
                                                        0,
                                                        libraryTabs.size
                                                    ),
                                                    movedTab
                                                )
                                            }

                                            saveLibraryTabOrder()

                                            onDraggedLibraryTabChange(null)
                                            onLibraryTabDragPointerYChange(0f)
                                            onLibraryTabDragStartPointerYChange(0f)
                                        },
                                        onDragCancel = {
                                            // キャンセル時は順番を変更せず、元に戻す。
                                            onDraggedLibraryTabChange(null)
                                            onLibraryTabDragPointerYChange(0f)
                                            onLibraryTabDragStartPointerYChange(0f)
                                        }
                                    )
                                }
                                .padding(
                                    horizontal = 12.dp,
                                    vertical = 14.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "☰",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = tab,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        HorizontalDivider()
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // カラーテーマ設定
                    Text(
                        text = "カラーテーマ",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box {
                        OutlinedButton(
                            onClick = {
                                onColorThemeMenuExpandedChange(true)
                            }
                        ) {
                            Text("現在のテーマ：$selectedColorTheme")
                        }

                        DropdownMenu(
                            expanded = colorThemeMenuExpanded,
                            onDismissRequest = {
                                onColorThemeMenuExpandedChange(false)
                            }
                        ) {
                            listOf(
                                "ブルー",
                                "グリーン",
                                "パープル",
                                "ダーク"
                            ).forEach { theme ->
                                DropdownMenuItem(
                                    text = {
                                        Text(theme)
                                    },
                                    onClick = {
                                        onColorThemeChange(theme)
                                        onColorThemeMenuExpandedChange(false)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ビジュアライザー設定
                    Text(
                        text = "ビジュアライザー",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

// ON/OFF設定
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "音量波形を表示する"
                            )

                            Text(
                                text = "詳細プレイヤー画面の背景に表示します。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = showVisualizer,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (audioCapturePermissionGranted) {
                                        onShowVisualizerChange(true)

                                        visualizerPreferences.edit()
                                            .putBoolean("showVisualizer", true)
                                            .apply()
                                    } else {
                                        visualizerPermissionLauncher.launch(
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    }
                                } else {
                                    onShowVisualizerChange(false)

                                    visualizerPreferences.edit()
                                        .putBoolean("showVisualizer", false)
                                        .apply()
                                }
                            }
                        )
                    }

// 表示スタイル設定
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "表示スタイル",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val visualizerStyleOptions = listOf(
                        "ライン波形",
                        "スペクトラム",
                        "ミラー波形",
                        "円形ビジュアライザー"
                    )

                    visualizerStyleOptions.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onVisualizerStyleChange(style)

                                    visualizerPreferences.edit()
                                        .putString("visualizerStyle", style)
                                        .apply()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = visualizerStyle == style,
                                onClick = {
                                    onVisualizerStyleChange(style)

                                    visualizerPreferences.edit()
                                        .putString("visualizerStyle", style)
                                        .apply()
                                }
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(text = style)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))



                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = {
                            showLicenseScreen = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("アプリ情報・ライセンス")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            onShowSettingsScreenChange(false)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("閉じる")
                    }
                }
            }
        }
    }

    if (showLicenseScreen) {
        LicenseScreenContent(
            onClose = {
                showLicenseScreen = false
            }
        )
    }
}

@Composable
fun LicenseScreenContent(
    onClose: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    val context = LocalContext.current

    val versionName = context.packageManager
        .getPackageInfo(context.packageName, 0)
        .versionName ?: "不明"

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "アプリ情報・ライセンス",
                    style = MaterialTheme.typography.headlineMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Melovia バージョン $versionName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Melovia のライセンス",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Melovia のソースコードは、PolyForm Noncommercial License 1.0.0 に基づいて提供しています。非商用利用を対象とするライセンスです。",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://polyformproject.org/licenses/noncommercial/1.0.0"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Melovia のソースコードライセンス")
                }

                Spacer(modifier = Modifier.height(24.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Gemma の利用条件",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "AI機能では Gemma モデルを使用します。モデルには Melovia 本体とは別の利用条件が適用されます。",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://ai.google.dev/gemma/terms"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Gemma の利用規約")
                }

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://ai.google.dev/gemma/prohibited_use_policy"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Gemma の禁止利用ポリシー")
                }

                Spacer(modifier = Modifier.height(24.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "第三者ライブラリ",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Melovia は、AndroidX、Jetpack Compose、Media3 などの第三者ライブラリを使用しています。各ライブラリには、それぞれのライセンス条件が適用されます。ライブラリの一覧、ライセンス情報、著作権表示などの詳細は、公開リポジトリの THIRD_PARTY_NOTICES.md を確認してください。",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://www.apache.org/licenses/LICENSE-2.0"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apache License 2.0")
                }

                Spacer(modifier = Modifier.height(24.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Melovia に関する詳細",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Melovia の詳しい操作方法やAI機能に必要なAIモデルのダウンロード、その他不具合やご要望などに関するお問い合わせ先などの詳細はMelovia特設ページよりご確認ください。",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri(
                            "https://amayadori.xyz/melovia/"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Melovia 特設ページ")
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("戻る")
                }
            }
        }
    }
}