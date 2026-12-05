package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.util.countryOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

private data class FamilyPlaceResult(
    val title: String,
    val subtitle: String,
    val flag: String,
    val fullLabel: String
)

private suspend fun searchFamilyPlaces(query: String): List<FamilyPlaceResult> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val url = URL("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=8&q=" + encoded)
    val connection = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 10000
        readTimeout = 15000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "YunaAndroid/1.0 (family-location-search)")
        setRequestProperty("Accept-Language", "en")
    }
    try {
        val json = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        buildList {
            for (i in 0 until json.length()) {
                val item = json.getJSONObject(i)
                val address = item.optJSONObject("address")
                val country = address?.optString("country").orEmpty()
                val code = address?.optString("country_code").orEmpty().uppercase()
                val flag = countryOptions.firstOrNull { it.code == code }?.flag.orEmpty()
                val place = listOf("city", "town", "village", "municipality", "suburb")
                    .mapNotNull { address?.optString(it) }
                    .firstOrNull { it.isNotBlank() }
                    ?: item.optString("name").ifBlank { item.optString("display_name").substringBefore(",") }
                val state = address?.optString("state").orEmpty()
                val label = listOf(place, state, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                val subtitle = listOf(state, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                if (label.isNotBlank()) add(FamilyPlaceResult(place, subtitle, flag, label))
            }
        }.distinctBy { it.fullLabel }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun FamilyLocationPicker(
    currentValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<FamilyPlaceResult>>(emptyList()) }
    var selected by remember { mutableStateOf<FamilyPlaceResult?>(null) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        selected = null
        if (query.trim().length < 2) {
            results = emptyList()
            searching = false
            error = null
        } else {
            delay(500)
            searching = true
            error = null
            try {
                results = searchFamilyPlaces(query)
                if (results.isEmpty()) error = "No matching places found. Try another spelling."
            } catch (e: Exception) {
                results = emptyList()
                error = "Location search failed. Check your internet connection and try again."
            } finally {
                searching = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Family Location", style = MaterialTheme.typography.titleLarge)
                Text("Search a city, state, region or country by name, then select a match.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search location") },
                    placeholder = { Text("e.g. Munger, Bihar or London") }
                )
                if (searching) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
                selected?.let {
                    Text("Selected: " + it.flag + " " + it.fullLabel, color = MaterialTheme.colorScheme.primary)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                    items(results, key = { it.fullLabel }) { place ->
                        Column(
                            Modifier.fillMaxWidth().clickable { selected = place }.padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(place.flag + " " + place.title, style = MaterialTheme.typography.bodyLarge)
                            if (place.subtitle.isNotBlank()) Text(place.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            if (selected?.fullLabel == place.fullLabel) Text("Selected", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                        HorizontalDivider()
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(enabled = selected != null && !searching, onClick = {
                        selected?.let { onSave(it.flag + " " + it.fullLabel) }
                    }) { Text("Select location") }
                }
            }
        }
    }
}
