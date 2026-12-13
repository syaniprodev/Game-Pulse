package com.gamepulse.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.data.ocr.OcrEngine
import com.gamepulse.data.ocr.OcrResult
import com.gamepulse.data.ocr.ScreenshotParseResult
import com.gamepulse.data.ocr.ScreenshotValueParser
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Optional local OCR input. A value is saved only after the user selects a
 * candidate and presses Simpan; the image itself is never stored or uploaded.
 */
@Composable
fun ScreenshotImportCard(
    config: ResourceConfig,
    ocrEngine: OcrEngine,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onSaveValue: suspend (Int) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var parsed by remember { mutableStateOf<ScreenshotParseResult?>(null) }
    var selectedValue by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            parsed = null
            selectedValue = null
            message = null
            error = null
            scope.launch {
                busy = true
                when (val result = withContext(Dispatchers.IO) { ocrEngine.recognize(uri) }) {
                    is OcrResult.Success -> {
                        val reading = ScreenshotValueParser.parse(
                            text = result.text,
                            resourceType = config.resourceType,
                            configuredMaximum = config.maximum
                        )
                        parsed = reading
                        selectedValue = reading.candidates.firstOrNull()?.value
                        if (reading.candidates.isEmpty()) {
                            error = "Nilai ${config.resourceType.toLabel()} tidak ditemukan pada gambar."
                        }
                    }
                    is OcrResult.Failure -> error = result.message
                }
                busy = false
            }
        }
    }

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Import screenshot (OCR)", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Opsional. Pilih gambar sendiri; OCR berjalan di perangkat dan gambar tidak diunggah atau disimpan. Nilai hanya disimpan setelah dikonfirmasi.",
            color = subColor,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !busy
            ) { Text("Pilih gambar") }
            if (busy) {
                Text("Membaca gambar...", color = subColor, fontSize = 11.sp)
            }
        }
        val reading = parsed
        if (reading != null && reading.candidates.isNotEmpty()) {
            Text("Pilih nilai yang terbaca:", color = textColor, fontSize = 11.sp)
            reading.candidates.forEach { candidate ->
                val selected = candidate.value == selectedValue
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                accent.primary.copy(alpha = 0.16f)
                            } else {
                                subColor.copy(alpha = 0.08f)
                            }
                        )
                        .selectable(
                            selected = selected,
                            role = androidx.compose.ui.semantics.Role.RadioButton,
                            onClick = { selectedValue = candidate.value }
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${candidate.value} / ${candidate.maximum ?: config.maximum}",
                            color = if (selected) accent.primary else textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            candidate.rawLine,
                            color = subColor,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
            reading.crystal?.let { crystal ->
                Text(
                    "Waveplate Crystal terbaca: $crystal (belum disimpan).",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            reading.notes.forEach { note ->
                Text(note, color = subColor, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    modifier = Modifier.minTouchTarget(),
                    onClick = {
                        val value = selectedValue
                        if (value != null) {
                            scope.launch {
                                saving = true
                                onSaveValue(value).fold(
                                    onSuccess = {
                                        message = "Nilai $value tersimpan dari screenshot."
                                        parsed = null
                                        selectedValue = null
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: "Gagal menyimpan nilai." }
                                )
                                saving = false
                            }
                        }
                    },
                    enabled = selectedValue != null && !saving
                ) { Text(if (saving) "Menyimpan..." else "Simpan ${selectedValue ?: ""}") }
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    onClick = {
                        parsed = null
                        selectedValue = null
                        error = null
                    }
                ) { Text("Batal") }
            }
        }
        if (reading != null && reading.candidates.isEmpty()) {
            reading.notes.forEach { note ->
                Text(note, color = subColor, fontSize = 10.sp)
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
    }
}
