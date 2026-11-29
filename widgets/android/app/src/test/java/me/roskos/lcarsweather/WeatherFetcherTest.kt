package me.roskos.lcarsweather

import me.roskos.lcarsweather.data.AlertLevel
import me.roskos.lcarsweather.data.ForecastDay
import me.roskos.lcarsweather.data.NwsAlert
import me.roskos.lcarsweather.data.WeatherFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherFetcherTest {

    @Test
    fun normalizeBaseUrl_handlesVariants() {
        assertEquals("https://wx.roskos.me", WeatherFetcher.normalizeBaseUrl(""))
        assertEquals("https://wx.roskos.me", WeatherFetcher.normalizeBaseUrl("https://wx.roskos.me/"))
        assertEquals("https://wx.roskos.me", WeatherFetcher.normalizeBaseUrl("wx.roskos.me/index.html"))
        assertEquals("http://192.168.1.50:8080", WeatherFetcher.normalizeBaseUrl("http://192.168.1.50:8080/current.json"))
    }

    @Test
    fun parseCurrentJson_parsesFields() {
        val json = """
            {
              "version": 1,
              "station": {"title": "THE PLANETS", "location": "Eau Claire, WI", "hardware": "Vantage Pro2", "altitude": "911 feet", "lat": 44.81, "lon": -91.50},
              "updated": {"epoch": 1732846380, "time": "20:13", "date": "28.11.2026", "sunrise": "07:13", "sunset": "16:23"},
              "config": {"forecast": true, "forecastDays": 3, "nwsAlerts": true, "amberGust": 40.0, "amberPop": 80.0},
              "units": {
                "temp": {"type": "degree_F", "label": "°F"},
                "speed": {"type": "mile_per_hour", "label": "mph"},
                "rain": {"type": "inch", "label": "in"},
                "humidity": {"type": "percent", "label": "%"}
              },
              "primary": {
                "outTemp": {"label": "Outside temp", "value": 40.4, "formatted": "40.4", "unit": "°F", "unitType": "degree_F", "lo": 27.5, "loFormatted": "27.5", "loTime": "06:12", "hi": 50.4, "hiFormatted": "50.4", "hiTime": "13:44"},
                "outHumidity": {"label": "Humidity", "value": 89.0, "formatted": "89", "unit": "%", "unitType": "percent", "lo": 48.0, "loFormatted": "48", "loTime": "13:40", "hi": 92.0, "hiFormatted": "92", "hiTime": "06:27"},
                "windSpeed": {"label": "Wind", "value": 0.0, "formatted": "0", "unit": "mph", "unitType": "mile_per_hour", "dir": "N/A", "dirDeg": null, "avg": "1 mph", "gust": 5.0, "gustFormatted": "5", "gustTime": "13:15"},
                "rain": {"label": "Rain today", "value": 0.0, "formatted": "0.00", "unit": "in", "unitType": "inch", "rate": "0.00 in/h", "maxRateFormatted": "0.00"}
              },
              "secondary": [
                {"key": "dewpoint", "label": "Dew point", "value": 37.4, "formatted": "37.4", "unit": "°F", "minFormatted": "25.4", "maxFormatted": "41.8", "highlight": false},
                {"key": "appTemp", "label": "Apparent", "value": 37.6, "formatted": "37.6", "unit": "°F", "minFormatted": "24.5", "maxFormatted": "48.0", "highlight": true}
              ],
              "sensors": {"reporting": 10, "total": 10, "dots": [true, true, true, true]}
            }
        """.trimIndent()

        val st = WeatherFetcher.parseCurrentJson(json)
        assertEquals("THE PLANETS", st.station.title)
        assertEquals("40.4", st.primary.outTemp.formatted)
        assertEquals("89", st.primary.outHumidity.formatted)
        assertEquals("0", st.primary.windSpeed.formatted)
        assertEquals("0.00", st.primary.rain.formatted)
        assertEquals(2, st.secondary.size)
        assertTrue(st.secondary[1].highlight)
        assertEquals(10, st.sensors.reporting)
    }

    @Test
    fun parseIndexHtml_parsesConsoleMarkup() {
        val html = """
            <html><body>
            <aside class="rail">
              <div class="rail-fill">Alt 911 feet</div>
              <div class="elbow elbow-bottom"><span>Vantage Pro2</span></div>
            </aside>
            <header class="console-head">
              <div><h1>THE PLANETS</h1></div>
              <div class="clock">
                <span class="dots" aria-label="3 of 4 sensors reporting"><i></i><i></i><i class="off"></i><i></i><i class="gap"></i></span>
                <div class="when">28.11.2026 &bull; Data 20:10 &bull; Sunrise 07:13 &bull; Sunset 16:23</div>
              </div>
            </header>
            <section class="readings">
              <article class="reading">
                <h2 class="label c-peach">Outside temp</h2>
                <div class="big">40.4<small>&deg;F</small></div>
                <div class="gauge" data-scale="temp" data-unit="degree_F" data-v="40.4" data-lo="27.5" data-hi="50.4"></div>
                <div class="range"><span>Lo 27.5 &middot; 06:12</span><span>Hi 50.4 &middot; 13:44</span></div>
              </article>
              <article class="reading">
                <h2 class="label c-mist">Humidity</h2>
                <div class="big">89<small>%</small></div>
                <div class="gauge" data-scale="pct" data-unit="percent" data-v="89" data-lo="48" data-hi="92"></div>
                <div class="range"><span>Lo 48 &middot; 13:40</span><span>Hi 92 &middot; 06:27</span></div>
              </article>
              <article class="reading">
                <h2 class="label c-dark">Wind</h2>
                <div class="big">8<small>mph NW</small></div>
                <div class="gauge" data-scale="speed" data-unit="mile_per_hour" data-v="8" data-lo="0" data-hi="19"></div>
                <div class="range"><span>Avg 5 mph</span><span>Gust 19 &middot; 13:15</span></div>
              </article>
              <article class="reading">
                <h2 class="label c-coral">Rain today</h2>
                <div class="big">0.12<small>in</small></div>
                <div class="gauge" data-scale="rain" data-unit="inch" data-v="0.12"></div>
                <div class="range"><span>Rate 0.02 in/h</span><span>Max rate 0.08</span></div>
              </article>
            </section>
            <div class="sensors">
              <div class="sensor"><span class="btn">Dew point</span><span class="val">37.4<small>&deg;F</small></span><span class="rng">25.4 &ndash; 41.8</span></div>
              <div class="sensor is-hot"><span class="btn">Apparent</span><span class="val">37.6<small>&deg;F</small></span><span class="rng">24.5 &ndash; 48.0</span></div>
            </div>
            <script type="application/json" id="wx-config">
            {"lat": 44.81, "lon": -91.50, "units": {"temp": "degree_F", "speed": "mile_per_hour", "rain": "inch"}, "labels": {"temp": "°F", "speed": "mph", "rain": "in"}, "forecast": true, "forecastDays": 3, "nwsAlerts": true, "amberGust": 40, "amberPop": 80, "dataTime": 1732846200}
            </script>
            </body></html>
        """.trimIndent()

        val st = WeatherFetcher.parseIndexHtml(html)
        assertEquals("THE PLANETS", st.station.title)
        assertEquals("911 feet", st.station.altitude)
        assertEquals("Vantage Pro2", st.station.hardware)
        assertEquals("20:10", st.updated.time)
        assertEquals("40.4", st.primary.outTemp.formatted)
        assertEquals("8", st.primary.windSpeed.formatted)
        assertEquals("NW", st.primary.windSpeed.dir)
        assertEquals("0.12", st.primary.rain.formatted)
        assertEquals(2, st.secondary.size)
        assertFalse(st.secondary[0].highlight)
        assertTrue(st.secondary[1].highlight)
        assertEquals(3, st.sensors.reporting)
        assertEquals(4, st.sensors.total)
    }

    @Test
    fun computeCondition_evaluatesNominalAmberAndRed() {
        val baseStation = WeatherFetcher.parseCurrentJson(
            """
            {
              "station": {"title": "TEST"},
              "config": {"amberGust": 40.0, "amberPop": 80.0},
              "units": {"speed": {"type": "mile_per_hour", "label": "mph"}},
              "primary": {
                "outTemp": {"formatted": "50", "unit": "°F", "unitType": "degree_F"},
                "outHumidity": {"formatted": "50", "unit": "%", "unitType": "percent"},
                "windSpeed": {"formatted": "5", "unit": "mph", "unitType": "mile_per_hour"},
                "rain": {"formatted": "0.00", "unit": "in", "unitType": "inch"}
              }
            }
            """.trimIndent()
        )

        val quietDay = listOf(ForecastDay("SAT", "Clear sky", 55.0, 35.0, 0.0, 10.0, 10.0, 18.0, "in"))
        assertEquals(AlertLevel.NOMINAL, WeatherFetcher.computeCondition(baseStation, quietDay, emptyList()).level)

        val windyDay = listOf(ForecastDay("SAT", "Windy", 55.0, 35.0, 0.0, 10.0, 22.0, 45.0, "in"))
        assertEquals(AlertLevel.AMBER, WeatherFetcher.computeCondition(baseStation, windyDay, emptyList()).level)

        val moderateAlert = listOf(NwsAlert("Wind Advisory", "Moderate"))
        assertEquals(AlertLevel.AMBER, WeatherFetcher.computeCondition(baseStation, quietDay, moderateAlert).level)

        val severeAlert = listOf(NwsAlert("Tornado Warning", "Severe"))
        assertEquals(AlertLevel.RED, WeatherFetcher.computeCondition(baseStation, quietDay, severeAlert).level)
    }

    @Test
    fun gaugeFraction_clampsWithinScale() {
        assertEquals(0.0f, WeatherFetcher.gaugeFraction("temp", "degree_F", -50.0), 0.001f)
        assertEquals(1.0f, WeatherFetcher.gaugeFraction("temp", "degree_F", 150.0), 0.001f)
        assertEquals(0.5f, WeatherFetcher.gaugeFraction("pct", "percent", 50.0), 0.001f)
    }
}
