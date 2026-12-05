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
import com.example.util.CountryOption
import com.example.util.countryOptions
import com.example.util.countryOptionForName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

private data class WorldStateGroup(val countryId: Int, val states: List<String>)

private suspend fun loadWorldStates(): Pair<Map<String, Int>, Map<Int, List<String>>> = withContext(Dispatchers.IO) {
    fun read(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 20000
            requestMethod = "GET"
        }
        return try { connection.inputStream.bufferedReader().use { it.readText() } }
        finally { connection.disconnect() }
    }
    val countriesJson = JSONArray(read("https://raw.githubusercontent.com/D3OXY/country-state-data/main/countries.json"))
    val countryIds = buildMap {
        for (i in 0 until countriesJson.length()) {
            val item = countriesJson.getJSONObject(i)
            put(item.optString("iso2").uppercase(), item.optInt("id"))
        }
    }
    val statesJson = JSONArray(read("https://raw.githubusercontent.com/D3OXY/country-state-data/main/states.json"))
    val statesById = buildMap {
        for (i in 0 until statesJson.length()) {
            val item = statesJson.getJSONObject(i)
            val stateArray = item.optJSONArray("states") ?: JSONArray()
            val names = buildList {
                for (j in 0 until stateArray.length()) {
                    val name = stateArray.getJSONObject(j).optString("name").trim()
                    if (name.isNotBlank()) add(name)
                }
            }.distinct().sorted()
            put(item.optInt("id"), names)
        }
    }
    countryIds to statesById
}

@Composable
fun FamilyLocationPicker(
    currentValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var countryQuery by remember { mutableStateOf("") }
    var stateQuery by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf<CountryOption?>(null) }
    var selectedState by remember { mutableStateOf<String?>(null) }
    var countryIds by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var statesById by remember { mutableStateOf<Map<Int, List<String>>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentValue) {
        val saved = currentValue.trim()
        if (saved.isNotBlank()) {
            val country = countryOptions.firstOrNull { saved.contains(it.name, ignoreCase = true) }
                ?: countryOptionForName(saved)
            if (country != null) {
                selectedCountry = country
                val remainder = saved.replace(country.flag, "").replace(country.name, "", ignoreCase = true)
                    .trim().trimStart(',', '·', '-', ' ')
                if (remainder.isNotBlank()) selectedState = remainder
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val data = loadWorldStates()
            countryIds = data.first
            statesById = data.second
        } catch (e: Exception) {
            loadError = "Could not load the worldwide state list. Check your internet connection and try again."
        } finally {
            loading = false
        }
    }

    val countries = remember(countryQuery) {
        countryOptions.filter { it.name.contains(countryQuery.trim(), ignoreCase = true) ||
            it.code.contains(countryQuery.trim(), ignoreCase = true) }.take(250)
    }
    val states = remember(selectedCountry, countryIds, statesById, stateQuery) {
        val id = selectedCountry?.let { countryIds[it.code] }
        (id?.let { statesById[it] } ?: emptyList()).filter { it.contains(stateQuery.trim(), ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Family Location", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = countryQuery, onValueChange = { countryQuery = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Search country") }
                )
                Text("Country", style = MaterialTheme.typography.titleSmall)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 160.dp)) {
                    items(countries, key = { it.code }) { country ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selectedCountry = country
                                selectedState = null
                                stateQuery = ""
                            }.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(country.flag)
                            Text(country.name, modifier = Modifier.weight(1f))
                            if (selectedCountry?.code == country.code) Text("✓", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (selectedCountry != null) {
                    Text("State / Province / Region", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = stateQuery, onValueChange = { stateQuery = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Search state or province") }
                    )
                    when {
                        loading -> CircularProgressIndicator(Modifier.size(24.dp))
                        loadError != null -> Text(loadError!!, color = MaterialTheme.colorScheme.error)
                        states.isEmpty() -> Text("No state list available for this country. You can still save the country.")
                        else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 170.dp)) {
                            items(states, key = { it }) { state ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { selectedState = state }.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(state)
                                    if (selectedState == state) Text("✓", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                val chosenLabel = if (selectedCountry != null) {
                    listOfNotNull(selectedCountry!!.flag + " " + selectedCountry!!.name, selectedState).joinToString(", ")
                } else ""
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(
                        enabled = selectedCountry != null && (!loading) && (states.isEmpty() || selectedState != null),
                        onClick = { onSave(chosenLabel) }
                    ) { Text("Save") }
                }
            }
        }
    }
}
