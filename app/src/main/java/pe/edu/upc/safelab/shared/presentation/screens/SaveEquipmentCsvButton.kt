package pe.edu.upc.safelab.shared.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pe.edu.upc.safelab.common.tr
import pe.edu.upc.safelab.shared.infrastructure.http.SafeLabApi

/** Saves only selected, already-authorized equipment fields using Android's document picker. */
@Composable
fun SaveEquipmentCsvButton(rows: List<JSONObject>, language: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var writing by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val snapshot = pending
        pending = null
        if (uri != null && snapshot != null && snapshot.first == SafeLabApi.sessionRevision) {
            writing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri, "wt")
                            ?: error("Unable to open document")
                        stream.bufferedWriter(Charsets.UTF_8).use { it.write(snapshot.second) }
                    }
                    Toast.makeText(context, tr(language, "CSV saved", "Archivo CSV guardado"), Toast.LENGTH_SHORT).show()
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) {
                    Toast.makeText(context, tr(language, "Could not save CSV", "No se pudo guardar el CSV"), Toast.LENGTH_LONG).show()
                } finally { writing = false }
            }
        }
    }
    OutlinedButton(enabled = rows.isNotEmpty() && pending == null && !writing, onClick = {
        val columns = listOf("id", "name", "category", "location", "status")
        fun cell(value: String): String {
            val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@') ||
                value.firstOrNull() in listOf('\t', '\r', '\n')) "'" + value else value
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
        val csv = columns.joinToString(",") + "\r\n" + rows.joinToString("\r\n") { row ->
            columns.joinToString(",") { cell(row.optString(it)) }
        }
        pending = SafeLabApi.sessionRevision to csv
        try { launcher.launch("safelab-equipment.csv") }
        catch (_: Exception) {
            pending = null
            Toast.makeText(context, tr(language, "File picker unavailable", "Selector de archivos no disponible"), Toast.LENGTH_LONG).show()
        }
    }) { Text(tr(language, "Save CSV file", "Guardar archivo CSV")) }
}
