package xyz.amayadori.melovia

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MoodPresetSection(
    moodPresetMenuExpanded: Boolean,
    onMoodPresetMenuExpandedChange: (Boolean) -> Unit,
    onBpmConditionChange: (String) -> Unit,
    onAverageVolumeConditionChange: (String) -> Unit,
    onVolumeVariationConditionChange: (String) -> Unit,
    onBrightnessConditionChange: (String) -> Unit
) {
    Spacer(Modifier.height(20.dp))

    Text(
        "絞り込みプリセット",
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp
        )
    )

    Box {
        OutlinedButton(
            onClick = {
                onMoodPresetMenuExpandedChange(true)
            }
        ) {
            Text("プリセットを適用")
        }

        DropdownMenu(
            expanded = moodPresetMenuExpanded,
            onDismissRequest = {
                onMoodPresetMenuExpandedChange(false)
            }
        ) {
            listOf(
                "活動的",
                "落ち着いた",
                "軽快・爽やか",
                "力強い・ダイナミック",
                "穏やか・安定",
                "深みのある・ダーク",
                "ドラマチック",
                "温かい・柔らかい",
                "軽やか・遊び心がある",
                "一定・淡々",
                "全条件解除"
            ).forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Text(preset)
                    },
                    onClick = {
                        when (preset) {
                            "活動的" -> {
                                onBpmConditionChange("速め")
                                onAverageVolumeConditionChange("大きめ")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("指定なし")
                            }

                            "落ち着いた" -> {
                                onBpmConditionChange("遅め")
                                onAverageVolumeConditionChange("小さめ")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("指定なし")
                            }

                            "軽快・爽やか" -> {
                                onBpmConditionChange("速め")
                                onAverageVolumeConditionChange("指定なし")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("明るめ")
                            }

                            "力強い・ダイナミック" -> {
                                onBpmConditionChange("速め")
                                onAverageVolumeConditionChange("大きめ")
                                onVolumeVariationConditionChange("大きめ")
                                onBrightnessConditionChange("指定なし")
                            }

                            "穏やか・安定" -> {
                                onBpmConditionChange("遅め")
                                onAverageVolumeConditionChange("指定なし")
                                onVolumeVariationConditionChange("小さめ")
                                onBrightnessConditionChange("指定なし")
                            }

                            "深みのある・ダーク" -> {
                                onBpmConditionChange("指定なし")
                                onAverageVolumeConditionChange("小さめ")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("暗め")
                            }

                            "ドラマチック" -> {
                                onBpmConditionChange("指定なし")
                                onAverageVolumeConditionChange("指定なし")
                                onVolumeVariationConditionChange("大きめ")
                                onBrightnessConditionChange("指定なし")
                            }

                            "温かい・柔らかい" -> {
                                onBpmConditionChange("指定なし")
                                onAverageVolumeConditionChange("小さめ")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("明るめ")
                            }

                            "軽やか・遊び心がある" -> {
                                onBpmConditionChange("速め")
                                onAverageVolumeConditionChange("中")
                                onVolumeVariationConditionChange("大きめ")
                                onBrightnessConditionChange("指定なし")
                            }

                            "一定・淡々" -> {
                                onBpmConditionChange("普通")
                                onAverageVolumeConditionChange("指定なし")
                                onVolumeVariationConditionChange("小さめ")
                                onBrightnessConditionChange("指定なし")
                            }

                            "全条件解除" -> {
                                onBpmConditionChange("指定なし")
                                onAverageVolumeConditionChange("指定なし")
                                onVolumeVariationConditionChange("指定なし")
                                onBrightnessConditionChange("指定なし")
                            }
                        }

                        onMoodPresetMenuExpandedChange(false)
                    }
                )
            }
        }
    }

    Text(
        "選択したプリセットの条件は、下の手動設定に反映されます。",
        style = MaterialTheme.typography.bodySmall
    )

    Spacer(Modifier.height(20.dp))
}

