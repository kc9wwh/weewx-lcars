package me.roskos.lcarsweather.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import me.roskos.lcarsweather.MainActivity
import me.roskos.lcarsweather.data.AlertCondition
import me.roskos.lcarsweather.data.AlertLevel
import me.roskos.lcarsweather.data.ForecastDay
import me.roskos.lcarsweather.data.SecondarySensor
import me.roskos.lcarsweather.data.WeatherFetcher
import me.roskos.lcarsweather.data.WeatherSnapshot
import me.roskos.lcarsweather.data.WidgetConfig
import me.roskos.lcarsweather.data.WidgetStore
import me.roskos.lcarsweather.ui.LcarsBitmapRenderer
import me.roskos.lcarsweather.ui.LcarsPalette
import me.roskos.lcarsweather.ui.LcarsRoleColors
import kotlin.math.roundToInt

class LcarsWeatherWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    private val lcarsFont = FontFamily("sans-serif-condensed")

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val config = WidgetStore.readConfig(context)
        val (snapshot, lastError) = WidgetStore.readSnapshot(context)

        provideContent {
            val size = LocalSize.current
            val baseUrl = snapshot?.effectiveBaseUrl ?: WeatherFetcher.normalizeBaseUrl(config.siteUrl)
            val cond = snapshot?.condition ?: AlertCondition(
                level = AlertLevel.NOMINAL,
                label = "NOMINAL",
                banner = "ALL ATMOSPHERIC SENSORS NOMINAL"
            )
            val roles = LcarsPalette.forAlert(cond.level)
            val alpha = (config.backdropOpacity.coerceIn(0, 100) / 100f)

            val openWebAction = openUrlAction(baseUrl)
            val openCfgAction = actionStartActivity(Intent(context, MainActivity::class.java))
            val refreshAction = actionRunCallback<RefreshActionCallback>()

            if (size.width < 230.dp || size.height < 115.dp) {
                CompactPillView(
                    snapshot = snapshot,
                    lastError = lastError,
                    roles = roles,
                    bgAlpha = alpha,
                    refreshAction = refreshAction,
                    openWebAction = openWebAction
                )
            } else {
                ConsoleWidgetView(
                    size = size,
                    config = config,
                    snapshot = snapshot,
                    lastError = lastError,
                    roles = roles,
                    bgAlpha = alpha,
                    refreshAction = refreshAction,
                    openWebAction = openWebAction,
                    openCfgAction = openCfgAction
                )
            }
        }
    }

    private fun openUrlAction(url: String): Action {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return actionStartActivity(intent)
    }

    @Composable
    private fun CompactPillView(
        snapshot: WeatherSnapshot?,
        lastError: String,
        roles: LcarsRoleColors,
        bgAlpha: Float,
        refreshAction: Action,
        openWebAction: Action
    ) {
        val prim = snapshot?.station?.primary
        val tempStr = prim?.outTemp?.let { "${it.formatted}${it.unit}" } ?: "SYNC"
        val windDirClean = prim?.windSpeed?.dir?.takeIf { it.isNotBlank() && it != "N/A" && it != "None" }
        val windStr = if (prim != null && prim.windSpeed.formatted != "N/A") {
            if (windDirClean != null) "${prim.windSpeed.formatted} $windDirClean"
            else "${prim.windSpeed.formatted} ${prim.windSpeed.unit}".trim()
        } else {
            ""
        }

        val capColor = when (snapshot?.condition?.level ?: AlertLevel.NOMINAL) {
            AlertLevel.RED -> LcarsPalette.red
            AlertLevel.AMBER -> LcarsPalette.peach
            AlertLevel.NOMINAL -> roles.bPeach
        }
        val dotColor = if (lastError.isNotBlank()) LcarsPalette.ember else Color.Black
        val bodyBg = if (bgAlpha > 0f) Color.Black.copy(alpha = bgAlpha) else Color.Black.copy(alpha = 0.45f)

        Box(
            modifier = GlanceModifier.fillMaxSize().padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val leftBmp = LcarsBitmapRenderer.renderRoundedCap(
                    widthPx = 42,
                    heightPx = 84,
                    roundLeft = true,
                    fillColor = capColor,
                    dotColor = dotColor
                )
                Image(
                    provider = ImageProvider(leftBmp),
                    contentDescription = "Refresh",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.width(22.dp).fillMaxHeight().clickable(refreshAction)
                )

                Spacer(modifier = GlanceModifier.width(3.dp))

                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(bodyBg)
                        .padding(horizontal = 10.dp)
                        .clickable(openWebAction),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tempStr,
                        style = TextStyle(
                            color = ColorProvider(LcarsPalette.text),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = lcarsFont
                        ),
                        maxLines = 1
                    )
                    if (windStr.isNotEmpty()) {
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Box(modifier = GlanceModifier.width(2.dp).height(14.dp).background(LcarsPalette.frame)) {}
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = windStr,
                            style = TextStyle(
                                color = ColorProvider(roles.bSky),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(3.dp))

                val rightBmp = LcarsBitmapRenderer.renderRoundedCap(
                    widthPx = 28,
                    heightPx = 84,
                    roundLeft = false,
                    fillColor = roles.bMist
                )
                Image(
                    provider = ImageProvider(rightBmp),
                    contentDescription = "Open Console",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.width(14.dp).fillMaxHeight().clickable(openWebAction)
                )
            }
        }
    }

    @Composable
    private fun ConsoleWidgetView(
        size: DpSize,
        config: WidgetConfig,
        snapshot: WeatherSnapshot?,
        lastError: String,
        roles: LcarsRoleColors,
        bgAlpha: Float,
        refreshAction: Action,
        openWebAction: Action,
        openCfgAction: Action
    ) {
        val showRail = size.width >= 310.dp && size.height >= 230.dp
        val showSecondary = config.showSecondary && size.height >= 245.dp && (snapshot?.station?.secondary?.isNotEmpty() == true)
        val showForecast = config.showForecast && size.height >= 315.dp && (snapshot?.forecast?.isNotEmpty() == true)

        val backdropModifier = if (bgAlpha > 0f) {
            GlanceModifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha))
                .cornerRadius(20.dp)
                .padding(8.dp)
        } else {
            GlanceModifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(8.dp)
        }

        val st = snapshot?.station
        val cond = snapshot?.condition ?: AlertCondition(
            level = AlertLevel.NOMINAL,
            label = "NOMINAL",
            banner = "ALL ATMOSPHERIC SENSORS NOMINAL"
        )

        Box(modifier = backdropModifier) {
            Row(modifier = GlanceModifier.fillMaxSize()) {
                if (showRail) {
                    Column(
                        modifier = GlanceModifier.width(68.dp).fillMaxHeight()
                    ) {
                        val topElbow = LcarsBitmapRenderer.renderElbow(
                            widthPx = 136,
                            heightPx = 68,
                            railWidthPx = 112f,
                            barHeightPx = 30f,
                            outerRadiusPx = 42f,
                            innerRadiusPx = 18f,
                            topPosition = true,
                            fillColor = roles.rail,
                            label = "WX·01",
                            labelColor = roles.railText
                        )
                        Image(
                            provider = ImageProvider(topElbow),
                            contentDescription = "LCARS Top Elbow",
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.fillMaxWidth().height(34.dp)
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        RailButton("SYNC", roles.bPeach, Color.Black, refreshAction)
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        RailButton("WEB", roles.bLav, Color.Black, openWebAction)
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        RailButton("CFG", roles.bDark, roles.bDarkText, openCfgAction)
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Box(
                            modifier = GlanceModifier
                                .width(56.dp)
                                .defaultWeight()
                                .background(LcarsPalette.frame)
                                .padding(4.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Text(
                                text = cond.label,
                                style = TextStyle(
                                    color = ColorProvider(LcarsPalette.mist),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        val botElbow = LcarsBitmapRenderer.renderElbow(
                            widthPx = 136,
                            heightPx = 68,
                            railWidthPx = 112f,
                            barHeightPx = 30f,
                            outerRadiusPx = 42f,
                            innerRadiusPx = 18f,
                            topPosition = false,
                            fillColor = roles.rail,
                            label = "LCARS",
                            labelColor = roles.railText
                        )
                        Image(
                            provider = ImageProvider(botElbow),
                            contentDescription = "LCARS Bottom Elbow",
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.fillMaxWidth().height(34.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(5.dp))
                }

                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    // Top segmented bar
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().height(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!showRail) {
                            val leftCap = LcarsBitmapRenderer.renderRoundedCap(
                                widthPx = 40,
                                heightPx = 32,
                                roundLeft = true,
                                fillColor = roles.rail
                            )
                            Image(
                                provider = ImageProvider(leftCap),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = GlanceModifier.width(18.dp).fillMaxHeight()
                            )
                            Spacer(modifier = GlanceModifier.width(3.dp))
                        }

                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .background(roles.rail)
                                .padding(horizontal = 6.dp)
                                .clickable(openCfgAction),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = if (showRail) "TELEMETRY" else "WX·01 · ${cond.label}",
                                style = TextStyle(
                                    color = ColorProvider(roles.railText),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(3.dp))

                        Box(
                            modifier = GlanceModifier
                                .width(42.dp)
                                .fillMaxHeight()
                                .background(roles.bPeach)
                                .clickable(refreshAction),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SYNC",
                                style = TextStyle(
                                    color = ColorProvider(Color.Black),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(3.dp))

                        Box(
                            modifier = GlanceModifier
                                .width(34.dp)
                                .fillMaxHeight()
                                .background(roles.bLav)
                                .clickable(openWebAction),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "WEB",
                                style = TextStyle(
                                    color = ColorProvider(Color.Black),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(3.dp))

                        val rightCap = LcarsBitmapRenderer.renderRoundedCap(
                            widthPx = 32,
                            heightPx = 32,
                            roundLeft = false,
                            fillColor = roles.bMist
                        )
                        Image(
                            provider = ImageProvider(rightCap),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.width(16.dp).fillMaxHeight()
                        )
                    }

                    // Alert or error banner
                    if (lastError.isNotBlank() || cond.level != AlertLevel.NOMINAL) {
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        val bannerBg = if (lastError.isNotBlank() && st == null) LcarsPalette.steelDeep else roles.alertBg
                        val bannerTxtColor = if (lastError.isNotBlank() && cond.level == AlertLevel.NOMINAL) LcarsPalette.text else Color.Black
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(bannerBg)
                                .cornerRadius(8.dp)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (lastError.isNotBlank()) "WARNING • ${lastError.uppercase()}" else cond.banner,
                                style = TextStyle(
                                    color = ColorProvider(bannerTxtColor),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Console header
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().clickable(openWebAction),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = (st?.station?.title ?: "LCARS WEATHER").uppercase(),
                            style = TextStyle(
                                color = ColorProvider(roles.accent),
                                fontSize = if (size.width < 300.dp) 16.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = if (st != null && st.updated.time.isNotEmpty()) "DATA ${st.updated.time}" else "TAP SYNC",
                            style = TextStyle(
                                color = ColorProvider(LcarsPalette.mist),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Primary 2x2 Readings
                    if (st != null) {
                        val p = st.primary
                        val windDirClean = p.windSpeed.dir.takeIf { it.isNotBlank() && it != "N/A" && it != "None" }
                        val windUnit = listOfNotNull(p.windSpeed.unit.takeIf { it.isNotBlank() }, windDirClean).joinToString(" ")

                        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                ReadingTile(
                                    modifier = GlanceModifier.defaultWeight(),
                                    capColor = roles.bPeach,
                                    label = p.outTemp.label,
                                    value = p.outTemp.formatted,
                                    unit = p.outTemp.unit,
                                    scaleKind = "temp",
                                    scaleUnit = p.outTemp.unitType,
                                    rawVal = p.outTemp.value,
                                    rawLo = p.outTemp.lo,
                                    rawHi = p.outTemp.hi,
                                    meta = buildMeta(p.outTemp.loFormatted, p.outTemp.hiFormatted, "LO", "HI"),
                                    roles = roles
                                )
                                Spacer(modifier = GlanceModifier.width(8.dp))
                                ReadingTile(
                                    modifier = GlanceModifier.defaultWeight(),
                                    capColor = roles.bMist,
                                    label = p.outHumidity.label,
                                    value = p.outHumidity.formatted,
                                    unit = p.outHumidity.unit,
                                    scaleKind = "pct",
                                    scaleUnit = "percent",
                                    rawVal = p.outHumidity.value,
                                    rawLo = p.outHumidity.lo,
                                    rawHi = p.outHumidity.hi,
                                    meta = buildMeta(p.outHumidity.loFormatted, p.outHumidity.hiFormatted, "LO", "HI"),
                                    roles = roles
                                )
                            }

                            Spacer(modifier = GlanceModifier.height(6.dp))

                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                ReadingTile(
                                    modifier = GlanceModifier.defaultWeight(),
                                    capColor = roles.bDark,
                                    labelColor = roles.bDarkText,
                                    label = p.windSpeed.label,
                                    value = p.windSpeed.formatted,
                                    unit = windUnit,
                                    scaleKind = "speed",
                                    scaleUnit = p.windSpeed.unitType,
                                    rawVal = p.windSpeed.value,
                                    rawLo = 0.0,
                                    rawHi = p.windSpeed.gust,
                                    meta = buildMeta(p.windSpeed.avg, p.windSpeed.gustFormatted, "AVG", "GUST"),
                                    roles = roles
                                )
                                Spacer(modifier = GlanceModifier.width(8.dp))
                                ReadingTile(
                                    modifier = GlanceModifier.defaultWeight(),
                                    capColor = roles.bCoral,
                                    label = p.rain.label,
                                    value = p.rain.formatted,
                                    unit = p.rain.unit,
                                    scaleKind = "rain",
                                    scaleUnit = p.rain.unitType,
                                    rawVal = p.rain.value,
                                    rawLo = null,
                                    rawHi = null,
                                    meta = buildMeta(p.rain.rate, p.rain.maxRateFormatted, "RATE", "MAX"),
                                    roles = roles
                                )
                            }

                            if (showSecondary) {
                                Spacer(modifier = GlanceModifier.height(6.dp))
                                SecondarySection(st.secondary.take(3), roles)
                            }

                            if (showForecast && snapshot != null) {
                                Spacer(modifier = GlanceModifier.height(6.dp))
                                ForecastSection(snapshot.forecast.take(3), roles)
                            }
                        }
                    } else {
                        Box(
                            modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(refreshAction),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (lastError.isNotBlank()) lastError else "AWAITING TELEMETRY • TAP SYNC",
                                style = TextStyle(
                                    color = ColorProvider(LcarsPalette.mist),
                                    fontSize = 12.sp,
                                    fontFamily = lcarsFont
                                )
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Bottom bar
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().height(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val riseSet = if (st != null && st.updated.sunrise.isNotEmpty() && st.updated.sunset.isNotEmpty()) {
                            "RISE ${st.updated.sunrise} · SET ${st.updated.sunset}"
                        } else {
                            "WEEWX-LCARS"
                        }
                        val syncPart = if (snapshot != null && snapshot.syncedTime.isNotEmpty()) " · SYNC ${snapshot.syncedTime}" else ""
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .background(roles.rail)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "$riseSet$syncPart",
                                style = TextStyle(
                                    color = ColorProvider(roles.railText),
                                    fontSize = 9.sp,
                                    fontFamily = lcarsFont
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(3.dp))
                        Box(
                            modifier = GlanceModifier
                                .width(38.dp)
                                .fillMaxHeight()
                                .background(roles.bLav),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = snapshot?.sourceLabel ?: "WAIT",
                                style = TextStyle(
                                    color = ColorProvider(Color.Black),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = lcarsFont
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(3.dp))
                        val endCap = LcarsBitmapRenderer.renderRoundedCap(
                            widthPx = 30,
                            heightPx = 30,
                            roundLeft = false,
                            fillColor = roles.bMist
                        )
                        Image(
                            provider = ImageProvider(endCap),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.width(15.dp).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun RailButton(label: String, bg: Color, fg: Color, action: Action) {
        Box(
            modifier = GlanceModifier
                .width(56.dp)
                .height(24.dp)
                .background(bg)
                .padding(end = 5.dp, bottom = 3.dp)
                .clickable(action),
            contentAlignment = Alignment.BottomEnd
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(fg),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = lcarsFont
                ),
                maxLines = 1
            )
        }
    }

    @Composable
    private fun ReadingTile(
        modifier: GlanceModifier,
        capColor: Color,
        labelColor: Color = Color.Black,
        label: String,
        value: String,
        unit: String,
        scaleKind: String,
        scaleUnit: String,
        rawVal: Double?,
        rawLo: Double?,
        rawHi: Double?,
        meta: String,
        roles: LcarsRoleColors
    ) {
        Column(modifier = modifier) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cap = LcarsBitmapRenderer.renderRoundedCap(
                    widthPx = 28,
                    heightPx = 28,
                    roundLeft = true,
                    fillColor = capColor
                )
                Image(
                    provider = ImageProvider(cap),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.width(13.dp).fillMaxHeight()
                )
                Spacer(modifier = GlanceModifier.width(2.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(capColor)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = label.uppercase(),
                        style = TextStyle(
                            color = ColorProvider(labelColor),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = lcarsFont
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(2.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = TextStyle(
                        color = ColorProvider(LcarsPalette.text),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = lcarsFont
                    ),
                    maxLines = 1
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Text(
                        text = unit,
                        style = TextStyle(
                            color = ColorProvider(LcarsPalette.mist),
                            fontSize = 11.sp,
                            fontFamily = lcarsFont
                        ),
                        maxLines = 1
                    )
                }
            }

            val vFrac = rawVal?.let { WeatherFetcher.gaugeFraction(scaleKind, scaleUnit, it) }
            val loFrac = rawLo?.let { WeatherFetcher.gaugeFraction(scaleKind, scaleUnit, it) }
            val hiFrac = rawHi?.let { WeatherFetcher.gaugeFraction(scaleKind, scaleUnit, it) }
            val gaugeBmp = LcarsBitmapRenderer.renderGauge(
                widthPx = 240,
                heightPx = 30,
                valueFrac = vFrac,
                loFrac = loFrac,
                hiFrac = hiFrac,
                fillColor = roles.gaugeFill,
                bandColor = LcarsPalette.coral,
                tickColor = LcarsPalette.slate,
                trackColor = LcarsPalette.charcoal,
                knobColor = LcarsPalette.text
            )
            Image(
                provider = ImageProvider(gaugeBmp),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(15.dp)
            )

            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = TextStyle(
                        color = ColorProvider(LcarsPalette.dim),
                        fontSize = 9.sp,
                        fontFamily = lcarsFont
                    ),
                    maxLines = 1
                )
            }
        }
    }

    @Composable
    private fun SecondarySection(items: List<SecondarySensor>, roles: LcarsRoleColors) {
        val pillBgs = listOf(roles.bLav, roles.bSlate, roles.bDark)
        val pillFgs = listOf(Color.Black, roles.bDarkText, roles.bDarkText)
        Column(modifier = GlanceModifier.fillMaxWidth()) {
            items.forEachIndexed { idx, s ->
                val bg = if (s.highlight) roles.bPeach else pillBgs[idx % pillBgs.size]
                val fg = if (s.highlight) Color.Black else pillFgs[idx % pillFgs.size]
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(78.dp)
                            .fillMaxHeight()
                            .background(bg)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = s.label.uppercase(),
                            style = TextStyle(
                                color = ColorProvider(fg),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(2.dp)
                            .background(if (s.highlight) LcarsPalette.coral else roles.wire)
                    ) {}
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "${s.formatted}${if (s.unit.isNotEmpty()) " ${s.unit}" else ""}",
                        style = TextStyle(
                            color = ColorProvider(LcarsPalette.text),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = lcarsFont
                        ),
                        maxLines = 1
                    )
                }
                if (idx < items.lastIndex) {
                    Spacer(modifier = GlanceModifier.height(3.dp))
                }
            }
        }
    }

    @Composable
    private fun ForecastSection(days: List<ForecastDay>, roles: LcarsRoleColors) {
        val dayBgs = listOf(roles.bPeach, roles.bLav, roles.bMist)
        Row(modifier = GlanceModifier.fillMaxWidth().height(46.dp)) {
            days.forEachIndexed { idx, d ->
                Row(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    Box(
                        modifier = GlanceModifier
                            .width(26.dp)
                            .fillMaxHeight()
                            .background(dayBgs[idx % dayBgs.size]),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = d.name,
                            style = TextStyle(
                                color = ColorProvider(Color.Black),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(2.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(LcarsPalette.panel.copy(alpha = 0.72f))
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = d.sky.uppercase(),
                            style = TextStyle(
                                color = ColorProvider(LcarsPalette.sky),
                                fontSize = 8.sp,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                        val loStr = d.lo?.roundToInt()?.toString() ?: "–"
                        val hiStr = d.hi?.roundToInt()?.toString() ?: "–"
                        Text(
                            text = "$loStr° / $hiStr°",
                            style = TextStyle(
                                color = ColorProvider(LcarsPalette.text),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = lcarsFont
                            ),
                            maxLines = 1
                        )
                    }
                }
                if (idx < days.lastIndex) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                }
            }
        }
    }

    private fun buildMeta(a: String, b: String, pA: String, pB: String): String {
        val parts = mutableListOf<String>()
        if (a.isNotBlank()) parts.add("$pA ${a.uppercase()}")
        if (b.isNotBlank()) parts.add("$pB ${b.uppercase()}")
        return parts.joinToString(" · ")
    }
}
