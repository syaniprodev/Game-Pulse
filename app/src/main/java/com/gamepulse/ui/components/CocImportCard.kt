package com.gamepulse.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.data.importer.CocDataCatalog
import com.gamepulse.data.importer.CocExportParser
import com.gamepulse.data.importer.CocExportPreview
import com.gamepulse.data.importer.CocParseResult
import com.gamepulse.data.importer.incompatibleCategory
import com.gamepulse.data.importer.suggestedVillage
import com.gamepulse.data.importer.toUpgradeTimers
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.model.requiredVillage
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.formatTimestamp
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toLabel
import com.gamepulse.ui.util.toMessage
import com.gamepulse.ui.util.toVillageLabel
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CocImportCard(
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: suspend (List<UpgradeTimer>) -> Result<Unit>
) {
    val parser = remember { CocExportParser() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var json by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CocExportPreview?>(null) }
    var sectionVillages by remember { mutableStateOf<Map<String, VillageType>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var applying by remember { mutableStateOf(false) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching { readExportText(context, uri) }.getOrNull()
                }
                if (text == null) {
                    error = "Gagal membaca file export."
                } else {
                    json = text
                    preview = null
                    sectionVillages = emptyMap()
                    error = null
                    status = null
                }
            }
        }
    }

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Data import", color = textColor, fontWeight = FontWeight.Bold)
        Text(
            "Tempel JSON export dari Settings -> More Settings -> Data Export. Pilih desa untuk setiap bagian yang punya timer. Re-import mengganti timer hasil import, bukan timer manual.",
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = json,
            onValueChange = {
                json = it
                preview = null
                sectionVillages = emptyMap()
                error = null
                status = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("JSON export") },
            minLines = 4,
            maxLines = 8
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Parser v${CocExportParser.PARSER_VERSION} · struktur diverifikasi sebelum disimpan",
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = { filePicker.launch(arrayOf("*/*")) }
            ) { Text("Pilih file") }
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    when (val result = parser.parse(json)) {
                        is CocParseResult.Failure -> {
                            preview = null
                            error = result.error.toMessage()
                            status = null
                        }
                        is CocParseResult.Success -> {
                            preview = result.preview
                            sectionVillages = result.preview.sections
                                .mapNotNull { section ->
                                    section.suggestedVillage()?.let { section.key to it }
                                }
                                .toMap()
                            error = null
                            status = null
                        }
                    }
                },
                enabled = json.isNotBlank()
            ) { Text("Preview") }
        }
        preview?.let { current ->
            Spacer(Modifier.height(4.dp))
            Text(
                "${current.sections.sumOf { it.entries.size }} timer aktif · ${current.ignoredEntries} entri tanpa timer",
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                current.exportedAt?.let { "Export: ${formatTimestamp(it)} · timer dihitung dari timestamp export" }
                    ?: "Timestamp export tidak ada; timer dihitung dari waktu import.",
                color = subColor,
                fontSize = 10.sp
            )
            if (current.unknownEntryKeys.isNotEmpty()) {
                Text(
                    "Field tambahan diabaikan: ${current.unknownEntryKeys.joinToString()}",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            if (current.sections.isEmpty()) {
                Text(
                    "Tidak ada timer aktif. Import akan menghapus timer hasil import sebelumnya.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            current.sections.forEach { section ->
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.045f))
                        .padding(10.dp)
                ) {
                    Text(
                        section.key,
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("${section.entries.size} timer", color = subColor, fontSize = 10.sp)
                    Text(
                        section.entries.take(3).joinToString { entry ->
                            CocDataCatalog.item(entry.dataId)?.name ?: "Data #${entry.dataId}"
                        } + if (section.entries.size > 3) " +${section.entries.size - 3}" else "",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    GameSegmentedControl(
                        options = VillageType.entries,
                        selected = sectionVillages[section.key],
                        onSelect = { option ->
                            sectionVillages = sectionVillages + (section.key to option)
                            error = null
                        },
                        label = { it.toVillageLabel() },
                        accent = accent.primary,
                        textColor = textColor,
                        fontSize = 10
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val missingVillage = current.sections.any { sectionVillages[it.key] == null }
                    val incompatible = current.sections.firstNotNullOfOrNull { section ->
                        val village = sectionVillages[section.key] ?: return@firstNotNullOfOrNull null
                        section.incompatibleCategory(village)?.let { section to it }
                    }
                    if (missingVillage) {
                        error = "Pilih Home Village atau Builder Base untuk setiap bagian timer."
                    } else if (incompatible != null) {
                        val (section, category) = incompatible
                        error = "Bagian ${section.key}: ${category.toLabel()} hanya ada di ${category.requiredVillage()?.toVillageLabel()}."
                    } else {
                        try {
                            val now = Instant.now()
                            val timers = current.sections.flatMap { section ->
                                section.toUpgradeTimers(
                                    villageType = sectionVillages.getValue(section.key),
                                    importedAt = now,
                                    exportedAt = current.exportedAt
                                )
                            }
                            applying = true
                            scope.launch {
                                onApply(timers).fold(
                                    onSuccess = {
                                        status = if (timers.isEmpty()) {
                                            "Tidak ada timer aktif. Timer hasil import lama dihapus."
                                        } else {
                                            "${timers.size} timer Clash diimport."
                                        }
                                        json = ""
                                        preview = null
                                        sectionVillages = emptyMap()
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: "Gagal menyimpan hasil import." }
                                )
                                applying = false
                            }
                        } catch (e: RuntimeException) {
                            applying = false
                            error = e.message ?: "Data timer tidak valid."
                        }
                    }
                },
                enabled = !applying
            ) { Text(if (applying) "Menyimpan..." else "Terapkan import") }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
        status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun readExportText(context: Context, uri: Uri): String {
    val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }
    return stream.bufferedReader().use { reader ->
        val out = StringBuilder()
        val buffer = CharArray(8192)
        while (out.length <= CocExportParser.DEFAULT_MAX_CHARS) {
            val read = reader.read(buffer)
            if (read < 0) break
            out.append(buffer, 0, read)
        }
        out.toString()
    }
}
