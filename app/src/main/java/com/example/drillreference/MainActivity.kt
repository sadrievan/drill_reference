package com.example.drillreference

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.serialization.json.*
import java.io.InputStream

// --- МОДЕЛИ ДАННЫХ ---
@kotlinx.serialization.Serializable
data class Section(
    val section_id: String,
    val title: String,
    val type: String,
    val description: String? = null,
    val image_path: String? = null,
    val columns: List<Column>? = null,
    val rows: List<JsonObject>? = null,
    val groups: List<TableGroup>? = null,
    val buttons: List<ActionButton>? = null,
    val blocks: List<InstructionBlock>? = null,
    val variants: List<InstructionVariant>? = null
)

@kotlinx.serialization.Serializable
data class Column(val key: String, val label: String, val unit: String? = null)

@kotlinx.serialization.Serializable
data class TableGroup(
    val group_title: String,
    val rows: List<JsonObject>,
    val columns: List<Column>? = null
)

@kotlinx.serialization.Serializable
data class ActionButton(
    val label: String,
    val target_section_id: String
)

@kotlinx.serialization.Serializable
data class InstructionBlock(
    val heading: String,
    val items: List<String>
)

@kotlinx.serialization.Serializable
data class InstructionVariant(
    val variant_title: String,
    val blocks: List<InstructionBlock>
)

// --- ГЛАВНЫЙ ЭКРАН ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val sections = remember { loadAllSections(this) }

                val backStack = remember { mutableStateListOf<Section>() }
                val currentSection = backStack.lastOrNull()

                if (currentSection == null) {
                    MainListScreen(sections) { backStack.add(it) }
                } else {
                    DetailScreen(
                        section = currentSection,
                        onBack = { backStack.removeLastOrNull() },
                        onNavigate = { targetId ->
                            val target = sections.find { it.section_id == targetId }
                            if (target != null) backStack.add(target)
                        }
                    )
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

    // Явный порядок вывода разделов на главном экране
    val priorityOrder = listOf(
        "03_09_pipes",
        "03_10_makeup_torque",
        "03_11_critical_loads",
        "02_01_pressure_drop",
        "12_00_stuck_determ",
        "12_01_mech_stuck",
        "12_02_diff_stuck",
        "12_03_sludge_block"
    )

    return sections.sortedWith(
        compareBy<Section>(
            { priorityOrder.indexOf(it.section_id).takeIf { idx -> idx >= 0 } ?: Int.MAX_VALUE },
            { it.section_id }
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainListScreen(sections: List<Section>, onSectionClick: (Section) -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = "file:///android_asset/assets/images/background.png",
            contentDescription = "Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.3f
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = { TopAppBar(title = { Text("Справочник ИТР") }) }
        ) { padding ->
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    section: Section,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showFullTitle by remember { mutableStateOf(false) }
    var selectedVariantIndex by remember(section.section_id) { mutableStateOf(0) }

    if (showFullTitle) {
        AlertDialog(
            onDismissRequest = { showFullTitle = false },
            title = { Text("Полное название раздела") },
            text = { Text(section.title, fontSize = 18.sp) },
            confirmButton = {
                TextButton(onClick = { showFullTitle = false }) {
                    Text("Понятно")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = section.title,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { showFullTitle = true }
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("< Назад") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (!section.description.isNullOrBlank()) {
                Text(
                    text = section.description,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            when (section.type) {
                "image_matrix" -> {
                    if (section.image_path != null) {
                        ZoomableImage(
                            model = "file:///android_asset/${section.image_path}",
                            contentDescription = "Matrix"
                        )
                    }
                }
                "table" -> {
                    TableView(columns = section.columns ?: emptyList(), rows = section.rows ?: emptyList())
                }
                "table_group" -> {
                    section.groups?.forEach { group ->
                        Text(
                            group.group_title,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E88E5),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        val groupColumns = group.columns ?: section.columns ?: emptyList()
                        TableView(columns = groupColumns, rows = group.rows)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "text_instructions" -> {
                    if (!section.variants.isNullOrEmpty()) {
                        val variants = section.variants
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            variants.forEachIndexed { index, variant ->
                                val isSelected = index == selectedVariantIndex
                                Button(
                                    onClick = { selectedVariantIndex = index },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(
                                        text = variant.variant_title,
                                        textAlign = TextAlign.Center,
                                        fontSize = 13.sp,
                                        maxLines = 3
                                    )
                                }
                            }
                        }
                        val currentVariant = variants.getOrNull(selectedVariantIndex)
                        if (currentVariant != null) {
                            Text(
                                text = currentVariant.variant_title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFD32F2F),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            InstructionBlocksView(currentVariant.blocks)
                        }
                    } else {
                        InstructionBlocksView(section.blocks ?: emptyList())
                    }
                }
            }

            if (!section.buttons.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Переходы:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                section.buttons.forEach { btn ->
                    Button(
                        onClick = { onNavigate(btn.target_section_id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = btn.label,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InstructionBlocksView(blocks: List<InstructionBlock>) {
    blocks.forEach { block ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = block.heading,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                block.items.forEach { item ->
                    Text(
                        text = item,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ZoomableImage(model: Any?, contentDescription: String?) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset += offsetChange
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 300.dp, max = 600.dp)
            .clipToBounds()
            .transformable(state = state)
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                ),
            contentScale = ContentScale.Fit
        )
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
                    val cellValue = row[col.key]?.let {
                        if (it is JsonPrimitive) it.content else it.toString()
                    } ?: "-"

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
