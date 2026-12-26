package xyz.amayadori.melovia

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField


@Composable
fun RightSidePanel(
    isVisible: Boolean,
    progress: Float,
    screenWidthPx: Float,
    onClosePanel: () -> Unit
) {
    val context = LocalContext.current

    val preferences = remember(context) {
        context.getSharedPreferences(
            "equalizer_settings",
            Context.MODE_PRIVATE
        )
    }

    fun readBandCount(): Int {
        return preferences.getInt("band_count", 5)
            .coerceIn(0, 32)
    }

    fun readBandValues(count: Int): List<Float> {
        return List(count) { index ->
            preferences.getInt("band_$index", 0) / 100f
        }
    }

    var equalizerEnabled by remember(preferences) {
        mutableStateOf(
            preferences.getBoolean("enabled", true)
        )
    }

    var bandCount by remember(preferences) {
        mutableStateOf(readBandCount())
    }

    var minDb by remember(preferences) {
        mutableStateOf(
            preferences.getInt("level_min", -1500) / 100f
        )
    }

    var maxDb by remember(preferences) {
        mutableStateOf(
            preferences.getInt("level_max", 1500) / 100f
        )
    }

    var bandValues by remember(preferences) {
        mutableStateOf(readBandValues(readBandCount()))
    }

    // 保存されているプリセット名を読み込む
    var selectedPreset by remember(preferences) {
        mutableStateOf<String?>(
            preferences.getString("selected_preset", null)
        )
    }

    // カスタムプリセットの保存名一覧
    var customPresetNames by remember(preferences) {
        val savedNames: Set<String> =
            preferences.getStringSet(
                "custom_preset_names",
                emptySet<String>()
            ) ?: emptySet()

        mutableStateOf<List<String>>(savedNames.sorted())
    }

    // 保存ダイアログの表示状態
    var showSavePresetDialog by remember {
        mutableStateOf(false)
    }

    // 保存するプリセット名
    var newPresetName by remember {
        mutableStateOf("")
    }

    // 削除するカスタムプリセット名
    var presetToDelete by remember {
        mutableStateOf<String?>(null)
    }

    // 再生サービスが取得した端末情報を画面に反映する
    DisposableEffect(preferences) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener {
                    prefs, key ->

                when (key) {
                    "band_count" -> {
                        val count = readBandCount()
                        bandCount = count
                        bandValues = readBandValues(count)
                    }

                    "level_min" -> {
                        minDb = (prefs?.getInt(
                            "level_min",
                            -1500
                        ) ?: -1500) / 100f
                    }

                    "level_max" -> {
                        maxDb = (prefs?.getInt(
                            "level_max",
                            1500
                        ) ?: 1500) / 100f
                    }

                    "enabled" -> {
                        equalizerEnabled =
                            prefs?.getBoolean("enabled", true)
                                ?: true
                    }

                    else -> {
                        if (key?.startsWith("band_") == true &&
                            key.removePrefix("band_")
                                .toIntOrNull() != null
                        ) {
                            bandValues = readBandValues(bandCount)
                        }
                    }
                }
            }

        preferences.registerOnSharedPreferenceChangeListener(
            listener
        )

        onDispose {
            preferences.unregisterOnSharedPreferenceChangeListener(
                listener
            )
        }
    }

    // 周波数を読みやすい文字列に変換する
    fun formatFrequency(index: Int): String {
        val hz = preferences.getInt(
            "band_center_hz_$index",
            0
        )

        return when {
            hz <= 0 -> "周波数取得待ち"
            hz >= 1000 -> {
                val khz = hz / 1000f
                "%.2f kHz".format(khz)
            }
            else -> "$hz Hz"
        }
    }

    // プリセットを選択したときの設定値を作成する
    fun createPresetValues(
        template: List<Float>,
        count: Int
    ): List<Float> {
        if (count <= 0) {
            return emptyList()
        }

        if (count == 1) {
            return listOf(template[template.size / 2])
        }

        return List(count) { index ->
            val position =
                index.toFloat() / (count - 1) *
                        (template.size - 1)

            val lowerIndex = position.toInt()
            val upperIndex = (lowerIndex + 1)
                .coerceAtMost(template.lastIndex)

            val fraction = position - lowerIndex

            template[lowerIndex] * (1f - fraction) +
                    template[upperIndex] * fraction
        }
    }

    // 選択したプリセットを保存して音質に反映する
    fun applyPreset(
        presetName: String,
        template: List<Float>
    ) {
        val values = createPresetValues(
            template,
            bandCount
        ).map { value ->
            value.coerceIn(minDb, maxDb)
        }

        bandValues = values
        selectedPreset = presetName

        preferences.edit {
            // 選択したプリセット名を保存
            putString("selected_preset", presetName)

            // 各周波数帯の設定値を保存
            for (index in values.indices) {
                putInt(
                    "band_$index",
                    (values[index] * 100).toInt()
                )
            }

            putBoolean("enabled", true)
        }

        equalizerEnabled = true
    }

    // カスタムプリセットを保存する
    fun saveCustomPreset(name: String) {
        val trimmedName = name.trim()

        if (trimmedName.isEmpty() || bandCount <= 0) {
            return
        }

        val values: List<Float> = bandValues.take(bandCount)

        // 名前と各バンドの値を保存
        preferences.edit {
            val names: MutableSet<String> =
                preferences.getStringSet(
                    "custom_preset_names",
                    emptySet<String>()
                )?.toMutableSet() ?: mutableSetOf()

            names.add(trimmedName)

            putStringSet("custom_preset_names", names)
            putString(
                "custom_preset_$trimmedName",
                values.joinToString(",") { value ->
                    (value * 100).toInt().toString()
                }
            )
            putString("selected_preset", "カスタム:$trimmedName")

            for (index in values.indices) {
                putInt(
                    "band_$index",
                    (values[index] * 100).toInt()
                )
            }

            putBoolean("enabled", true)
        }

        customPresetNames = preferences.getStringSet(
            "custom_preset_names",
            emptySet()
        )?.toList()?.sorted() ?: emptyList()

        selectedPreset = "カスタム:$trimmedName"
        equalizerEnabled = true
        newPresetName = ""
        showSavePresetDialog = false
    }

    // 保存したカスタムプリセットを呼び出す
    fun loadCustomPreset(name: String) {
        val savedValues = preferences.getString(
            "custom_preset_$name",
            null
        )?.split(",")
            ?.mapNotNull { it.toFloatOrNull()?.div(100f) }

        if (savedValues.isNullOrEmpty()) {
            return
        }

        val values = createPresetValues(
            savedValues,
            bandCount
        ).map { value ->
            value.coerceIn(minDb, maxDb)
        }

        bandValues = values
        selectedPreset = "カスタム:$name"
        equalizerEnabled = true

        preferences.edit {
            putString("selected_preset", "カスタム:$name")
            putBoolean("enabled", true)

            for (index in values.indices) {
                putInt(
                    "band_$index",
                    (values[index] * 100).toInt()
                )
            }
        }
    }

    // カスタムプリセットを削除する
    fun deleteCustomPreset(name: String) {
        val updatedNames = customPresetNames
            .filterNot { it == name }

        preferences.edit {
            putStringSet(
                "custom_preset_names",
                updatedNames.toSet()
            )

            remove("custom_preset_$name")

            // 削除対象が現在選択中なら、選択表示だけ解除する
            if (selectedPreset == "カスタム:$name") {
                putString("selected_preset", null)
            }
        }

        customPresetNames = updatedNames

        if (selectedPreset == "カスタム:$name") {
            selectedPreset = null
        }

        presetToDelete = null
    }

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

            // 右サイドパネル本体
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.8f)
                    .graphicsLayer {
                        translationX =
                            (1f - progress) * screenWidthPx
                    }
                    .pointerInput(isVisible) {
                        var totalDrag = 0f

                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                            },
                            onDragEnd = {
                                if (totalDrag > 80f) {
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
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "イコライザー",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (equalizerEnabled) {
                            "イコライザー ON"
                        } else {
                            "イコライザー OFF"
                        }
                    )

                    Switch(
                        checked = equalizerEnabled,
                        onCheckedChange = { enabled ->
                            equalizerEnabled = enabled

                            preferences.edit {
                                putBoolean("enabled", enabled)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "周波数帯ごとの調整",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "プリセット",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 1段目：フラット・低音強調
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "フラット",
                                listOf(0f, 0f, 0f, 0f, 0f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "フラット")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "フラット")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "フラット") {
                                "✓ フラット"
                            } else {
                                "フラット"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "低音強調",
                                listOf(6f, 4f, 1f, -1f, -2f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "低音強調")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "低音強調")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "低音強調") {
                                "✓ 低音強調"
                            } else {
                                "低音強調"
                            }
                        )
                    }
                }

                // 2段目：高音強調・ボーカル強調
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "高音強調",
                                listOf(-2f, -1f, 1f, 4f, 6f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "高音強調")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "高音強調")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "高音強調") {
                                "✓ 高音強調"
                            } else {
                                "高音強調"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "Vo強調",
                                listOf(-2f, 0f, 4f, 3f, 0f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "Vo強調")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "Vo強調")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "Vo強調") {
                                "✓ Vo強調"
                            } else {
                                "Vo強調"
                            }
                        )
                    }
                }

                // 3段目：クラシック・ロック
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "クラシック",
                                listOf(4f, 2f, 0f, 2f, 4f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "クラシック")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "クラシック")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "クラシック") {
                                "✓ クラシック"
                            } else {
                                "クラシック"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            applyPreset(
                                "ロック",
                                listOf(5f, 3f, -1f, 3f, 5f)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedPreset == "ロック")
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            contentColor = if (selectedPreset == "ロック")
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (selectedPreset == "ロック") {
                                "✓ ロック"
                            } else {
                                "ロック"
                            }
                        )
                    }
                }

                // カスタムプリセットの保存・呼び出し
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "マイプリセット",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        newPresetName = ""
                        showSavePresetDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = bandCount > 0
                ) {
                    Text("現在の設定を保存")
                }

                if (customPresetNames.isEmpty()) {
                    Text(
                        text = "保存したプリセットはここに表示されます。",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    for (presetName in customPresetNames) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    loadCustomPreset(presetName)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor =
                                        if (selectedPreset == "カスタム:$presetName") {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                    contentColor =
                                        if (selectedPreset == "カスタム:$presetName") {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                )
                            ) {
                                Text(
                                    if (selectedPreset == "カスタム:$presetName") {
                                        "✓ $presetName"
                                    } else {
                                        presetName
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    presetToDelete = presetName
                                }
                            ) {
                                Text("削除")
                            }
                        }
                    }
                }

                // 削除確認ダイアログ
                if (presetToDelete != null) {
                    AlertDialog(
                        onDismissRequest = {
                            presetToDelete = null
                        },
                        title = {
                            Text("プリセットを削除")
                        },
                        text = {
                            Text(
                                "「${presetToDelete}」を削除しますか？"
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val name = presetToDelete

                                    if (name != null) {
                                        deleteCustomPreset(name)
                                    }
                                }
                            ) {
                                Text("削除する")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    presetToDelete = null
                                }
                            ) {
                                Text("キャンセル")
                            }
                        }
                    )
                }

                // 保存名を入力するダイアログ
                if (showSavePresetDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showSavePresetDialog = false
                        },
                        title = {
                            Text("プリセットを保存")
                        },
                        text = {
                            TextField(
                                value = newPresetName,
                                onValueChange = {
                                    newPresetName = it
                                },
                                label = {
                                    Text("プリセット名")
                                },
                                singleLine = true,
                                placeholder = {
                                    Text("例：夜間リスニング")
                                }
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    saveCustomPreset(newPresetName)
                                },
                                enabled = newPresetName.isNotBlank()
                            ) {
                                Text("保存")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showSavePresetDialog = false
                                }
                            ) {
                                Text("キャンセル")
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (bandCount == 0) {
                    Text(
                        text = "曲を再生すると、対応する周波数帯が表示されます。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    for (index in 0 until bandCount) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement =
                                    Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = formatFrequency(index),
                                        style = MaterialTheme.typography.bodyLarge
                                    )

                                    Text(
                                        text = "バンド ${index + 1}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Text(
                                    text = "%+.1f dB".format(
                                        bandValues.getOrElse(index) {
                                            0f
                                        }
                                    )
                                )
                            }

                            if (maxDb > minDb) {
                                Slider(
                                    value = bandValues.getOrElse(index) {
                                        0f
                                    }.coerceIn(minDb, maxDb),
                                    onValueChange = { newValue ->
                                        val updated = bandValues.toMutableList()

                                        updated[index] = newValue
                                        bandValues = updated

                                        // 手動調整したためプリセット選択を解除
                                        selectedPreset = null

                                        preferences.edit {
                                            putInt(
                                                "band_$index",
                                                (newValue * 100).toInt()
                                            )

                                            // 保存済みのプリセット名も解除
                                            putString("selected_preset", null)
                                        }
                                    },
                                    valueRange = minDb..maxDb,
                                    steps = (
                                            (maxDb - minDb).toInt() - 1
                                            ).coerceAtLeast(0),
                                    enabled = equalizerEnabled
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val resetValues = List(bandCount) { 0f }

                        bandValues = resetValues
                        selectedPreset = "フラット"
                        equalizerEnabled = true

                        preferences.edit {
                            putString("selected_preset", "フラット")
                            putBoolean("enabled", true)

                            for (index in 0 until bandCount) {
                                putInt("band_$index", 0)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("設定をリセット")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onClosePanel,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("閉じる")
                }
            }
        }
    }



}