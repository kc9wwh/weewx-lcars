package me.roskos.lcarsweather.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WeatherFetcher {

    private val SCALES: Map<String, Map<String, Pair<Double, Double>>> = mapOf(
        "temp" to mapOf(
            "degree_F" to (-20.0 to 110.0),
            "degree_C" to (-30.0 to 45.0),
            "degree_K" to (243.0 to 318.0)
        ),
        "pct" to mapOf("*" to (0.0 to 100.0)),
        "speed" to mapOf(
            "mile_per_hour" to (0.0 to 60.0),
            "mile_per_hour2" to (0.0 to 60.0),
            "km_per_hour" to (0.0 to 100.0),
            "km_per_hour2" to (0.0 to 100.0),
            "meter_per_second" to (0.0 to 30.0),
            "meter_per_second2" to (0.0 to 30.0),
            "knot" to (0.0 to 50.0),
            "knot2" to (0.0 to 50.0),
            "beaufort" to (0.0 to 12.0)
        ),
        "rain" to mapOf(
            "inch" to (0.0 to 2.0),
            "mm" to (0.0 to 50.0),
            "cm" to (0.0 to 5.0)
        ),
        "altitude" to mapOf(
            "foot" to (0.0 to 10000.0),
            "meter" to (0.0 to 3000.0)
        ),
        "pressure" to mapOf(
            "inHg" to (28.6 to 31.0),
            "mbar" to (970.0 to 1050.0),
            "hPa" to (970.0 to 1050.0),
            "kPa" to (97.0 to 105.0),
            "mmHg" to (728.0 to 788.0)
        )
    )

    private val WMO: Map<Int, String> = mapOf(
        0 to "Clear sky", 1 to "Mainly clear", 2 to "Partly cloudy", 3 to "Overcast",
        45 to "Fog", 48 to "Rime fog",
        51 to "Light drizzle", 53 to "Drizzle", 55 to "Heavy drizzle",
        56 to "Freezing drizzle", 57 to "Freezing drizzle",
        61 to "Light rain", 63 to "Rain", 65 to "Heavy rain",
        66 to "Freezing rain", 67 to "Freezing rain",
        71 to "Light snow", 73 to "Snow", 75 to "Heavy snow", 77 to "Snow grains",
        80 to "Rain showers", 81 to "Rain showers", 82 to "Violent showers",
        85 to "Snow showers", 86 to "Heavy snow showers",
        95 to "Thunderstorm", 96 to "Storm, hail", 99 to "Storm, hail"
    )

    private val SEVERITY: Map<String, Int> = mapOf(
        "Extreme" to 3,
        "Severe" to 2,
        "Moderate" to 1,
        "Minor" to 0,
        "Unknown" to 0
    )

    fun normalizeBaseUrl(rawUrl: String): String {
        var u = rawUrl.trim()
        if (u.isEmpty()) u = "https://wx.roskos.me"
        if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
            u = "https://$u"
        }
        return u.replace(Regex("/+(index\\.html|current\\.json)?/*$", RegexOption.IGNORE_CASE), "")
    }

    fun scaleFor(kind: String, unitType: String): Pair<Double, Double> {
        val table = SCALES[kind] ?: return 0.0 to 100.0
        return table[unitType] ?: table["*"] ?: (0.0 to 100.0)
    }

    fun gaugeFraction(kind: String, unitType: String, rawVal: Double?): Float {
        if (rawVal == null || !rawVal.isFinite()) return 0f
        val (lo, hi) = scaleFor(kind, unitType)
        if (hi == lo) return 0f
        val pct = ((rawVal - lo) / (hi - lo)).coerceIn(0.0, 1.0)
        return pct.toFloat()
    }

    fun refreshSnapshot(config: WidgetConfig): WeatherSnapshot {
        val baseUrl = normalizeBaseUrl(config.siteUrl)
        val (station, sourceLabel) = fetchStationWeather(baseUrl)

        val wantFc = config.showForecast && station.config.forecast
        val wantAlerts = config.showAlerts && station.config.nwsAlerts

        val forecast = if (wantFc || wantAlerts) {
            runCatching { fetchForecast(station) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val alerts = if (wantAlerts) {
            runCatching { fetchNwsAlerts(station) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val condition = computeCondition(station, forecast, alerts)
        val synced = SimpleDateFormat("HH:mm", Locale.US).format(Date())

        return WeatherSnapshot(
            station = station,
            forecast = if (wantFc) forecast else emptyList(),
            condition = condition,
            sourceLabel = sourceLabel,
            effectiveBaseUrl = baseUrl,
            syncedTime = synced
        )
    }

    fun fetchStationWeather(baseUrl: String): Pair<StationWeather, String> {
        val bust = "?_=" + System.currentTimeMillis()
        val jsonAttempt = runCatching {
            val body = httpGet("$baseUrl/current.json$bust")
            parseCurrentJson(body)
        }
        if (jsonAttempt.isSuccess) {
            return jsonAttempt.getOrThrow() to "JSON"
        }

        val htmlBody = httpGet("$baseUrl/index.html$bust")
        return parseIndexHtml(htmlBody) to "HTML"
    }

    internal fun parseCurrentJson(jsonText: String): StationWeather {
        val root = JSONObject(jsonText)
        val stObj = root.getJSONObject("station")
        val upObj = root.optJSONObject("updated") ?: JSONObject()
        val cfgObj = root.optJSONObject("config") ?: JSONObject()
        val unitsObj = root.optJSONObject("units") ?: JSONObject()
        val primObj = root.getJSONObject("primary")

        fun unitSpec(key: String, defType: String, defLabel: String): UnitSpec {
            val u = unitsObj.optJSONObject(key)
            return UnitSpec(
                type = u?.optString("type", defType) ?: defType,
                label = u?.optString("label", defLabel) ?: defLabel
            )
        }

        fun parsePrimary(key: String, defLabel: String, defUnitType: String): PrimaryReading {
            val o = primObj.getJSONObject(key)
            return PrimaryReading(
                label = o.optString("label", defLabel),
                value = o.optDoubleOrNull("value"),
                formatted = o.optString("formatted", "–"),
                unit = o.optString("unit", ""),
                unitType = o.optString("unitType", defUnitType),
                lo = o.optDoubleOrNull("lo"),
                loFormatted = o.optString("loFormatted", ""),
                loTime = o.optString("loTime", ""),
                hi = o.optDoubleOrNull("hi"),
                hiFormatted = o.optString("hiFormatted", ""),
                hiTime = o.optString("hiTime", "")
            )
        }

        val windObj = primObj.getJSONObject("windSpeed")
        val rainObj = primObj.getJSONObject("rain")

        val secArr = root.optJSONArray("secondary") ?: JSONArray()
        val secondary = buildList {
            for (i in 0 until secArr.length()) {
                val s = secArr.optJSONObject(i) ?: continue
                add(
                    SecondarySensor(
                        key = s.optString("key", ""),
                        label = s.optString("label", ""),
                        value = s.optDoubleOrNull("value"),
                        formatted = s.optString("formatted", "–"),
                        unit = s.optString("unit", ""),
                        minFormatted = s.optString("minFormatted", ""),
                        maxFormatted = s.optString("maxFormatted", ""),
                        highlight = s.optBoolean("highlight", false)
                    )
                )
            }
        }

        val sensObj = root.optJSONObject("sensors") ?: JSONObject()
        val dotsArr = sensObj.optJSONArray("dots") ?: JSONArray()
        val dots = buildList {
            for (i in 0 until dotsArr.length()) {
                add(dotsArr.optBoolean(i, false))
            }
        }

        return StationWeather(
            station = StationInfo(
                title = stObj.optString("title", "LCARS WEATHER"),
                location = stObj.optString("location", ""),
                hardware = stObj.optString("hardware", ""),
                altitude = stObj.optString("altitude", ""),
                lat = stObj.optDoubleOrNull("lat"),
                lon = stObj.optDoubleOrNull("lon")
            ),
            updated = UpdatedInfo(
                epoch = upObj.optDoubleOrNull("epoch"),
                time = upObj.optString("time", ""),
                date = upObj.optString("date", ""),
                sunrise = upObj.optString("sunrise", ""),
                sunset = upObj.optString("sunset", "")
            ),
            config = StationConfig(
                forecast = cfgObj.optBoolean("forecast", true),
                forecastDays = cfgObj.optInt("forecastDays", 3),
                nwsAlerts = cfgObj.optBoolean("nwsAlerts", true),
                amberGust = cfgObj.optDoubleOrNull("amberGust") ?: 40.0,
                amberPop = cfgObj.optDoubleOrNull("amberPop") ?: 80.0
            ),
            units = UnitMap(
                temp = unitSpec("temp", "degree_F", "°F"),
                speed = unitSpec("speed", "mile_per_hour", "mph"),
                rain = unitSpec("rain", "inch", "in"),
                humidity = unitSpec("humidity", "percent", "%")
            ),
            primary = PrimaryReadings(
                outTemp = parsePrimary("outTemp", "Outside temp", "degree_F"),
                outHumidity = parsePrimary("outHumidity", "Humidity", "percent"),
                windSpeed = WindReading(
                    label = windObj.optString("label", "Wind"),
                    value = windObj.optDoubleOrNull("value"),
                    formatted = windObj.optString("formatted", "–"),
                    unit = windObj.optString("unit", "mph"),
                    unitType = windObj.optString("unitType", "mile_per_hour"),
                    dir = windObj.optString("dir", ""),
                    dirDeg = windObj.optDoubleOrNull("dirDeg"),
                    avg = windObj.optString("avg", ""),
                    gust = windObj.optDoubleOrNull("gust"),
                    gustFormatted = windObj.optString("gustFormatted", ""),
                    gustTime = windObj.optString("gustTime", "")
                ),
                rain = RainReading(
                    label = rainObj.optString("label", "Rain today"),
                    value = rainObj.optDoubleOrNull("value"),
                    formatted = rainObj.optString("formatted", "0.00"),
                    unit = rainObj.optString("unit", "in"),
                    unitType = rainObj.optString("unitType", "inch"),
                    rate = rainObj.optString("rate", ""),
                    maxRateFormatted = rainObj.optString("maxRateFormatted", "")
                )
            ),
            secondary = secondary,
            sensors = SensorStatus(
                reporting = sensObj.optInt("reporting", dots.count { it }),
                total = sensObj.optInt("total", dots.size),
                dots = dots
            )
        )
    }

    internal fun parseIndexHtml(html: String): StationWeather {
        require(html.contains("readings")) { "Response is not a weewx-lcars console page" }

        val cfgMatch = Regex("""<script[^>]*id=["']wx-config["'][^>]*>([\s\S]*?)</script>""", RegexOption.IGNORE_CASE).find(html)
        val cfg = cfgMatch?.let { runCatching { JSONObject(it.groupValues[1].trim()) }.getOrNull() } ?: JSONObject()
        val unitsObj = cfg.optJSONObject("units") ?: JSONObject()
        val labelsObj = cfg.optJSONObject("labels") ?: JSONObject()

        val title = Regex("""<header[^>]*class=["'][^"']*console-head[^"']*["'][^>]*>[\s\S]*?<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.let { stripTags(it.groupValues[1]) } ?: "LCARS WEATHER"

        val altitude = Regex("""<div[^>]*class=["'][^"']*rail-fill[^"']*["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.let { stripTags(it.groupValues[1]).replace(Regex("^Alt\\s+", RegexOption.IGNORE_CASE), "") } ?: ""

        val hardware = Regex("""<div[^>]*class=["'][^"']*elbow-bottom[^"']*["'][^>]*>[\s\S]*?<span[^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE)
            .find(html)?.let { stripTags(it.groupValues[1]) } ?: ""

        val whenText = Regex("""<div[^>]*class=["'][^"']*when[^"']*["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.let { stripTags(it.groupValues[1]) } ?: ""

        val dateStr = Regex("""(\d{2}\.\d{2}\.\d{4})""").find(whenText)?.groupValues?.get(1) ?: ""
        val timeStr = Regex("""Data\s+(\d{1,2}:\d{2})""", RegexOption.IGNORE_CASE).find(whenText)?.groupValues?.get(1) ?: ""
        val sunriseStr = Regex("""Sunrise\s+(\d{1,2}:\d{2})""", RegexOption.IGNORE_CASE).find(whenText)?.groupValues?.get(1) ?: ""
        val sunsetStr = Regex("""Sunset\s+(\d{1,2}:\d{2})""", RegexOption.IGNORE_CASE).find(whenText)?.groupValues?.get(1) ?: ""

        val dots = mutableListOf<Boolean>()
        var reporting = 0
        var totalSensors = 0
        val dotsBlock = Regex("""<span[^>]*class=["'][^"']*dots[^"']*["'][^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE).find(html)
        if (dotsBlock != null) {
            Regex("""(\d+)\s+of\s+(\d+)\s+sensors""", RegexOption.IGNORE_CASE).find(dotsBlock.groupValues[0])?.let { m ->
                reporting = m.groupValues[1].toIntOrNull() ?: 0
                totalSensors = m.groupValues[2].toIntOrNull() ?: 0
            }
            val dotRe = Regex("""<i([^>]*)>""", RegexOption.IGNORE_CASE)
            for (dm in dotRe.findAll(dotsBlock.groupValues[1])) {
                val cls = extractAttr(dm.groupValues[1], "class")
                if (cls.contains("gap")) continue
                dots.add(!cls.contains("off"))
            }
            if (totalSensors == 0) {
                totalSensors = dots.size
                reporting = dots.count { it }
            }
        }

        data class ParsedCard(
            val label: String,
            val formatted: String,
            val small: String,
            val scale: String,
            val unitType: String,
            val value: Double?,
            val lo: Double?,
            val hi: Double?,
            val spans: List<String>
        )

        val cards = mutableListOf<ParsedCard>()
        val articleRe = Regex("""<article[^>]*class=["'][^"']*reading[^"']*["'][^>]*>([\s\S]*?)</article>""", RegexOption.IGNORE_CASE)
        for (am in articleRe.findAll(html)) {
            val body = am.groupValues[1]
            val lbl = Regex("""<h2[^>]*>([\s\S]*?)</h2>""", RegexOption.IGNORE_CASE).find(body)?.let { stripTags(it.groupValues[1]) } ?: ""
            val bigRaw = Regex("""<div[^>]*class=["'][^"']*big[^"']*["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE).find(body)?.groupValues?.get(1) ?: ""
            val (formatted, small) = splitValueSmall(bigRaw)
            val gaugeTag = Regex("""<div[^>]*class=["'][^"']*gauge[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE).find(body)?.value ?: ""
            val rangeRaw = Regex("""<div[^>]*class=["'][^"']*range[^"']*["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE).find(body)?.groupValues?.get(1) ?: ""
            val spans = Regex("""<span[^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE).findAll(rangeRaw)
                .map { stripTags(it.groupValues[1]) }
                .toList()
            cards.add(
                ParsedCard(
                    label = lbl,
                    formatted = formatted,
                    small = small,
                    scale = extractAttr(gaugeTag, "data-scale"),
                    unitType = extractAttr(gaugeTag, "data-unit"),
                    value = extractAttr(gaugeTag, "data-v").toDoubleOrNull(),
                    lo = extractAttr(gaugeTag, "data-lo").toDoubleOrNull(),
                    hi = extractAttr(gaugeTag, "data-hi").toDoubleOrNull(),
                    spans = spans
                )
            )
        }
        require(cards.size >= 4) { "Could not parse primary readings from index.html" }

        fun cardByScale(scale: String, fallback: Int): ParsedCard =
            cards.firstOrNull { it.scale == scale } ?: cards[fallback]

        val tempCard = cardByScale("temp", 0)
        val humCard = cardByScale("pct", 1)
        val windCard = cardByScale("speed", 2)
        val rainCard = cardByScale("rain", 3)

        val tempLo = parseRangeLoHi(tempCard.spans.getOrElse(0) { "" })
        val tempHi = parseRangeLoHi(tempCard.spans.getOrElse(1) { "" })
        val humLo = parseRangeLoHi(humCard.spans.getOrElse(0) { "" })
        val humHi = parseRangeLoHi(humCard.spans.getOrElse(1) { "" })

        var windUnit = labelsObj.optString("speed", "")
        var windDir = ""
        if (windCard.small.isNotEmpty()) {
            if (windUnit.isNotEmpty() && windCard.small.startsWith(windUnit)) {
                windDir = windCard.small.removePrefix(windUnit).trim()
            } else {
                val parts = windCard.small.split(Regex("\\s+"))
                if (parts.size >= 2) {
                    windDir = parts.last()
                    windUnit = parts.dropLast(1).joinToString(" ")
                } else {
                    windUnit = windCard.small
                }
            }
        }
        val windAvg = windCard.spans.getOrElse(0) { "" }.replace(Regex("^Avg\\s+", RegexOption.IGNORE_CASE), "").trim()
        val gustSplit = parseRangeLoHi(windCard.spans.getOrElse(1) { "" }.replace(Regex("^Gust\\s+", RegexOption.IGNORE_CASE), ""))

        val rainRate = rainCard.spans.getOrElse(0) { "" }.replace(Regex("^Rate\\s+", RegexOption.IGNORE_CASE), "").trim()
        val maxRate = rainCard.spans.getOrElse(1) { "" }.replace(Regex("^Max rate\\s+", RegexOption.IGNORE_CASE), "").trim()

        val secondary = mutableListOf<SecondarySensor>()
        val secRe = Regex("""<div[^>]*class=["']([^"']*\bsensor\b[^"']*)["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
        for (sm in secRe.findAll(html)) {
            val secCls = sm.groupValues[1]
            val secBody = sm.groupValues[2]
            val lbl = Regex("""<span[^>]*class=["'][^"']*\bbtn\b[^"']*["'][^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE)
                .find(secBody)?.let { stripTags(it.groupValues[1]) } ?: ""
            val valRaw = Regex("""<span[^>]*class=["'][^"']*\bval\b[^"']*["'][^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE)
                .find(secBody)?.groupValues?.get(1) ?: ""
            val (valFmt, valUnit) = splitValueSmall(valRaw)
            val rngText = Regex("""<span[^>]*class=["'][^"']*\brng\b[^"']*["'][^>]*>([\s\S]*?)</span>""", RegexOption.IGNORE_CASE)
                .find(secBody)?.let { stripTags(it.groupValues[1]) } ?: ""
            val rngParts = rngText.split(Regex("""\s*[–-]\s*"""))
            secondary.add(
                SecondarySensor(
                    key = lbl.lowercase(Locale.US).replace(Regex("\\s+"), "_"),
                    label = lbl,
                    value = valFmt.toDoubleOrNull(),
                    formatted = valFmt,
                    unit = valUnit,
                    minFormatted = if (rngParts.size > 1) rngParts[0].trim() else "",
                    maxFormatted = if (rngParts.size > 1) rngParts[1].trim() else rngText,
                    highlight = secCls.contains("is-hot")
                )
            )
        }

        val tempUnitType = unitsObj.optString("temp", tempCard.unitType.ifEmpty { "degree_F" })
        val speedUnitType = unitsObj.optString("speed", windCard.unitType.ifEmpty { "mile_per_hour" })
        val rainUnitType = unitsObj.optString("rain", rainCard.unitType.ifEmpty { "inch" })

        return StationWeather(
            station = StationInfo(
                title = title,
                location = title,
                hardware = hardware,
                altitude = altitude,
                lat = cfg.optDoubleOrNull("lat"),
                lon = cfg.optDoubleOrNull("lon")
            ),
            updated = UpdatedInfo(
                epoch = cfg.optDoubleOrNull("dataTime"),
                time = timeStr,
                date = dateStr,
                sunrise = sunriseStr,
                sunset = sunsetStr
            ),
            config = StationConfig(
                forecast = cfg.optBoolean("forecast", true),
                forecastDays = cfg.optInt("forecastDays", 3),
                nwsAlerts = cfg.optBoolean("nwsAlerts", true),
                amberGust = cfg.optDoubleOrNull("amberGust") ?: 40.0,
                amberPop = cfg.optDoubleOrNull("amberPop") ?: 80.0
            ),
            units = UnitMap(
                temp = UnitSpec(tempUnitType, labelsObj.optString("temp", tempCard.small.ifEmpty { "°F" })),
                speed = UnitSpec(speedUnitType, labelsObj.optString("speed", windUnit.ifEmpty { "mph" })),
                rain = UnitSpec(rainUnitType, labelsObj.optString("rain", rainCard.small.ifEmpty { "in" })),
                humidity = UnitSpec("percent", humCard.small.ifEmpty { "%" })
            ),
            primary = PrimaryReadings(
                outTemp = PrimaryReading(
                    label = tempCard.label.ifEmpty { "Outside temp" },
                    value = tempCard.value,
                    formatted = tempCard.formatted,
                    unit = tempCard.small.ifEmpty { labelsObj.optString("temp", "°F") },
                    unitType = tempCard.unitType.ifEmpty { tempUnitType },
                    lo = tempCard.lo,
                    loFormatted = tempLo.first,
                    loTime = tempLo.second,
                    hi = tempCard.hi,
                    hiFormatted = tempHi.first,
                    hiTime = tempHi.second
                ),
                outHumidity = PrimaryReading(
                    label = humCard.label.ifEmpty { "Humidity" },
                    value = humCard.value,
                    formatted = humCard.formatted,
                    unit = humCard.small.ifEmpty { "%" },
                    unitType = "percent",
                    lo = humCard.lo,
                    loFormatted = humLo.first,
                    loTime = humLo.second,
                    hi = humCard.hi,
                    hiFormatted = humHi.first,
                    hiTime = humHi.second
                ),
                windSpeed = WindReading(
                    label = windCard.label.ifEmpty { "Wind" },
                    value = windCard.value,
                    formatted = windCard.formatted,
                    unit = windUnit,
                    unitType = windCard.unitType.ifEmpty { speedUnitType },
                    dir = windDir,
                    dirDeg = null,
                    avg = windAvg,
                    gust = windCard.hi,
                    gustFormatted = gustSplit.first,
                    gustTime = gustSplit.second
                ),
                rain = RainReading(
                    label = rainCard.label.ifEmpty { "Rain today" },
                    value = rainCard.value,
                    formatted = rainCard.formatted,
                    unit = rainCard.small.ifEmpty { labelsObj.optString("rain", "in") },
                    unitType = rainCard.unitType.ifEmpty { rainUnitType },
                    rate = rainRate,
                    maxRateFormatted = maxRate
                )
            ),
            secondary = secondary,
            sensors = SensorStatus(
                reporting = reporting,
                total = totalSensors,
                dots = dots
            )
        )
    }

    fun fetchForecast(station: StationWeather): List<ForecastDay> {
        val lat = station.station.lat ?: return emptyList()
        val lon = station.station.lon ?: return emptyList()

        val tempParam = if (station.units.temp.type == "degree_C") "celsius" else "fahrenheit"
        val speedParam = when (station.units.speed.type) {
            "km_per_hour", "km_per_hour2" -> "kmh"
            "meter_per_second", "meter_per_second2" -> "ms"
            "knot", "knot2" -> "kn"
            else -> "mph"
        }
        val rainType = station.units.rain.type
        val precipParam = if (rainType == "mm" || rainType == "cm") "mm" else "inch"
        val pLabel = if (precipParam == "mm") "mm" else station.units.rain.label.ifEmpty { "in" }
        val daysCount = min(max(station.config.forecastDays, 1), 5)

        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max," +
            "wind_speed_10m_max,wind_gusts_10m_max" +
            "&temperature_unit=$tempParam&wind_speed_unit=$speedParam&precipitation_unit=$precipParam" +
            "&timezone=auto&forecast_days=$daysCount"

        val root = JSONObject(httpGet(url))
        val d = root.optJSONObject("daily") ?: return emptyList()
        val times = d.optJSONArray("time") ?: return emptyList()
        val codes = d.optJSONArray("weather_code")
        val highs = d.optJSONArray("temperature_2m_max")
        val lows = d.optJSONArray("temperature_2m_min")
        val rains = d.optJSONArray("precipitation_sum")
        val pops = d.optJSONArray("precipitation_probability_max")
        val winds = d.optJSONArray("wind_speed_10m_max")
        val gusts = d.optJSONArray("wind_gusts_10m_max")

        val weekdays = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        val cal = Calendar.getInstance()
        return buildList {
            for (i in 0 until times.length()) {
                val dateParts = times.optString(i, "").split("-")
                val dayName = if (dateParts.size == 3) {
                    cal.set(dateParts[0].toInt(), dateParts[1].toInt() - 1, dateParts[2].toInt())
                    weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]
                } else {
                    times.optString(i, "")
                }
                val code = codes?.optInt(i, -1) ?: -1
                add(
                    ForecastDay(
                        name = dayName,
                        sky = WMO[code] ?: "Code $code",
                        hi = highs?.optDoubleOrNullAt(i),
                        lo = lows?.optDoubleOrNullAt(i),
                        rain = rains?.optDoubleOrNullAt(i),
                        pop = pops?.optDoubleOrNullAt(i),
                        wind = winds?.optDoubleOrNullAt(i),
                        gust = gusts?.optDoubleOrNullAt(i),
                        pUnit = pLabel
                    )
                )
            }
        }
    }

    fun fetchNwsAlerts(station: StationWeather): List<NwsAlert> {
        val lat = station.station.lat ?: return emptyList()
        val lon = station.station.lon ?: return emptyList()
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        val url = "https://api.weather.gov/alerts/active?point=$latStr,$lonStr"

        val root = JSONObject(
            httpGet(
                url,
                mapOf(
                    "Accept" to "application/geo+json",
                    "User-Agent" to "weewx-lcars-android/1.0"
                )
            )
        )
        val features = root.optJSONArray("features") ?: return emptyList()
        return buildList {
            for (i in 0 until features.length()) {
                val props = features.optJSONObject(i)?.optJSONObject("properties") ?: continue
                add(
                    NwsAlert(
                        event = props.optString("event", "Weather Alert"),
                        severity = props.optString("severity", "Unknown")
                    )
                )
            }
        }.sortedByDescending { SEVERITY[it.severity] ?: 0 }
    }

    fun computeCondition(
        station: StationWeather?,
        forecast: List<ForecastDay>,
        alerts: List<NwsAlert>
    ): AlertCondition {
        if (alerts.isNotEmpty()) {
            val top = alerts.first()
            val isRed = (SEVERITY[top.severity] ?: 0) >= 2
            val more = if (alerts.size > 1) " (+${alerts.size - 1} MORE)" else ""
            val prefix = if (isRed) "RED ALERT • " else "CONDITION AMBER • "
            return AlertCondition(
                level = if (isRed) AlertLevel.RED else AlertLevel.AMBER,
                label = if (isRed) "RED ALERT" else "COND AMBER",
                banner = prefix + top.event.uppercase(Locale.US) + more
            )
        }

        if (forecast.isNotEmpty() && station != null) {
            val today = forecast.first()
            val amberPop = station.config.amberPop
            val amberGust = station.config.amberGust
            val sLabel = station.units.speed.label
            val why = mutableListOf<String>()

            val pop = today.pop
            if (pop != null && pop >= amberPop) {
                val rainDecimals = if (today.pUnit == "mm") 1 else 2
                val rainFmt = today.rain?.let { String.format(Locale.US, "%.${rainDecimals}f", it) } ?: "–"
                why.add("RAIN $rainFmt ${today.pUnit.uppercase(Locale.US)} (${pop.roundToInt()}%)")
            }
            val gust = today.gust
            if (gust != null && gust >= amberGust) {
                val unitPart = if (sLabel.isNotEmpty()) " ${sLabel.uppercase(Locale.US)}" else ""
                why.add("GUSTS TO ${gust.roundToInt()}$unitPart")
            }
            if (why.isNotEmpty()) {
                return AlertCondition(
                    level = AlertLevel.AMBER,
                    label = "COND AMBER",
                    banner = "CONDITION AMBER • TODAY: ${why.joinToString(" • ")}"
                )
            }
        }

        return AlertCondition(
            level = AlertLevel.NOMINAL,
            label = "NOMINAL",
            banner = "ALL ATMOSPHERIC SENSORS NOMINAL"
        )
    }

    private fun httpGet(urlStr: String, headers: Map<String, String> = emptyMap()): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                return reader.readText()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun JSONArray.optDoubleOrNullAt(idx: Int): Double? {
        if (idx < 0 || idx >= length() || isNull(idx)) return null
        val v = optDouble(idx, Double.NaN)
        return if (v.isFinite()) v else null
    }

    private fun splitValueSmall(snippet: String): Pair<String, String> {
        val m = Regex("""([\s\S]*?)<small[^>]*>([\s\S]*?)</small>""", RegexOption.IGNORE_CASE).find(snippet)
        return if (m != null) {
            stripTags(m.groupValues[1]) to stripTags(m.groupValues[2])
        } else {
            stripTags(snippet) to ""
        }
    }

    private fun extractAttr(tag: String, attr: String): String {
        val m = Regex("""$attr\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE).find(tag)
        return m?.let { decodeHtml(it.groupValues[1]).trim() } ?: ""
    }

    private fun parseRangeLoHi(spanText: String): Pair<String, String> {
        val t = stripTags(spanText).replace(Regex("^(Lo|Hi)\\s+", RegexOption.IGNORE_CASE), "")
        val parts = t.split("·")
        val v = parts.getOrElse(0) { "" }.trim()
        val tm = if (parts.size > 1) parts[1].trim() else ""
        return v to tm
    }

    private fun decodeHtml(s: String): String {
        var out = s
            .replace("&deg;", "°")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&middot;", "·")
            .replace("&bull;", "•")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .replace("&nbsp;", " ")
        out = Regex("""&#(\d+);""").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        out = Regex("""&#x([0-9a-fA-F]+);""").replace(out) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        return out
    }

    private fun stripTags(s: String): String =
        decodeHtml(s.replace(Regex("<[^>]*>"), ""))
            .replace(Regex("\\s+"), " ")
            .trim()
}
