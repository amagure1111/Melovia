package xyz.amayadori.melovia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.ColumnScope
import android.media.MediaMetadataRetriever

@Composable
fun ColumnScope.FullPlayerArtworkContent(
    currentSong: Song?,
    coverArtRefreshKey: Int,
    isLandscape: Boolean
) {

    val context = LocalContext.current

    // 再生中の曲のアルバム画像を取得
    // 再生中の曲のアルバム画像を取得
    // カスタム画像があれば優先し、なければ元の画像を使う
    val albumArtBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = currentSong?.id,
        key2 = coverArtRefreshKey
    ) {
        val song = currentSong

        value = withContext(Dispatchers.IO) {
            // 1. カスタムジャケットを取得
            val customCoverBitmap = song?.let { current ->
                val savedUri = context
                    .getSharedPreferences("custom_cover_data", 0)
                    .getString(current.id.toString(), null)

                savedUri?.let { uriString ->
                    runCatching {
                        context.contentResolver
                            .openInputStream(android.net.Uri.parse(uriString))
                            ?.use { inputStream ->
                                BitmapFactory.decodeStream(inputStream)
                            }
                    }.getOrNull()
                }
            }

            if (customCoverBitmap != null) {
                customCoverBitmap
            } else {
                // 2. MediaStoreから元のアルバムアートを取得
                val originalAlbumArtBitmap =
                    if (song == null || song.albumId < 0L) {
                        null
                    } else {
                        runCatching {
                            val albumArtUri = android.net.Uri.parse(
                                "content://media/external/audio/albumart/${song.albumId}"
                            )

                            context.contentResolver
                                .openInputStream(albumArtUri)
                                ?.use { inputStream ->
                                    BitmapFactory.decodeStream(inputStream)
                                }
                        }.getOrNull()
                    }

                if (originalAlbumArtBitmap != null) {
                    originalAlbumArtBitmap
                } else {
                    // 3. 音楽ファイルに埋め込まれたジャケットを取得
                    song?.let { current ->
                        runCatching {
                            val retriever = MediaMetadataRetriever()

                            try {
                                retriever.setDataSource(context, current.uri)

                                val embeddedPicture = retriever.embeddedPicture

                                if (embeddedPicture != null) {
                                    BitmapFactory.decodeByteArray(
                                        embeddedPicture,
                                        0,
                                        embeddedPicture.size
                                    )
                                } else {
                                    null
                                }
                            } finally {
                                retriever.release()
                            }
                        }.getOrNull()
                    }
                }
            }
        }
    }
    // 今回は仮の表示。
    // 次の工程で実際のアルバムアートに置き換える。
    if (isLandscape) {
        // 横画面：左にジャケット、右に楽曲情報
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左側：ジャケット画像
            BoxWithConstraints(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val albumArtSize = minOf(
                    maxWidth * 0.95f,
                    maxHeight * 0.85f
                )

                Surface(
                    modifier = Modifier.size(albumArtSize),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (albumArtBitmap != null) {
                            Image(
                                bitmap = albumArtBitmap!!.asImageBitmap(),
                                contentDescription = "アルバムジャケット",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = "♫",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 右側：曲名とアーティスト名
            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currentSong?.title
                        ?: "曲が選択されていません",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.basicMarquee()
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                Text(
                    text = currentSong?.artist ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        // 縦画面：現在の配置を維持
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val albumArtSize = minOf(
                maxWidth * 0.72f,
                maxHeight * 0.70f
            )

            Surface(
                modifier = Modifier.size(albumArtSize),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (albumArtBitmap != null) {
                        Image(
                            bitmap = albumArtBitmap!!.asImageBitmap(),
                            contentDescription = "アルバムジャケット",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = "♫",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        Text(
            text = currentSong?.title
                ?: "曲が選択されていません",
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.basicMarquee()
        )

        Spacer(
            modifier = Modifier.height(6.dp)
        )

        Text(
            text = currentSong?.artist ?: "",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

}

