package com.chanjana.farm

import android.os.Bundle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import java.io.BufferedReader
import java.io.InputStreamReader
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Animal(
    val tag: String, val name: String, val breed: String, val sex: String,
    val dob: String, val weight: String, val price: Double,
    val sire: String = "", val dam: String = "",
    val category: String = "வளர்ப்பு", val color: String = "",
    val source: String = "", val purchaseDate: String = "", val notes: String = ""
)
data class Entry(val kind: String, val details: String, val amount: Double, val date: String)
data class FarmEvent(val tag: String, val type: String, val date: String, val notes: String, val reminder: String)
data class MilkRecord(val tag: String, val date: String, val morning: Double, val evening: Double)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("chanjana_farm", MODE_PRIVATE)
        fun loadAnimals(): List<Animal> = runCatching {
            val a = JSONArray(prefs.getString("animals", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
                Animal(o.optString("tag"), o.optString("name"), o.optString("breed"), o.optString("sex"),
                    o.optString("dob"), o.optString("weight"), o.optDouble("price"), o.optString("sire"), o.optString("dam"),
                    o.optString("category", "வளர்ப்பு"), o.optString("color"), o.optString("source"), o.optString("purchaseDate"), o.optString("notes"))
            } }
        }.getOrDefault(emptyList())
        fun loadEntries(): List<Entry> = runCatching {
            val a = JSONArray(prefs.getString("entries", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let {
                Entry(it.optString("kind"), it.optString("details"), it.optDouble("amount"), it.optString("date"))
            } }
        }.getOrDefault(emptyList())
        fun loadEvents(): List<FarmEvent> = runCatching {
            val a = JSONArray(prefs.getString("events", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let {
                FarmEvent(it.optString("tag"), it.optString("type"), it.optString("date"), it.optString("notes"), it.optString("reminder"))
            } }
        }.getOrDefault(emptyList())
        fun loadMilk(): List<MilkRecord> = runCatching {
            val a = JSONArray(prefs.getString("milk", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let {
                MilkRecord(it.optString("tag"), it.optString("date"), it.optDouble("morning"), it.optDouble("evening"))
            } }
        }.getOrDefault(emptyList())

        setContent {
            var animals by remember { mutableStateOf(loadAnimals()) }
            var entries by remember { mutableStateOf(loadEntries()) }
            var events by remember { mutableStateOf(loadEvents()) }
            var milk by remember { mutableStateOf(loadMilk()) }
            var tab by remember { mutableIntStateOf(0) }
            var tag by remember { mutableStateOf("") }
            var animalName by remember { mutableStateOf("") }
            var breed by remember { mutableStateOf("உள்ளூர்") }
            var sex by remember { mutableStateOf("பெண்") }
            var dob by remember { mutableStateOf("") }
            var weight by remember { mutableStateOf("") }
            var purchase by remember { mutableStateOf("") }
            var sire by remember { mutableStateOf("") }
            var dam by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("வளர்ப்பு") }
            var color by remember { mutableStateOf("") }
            var source by remember { mutableStateOf("") }
            var purchaseDate by remember { mutableStateOf("") }
            var animalNotes by remember { mutableStateOf("") }
            var kind by remember { mutableStateOf("தீவனம்") }
            var details by remember { mutableStateOf("") }
            var amount by remember { mutableStateOf("") }
            var date by remember { mutableStateOf("") }
            var eventTag by remember { mutableStateOf("") }
            var eventType by remember { mutableStateOf("தடுப்பூசி") }
            var eventDate by remember { mutableStateOf("") }
            var eventNotes by remember { mutableStateOf("") }
            var reminder by remember { mutableStateOf("") }
            var milkTag by remember { mutableStateOf("") }
            var milkDate by remember { mutableStateOf("") }
            var morning by remember { mutableStateOf("") }
            var evening by remember { mutableStateOf("") }
            var message by remember { mutableStateOf("") }
            var editingAnimal by remember { mutableStateOf<Animal?>(null) }
            var editName by remember { mutableStateOf("") }
            var editBreed by remember { mutableStateOf("") }
            var editWeight by remember { mutableStateOf("") }
            var editPrice by remember { mutableStateOf("") }
            var editSire by remember { mutableStateOf("") }
            var editDam by remember { mutableStateOf("") }

            val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
                if (uri != null) runCatching {
                    val root = JSONObject()
                    listOf("animals", "entries", "events", "milk").forEach { key ->
                        root.put(key, JSONArray(prefs.getString(key, "[]")))
                    }
                    contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
                    message = "Backup கோப்பு சேமிக்கப்பட்டது"
                }.onFailure { message = "Backup பிழை: ${it.message}" }
            }
            val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri != null) runCatching {
                    val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("கோப்பை படிக்க முடியவில்லை")
                    val root = JSONObject(raw)
                    val editor = prefs.edit()
                    listOf("animals", "entries", "events", "milk").forEach { key ->
                        if (root.has(key)) editor.putString(key, root.getJSONArray(key).toString())
                    }
                    editor.apply()
                    animals = loadAnimals(); entries = loadEntries(); events = loadEvents(); milk = loadMilk()
                    message = "Backup Restore வெற்றிகரமாக முடிந்தது"
                }.onFailure { message = "Restore பிழை: ${it.message}" }
            }

            val income = entries.filter { it.kind == "விற்பனை வரவு" }.sumOf { it.amount }
            val expense = entries.filter { it.kind != "விற்பனை வரவு" }.sumOf { it.amount }
            val totalMilk = milk.sumOf { it.morning + it.evening }

            fun saveAnimals() {
                val a = JSONArray()
                animals.forEach { x -> a.put(JSONObject().put("tag", x.tag).put("name", x.name).put("breed", x.breed)
                    .put("sex", x.sex).put("dob", x.dob).put("weight", x.weight).put("price", x.price)
                    .put("sire", x.sire).put("dam", x.dam).put("category", x.category)
                    .put("color", x.color).put("source", x.source).put("purchaseDate", x.purchaseDate).put("notes", x.notes)) }
                prefs.edit().putString("animals", a.toString()).apply()
            }
            fun saveEntries() {
                val a = JSONArray()
                entries.forEach { x -> a.put(JSONObject().put("kind", x.kind).put("details", x.details).put("amount", x.amount).put("date", x.date)) }
                prefs.edit().putString("entries", a.toString()).apply()
            }
            fun saveEvents() {
                val a = JSONArray()
                events.forEach { x -> a.put(JSONObject().put("tag", x.tag).put("type", x.type).put("date", x.date).put("notes", x.notes).put("reminder", x.reminder)) }
                prefs.edit().putString("events", a.toString()).apply()
            }
            fun saveMilk() {
                val a = JSONArray()
                milk.forEach { x -> a.put(JSONObject().put("tag", x.tag).put("date", x.date).put("morning", x.morning).put("evening", x.evening)) }
                prefs.edit().putString("milk", a.toString()).apply()
            }

            if (editingAnimal != null) {
                AlertDialog(
                    onDismissRequest = { editingAnimal = null },
                    title = { Text("ஆடு விவரம் திருத்தம்") },
                    text = {
                        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(editName, { editName = it }, label = { Text("பெயர்") })
                            OutlinedTextField(editBreed, { editBreed = it }, label = { Text("இனம்") })
                            OutlinedTextField(editWeight, { editWeight = it }, label = { Text("எடை kg") })
                            OutlinedTextField(editPrice, { editPrice = it }, label = { Text("வாங்கிய விலை ₹") })
                            OutlinedTextField(editSire, { editSire = it }, label = { Text("தந்தை ID") })
                            OutlinedTextField(editDam, { editDam = it }, label = { Text("தாய் ID") })
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val old = editingAnimal!!
                            animals = animals.map { x ->
                                if (x.tag == old.tag) x.copy(name = editName, breed = editBreed, weight = editWeight,
                                    price = editPrice.toDoubleOrNull() ?: x.price, sire = editSire, dam = editDam) else x
                            }
                            saveAnimals(); editingAnimal = null; message = "ஆடு விவரம் திருத்தப்பட்டது"
                        }) { Text("சேமி") }
                    },
                    dismissButton = { TextButton(onClick = { editingAnimal = null }) { Text("ரத்து") } }
                )
            }

            MaterialTheme {
                Scaffold { pad ->
                    Column(Modifier.padding(pad).fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("🐐 CHANJANA FARM", style = MaterialTheme.typography.headlineSmall)
                        Text("ஆடு பண்ணை மேலாண்மை • Offline பதிவுகள்")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { exportBackup.launch("CHANJANA_FARM_Backup.json") }, modifier = Modifier.weight(1f)) { Text("Backup") }
                            OutlinedButton(onClick = { importBackup.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.weight(1f)) { Text("Restore") }
                        }
                        Spacer(Modifier.height(8.dp))
                        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
                            listOf("முகப்பு", "ஆடுகள்", "நிகழ்வுகள்", "பால்", "கணக்கு").forEachIndexed { i, s ->
                                Tab(selected = tab == i, onClick = { tab = i; message = "" }, text = { Text(s) })
                            }
                        }
                        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
                        when (tab) {
                            0 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                                    Text("மொத்த ஆடுகள்", style = MaterialTheme.typography.titleMedium)
                                    Text("${animals.size}", style = MaterialTheme.typography.headlineLarge)
                                    Text("பெண்: ${animals.count { it.sex == "பெண்" }}  |  ஆண்: ${animals.count { it.sex == "ஆண்" }}")
                                    Text("இனங்கள்: ${animals.map { it.breed }.filter { it.isNotBlank() }.distinct().size}")
                                } }
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                                    Text("பண்ணை வரவு செலவு", style = MaterialTheme.typography.titleMedium)
                                    Text("வரவு  ₹${"%.2f".format(income)}")
                                    Text("செலவு  ₹${"%.2f".format(expense)}")
                                    Text("லாபம் / நட்டம்  ₹${"%.2f".format(income - expense)}", style = MaterialTheme.typography.titleLarge)
                                } }
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                                    Text("பால் உற்பத்தி", style = MaterialTheme.typography.titleMedium)
                                    Text("${"%.2f".format(totalMilk)} லிட்டர் • பதிவுகள்: ${milk.size}")
                                    Text("பண்ணை நிகழ்வுகள்: ${events.size}")
                                    Text("நினைவூட்டல்கள் பதிவு: ${events.count { it.reminder.isNotBlank() }}")
                                } }
                                Text("குறிப்பு: பதிவுகள் இந்த மொபைலில் offline-ஆக சேமிக்கப்படும். Cloud backup / பல மொபைல் Sync இன்னும் அமைக்கப்படவில்லை.")
                            }
                            1 -> Column(Modifier.fillMaxSize()) {
                                Text("புதிய ஆடு பதிவு", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(tag, { tag = it }, label = { Text("ஆடு ID / Tag எண் *") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(animalName, { animalName = it }, label = { Text("ஆட்டின் பெயர்") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(breed, { breed = it }, label = { Text("இனம் (தலைச்சேரி / ஜமுனாபாரி)") }, modifier = Modifier.fillMaxWidth())
                                    Text("பாலினம்")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("பெண்", "ஆண்").forEach { s -> FilterChip(selected = sex == s, onClick = { sex = s }, label = { Text(s) }) }
                                    }
                                    OutlinedTextField(dob, { dob = it }, label = { Text("பிறந்த தேதி (DD-MM-YYYY)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(weight, { weight = it }, label = { Text("எடை (kg)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(purchase, { purchase = it }, label = { Text("வாங்கிய விலை ₹") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(sire, { sire = it }, label = { Text("தந்தை ஆடு ID (Sire)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(dam, { dam = it }, label = { Text("தாய் ஆடு ID (Dam)") }, modifier = Modifier.fillMaxWidth())
                                    Text("ஆட்டின் நிலை / வகை")
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("குட்டி", "வளர்ப்பு", "இனப்பெருக்கம்", "பால்", "விற்பனைக்கு").forEach { s ->
                                            FilterChip(selected = category == s, onClick = { category = s }, label = { Text(s) })
                                        }
                                    }
                                    OutlinedTextField(color, { color = it }, label = { Text("நிறம் / அடையாளம்") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(source, { source = it }, label = { Text("வாங்கிய இடம் / வளர்ப்பு விவரம்") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(purchaseDate, { purchaseDate = it }, label = { Text("வாங்கிய தேதி") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(animalNotes, { animalNotes = it }, label = { Text("கூடுதல் குறிப்புகள்") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                    Button(onClick = {
                                        val p = purchase.toDoubleOrNull() ?: 0.0
                                        if (tag.isBlank()) message = "ஆடு ID கட்டாயம்"
                                        else if (animals.any { it.tag.equals(tag.trim(), true) }) message = "இந்த ID ஏற்கனவே உள்ளது"
                                        else {
                                            animals = animals + Animal(tag.trim(), animalName.trim(), breed.trim(), sex, dob.trim(), weight.trim(), p, sire.trim(), dam.trim(), category, color.trim(), source.trim(), purchaseDate.trim(), animalNotes.trim())
                                            saveAnimals()
                                            tag = ""; animalName = ""; dob = ""; weight = ""; purchase = ""; sire = ""; dam = ""; category = "வளர்ப்பு"; color = ""; source = ""; purchaseDate = ""; animalNotes = ""
                                            message = "ஆடு விவரம் சேமிக்கப்பட்டது"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("ஆட்டை சேமிக்கவும்") }
                                    HorizontalDivider()
                                    Text("பதிவு செய்த ஆடுகள் (${animals.size})", style = MaterialTheme.typography.titleMedium)
                                    animals.asReversed().forEach { a ->
                                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(11.dp)) {
                                            Text("${a.tag} • ${a.name}", style = MaterialTheme.typography.titleMedium)
                                            Text("${a.breed} • ${a.sex} • ${a.weight} kg")
                                            Text("பிறந்த தேதி: ${a.dob.ifBlank { "பதிவு இல்லை" }}")
                                            Text("வாங்கிய விலை: ₹${"%.2f".format(a.price)}")
                                            Text("தந்தை: ${a.sire.ifBlank { "-" }} | தாய்: ${a.dam.ifBlank { "-" }}")
                                            Text("வகை: ${a.category} • நிறம்: ${a.color.ifBlank { "-" }}")
                                            Text("வாங்கிய இடம்: ${a.source.ifBlank { "-" }} • தேதி: ${a.purchaseDate.ifBlank { "-" }}")
                                            if (a.notes.isNotBlank()) Text("குறிப்பு: ${a.notes}")
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(onClick = {
                                                    editingAnimal = a; editName = a.name; editBreed = a.breed
                                                    editWeight = a.weight; editPrice = a.price.toString()
                                                    editSire = a.sire; editDam = a.dam
                                                }) { Text("திருத்து") }
                                                TextButton(onClick = {
                                                    animals = animals.filterNot { it.tag == a.tag }; saveAnimals()
                                                    message = "ஆடு பதிவு நீக்கப்பட்டது"
                                                }) { Text("நீக்கு") }
                                            }
                                        } }
                                    }
                                }
                            }
                            2 -> Column(Modifier.fillMaxSize()) {
                                Text("உடல்நலம் • இனப்பெருக்கம் • நிகழ்வுகள்", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(eventTag, { eventTag = it }, label = { Text("ஆடு ID (காலியாக விட்டால் பொதுப் பதிவு)") }, modifier = Modifier.fillMaxWidth())
                                    Text("நிகழ்வு வகை")
                                    val eventTypes = listOf("தடுப்பூசி", "குடற்புழு நீக்கம்", "மருத்துவ சிகிச்சை", "இனச்சேர்க்கை", "கர்ப்பம் உறுதி", "குட்டி பிறப்பு", "கருக்கலைப்பு", "எடை பதிவு", "கொம்பு / குளம்பு பராமரிப்பு", "காயடித்தல்", "மற்றவை")
                                    eventTypes.chunked(2).forEach { pair -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pair.forEach { s -> FilterChip(selected = eventType == s, onClick = { eventType = s }, label = { Text(s) }) }
                                    } }
                                    OutlinedTextField(eventDate, { eventDate = it }, label = { Text("நிகழ்வு தேதி") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(eventNotes, { eventNotes = it }, label = { Text("மருந்து / விவரம் / குறிப்புகள்") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                    OutlinedTextField(reminder, { reminder = it }, label = { Text("அடுத்த நினைவூட்டல் தேதி (விருப்பம்)") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = {
                                        if (eventDate.isBlank()) message = "நிகழ்வு தேதியை உள்ளிடுங்கள்"
                                        else if (eventTag.isNotBlank() && animals.none { it.tag.equals(eventTag.trim(), true) }) message = "இந்த ஆடு ID பட்டியலில் இல்லை"
                                        else {
                                            events = events + FarmEvent(eventTag.trim(), eventType, eventDate.trim(), eventNotes.trim(), reminder.trim())
                                            saveEvents()
                                            eventTag = ""; eventDate = ""; eventNotes = ""; reminder = ""
                                            message = "நிகழ்வு சேமிக்கப்பட்டது"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("நிகழ்வை சேமிக்கவும்") }
                                    HorizontalDivider()
                                    Text("நிகழ்வு பதிவுகள் (${events.size})", style = MaterialTheme.typography.titleMedium)
                                    events.asReversed().forEachIndexed { reverseIndex, e -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(11.dp)) {
                                        Text("${e.type} • ${e.date}", style = MaterialTheme.typography.titleMedium)
                                        Text("ஆடு ID: ${e.tag.ifBlank { "பொது" }}")
                                        if (e.notes.isNotBlank()) Text(e.notes)
                                        if (e.reminder.isNotBlank()) Text("அடுத்த நினைவூட்டல்: ${e.reminder}")
                                        TextButton(onClick = {
                                            events = events.filterIndexed { index, _ -> index != events.lastIndex - reverseIndex }
                                            saveEvents(); message = "நிகழ்வு பதிவு நீக்கப்பட்டது"
                                        }) { Text("இந்த பதிவை நீக்கு") }
                                    } } }
                                }
                            }
                            3 -> Column(Modifier.fillMaxSize()) {
                                Text("தினசரி பால் உற்பத்தி", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(milkTag, { milkTag = it }, label = { Text("ஆடு ID") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(milkDate, { milkDate = it }, label = { Text("தேதி") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(morning, { morning = it }, label = { Text("காலை பால் (லிட்டர்)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(evening, { evening = it }, label = { Text("மாலை பால் (லிட்டர்)") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = {
                                        val m = morning.toDoubleOrNull() ?: 0.0
                                        val e = evening.toDoubleOrNull() ?: 0.0
                                        if (milkDate.isBlank() || (m <= 0 && e <= 0)) message = "தேதி மற்றும் பால் அளவை சரியாக உள்ளிடுங்கள்"
                                        else if (milkTag.isNotBlank() && animals.none { it.tag.equals(milkTag.trim(), true) }) message = "இந்த ஆடு ID பட்டியலில் இல்லை"
                                        else {
                                            milk = milk + MilkRecord(milkTag.trim(), milkDate.trim(), m, e)
                                            saveMilk()
                                            milkTag = ""; milkDate = ""; morning = ""; evening = ""
                                            message = "பால் பதிவு சேமிக்கப்பட்டது"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("பால் பதிவை சேமிக்கவும்") }
                                    HorizontalDivider()
                                    Text("மொத்தம்: ${"%.2f".format(totalMilk)} லிட்டர்", style = MaterialTheme.typography.titleMedium)
                                    milk.asReversed().forEachIndexed { reverseIndex, x -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(11.dp)) {
                                        Text("${x.date} • ஆடு ID: ${x.tag.ifBlank { "பொது" }}", style = MaterialTheme.typography.titleMedium)
                                        Text("காலை: ${x.morning} L | மாலை: ${x.evening} L | மொத்தம்: ${x.morning + x.evening} L")
                                        TextButton(onClick = {
                                            milk = milk.filterIndexed { index, _ -> index != milk.lastIndex - reverseIndex }
                                            saveMilk(); message = "பால் பதிவு நீக்கப்பட்டது"
                                        }) { Text("இந்த பதிவை நீக்கு") }
                                    } } }
                                }
                            }
                            else -> Column(Modifier.fillMaxSize()) {
                                Text("பண்ணை வரவு / செலவு", style = MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    HorizontalDivider()
                                    Text("வரவு ₹${"%.2f".format(income)} | செலவு ₹${"%.2f".format(expense)}", style = MaterialTheme.typography.titleMedium)
                                    Text("லாபம் / நட்டம் ₹${"%.2f".format(income - expense)}", style = MaterialTheme.typography.titleLarge)
                                    entries.asReversed().forEachIndexed { reverseIndex, e -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(11.dp)) {
                                        Text("${e.kind} • ${e.date}", style = MaterialTheme.typography.titleMedium)
                                        Text(e.details)
                                        Text("₹${"%.2f".format(e.amount)}")
                                        TextButton(onClick = {
                                            entries = entries.filterIndexed { index, _ -> index != entries.lastIndex - reverseIndex }
                                            saveEntries(); message = "கணக்கு பதிவு நீக்கப்பட்டது"
                                        }) { Text("இந்த பதிவை நீக்கு") }
                                    } } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
