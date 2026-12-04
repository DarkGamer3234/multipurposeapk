package com.darkgamer.handwrite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

private val Ink = Color(0xFF111111)
private val Panel = Color(0xFF1D1D1D)
private val Orange = Color(0xFFFF861A)
private val Muted = Color(0xFFAAAAAA)
private val Paper = Color(0xFFFFFEFA)

private enum class Page(val label: String) {
    HOME("Home"), PRACTICE("Practice"), NOTEBOOK("Notebook"), TOOLS("Tools"), PROGRESS("Progress")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 17, 17)
        window.navigationBarColor = android.graphics.Color.rgb(17, 17, 17)
        setContent { HandwriteApp() }
    }
}

@Composable
private fun HandwriteApp() {
    var page by remember { mutableStateOf(Page.HOME) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Orange,
            secondary = Orange,
            background = Ink,
            surface = Panel,
            onPrimary = Ink,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    val items = listOf(
                        Page.HOME to Icons.Default.Home,
                        Page.PRACTICE to Icons.Default.Edit,
                        Page.NOTEBOOK to Icons.Default.MenuBook,
                        Page.TOOLS to Icons.Default.Widgets,
                        Page.PROGRESS to Icons.Default.Insights
                    )
                    items.forEach { (destination, icon) ->
                        NavigationBarItem(
                            selected = page == destination,
                            onClick = { page = destination },
                            icon = { Icon(icon, contentDescription = destination.label) },
                            label = { Text(destination.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Orange,
                                selectedTextColor = Orange,
                                indicatorColor = Orange.copy(alpha = 0.14f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    Page.HOME -> HomeScreen(
                        onPractice = { page = Page.PRACTICE },
                        onNotebook = { page = Page.NOTEBOOK },
                        onTools = { page = Page.TOOLS },
                        onProgress = { page = Page.PROGRESS }
                    )
                    Page.PRACTICE -> WritingScreen(isPractice = true)
                    Page.NOTEBOOK -> WritingScreen(isPractice = false)
                    Page.TOOLS -> ToolsScreen()
                    Page.PROGRESS -> ProgressScreen()
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onPractice: () -> Unit,
    onNotebook: () -> Unit,
    onTools: () -> Unit,
    onProgress: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("HANDWRITE", color = Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("Make every line count.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("A calmer way to build better, more natural handwriting.", color = Muted, fontSize = 15.sp)
        }
        item {
            Card(
                onClick = onPractice,
                colors = CardDefaults.cardColors(containerColor = Orange),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Create, contentDescription = null, tint = Ink, modifier = Modifier.size(30.dp))
                    Text("Handwriting practice", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Trace, copy, and practise at your own pace.", color = Ink.copy(alpha = 0.78f))
                    Text("START WRITING  →", color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile("Notebook", "Write freely", Icons.Default.MenuBook, Modifier.weight(1f), onNotebook)
                HomeTile("Progress", "See your practice", Icons.Default.Insights, Modifier.weight(1f), onProgress)
            }
        }
        item { HomeTile("Everyday tools", "Focus timer and quick tools", Icons.Default.Widgets, Modifier.fillMaxWidth(), onTools) }
        item {
            Text("A SMALL REMINDER", color = Orange, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Consistency matters more than speed. Take your time and focus on the shape, spacing and rhythm of each line.", color = Muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun HomeTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = Orange)
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun WritingScreen(isPractice: Boolean) {
    val context = LocalContext.current
    var promptIndex by remember { mutableIntStateOf(0) }
    var savedCount by remember { mutableIntStateOf(context.getSharedPreferences("handwrite", 0).getInt("sessions", 0)) }
    val prompts = listOf(
        "The quick brown fox jumps over the lazy dog.",
        "Small steps every day lead to lasting progress.",
        "Good handwriting comes from patience and practice.",
        "Take your time. Make each letter clear and balanced."
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(if (isPractice) "PRACTICE" else "NOTEBOOK", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(if (isPractice) "Find your rhythm." else "Your space to write.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { promptIndex = (promptIndex + 1) % prompts.size }) {
                Text(if (isPractice) "New prompt" else "Freewrite", color = Orange)
            }
        }
        if (isPractice) {
            Spacer(Modifier.height(12.dp))
            Text("COPY THIS LINE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(prompts[promptIndex], color = Color.White, fontSize = 19.sp)
        } else {
            Text("Use the page for notes, warm-ups, or completely free writing.", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        var clearSignal by remember { mutableIntStateOf(0) }
        WritingPad(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            clearSignal = clearSignal,
            practice = isPractice
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { clearSignal++ }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Clear")
            }
            Button(
                onClick = {
                    savedCount++
                    context.getSharedPreferences("handwrite", 0).edit().putInt("sessions", savedCount).apply()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Ink)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Finish session")
            }
        }
    }
}

private data class StrokeData(val points: List<Offset>)

@Composable
private fun WritingPad(modifier: Modifier, clearSignal: Int, practice: Boolean) {
    val strokes = remember { mutableStateListOf<StrokeData>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    LaunchedEffect(clearSignal) {
        strokes.clear()
        current = emptyList()
    }
    Box(
        modifier
            .background(Paper, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE2DED5), RoundedCornerShape(12.dp))
    ) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        current = listOf(Offset(start.x / size.width, start.y / size.height))
                    },
                    onDrag = { change, _ ->
                        val point = Offset(
                            (change.position.x / size.width).coerceIn(0f, 1f),
                            (change.position.y / size.height).coerceIn(0f, 1f)
                        )
                        current = current + point
                        change.consume()
                    },
                    onDragEnd = {
                        if (current.isNotEmpty()) strokes.add(StrokeData(current))
                        current = emptyList()
                    },
                    onDragCancel = { current = emptyList() }
                )
            }
        ) {
            val gap = size.height / 7f
            for (i in 1..6) {
                val y = gap * i
                drawLine(Color(0xFFD9DDE4), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            if (practice) {
                for (i in 1..6) {
                    val y = gap * i
                    drawLine(Color(0xFFFFC9A0), Offset(0f, y - gap / 2), Offset(size.width, y - gap / 2), 0.7.dp.toPx())
                }
            }
            (strokes.map { it.points } + listOf(current)).forEach { points ->
                if (points.isNotEmpty()) {
                    val path = Path().apply {
                        moveTo(points.first().x * size.width, points.first().y * size.height)
                        points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                    }
                    drawPath(path, Color(0xFF202020), style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
                    if (points.size == 1) {
                        drawCircle(Color(0xFF202020), radius = 1.6.dp.toPx(), center = Offset(points[0].x * size.width, points[0].y * size.height))
                    }
                }
            }
        }
        Text(
            "Write here with your finger or S Pen",
            color = Color(0xFF9A9A9A),
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
        )
    }
}

@Composable
private fun ToolsScreen() {
    var seconds by remember { mutableIntStateOf(5 * 60) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && seconds > 0) {
            kotlinx.coroutines.delay(1000)
            seconds--
        }
        if (seconds == 0) running = false
    }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("TOOLS", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Keep your focus.", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Orange, modifier = Modifier.size(32.dp))
                Text("Practice timer", color = Muted)
                Text("%02d:%02d".format(seconds / 60, seconds % 60), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Ink)) {
                        Text(if (running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { running = false; seconds = 300 }) { Text("Reset") }
                }
            }
        }
        Text("A five-minute session is a simple way to build a regular practice habit.", color = Muted)
    }
}

@Composable
private fun ProgressScreen() {
    val context = LocalContext.current
    val sessions = remember { context.getSharedPreferences("handwrite", 0).getInt("sessions", 0) }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("YOUR PROGRESS", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Practice adds up.", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Completed sessions", color = Muted)
                Text("$sessions", color = Orange, fontSize = 42.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("A useful way to measure improvement is to keep samples of the same sentence and compare letter shape, spacing, size and consistency over time.", color = Muted, fontSize = 15.sp)
        Text("Tip: practise the same short passage once a week so you can see the changes in your own handwriting.", color = Color.White, fontSize = 14.sp)
    }
}
