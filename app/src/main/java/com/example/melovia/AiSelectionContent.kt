package xyz.amayadori.melovia

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp

@Composable
fun AiSelectionContent(
    naturalLanguageRequest: String,
    onNaturalLanguageRequestChange: (String) -> Unit,
    voiceInputStatus: String,
    onVoiceInputClick: () -> Unit,
    canRunAiSelection: Boolean,
    onAiSelectionClick: () -> Unit,
    bpmCandidateResponse: String,
    volumeVariationConditionResponse: String,
    brightnessConditionResponse: String,
    averageVolumeConditionResponse: String

) {
    Spacer(Modifier.height(4.dp))

    Text("AI選曲機能",
            style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp
            )
    )

    Spacer(Modifier.height(4.dp))

    OutlinedTextField(
        value = naturalLanguageRequest,
        onValueChange = onNaturalLanguageRequestChange,
        label = {
            Text("どんな曲を聴きたいですか？")
        },
        placeholder = {
            Text("例：夜に落ち着いて作業したい")
        },
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = onVoiceInputClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("音声で依頼する")
    }

    if (voiceInputStatus.isNotEmpty()) {
        Text(voiceInputStatus)
    }
    Button(
        onClick = onAiSelectionClick,
        enabled = canRunAiSelection,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("AIの条件で候補曲を抽出する")
    }

    if (bpmCandidateResponse.isNotEmpty()) {
        Text(
            text = bpmCandidateResponse,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium
        )
    }

    if (volumeVariationConditionResponse.isNotEmpty()) {
        Text(
            text = volumeVariationConditionResponse,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium
        )
    }

    if (brightnessConditionResponse.isNotEmpty()) {
        Text(
            text = brightnessConditionResponse,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium
        )
    }

    if (averageVolumeConditionResponse.isNotEmpty()) {
        Text(
            text = averageVolumeConditionResponse,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium
        )
    }


}