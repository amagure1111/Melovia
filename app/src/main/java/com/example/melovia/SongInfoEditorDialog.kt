package xyz.amayadori.melovia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment

@Composable
fun SongInfoEditorDialog(
    editCoverUri: Uri?,
    onEditCoverUriChange: (Uri?) -> Unit,
    editCoverRemoved: Boolean,
    onEditCoverRemovedChange: (Boolean) -> Unit,

    editSongTitle: String,
    onEditSongTitleChange: (String) -> Unit,
    editSongArtist: String,
    onEditSongArtistChange: (String) -> Unit,

    editBpmText: String,
    onEditBpmTextChange: (String) -> Unit,
    editBrightnessHzText: String,
    onEditBrightnessHzTextChange: (String) -> Unit,
    editAverageVolumeText: String,
    onEditAverageVolumeTextChange: (String) -> Unit,
    editVolumeVariationText: String,
    onEditVolumeVariationTextChange: (String) -> Unit,

    editSongKey: String,
    onEditSongKeyChange: (String) -> Unit,
    editSongKeyMenuExpanded: Boolean,
    onEditSongKeyMenuExpandedChange: (Boolean) -> Unit,

    onSelectCover: () -> Unit,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("楽曲情報・分析結果の編集")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ここにジャケット写真や入力欄を移します
                // 選択したジャケット写真を読み込む
                val editCoverBitmap by produceState<Bitmap?>(
                    initialValue = null,
                    key1 = editCoverUri
                ) {
                    value = if (editCoverUri == null) {
                        null
                    } else {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver
                                    .openInputStream(editCoverUri!!)
                                    ?.use { inputStream ->
                                        BitmapFactory.decodeStream(inputStream)
                                    }
                            }.getOrNull()
                        }
                    }
                }

                // ジャケット写真の選択
                OutlinedButton(
                    onClick = onSelectCover,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ジャケット写真を選択")
                }

                // ジャケット写真を削除する
                OutlinedButton(
                    onClick = {
                        onEditCoverUriChange(null)
                        onEditCoverRemovedChange(true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ジャケット写真を削除")
                }

                Text(
                    text = if (editCoverUri != null) {
                        "ジャケット写真を選択済み"
                    } else {
                        "ジャケット写真は未選択"
                    },
                    style = MaterialTheme.typography.bodySmall
                )

                // 選択したジャケット写真のプレビュー
                if (editCoverUri != null) {
                    if (editCoverBitmap != null) {
                        Image(
                            bitmap = editCoverBitmap!!.asImageBitmap(),
                            contentDescription = "選択したジャケット写真",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("画像を読み込めませんでした")
                    }
                }

                OutlinedTextField(
                    value = editSongTitle,
                    onValueChange = onEditSongTitleChange,
                    label = { Text("曲名") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = editSongArtist,
                    onValueChange = onEditSongArtistChange,
                    label = { Text("アーティスト名") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // BPM
                Column {
                    Text("BPM（テンポ）")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("速め", "普通", "遅め").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = editBpmText == option,
                                    onClick = { onEditBpmTextChange(option) }
                                )
                                Text(option)
                            }
                        }
                    }
                }

                // 明るさ
                Column {
                    Text("明るさ")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("明るめ", "普通", "暗め").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = editBrightnessHzText == option,
                                    onClick = { onEditBrightnessHzTextChange(option) }
                                )
                                Text(option)
                            }
                        }
                    }
                }

                // 平均音量
                Column {
                    Text("平均音量")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("大きめ", "中", "小さめ").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = editAverageVolumeText == option,
                                    onClick = { onEditAverageVolumeTextChange(option) }
                                )
                                Text(option)
                            }
                        }
                    }
                }

                // 音量変化
                Column {
                    Text("音量変化")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("大きめ", "中", "小さめ").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = editVolumeVariationText == option,
                                    onClick = { onEditVolumeVariationTextChange(option) }
                                )
                                Text(option)
                            }
                        }
                    }
                }

                // キー分析
                Column {
                    Text("キー分析")

                    Box {
                        OutlinedButton(
                            onClick = {
                                onEditSongKeyMenuExpandedChange(true)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (editSongKey.isBlank()) {
                                    "キーを選択"
                                } else {
                                    editSongKey
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = editSongKeyMenuExpanded,
                            onDismissRequest = {
                                onEditSongKeyMenuExpandedChange(false)
                            }
                        ) {
                            listOf(
                                "未設定",
                                "C Major",
                                "C# Major",
                                "D Major",
                                "Eb Major",
                                "E Major",
                                "F Major",
                                "F# Major",
                                "G Major",
                                "Ab Major",
                                "A Major",
                                "Bb Major",
                                "B Major",
                                "C Minor",
                                "C# Minor",
                                "D Minor",
                                "Eb Minor",
                                "E Minor",
                                "F Minor",
                                "F# Minor",
                                "G Minor",
                                "G# Minor",
                                "A Minor",
                                "Bb Minor",
                                "B Minor"
                            ).forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(option)
                                    },
                                    onClick = {
                                        onEditSongKeyChange(
                                            if (option == "未設定") "" else option
                                        )
                                        onEditSongKeyMenuExpandedChange(false)
                                    }
                                )
                            }
                        }
                    }
                }



            }
        },
        dismissButton = {
            TextButton(onClick = onReset) {
                Text("初期化")
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("保存")
            }
        }
    )
}