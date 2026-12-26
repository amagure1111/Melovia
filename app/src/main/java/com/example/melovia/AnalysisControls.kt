package xyz.amayadori.melovia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AnalysisControls(
    // BPM分析
    isAnalyzing: Boolean,
    bpmResult: String,
    batchBpmResult: String,
    onAnalyzeBpm: () -> Unit,
    onAnalyzeAllBpm: () -> Unit,

    // 音量分析
    isVolumeAnalyzing: Boolean,
    volumeResult: String,
    batchVolumeResult: String,
    onAnalyzeVolume: () -> Unit,
    onAnalyzeAllVolume: () -> Unit,

    // 明るさ分析
    isBrightnessAnalyzing: Boolean,
    brightnessResult: String,
    batchBrightnessResult: String,
    onAnalyzeBrightness: () -> Unit,
    onAnalyzeAllBrightness: () -> Unit,

    // キー分析
    isKeyAnalyzing: Boolean,
    keyAnalysisStatus: String,
    onAnalyzeCurrentKey: () -> Unit,
    onAnalyzeAllKeys: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // BPM分析
        Button(
            onClick = onAnalyzeBpm,
            enabled = !isAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isAnalyzing) "分析中..." else "BPMを分析"
            )
        }

        if (bpmResult.isNotEmpty()) {
            Text(
                text = bpmResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }


        // 全曲BPM分析
        Button(
            onClick = onAnalyzeAllBpm,
            enabled = !isAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isAnalyzing) "全曲BPM分析中..." else "全曲BPM分析"
            )
        }

        if (batchBpmResult.isNotEmpty()) {
            Text(
                text = batchBpmResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 音量分析
        Button(
            onClick = onAnalyzeVolume,
            enabled = !isVolumeAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isVolumeAnalyzing) "分析中..." else "音量を分析"
            )
        }

        if (volumeResult.isNotEmpty()) {
            Text(
                text = volumeResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // 全曲音量分析
        Button(
            onClick = onAnalyzeAllVolume,
            enabled = !isVolumeAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isVolumeAnalyzing) {
                    "全曲音量分析中..."
                } else {
                    "全曲音量分析"
                }
            )
        }

        if (batchVolumeResult.isNotEmpty()) {
            Text(
                text = batchVolumeResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 明るさ分析
        Button(
            onClick = onAnalyzeBrightness,
            enabled = !isBrightnessAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isBrightnessAnalyzing) {
                    "分析中..."
                } else {
                    "明るさを分析"
                }
            )
        }

        if (brightnessResult.isNotEmpty()) {
            Text(
                text = brightnessResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }



        // 全曲明るさ分析
        Button(
            onClick = onAnalyzeAllBrightness,
            enabled = !isBrightnessAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isBrightnessAnalyzing) {
                    "全曲明るさ分析中..."
                } else {
                    "全曲明るさ分析"
                }
            )
        }

        if (batchBrightnessResult.isNotEmpty()) {
            Text(
                text = batchBrightnessResult,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 現在再生中の1曲だけをキー分析
        Button(
            onClick = onAnalyzeCurrentKey,
            enabled = !isKeyAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isKeyAnalyzing) {
                    "キー分析中..."
                } else {
                    "キーを分析"
                }
            )
        }

        // 全曲キー分析
        Button(
            onClick = onAnalyzeAllKeys,
            enabled = !isKeyAnalyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isKeyAnalyzing) {
                    "全曲キー分析中..."
                } else {
                    "全曲キー分析"
                }
            )
        }

        if (keyAnalysisStatus.isNotEmpty()) {
            Text(
                text = keyAnalysisStatus,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
