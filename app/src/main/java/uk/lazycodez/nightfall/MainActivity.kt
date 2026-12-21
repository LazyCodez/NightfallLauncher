package uk.lazycodez.nightfall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var favourites by remember {
        mutableStateOf(context.getSharedPreferences("nightfall", 0).getStringSet("favourites", emptySet())?.toSet() ?: emptySet())
    }

    LaunchedEffect(Unit) {
        apps = pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .mapNotNull { info ->
                try { AppEntry(pm.getApplicationLabel(info).toString(), info.packageName, pm.getApplicationIcon(info)) }
                catch (_: Exception) { null }
            }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    val visible = apps.filter { it.label.contains(query, true) }
    val pinned = visible.filter { it.packageName in favourites }
    val rest = visible.filterNot { it.packageName in favourites }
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
        Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(38.dp))
            Text("NIGHTFALL", color = Muted, fontSize = 11.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(time, color = MainText, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(26.dp))

            OutlinedTextField(
                value = query, onValueChange = { query = it },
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
            Spacer(Modifier.height(18.dp))

            if (pinned.isNotEmpty() && query.isBlank()) {
                Text("FAVOURITES", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                pinned.forEach { app ->
                    AppRow(app, true, {
                        favourites = favourites - app.packageName
                        context.getSharedPreferences("nightfall", 0).edit().putStringSet("favourites", favourites).apply()
                    }, { launch(context, app.packageName) })
                }
                Spacer(Modifier.height(14.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(if (query.isBlank()) "APPS" else "RESULTS", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${visible.size}", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(contentPadding = PaddingValues(bottom = 30.dp)) {
                items(rest, key = { it.packageName }) { app ->
                    AppRow(app, app.packageName in favourites, {
                        favourites = favourites + app.packageName
                        context.getSharedPreferences("nightfall", 0).edit().putStringSet("favourites", favourites).apply()
                    }, { launch(context, app.packageName) })
                }
            }
        }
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
            Icon(if (favourite) Icons.Filled.Star else Icons.Outlined.StarBorder, contentDescription = "Toggle favourite", tint = if (favourite) Accent else Muted)
        }
    }
}

private fun launch(context: android.content.Context, packageName: String) {
    context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) }
}
