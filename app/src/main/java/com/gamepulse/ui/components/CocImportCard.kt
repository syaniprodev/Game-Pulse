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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.R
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
import com.gamepulse.ui.util.labelRes
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toMessage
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
    val resources = LocalResources.current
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
                    error = resources.getString(R.string.clash_import_read_failed)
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
        Text(stringResource(R.string.clash_import_title), color = textColor, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.clash_import_description),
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
            label = { Text(stringResource(R.string.clash_import_json)) },
            minLines = 4,
            maxLines = 8
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.clash_import_version, CocExportParser.PARSER_VERSION),
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = { filePicker.launch(arrayOf("*/*")) }
            ) { Text(stringResource(R.string.clash_import_pick_file)) }
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    when (val result = parser.parse(json)) {
                        is CocParseResult.Failure -> {
                            preview = null
                            error = result.error.toMessage(resources)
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
            ) { Text(stringResource(R.string.clash_import_preview)) }
        }
        preview?.let { current ->
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    R.string.clash_import_summary,
                    current.sections.sumOf { it.entries.size },
                    current.ignoredEntries
                ),
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                current.exportedAt?.let { stringResource(R.string.clash_import_timestamp, formatTimestamp(it)) }
                    ?: stringResource(R.string.clash_import_no_timestamp),
                color = subColor,
                fontSize = 10.sp
            )
            if (current.unknownEntryKeys.isNotEmpty()) {
                Text(
                    stringResource(R.string.clash_import_ignored_fields, current.unknownEntryKeys.joinToString()),
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            if (current.sections.isEmpty()) {
                Text(
                    stringResource(R.string.clash_import_empty_warning),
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
                    val count = section.entries.size
                    Text(
                        pluralStringResource(R.plurals.clash_import_section_count, count, count),
                        color = subColor,
                        fontSize = 10.sp
                    )
                    val names = section.entries.take(3).joinToString { entry ->
                        CocDataCatalog.item(entry.dataId)?.name
                            ?: resources.getString(R.string.clash_import_unknown_item, entry.dataId)
                    }
                    Text(
                        if (count > 3) stringResource(R.string.clash_import_more_items, names, count - 3) else names,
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
                        label = { resources.getString(it.labelRes()) },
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
                        error = resources.getString(R.string.clash_import_missing_village)
                    } else if (incompatible != null) {
                        val (section, category) = incompatible
                        error = resources.getString(
                            R.string.clash_import_wrong_village,
                            section.key,
                            resources.getString(category.labelRes()),
                            category.requiredVillage()?.let { resources.getString(it.labelRes()) }.toString()
                        )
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
                                            resources.getString(R.string.clash_import_cleared)
                                        } else {
                                            resources.getQuantityString(R.plurals.clash_import_saved, timers.size, timers.size)
                                        }
                                        json = ""
                                        preview = null
                                        sectionVillages = emptyMap()
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: resources.getString(R.string.clash_import_save_failed) }
                                )
                                applying = false
                            }
                        } catch (e: RuntimeException) {
                            applying = false
                            error = e.message ?: resources.getString(R.string.clash_import_invalid_timer)
                        }
                    }
                },
                enabled = !applying
            ) { Text(stringResource(if (applying) R.string.action_saving else R.string.clash_import_apply)) }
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
