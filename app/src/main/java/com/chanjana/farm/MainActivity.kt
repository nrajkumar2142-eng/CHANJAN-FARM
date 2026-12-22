package com.chanjana.farm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Animal(val tag: String, val name: String, val breed: String, val sex: String, val dob: String, val weight: String, val price: Double)
data class Entry(val kind: String, val details: String, val amount: Double, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("chanjana_farm", MODE_PRIVATE)
        fun loadAnimals(): List<Animal> = runCatching {
            val a = JSONArray(prefs.getString("animals", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let {
                Animal(it.optString("tag"), it.optString("name"), it.optString("breed"), it.optString("sex"), it.optString("dob"), it.optString("weight"), it.optDouble("price"))
            } }
        }.getOrDefault(emptyList())
        fun loadEntries(): List<Entry> = runCatching {
            val a = JSONArray(prefs.getString("entries", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let {
                Entry(it.optString("kind"), it.optString("details"), it.optDouble("amount"), it.optString("date"))
            } }
        }.getOrDefault(emptyList())
        setContent {
            var animals by remember { mutableStateOf(loadAnimals()) }
            var entries by remember { mutableStateOf(loadEntries()) }
            var tab by remember { mutableIntStateOf(0) }
            var tag by remember { mutableStateOf("") }
            var animalName by remember { mutableStateOf("") }
            var breed by remember { mutableStateOf("உள்ளூர்") }
            var sex by remember { mutableStateOf("பெண்") }
            var dob by remember { mutableStateOf("") }
            var weight by remember { mutableStateOf("") }
            var purchase by remember { mutableStateOf("") }
            var kind by remember { mutableStateOf("தீவனம்") }
            var details by remember { mutableStateOf("") }
            var amount by remember { mutableStateOf("") }
            var date by remember { mutableStateOf("") }
            var message by remember { mutableStateOf("") }
            val income = entries.filter { it.kind == "விற்பனை வரவு" }.sumOf { it.amount }
            val expense = entries.filter { it.kind != "விற்பனை வரவு" }.sumOf { it.amount }

            fun saveAnimals() {
                val a = JSONArray()
                animals.forEach { x -> a.put(JSONObject().put("tag", x.tag).put("name", x.name).put("breed", x.breed).put("sex", x.sex).put("dob", x.dob).put("weight", x.weight).put("price", x.price)) }
                prefs.edit().putString("animals", a.toString()).apply()
            }
            fun saveEntries() {
                val a = JSONArray()
                entries.forEach { x -> a.put(JSONObject().put("kind", x.kind).put("details", x.details).put("amount", x.amount).put("date", x.date)) }
                prefs.edit().putString("entries", a.toString()).apply()
            }

            MaterialTheme {
                Scaffold { pad ->
                    Column(Modifier.padding(pad).fillMaxSize().padding(14.dp)) {
                        Text("🐐 CHANJANA FARM", style = MaterialTheme.typography.headlineSmall)
                        Text("ஆடு பண்ணை மேலாண்மை • Offline")
                        Spacer(Modifier.height(10.dp))
                        TabRow(selectedTabIndex = tab) {
                            listOf("முகப்பு", "ஆடுகள்", "வரவு செலவு").forEachIndexed { i, s ->
                                Tab(selected = tab == i, onClick = { tab = i; message = "" }, text = { Text(s) })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
                        when (tab) {
                            0 -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                                    Text("மொத்த ஆடுகள்", style = MaterialTheme.typography.titleMedium)
                                    Text("${animals.size}", style = MaterialTheme.typography.headlineLarge)
                                } }
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                                    Text("மொத்த வரவு", style = MaterialTheme.typography.titleMedium)
                                    Text("₹${"%.2f".format(income)}", style = MaterialTheme.typography.headlineSmall)
                                    Text("மொத்த செலவு  ₹${"%.2f".format(expense)}")
                                    Text("லாபம் / நட்டம்  ₹${"%.2f".format(income - expense)}", style = MaterialTheme.typography.titleLarge)
                                } }
                                Text("குறிப்பு: உங்கள் பதிவுகள் இந்த மொபைலில் offline-ஆக சேமிக்கப்படும். Online backup இன்னும் இணைக்கப்படவில்லை.")
                            }
                            1 -> Column(Modifier.fillMaxSize()) {
                                Text("புதிய ஆடு பதிவு", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(tag, { tag = it }, label = { Text("ஆடு ID / Tag எண் *") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(animalName, { animalName = it }, label = { Text("ஆட்டின் பெயர்") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(breed, { breed = it }, label = { Text("இனம் (உதா: தலைச்சேரி)") }, modifier = Modifier.fillMaxWidth())
                                    Text("பாலினம்")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("பெண்", "ஆண்").forEach { s -> FilterChip(selected = sex == s, onClick = { sex = s }, label = { Text(s) }) }
                                    }
                                    OutlinedTextField(dob, { dob = it }, label = { Text("பிறந்த தேதி (DD-MM-YYYY)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(weight, { weight = it }, label = { Text("எடை (kg)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(purchase, { purchase = it }, label = { Text("வாங்கிய விலை ₹") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = {
                                        val p = purchase.toDoubleOrNull() ?: 0.0
                                        if (tag.isBlank()) message = "ஆடு ID கட்டாயம்"
                                        else if (animals.any { it.tag.equals(tag.trim(), true) }) message = "இந்த ID ஏற்கனவே உள்ளது"
                                        else {
                                            animals = animals + Animal(tag.trim(), animalName.trim(), breed.trim(), sex, dob.trim(), weight.trim(), p)
                                            saveAnimals()
                                            tag = ""; animalName = ""; dob = ""; weight = ""; purchase = ""
                                            message = "ஆடு விவரம் சேமிக்கப்பட்டது"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("ஆட்டை சேமிக்கவும்") }
                                    Divider()
                                    Text("பதிவு செய்த ஆடுகள் (${animals.size})", style = MaterialTheme.typography.titleMedium)
                                    animals.asReversed().forEach { a ->
                                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                                            Text("${a.tag} • ${a.name}", style = MaterialTheme.typography.titleMedium)
                                            Text("${a.breed} • ${a.sex} • ${a.weight} kg")
                                            Text("பிறந்த தேதி: ${a.dob.ifBlank { "பதிவு இல்லை" }}")
                                            Text("வாங்கிய விலை: ₹${"%.2f".format(a.price)}")
                                        } }
                                    }
                                }
                            }
                            else -> Column(Modifier.fillMaxSize()) {
                                Text("வரவு / செலவு பதிவு", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("தீவனம்", "மருத்துவம்", "மற்ற செலவு", "விற்பனை வரவு").forEach { s ->
                                            FilterChip(selected = kind == s, onClick = { kind = s }, label = { Text(s) })
                                        }
                                    }
                                    OutlinedTextField(details, { details = it }, label = { Text("விவரம்") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(amount, { amount = it }, label = { Text("தொகை ₹") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(date, { date = it }, label = { Text("தேதி (DD-MM-YYYY)") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = {
                                        val n = amount.toDoubleOrNull()
                                        if (details.isBlank() || n == null || n <= 0) message = "விவரம் மற்றும் சரியான தொகையை உள்ளிடுங்கள்"
                                        else {
                                            entries = entries + Entry(kind, details.trim(), n, date.trim())
                                            saveEntries()
                                            details = ""; amount = ""; date = ""
                                            message = "பதிவு சேமிக்கப்பட்டது"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("சேமிக்கவும்") }
                                    Divider()
                                    Text("பதிவுகள் (${entries.size})", style = MaterialTheme.typography.titleMedium)
                                    entries.asReversed().forEach { e ->
                                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                                            Text("${e.kind} • ${e.date}", style = MaterialTheme.typography.titleMedium)
                                            Text(e.details)
                                            Text("₹${"%.2f".format(e.amount)}")
                                        } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
