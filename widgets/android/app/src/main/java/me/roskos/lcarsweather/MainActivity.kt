package me.roskos.lcarsweather

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.roskos.lcarsweather.data.WeatherFetcher
import me.roskos.lcarsweather.data.WeatherSnapshot
import me.roskos.lcarsweather.data.WidgetConfig
import me.roskos.lcarsweather.data.WidgetStore
import me.roskos.lcarsweather.ui.LcarsPalette
import me.roskos.lcarsweather.widget.LcarsWeatherWidget
import me.roskos.lcarsweather.worker.WeatherUpdateWorker
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(Activity.RESULT_CANCELED)
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = LcarsPalette.bg,
                    surface = LcarsPalette.panel,
                    primary = LcarsPalette.peach,
                    secondary = LcarsPalette.sky,
                    onBackground = LcarsPalette.text,
                    onSurface = LcarsPalette.text
                )
            ) {
                ConfigScreen()
            }
        }
    }

    @Composable
    private fun ConfigScreen() {
        val scope = rememberCoroutineScope()
        val font = FontFamily.SansSerif

        var siteUrl by remember { mutableStateOf("https://wx.roskos.me") }
        var refreshMinutes by remember { mutableIntStateOf(15) }
        var backdropOpacity by remember { mutableIntStateOf(0) }
        var showSecondary by remember { mutableStateOf(true) }
        var showForecast by remember { mutableStateOf(true) }
        var showAlerts by remember { mutableStateOf(true) }
        var snapshot by remember { mutableStateOf<WeatherSnapshot?>(null) }
        var statusMsg by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            val cfg = WidgetStore.readConfig(this@MainActivity)
            siteUrl = cfg.siteUrl
            refreshMinutes = cfg.refreshMinutes
            backdropOpacity = cfg.backdropOpacity
            showSecondary = cfg.showSecondary
            showForecast = cfg.showForecast
            showAlerts = cfg.showAlerts
            val (snap, err) = WidgetStore.readSnapshot(this@MainActivity)
            snapshot = snap
            if (err.isNotBlank()) statusMsg = err
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LcarsPalette.bg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LCARS header bar
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(28.dp)
                        .background(LcarsPalette.slate, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("WX·01", color = LcarsPalette.text, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = font)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f).height(28.dp).background(LcarsPalette.peach))
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(28.dp)
                        .background(LcarsPalette.mist, RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                )
            }

            Text(
                text = "LCARS WEATHER CONSOLE",
                color = LcarsPalette.peach,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            // Live status card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LcarsPalette.panel, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val st = snapshot?.station
                Text(
                    text = st?.station?.title?.uppercase() ?: "NO TELEMETRY CACHED",
                    color = LcarsPalette.sky,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (st != null && snapshot != null) {
                    Text(
                        text = "${st.primary.outTemp.formatted}${st.primary.outTemp.unit} · " +
                            "Humidity ${st.primary.outHumidity.formatted}% · " +
                            "Wind ${st.primary.windSpeed.formatted} ${st.primary.windSpeed.unit} · " +
                            "${snapshot!!.sourceLabel} (${snapshot!!.syncedTime})",
                        color = LcarsPalette.text,
                        fontSize = 13.sp
                    )
                }
                if (statusMsg.isNotBlank()) {
                    Text(text = statusMsg, color = LcarsPalette.coral, fontSize = 12.sp)
                }
            }

            OutlinedTextField(
                value = siteUrl,
                onValueChange = { siteUrl = it },
                label = { Text("weewx-lcars URL") },
                placeholder = { Text("https://wx.roskos.me") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LcarsPalette.peach,
                    unfocusedBorderColor = LcarsPalette.frame,
                    focusedLabelColor = LcarsPalette.peach,
                    unfocusedLabelColor = LcarsPalette.mist,
                    focusedTextColor = LcarsPalette.text,
                    unfocusedTextColor = LcarsPalette.text
                )
            )

            Text(
                text = "REFRESH INTERVAL",
                color = LcarsPalette.mist,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = refreshMinutes == mins,
                        onClick = { refreshMinutes = mins },
                        label = { Text("${mins}m") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LcarsPalette.peach,
                            selectedLabelColor = Color.Black,
                            containerColor = LcarsPalette.charcoal,
                            labelColor = LcarsPalette.text
                        )
                    )
                }
            }

            Column {
                Text(
                    text = "BACKDROP OPACITY: $backdropOpacity%",
                    color = LcarsPalette.mist,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Slider(
                    value = backdropOpacity.toFloat(),
                    onValueChange = { backdropOpacity = (it / 5f).roundToInt() * 5 },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = LcarsPalette.peach,
                        activeTrackColor = LcarsPalette.steel,
                        inactiveTrackColor = LcarsPalette.charcoal
                    )
                )
                Text(
                    text = "0% = transparent on Pixel home screen; 100% = solid black.",
                    color = LcarsPalette.dim,
                    fontSize = 12.sp
                )
            }

            ToggleRow("Additional sensors (large widget)", showSecondary) { showSecondary = it }
            ToggleRow("3-day Open-Meteo forecast", showForecast) { showForecast = it }
            ToggleRow("NWS & threshold weather alerts", showAlerts) { showAlerts = it }

            Button(
                enabled = !saving,
                onClick = {
                    saving = true
                    statusMsg = "Syncing telemetry..."
                    val newConfig = WidgetConfig(
                        siteUrl = WeatherFetcher.normalizeBaseUrl(siteUrl),
                        refreshMinutes = refreshMinutes,
                        backdropOpacity = backdropOpacity,
                        showSecondary = showSecondary,
                        showForecast = showForecast,
                        showAlerts = showAlerts
                    )
                    scope.launch {
                        WidgetStore.saveConfig(this@MainActivity, newConfig)
                        val result = withContext(Dispatchers.IO) {
                            runCatching { WeatherFetcher.refreshSnapshot(newConfig) }
                        }
                        if (result.isSuccess) {
                            val snap = result.getOrThrow()
                            WidgetStore.saveSnapshot(this@MainActivity, snap)
                            snapshot = snap
                            statusMsg = "Synced via ${snap.sourceLabel} at ${snap.syncedTime}"
                        } else {
                            val err = result.exceptionOrNull()?.message ?: "Sync failed"
                            WidgetStore.saveError(this@MainActivity, err)
                            statusMsg = "Saved settings (sync error: $err)"
                        }

                        WeatherUpdateWorker.schedulePeriodic(this@MainActivity, newConfig.refreshMinutes)
                        LcarsWeatherWidget().updateAll(this@MainActivity)
                        saving = false

                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            val resIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(Activity.RESULT_OK, resIntent)
                            finish()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LcarsPalette.peach,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = if (saving) "SYNCING..." else "SAVE & SYNC NOW",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    val url = WeatherFetcher.normalizeBaseUrl(siteUrl)
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("OPEN WEATHER CONSOLE", color = LcarsPalette.sky, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = LcarsPalette.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = LcarsPalette.peach,
                    uncheckedThumbColor = LcarsPalette.mist,
                    uncheckedTrackColor = LcarsPalette.charcoal
                )
            )
        }
    }
}
