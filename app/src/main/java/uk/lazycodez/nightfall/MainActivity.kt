package uk.lazycodez.nightfall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF0B0C10)
private val Panel = Color(0xFF17191F)
private val Muted = Color(0xFF9297A3)
private val Accent = Color(0xFFB8A1FF)
private val MainText = Color(0xFFF4F2FA)

data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NightfallHome() }
    }
}

@Composable
fun NightfallHome() {
    val context = LocalContext.current
    val pm = context.packageManager
    val haptics = LocalHapticFeedback.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf("") }
    var favouritesOnly by remember { mutableStateOf(false) }
    var favourites by remember {
        mutableStateOf(context.getSharedPreferences("nightfall", 0).getStringSet("favourites", emptySet())?.toSet() ?: emptySet())
    }

    fun saveFavourites(updated: Set<String>) {
        favourites = updated
        context.getSharedPreferences("nightfall", 0).edit().putStringSet("favourites", updated).apply()
    }

    fun selectSidebarIndex(index: Int) {
        when (index.coerceIn(0, 27)) {
            0 -> { favouritesOnly = true; activeLetter = ""; query = "" }
            1 -> { favouritesOnly = false; activeLetter = "#"; query = "" }
            else -> {
                favouritesOnly = false
                activeLetter = ('A' + index - 2).toString()
                query = ""
            }
        }
    }

    LaunchedEffect(Unit) {
        apps = pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .mapNotNull { info ->
                try { AppEntry(pm.getApplicationLabel(info).toString(), info.packageName, pm.getApplicationIcon(info)) }
                catch (_: Exception) { null }
            }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    val searched = apps.filter { it.label.contains(query, true) }
    val pinned = searched.filter { it.packageName in favourites }
    val rest = searched.filterNot { it.packageName in favourites }
        .filter { app ->
            activeLetter.isBlank() ||
                (activeLetter == "#" && app.label.firstOrNull()?.isDigit() == true) ||
                (activeLetter != "#" && app.label.startsWith(activeLetter, true))
        }
    val shownPinned = if (favouritesOnly) pinned else pinned.filter { query.isNotBlank() }
    val shownRest = if (favouritesOnly) emptyList() else rest

    var time by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            kotlinx.coroutines.delay(15_000)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent, onBackground = MainText,
        onSurface = MainText, onPrimary = Ink
    )) {
        Column(Modifier.fillMaxSize().background(Ink).padding(start = 22.dp, end = 8.dp)) {
            Spacer(Modifier.height(38.dp))
            Text("NIGHTFALL", color = Muted, fontSize = 11.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(time, color = MainText, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(26.dp))

            OutlinedTextField(
                value = query, onValueChange = { query = it; activeLetter = ""; favouritesOnly = false },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Find an app", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Panel, unfocusedContainerColor = Panel,
                    focusedBorderColor = Accent, unfocusedBorderColor = Color.Transparent,
                    cursorColor = Accent, focusedTextColor = MainText, unfocusedTextColor = MainText
                )
            )
            Spacer(Modifier.height(14.dp))

            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (pinned.isNotEmpty() && !favouritesOnly && query.isBlank()) {
                        Text("FAVOURITES", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        pinned.forEach { app ->
                            AppRow(app, true, { saveFavourites(favourites - app.packageName) }) { launch(context, app.packageName) }
                        }
                        Spacer(Modifier.height(12.dp))
                    } else if (favouritesOnly) {
                        Text("YOUR FAVOURITES", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            when {
                                favouritesOnly -> "FAVOURITES"
                                activeLetter.isNotBlank() -> "APPS · $activeLetter"
                                query.isNotBlank() -> "RESULTS"
                                else -> "ALL APPS"
                            },
                            color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text("${if (favouritesOnly) pinned.size else shownRest.size}", color = Muted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(contentPadding = PaddingValues(bottom = 30.dp)) {
                        if (favouritesOnly || query.isNotBlank()) {
                            items(shownPinned, key = { it.packageName }) { app ->
                                AppRow(app, true, { saveFavourites(favourites - app.packageName) }) { launch(context, app.packageName) }
                            }
                        }
                        items(shownRest, key = { it.packageName }) { app ->
                            AppRow(app, false, { saveFavourites(favourites + app.packageName) }) { launch(context, app.packageName) }
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))
                var sidebarHeight by remember { mutableFloatStateOf(1f) }
                var lastDragIndex by remember { mutableIntStateOf(-1) }
                Column(
                    modifier = Modifier
                        .width(30.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .pointerInput(sidebarHeight) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val index = ((offset.y / sidebarHeight) * 28f).toInt().coerceIn(0, 27)
                                    lastDragIndex = index
                                    selectSidebarIndex(index)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val index = ((change.position.y / sidebarHeight) * 28f).toInt().coerceIn(0, 27)
                                    if (index != lastDragIndex) {
                                        lastDragIndex = index
                                        selectSidebarIndex(index)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = { lastDragIndex = -1 },
                                onDragCancel = { lastDragIndex = -1 }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { sidebarHeight = it.height.toFloat().coerceAtLeast(1f) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AlphabetItem("★", favouritesOnly, Accent) { selectSidebarIndex(0) }
                            AlphabetItem("#", activeLetter == "#", Accent) { selectSidebarIndex(1) }
                            ('A'..'Z').forEach { letter ->
                                AlphabetItem(letter.toString(), activeLetter == letter.toString(), MainText) {
                                    selectSidebarIndex(letter - 'A' + 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetItem(label: String, selected: Boolean, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier.width(26.dp).height(20.dp)
            .background(if (selected) Accent.copy(alpha = 0.24f) else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Accent else tint, fontSize = if (label == "★") 15.sp else 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AppRow(app: AppEntry, favourite: Boolean, onStar: () -> Unit, onLaunch: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(58.dp).clickable { onLaunch() }, verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { android.widget.ImageView(it).apply { setImageDrawable(app.icon); scaleType = android.widget.ImageView.ScaleType.FIT_CENTER } },
            modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(app.label, color = MainText, fontSize = 16.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onStar) {
            Icon(if (favourite) Icons.Filled.Star else Icons.Outlined.StarBorder, contentDescription = if (favourite) "Remove from favourites" else "Add to favourites", tint = if (favourite) Accent else Muted)
        }
    }
}

private fun launch(context: android.content.Context, packageName: String) {
    context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) }
}
