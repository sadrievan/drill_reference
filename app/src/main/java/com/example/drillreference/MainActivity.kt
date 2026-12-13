package com.example.drillreference

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.serialization.json.*
import java.io.InputStream

@kotlinx.serialization.Serializable
data class Section(
    val section_id: String,
    val title: String,
    val type: String,
    val description: String? = null,
    val image_path: String? = null,
    val columns: List<Column>? = null,
    val rows: List<JsonObject>? = null,
    val groups: List<TableGroup>? = null
)

@kotlinx.serialization.Serializable
data class Column(val key: String, val label: String, val unit: String? = null)

@kotlinx.serialization.Serializable
data class TableGroup(val group_title: String, val rows: List<JsonObject>)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val sections = remember { loadAllSections(this) }
                var selectedSection by remember { mutableStateOf<Section?>(null) }

                if (selectedSection == null) {
                    MainListScreen(sections) { selectedSection = it }
                } else {
                    DetailScreen(selectedSection!!) { selectedSection = null }
                }
            }
        }
    }
}

fun loadAllSections(context: android.content.Context): List<Section> {
    val sections = mutableListOf<Section>()
    val json = Json { ignoreUnknownKeys = true }
    try {
        val files = context.assets.list("content/sections") ?: return emptyList()
        for (file in files) {
            if (file.endsWith(".json")) {
                val inputStream: InputStream = context.assets.open("content/sections/$file")
                val text = inputStream.bufferedReader().use { it.readText() }
                sections.add(json.decodeFromString<Section>(text))
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return sections.sortedBy { it.section_id }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainListScreen(sections: List<Section>, onSectionClick: (Section) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Справочник ИТР") }) }) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            items(sections) { section ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    onClick = { onSectionClick(section) }
                ) {
                    Text(
                        text = section.title,
                        modifier = Modifier.padding(16.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(section: Section, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(section.title, fontSize = 16.sp) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("< Назад") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text(section.description ?: "", modifier = Modifier.padding(bottom = 16.dp))
            
            when (section.type) {
                "image_matrix" -> {
                    AsyncImage(
                        model = section.image_path?.let { "file:///android_asset/$it" },
                        contentDescription = "Matrix",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                "table" -> {
                    TableView(columns = section.columns ?: emptyList(), rows = section.rows ?: emptyList())
                }
                "table_group" -> {
                    section.groups?.forEach { group ->
                        Text(group.group_title, fontWeight = FontWeight.Bold, color = Color(0xFF1E88E5), modifier = Modifier.padding(vertical = 8.dp))
                        TableView(columns = section.columns ?: emptyList(), rows = group.rows)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TableView(columns: List<Column>, rows: List<JsonObject>) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.horizontalScroll(scrollState)) {
        Row(modifier = Modifier.background(Color(0xFFE0E0E0))) {
            columns.forEach { col ->
                Text(
                    text = "${col.label}${if (col.unit != null) " (${col.unit})" else ""}",
                    modifier = Modifier.padding(8.dp).width(120.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
        rows.forEach { row ->
            Row {
                columns.forEach { col ->
                    val cellValue = row[col.key]?.toString()?.replace("\"", "") ?: "-"
                    Text(
                        text = cellValue,
                        modifier = Modifier.padding(8.dp).width(120.dp)
                    )
                }
            }
            Divider()
        }
    }
}
