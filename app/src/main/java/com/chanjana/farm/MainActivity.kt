package com.chanjana.farm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Entry(val kind:String,val name:String,val amount:Double,val date:String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs=getSharedPreferences("chanjana_farm", MODE_PRIVATE)
        setContent {
            var entries by remember {
                mutableStateOf(runCatching {
                    val a=JSONArray(prefs.getString("entries","[]"))
                    (0 until a.length()).map { i -> a.getJSONObject(i).let { Entry(it.optString("kind"),it.optString("name"),it.optDouble("amount"),it.optString("date")) } }
                }.getOrDefault(emptyList()))
            }
            var tab by remember { mutableIntStateOf(0) }
            var kind by remember { mutableStateOf("ஆடு") }
            var name by remember { mutableStateOf("") }
            var amount by remember { mutableStateOf("") }
            var date by remember { mutableStateOf("") }
            val income=entries.filter{it.kind=="விற்பனை"}.sumOf{it.amount}
            val expense=entries.filter{it.kind!="விற்பனை"}.sumOf{it.amount}
            MaterialTheme {
                Scaffold { pad ->
                    Column(Modifier.padding(pad).padding(16.dp).fillMaxSize(), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text("🐐 CHANJANA FARM",style=MaterialTheme.typography.headlineSmall)
                        Text("வரவு ₹${"%.2f".format(income)}   செலவு ₹${"%.2f".format(expense)}", style=MaterialTheme.typography.titleMedium)
                        Text("லாபம் / நட்டம் ₹${"%.2f".format(income-expense)}", style=MaterialTheme.typography.titleLarge)
                        TabRow(selectedTabIndex=tab) {
                            listOf("பதிவு","பட்டியல்").forEachIndexed { i,s -> Tab(selected=tab==i,onClick={tab=i},text={Text(s)}) }
                        }
                        if(tab==0) {
                            Text("பண்ணை விவரங்களை பதிவு செய்யுங்கள்")
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                listOf("ஆடு","தீவனம்","மருத்துவம்","விற்பனை","மற்ற செலவு").forEach { s ->
                                    FilterChip(selected=kind==s,onClick={kind=s},label={Text(s)})
                                }
                            }
                            OutlinedTextField(name,{name=it},label={Text("விவரம் / ஆடு ID")},modifier=Modifier.fillMaxWidth())
                            OutlinedTextField(amount,{amount=it},label={Text("தொகை ₹")},modifier=Modifier.fillMaxWidth())
                            OutlinedTextField(date,{date=it},label={Text("தேதி")},modifier=Modifier.fillMaxWidth())
                            Button(onClick={
                                val n=amount.toDoubleOrNull()
                                if(name.isNotBlank() && n!=null) {
                                    entries=entries+Entry(if(kind=="விற்பனை") "விற்பனை" else kind,name,n,date)
                                    val arr=JSONArray()
                                    entries.forEach { e -> arr.put(JSONObject().put("kind",e.kind).put("name",e.name).put("amount",e.amount).put("date",e.date)) }
                                    prefs.edit().putString("entries",arr.toString()).apply()
                                    name=""; amount=""; date=""
                                }
                            },modifier=Modifier.fillMaxWidth()){ Text("சேமிக்கவும்") }
                            Text("தரவு இந்த மொபைலில் offline-ஆக சேமிக்கப்படும்.")
                        } else {
                            LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                items(entries.reversed()) { e ->
                                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                                        Text("${e.kind} • ${e.date}",style=MaterialTheme.typography.titleMedium)
                                        Text(e.name)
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
