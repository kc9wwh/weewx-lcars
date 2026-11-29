package me.roskos.lcarsweather.data

import org.json.JSONArray
import org.json.JSONObject

data class StationInfo(
    val title: String,
    val location: String,
    val hardware: String,
    val altitude: String,
    val lat: Double?,
    val lon: Double?
)

data class UpdatedInfo(
    val epoch: Double?,
    val time: String,
    val date: String,
    val sunrise: String,
    val sunset: String
)

data class StationConfig(
    val forecast: Boolean,
    val forecastDays: Int,
    val nwsAlerts: Boolean,
    val amberGust: Double,
    val amberPop: Double
)

data class UnitSpec(
    val type: String,
    val label: String
)

data class UnitMap(
    val temp: UnitSpec,
    val speed: UnitSpec,
    val rain: UnitSpec,
    val humidity: UnitSpec
)

data class PrimaryReading(
    val label: String,
    val value: Double?,
    val formatted: String,
    val unit: String,
    val unitType: String,
    val lo: Double?,
    val loFormatted: String,
    val loTime: String,
    val hi: Double?,
    val hiFormatted: String,
    val hiTime: String
)

data class WindReading(
    val label: String,
    val value: Double?,
    val formatted: String,
    val unit: String,
    val unitType: String,
    val dir: String,
    val dirDeg: Double?,
    val avg: String,
    val gust: Double?,
    val gustFormatted: String,
    val gustTime: String
)

data class RainReading(
    val label: String,
    val value: Double?,
    val formatted: String,
    val unit: String,
    val unitType: String,
    val rate: String,
    val maxRateFormatted: String
)

data class PrimaryReadings(
    val outTemp: PrimaryReading,
    val outHumidity: PrimaryReading,
    val windSpeed: WindReading,
    val rain: RainReading
)

data class SecondarySensor(
    val key: String,
    val label: String,
    val value: Double?,
    val formatted: String,
    val unit: String,
    val minFormatted: String,
    val maxFormatted: String,
    val highlight: Boolean
)

data class SensorStatus(
    val reporting: Int,
    val total: Int,
    val dots: List<Boolean>
)

data class StationWeather(
    val station: StationInfo,
    val updated: UpdatedInfo,
    val config: StationConfig,
    val units: UnitMap,
    val primary: PrimaryReadings,
    val secondary: List<SecondarySensor>,
    val sensors: SensorStatus
)

data class ForecastDay(
    val name: String,
    val sky: String,
    val hi: Double?,
    val lo: Double?,
    val rain: Double?,
    val pop: Double?,
    val wind: Double?,
    val gust: Double?,
    val pUnit: String
)

data class NwsAlert(
    val event: String,
    val severity: String
)

enum class AlertLevel { NOMINAL, AMBER, RED }

data class AlertCondition(
    val level: AlertLevel,
    val label: String,
    val banner: String
)

data class WidgetConfig(
    val siteUrl: String = "https://wx.roskos.me",
    val refreshMinutes: Int = 15,
    val backdropOpacity: Int = 0,
    val showSecondary: Boolean = true,
    val showForecast: Boolean = true,
    val showAlerts: Boolean = true
)

data class WeatherSnapshot(
    val station: StationWeather,
    val forecast: List<ForecastDay>,
    val condition: AlertCondition,
    val sourceLabel: String,
    val effectiveBaseUrl: String,
    val syncedTime: String
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("sourceLabel", sourceLabel)
        root.put("effectiveBaseUrl", effectiveBaseUrl)
        root.put("syncedTime", syncedTime)

        root.put("condition", JSONObject().apply {
            put("level", condition.level.name)
            put("label", condition.label)
            put("banner", condition.banner)
        })

        val fcArr = JSONArray()
        for (d in forecast) {
            fcArr.put(JSONObject().apply {
                put("name", d.name)
                put("sky", d.sky)
                put("hi", d.hi ?: JSONObject.NULL)
                put("lo", d.lo ?: JSONObject.NULL)
                put("rain", d.rain ?: JSONObject.NULL)
                put("pop", d.pop ?: JSONObject.NULL)
                put("wind", d.wind ?: JSONObject.NULL)
                put("gust", d.gust ?: JSONObject.NULL)
                put("pUnit", d.pUnit)
            })
        }
        root.put("forecast", fcArr)

        val st = station
        root.put("station", JSONObject().apply {
            put("station", JSONObject().apply {
                put("title", st.station.title)
                put("location", st.station.location)
                put("hardware", st.station.hardware)
                put("altitude", st.station.altitude)
                put("lat", st.station.lat ?: JSONObject.NULL)
                put("lon", st.station.lon ?: JSONObject.NULL)
            })
            put("updated", JSONObject().apply {
                put("epoch", st.updated.epoch ?: JSONObject.NULL)
                put("time", st.updated.time)
                put("date", st.updated.date)
                put("sunrise", st.updated.sunrise)
                put("sunset", st.updated.sunset)
            })
            put("config", JSONObject().apply {
                put("forecast", st.config.forecast)
                put("forecastDays", st.config.forecastDays)
                put("nwsAlerts", st.config.nwsAlerts)
                put("amberGust", st.config.amberGust)
                put("amberPop", st.config.amberPop)
            })
            put("units", JSONObject().apply {
                put("temp", JSONObject().put("type", st.units.temp.type).put("label", st.units.temp.label))
                put("speed", JSONObject().put("type", st.units.speed.type).put("label", st.units.speed.label))
                put("rain", JSONObject().put("type", st.units.rain.type).put("label", st.units.rain.label))
                put("humidity", JSONObject().put("type", st.units.humidity.type).put("label", st.units.humidity.label))
            })
            put("primary", JSONObject().apply {
                put("outTemp", readingToJson(st.primary.outTemp))
                put("outHumidity", readingToJson(st.primary.outHumidity))
                put("windSpeed", JSONObject().apply {
                    put("label", st.primary.windSpeed.label)
                    put("value", st.primary.windSpeed.value ?: JSONObject.NULL)
                    put("formatted", st.primary.windSpeed.formatted)
                    put("unit", st.primary.windSpeed.unit)
                    put("unitType", st.primary.windSpeed.unitType)
                    put("dir", st.primary.windSpeed.dir)
                    put("dirDeg", st.primary.windSpeed.dirDeg ?: JSONObject.NULL)
                    put("avg", st.primary.windSpeed.avg)
                    put("gust", st.primary.windSpeed.gust ?: JSONObject.NULL)
                    put("gustFormatted", st.primary.windSpeed.gustFormatted)
                    put("gustTime", st.primary.windSpeed.gustTime)
                })
                put("rain", JSONObject().apply {
                    put("label", st.primary.rain.label)
                    put("value", st.primary.rain.value ?: JSONObject.NULL)
                    put("formatted", st.primary.rain.formatted)
                    put("unit", st.primary.rain.unit)
                    put("unitType", st.primary.rain.unitType)
                    put("rate", st.primary.rain.rate)
                    put("maxRateFormatted", st.primary.rain.maxRateFormatted)
                })
            })
            val secArr = JSONArray()
            for (s in st.secondary) {
                secArr.put(JSONObject().apply {
                    put("key", s.key)
                    put("label", s.label)
                    put("value", s.value ?: JSONObject.NULL)
                    put("formatted", s.formatted)
                    put("unit", s.unit)
                    put("minFormatted", s.minFormatted)
                    put("maxFormatted", s.maxFormatted)
                    put("highlight", s.highlight)
                })
            }
            put("secondary", secArr)
            val dotArr = JSONArray()
            for (b in st.sensors.dots) dotArr.put(b)
            put("sensors", JSONObject().apply {
                put("reporting", st.sensors.reporting)
                put("total", st.sensors.total)
                put("dots", dotArr)
            })
        })
        return root.toString()
    }

    companion object {
        private fun readingToJson(r: PrimaryReading): JSONObject = JSONObject().apply {
            put("label", r.label)
            put("value", r.value ?: JSONObject.NULL)
            put("formatted", r.formatted)
            put("unit", r.unit)
            put("unitType", r.unitType)
            put("lo", r.lo ?: JSONObject.NULL)
            put("loFormatted", r.loFormatted)
            put("loTime", r.loTime)
            put("hi", r.hi ?: JSONObject.NULL)
            put("hiFormatted", r.hiFormatted)
            put("hiTime", r.hiTime)
        }

        fun fromJsonString(raw: String): WeatherSnapshot? {
            if (raw.isBlank()) return null
            return try {
                val root = JSONObject(raw)
                val stationObj = root.getJSONObject("station")
                val station = WeatherFetcher.parseCurrentJson(stationObj.toString())
                val condObj = root.optJSONObject("condition")
                val levelStr = condObj?.optString("level", "NOMINAL") ?: "NOMINAL"
                val level = runCatching { AlertLevel.valueOf(levelStr) }.getOrDefault(AlertLevel.NOMINAL)
                val condition = AlertCondition(
                    level = level,
                    label = condObj?.optString("label", "NOMINAL") ?: "NOMINAL",
                    banner = condObj?.optString("banner", "ALL ATMOSPHERIC SENSORS NOMINAL") ?: ""
                )
                val fcArr = root.optJSONArray("forecast") ?: JSONArray()
                val forecast = buildList {
                    for (i in 0 until fcArr.length()) {
                        val d = fcArr.optJSONObject(i) ?: continue
                        add(
                            ForecastDay(
                                name = d.optString("name", ""),
                                sky = d.optString("sky", ""),
                                hi = d.optDoubleOrNull("hi"),
                                lo = d.optDoubleOrNull("lo"),
                                rain = d.optDoubleOrNull("rain"),
                                pop = d.optDoubleOrNull("pop"),
                                wind = d.optDoubleOrNull("wind"),
                                gust = d.optDoubleOrNull("gust"),
                                pUnit = d.optString("pUnit", "in")
                            )
                        )
                    }
                }
                WeatherSnapshot(
                    station = station,
                    forecast = forecast,
                    condition = condition,
                    sourceLabel = root.optString("sourceLabel", "JSON"),
                    effectiveBaseUrl = root.optString("effectiveBaseUrl", "https://wx.roskos.me"),
                    syncedTime = root.optString("syncedTime", "")
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

internal fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return if (v.isFinite()) v else null
}
