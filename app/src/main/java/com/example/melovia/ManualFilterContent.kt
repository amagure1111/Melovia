package xyz.amayadori.melovia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ManualFilterContent(
    bpmCondition: String,
    onBpmConditionChange: (String) -> Unit,
    bpmConditionMenuExpanded: Boolean,
    onBpmConditionMenuExpandedChange: (Boolean) -> Unit,
    minBpmText: String,
    onMinBpmTextChange: (String) -> Unit,
    maxBpmText: String,
    onMaxBpmTextChange: (String) -> Unit,

    volumeVariationCondition: String,
    onVolumeVariationConditionChange: (String) -> Unit,
    volumeVariationConditionMenuExpanded: Boolean,
    onVolumeVariationConditionMenuExpandedChange: (Boolean) -> Unit,
    minVolumeVariationText: String,
    onMinVolumeVariationTextChange: (String) -> Unit,
    maxVolumeVariationText: String,
    onMaxVolumeVariationTextChange: (String) -> Unit,

    brightnessCondition: String,
    onBrightnessConditionChange: (String) -> Unit,
    brightnessConditionMenuExpanded: Boolean,
    onBrightnessConditionMenuExpandedChange: (Boolean) -> Unit,
    minBrightnessText: String,
    onMinBrightnessTextChange: (String) -> Unit,
    maxBrightnessText: String,
    onMaxBrightnessTextChange: (String) -> Unit,

    averageVolumeCondition: String,
    onAverageVolumeConditionChange: (String) -> Unit,
    averageVolumeConditionMenuExpanded: Boolean,
    onAverageVolumeConditionMenuExpandedChange: (Boolean) -> Unit,
    minAverageVolumeText: String,
    onMinAverageVolumeTextChange: (String) -> Unit,
    maxAverageVolumeText: String,
    onMaxAverageVolumeTextChange: (String) -> Unit,

    sortMenuExpanded: Boolean,
    onSortMenuExpandedChange: (Boolean) -> Unit,
    bpmSort: String,
    onBpmSortChange: (String) -> Unit,

    showFavoritesOnly: Boolean,
    onShowFavoritesOnlyChange: (Boolean) -> Unit
) {
    Spacer(Modifier.height(20.dp))

    Text(
        "手動設定",
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp
        )
    )

    Spacer(Modifier.height(4.dp))

    // BPMの絞り込みメニュー

    // BPM条件
    Box {
        OutlinedButton(
            onClick = {
                onBpmConditionMenuExpandedChange(true)
            }
        ) {
            Text("BPM：$bpmCondition")
        }

        DropdownMenu(
            expanded = bpmConditionMenuExpanded,
            onDismissRequest = {
                onBpmConditionMenuExpandedChange(false)
            }
        ) {
            listOf(
                "指定なし",
                "速め",
                "普通",
                "遅め",
                "未分析",
                "指定範囲"
            ).forEach { condition ->
                DropdownMenuItem(
                    text = { Text(condition) },
                    onClick = {
                        onBpmConditionChange(condition)
                        onBpmConditionMenuExpandedChange(false)
                    }
                )
            }
        }
    }

    // 指定範囲が選ばれた場合だけ入力欄を表示
    if (bpmCondition == "指定範囲") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = minBpmText,
                onValueChange = {
                    onMinBpmTextChange(
                        it.filter { ch -> ch.isDigit() }
                    )
                },
                label = { Text("下限 BPM") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = maxBpmText,
                onValueChange = {
                    onMaxBpmTextChange(
                        it.filter { ch -> ch.isDigit() }
                    )
                },
                label = { Text("上限 BPM") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        val minBpm = minBpmText.toIntOrNull()
        val maxBpm = maxBpmText.toIntOrNull()

        if (
            minBpm != null &&
            maxBpm != null &&
            minBpm in 1..300 &&
            maxBpm in 1..300 &&
            minBpm <= maxBpm
        ) {
            Text(
                "BPM $minBpm〜$maxBpm の曲を表示します",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text(
                "下限と上限を1〜300の範囲で入力してください",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }


    // 音量変化条件
    Box {
        OutlinedButton(
            onClick = {
                onVolumeVariationConditionMenuExpandedChange(true)
            }
        ) {
            Text("音量変化：$volumeVariationCondition")
        }

        DropdownMenu(
            expanded = volumeVariationConditionMenuExpanded,
            onDismissRequest = {
                onVolumeVariationConditionMenuExpandedChange(false)
            }
        ) {
            listOf(
                "指定なし",
                "大きめ",
                "中",
                "小さめ",
                "未分析",
                "指定範囲"
            ).forEach { condition ->
                DropdownMenuItem(
                    text = { Text(condition) },
                    onClick = {
                        onVolumeVariationConditionChange(condition)
                        onVolumeVariationConditionMenuExpandedChange(false)
                    }
                )
            }
        }
    }

    // 指定範囲が選ばれた場合だけ入力欄を表示
    if (volumeVariationCondition == "指定範囲") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = minVolumeVariationText,
                onValueChange = {
                    onMinVolumeVariationTextChange(
                        it.filter { ch -> ch.isDigit() || ch == '.' }
                    )
                },
                label = { Text("下限 音量変化") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = maxVolumeVariationText,
                onValueChange = {
                    onMaxVolumeVariationTextChange(
                        it.filter { ch -> ch.isDigit() || ch == '.' }
                    )
                },
                label = { Text("上限 音量変化") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        val minVolumeVariation =
            minVolumeVariationText.toFloatOrNull()
        val maxVolumeVariation =
            maxVolumeVariationText.toFloatOrNull()

        if (
            minVolumeVariation != null &&
            maxVolumeVariation != null &&
            minVolumeVariation >= 0f &&
            maxVolumeVariation >= minVolumeVariation
        ) {
            Text(
                "音量変化 $minVolumeVariation〜$maxVolumeVariation の曲を表示します",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text(
                "下限と上限を正しい数値で入力してください。下限は上限以下にしてください。",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    // 音の明るさ条件
    Box {
        OutlinedButton(
            onClick = {
                onBrightnessConditionMenuExpandedChange(true)
            }
        ) {
            Text("音の明るさ：$brightnessCondition")
        }

        DropdownMenu(
            expanded = brightnessConditionMenuExpanded,
            onDismissRequest = {
                onBrightnessConditionMenuExpandedChange(false)
            }
        ) {
            listOf(
                "指定なし",
                "明るめ",
                "普通",
                "暗め",
                "未分析",
                "指定範囲"
            ).forEach { condition ->
                DropdownMenuItem(
                    text = { Text(condition) },
                    onClick = {
                        onBrightnessConditionChange(condition)
                        onBrightnessConditionMenuExpandedChange(false)
                    }
                )
            }
        }
    }

    // 音の明るさが指定範囲の場合だけ入力欄を表示
    if (brightnessCondition == "指定範囲") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = minBrightnessText,
                onValueChange = {
                    onMinBrightnessTextChange(
                        it.filter { ch -> ch.isDigit() }
                    )
                },
                label = { Text("下限 明るさ(Hz)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = maxBrightnessText,
                onValueChange = {
                    onMaxBrightnessTextChange(
                        it.filter { ch -> ch.isDigit() }
                    )
                },
                label = { Text("上限 明るさ(Hz)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        val minBrightness = minBrightnessText.toFloatOrNull()
        val maxBrightness = maxBrightnessText.toFloatOrNull()

        if (
            minBrightness != null &&
            maxBrightness != null &&
            minBrightness >= 0f &&
            maxBrightness >= minBrightness
        ) {
            Text(
                "音の明るさ $minBrightness〜$maxBrightness Hz の曲を表示します",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text(
                "下限と上限を正しい数値で入力してください。下限は上限以下にしてください。",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    // 平均音量条件
    Box {
        OutlinedButton(
            onClick = {
                onAverageVolumeConditionMenuExpandedChange(true)
            }
        ) {
            Text("平均音量：$averageVolumeCondition")
        }

        DropdownMenu(
            expanded = averageVolumeConditionMenuExpanded,
            onDismissRequest = {
                onAverageVolumeConditionMenuExpandedChange(false)
            }
        ) {
            listOf(
                "指定なし",
                "大きめ",
                "中",
                "小さめ",
                "未分析",
                "指定範囲"
            ).forEach { condition ->
                DropdownMenuItem(
                    text = { Text(condition) },
                    onClick = {
                        onAverageVolumeConditionChange(condition)
                        onAverageVolumeConditionMenuExpandedChange(false)
                    }
                )
            }
        }
    }

// 平均音量が指定範囲の場合だけ入力欄を表示
    if (averageVolumeCondition == "指定範囲") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = minAverageVolumeText,
                onValueChange = {
                    onMinAverageVolumeTextChange(
                        it.filter { ch -> ch.isDigit() || ch == '.' }
                    )
                },
                label = { Text("下限 平均音量") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = maxAverageVolumeText,
                onValueChange = {
                    onMaxAverageVolumeTextChange(
                        it.filter { ch -> ch.isDigit() || ch == '.' }
                    )
                },
                label = { Text("上限 平均音量") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        val minAverageVolume = minAverageVolumeText.toFloatOrNull()
        val maxAverageVolume = maxAverageVolumeText.toFloatOrNull()

        if (
            minAverageVolume != null &&
            maxAverageVolume != null &&
            minAverageVolume >= 0f &&
            maxAverageVolume >= minAverageVolume
        ) {
            Text(
                "平均音量 $minAverageVolume〜$maxAverageVolume の曲を表示します",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text(
                "下限と上限を正しい数値で入力してください。下限は上限以下にしてください。",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }


    Box {
        OutlinedButton(
            onClick = { onSortMenuExpandedChange(true) }
        ) {
            Text("並べ替え：$bpmSort")
        }


        DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { onSortMenuExpandedChange(false) }
        ) {
            listOf(
                "登録順",
                "BPMが高い順",
                "BPMが低い順",
                "平均音量が大きい順",
                "平均音量が小さい順",
                "音量変化が大きい順",
                "音量変化が小さい順",
                "明るさが高い順",
                "明るさが低い順",
                "キー順（Cから）",
                "再生回数が多い順",
                "再生回数が少ない順"
            ).forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort) },
                    onClick = {
                        onBpmSortChange(sort)
                        onSortMenuExpandedChange(false)
                    }
                )
            }
        }
    }

    OutlinedButton(
        onClick = {
            onShowFavoritesOnlyChange(!showFavoritesOnly)
        }
    ) {
        Text(
            if (showFavoritesOnly) {
                "お気に入り表示中"
            } else {
                "お気に入りだけ表示"
            }
        )
    }
}

