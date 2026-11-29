.pragma library

var SCALES = {
    temp: { degree_F: [-20, 110], degree_C: [-30, 45], degree_K: [243, 318] },
    pct: { "*": [0, 100] },
    speed: {
        mile_per_hour: [0, 60], mile_per_hour2: [0, 60],
        km_per_hour: [0, 100], km_per_hour2: [0, 100],
        meter_per_second: [0, 30], meter_per_second2: [0, 30],
        knot: [0, 50], knot2: [0, 50],
        beaufort: [0, 12]
    },
    rain: { inch: [0, 2], mm: [0, 50], cm: [0, 5] },
    altitude: { foot: [0, 10000], meter: [0, 3000] },
    pressure: { inHg: [28.6, 31.0], mbar: [970, 1050], hPa: [970, 1050], kPa: [97, 105], mmHg: [728, 788] }
};

var WMO = {
    0: "Clear sky", 1: "Mainly clear", 2: "Partly cloudy", 3: "Overcast",
    45: "Fog", 48: "Rime fog",
    51: "Light drizzle", 53: "Drizzle", 55: "Heavy drizzle",
    56: "Freezing drizzle", 57: "Freezing drizzle",
    61: "Light rain", 63: "Rain", 65: "Heavy rain",
    66: "Freezing rain", 67: "Freezing rain",
    71: "Light snow", 73: "Snow", 75: "Heavy snow", 77: "Snow grains",
    80: "Rain showers", 81: "Rain showers", 82: "Violent showers",
    85: "Snow showers", 86: "Heavy snow showers",
    95: "Thunderstorm", 96: "Storm, hail", 99: "Storm, hail"
};

var SEVERITY = { Extreme: 3, Severe: 2, Moderate: 1, Minor: 0, Unknown: 0 };

function normalizeBaseUrl(rawUrl) {
    var u = String(rawUrl || "").trim();
    if (!u) {
        u = "https://wx.roskos.me";
    }
    if (u.indexOf("http://") !== 0 && u.indexOf("https://") !== 0) {
        u = "https://" + u;
    }
    u = u.replace(/\/+(index\.html|current\.json)?\/*$/i, "");
    return u;
}

function toNumber(v) {
    if (v === null || v === undefined || v === "") {
        return null;
    }
    var n = parseFloat(v);
    return isFinite(n) ? n : null;
}

function scaleFor(kind, unitType) {
    var s = SCALES[kind];
    if (!s) {
        return [0, 100];
    }
    return s[unitType] || s["*"] || [0, 100];
}

function gaugePercent(kind, unitType, rawVal) {
    var n = toNumber(rawVal);
    if (n === null) {
        return 0;
    }
    var r = scaleFor(kind, unitType);
    if (r[1] === r[0]) {
        return 0;
    }
    var p = ((n - r[0]) / (r[1] - r[0])) * 100;
    return Math.max(0, Math.min(100, p));
}

function fmtNum(n, decimals) {
    var v = toNumber(n);
    if (v === null) {
        return "–";
    }
    var d = decimals === undefined ? 0 : decimals;
    return Number(v).toFixed(d);
}

function decodeHtml(str) {
    if (!str) {
        return "";
    }
    return String(str)
        .replace(/&deg;/g, "°")
        .replace(/&amp;/g, "&")
        .replace(/&lt;/g, "<")
        .replace(/&gt;/g, ">")
        .replace(/&quot;/g, '"')
        .replace(/&#39;|&apos;/g, "'")
        .replace(/&middot;/g, "·")
        .replace(/&bull;/g, "•")
        .replace(/&ndash;/g, "–")
        .replace(/&mdash;/g, "—")
        .replace(/&nbsp;/g, " ")
        .replace(/&#(\d+);/g, function (_, code) {
            return String.fromCharCode(parseInt(code, 10));
        })
        .replace(/&#x([0-9a-fA-F]+);/g, function (_, hex) {
            return String.fromCharCode(parseInt(hex, 16));
        });
}

function stripTags(str) {
    return decodeHtml(String(str || "").replace(/<[^>]*>/g, "")).replace(/\s+/g, " ").trim();
}

function xhrRequest(url, headers, onSuccess, onError) {
    var xhr = new XMLHttpRequest();
    var settled = false;

    function fail(msg) {
        if (settled) {
            return;
        }
        settled = true;
        if (onError) {
            onError(msg);
        }
    }

    xhr.onreadystatechange = function () {
        if (xhr.readyState !== XMLHttpRequest.DONE || settled) {
            return;
        }
        if (xhr.status >= 200 && xhr.status < 300) {
            settled = true;
            if (onSuccess) {
                onSuccess(xhr.responseText, xhr.status);
            }
        } else {
            fail("HTTP " + (xhr.status || 0));
        }
    };

    xhr.onerror = function () {
        fail("Network error");
    };
    xhr.ontimeout = function () {
        fail("Request timeout");
    };

    try {
        xhr.open("GET", url, true);
        try {
            xhr.timeout = 15000;
        } catch (e1) {}
        if (headers) {
            for (var k in headers) {
                if (Object.prototype.hasOwnProperty.call(headers, k)) {
                    try {
                        xhr.setRequestHeader(k, headers[k]);
                    } catch (e2) {}
                }
            }
        }
        xhr.send();
    } catch (e3) {
        fail(String(e3));
    }
}

function xhrGetJson(url, headers, onSuccess, onError) {
    xhrRequest(url, headers, function (text) {
        try {
            var parsed = JSON.parse(text);
            onSuccess(parsed);
        } catch (e) {
            if (onError) {
                onError("Invalid JSON: " + e);
            }
        }
    }, onError);
}

function splitValueSmall(htmlSnippet) {
    var m = /([\s\S]*?)<small[^>]*>([\s\S]*?)<\/small>/i.exec(htmlSnippet || "");
    if (m) {
        return {
            formatted: stripTags(m[1]),
            small: stripTags(m[2])
        };
    }
    return {
        formatted: stripTags(htmlSnippet),
        small: ""
    };
}

function extractAttr(tagStr, attrName) {
    var re = new RegExp(attrName + '\\s*=\\s*["\']([^"\']*)["\']', "i");
    var m = re.exec(tagStr || "");
    return m ? decodeHtml(m[1]).trim() : "";
}

function parseRangeLoHi(spanText) {
    var t = stripTags(spanText).replace(/^(Lo|Hi)\s+/i, "");
    var parts = t.split("·");
    var valPart = (parts[0] || "").trim();
    var timePart = parts.length > 1 ? parts[1].trim() : "";
    return { formatted: valPart, time: timePart };
}

function parseIndexHtml(html) {
    if (!html || html.indexOf("readings") === -1) {
        throw new Error("Response is not a weewx-lcars console page");
    }

    var cfg = {};
    var cfgMatch = /<script[^>]*id=["']wx-config["'][^>]*>([\s\S]*?)<\/script>/i.exec(html);
    if (cfgMatch) {
        try {
            cfg = JSON.parse(cfgMatch[1].trim());
        } catch (e) {
            cfg = {};
        }
    }

    var units = cfg.units || {};
    var labels = cfg.labels || {};

    var h1Match = /<header[^>]*class=["'][^"']*console-head[^"']*["'][^>]*>[\s\S]*?<h1[^>]*>([\s\S]*?)<\/h1>/i.exec(html);
    var title = h1Match ? stripTags(h1Match[1]) : "LCARS WEATHER";

    var altMatch = /<div[^>]*class=["'][^"']*rail-fill[^"']*["'][^>]*>([\s\S]*?)<\/div>/i.exec(html);
    var altitude = altMatch ? stripTags(altMatch[1]).replace(/^Alt\s+/i, "") : "";

    var hwMatch = /<div[^>]*class=["'][^"']*elbow-bottom[^"']*["'][^>]*>[\s\S]*?<span[^>]*>([\s\S]*?)<\/span>/i.exec(html);
    var hardware = hwMatch ? stripTags(hwMatch[1]) : "";

    var whenMatch = /<div[^>]*class=["'][^"']*when[^"']*["'][^>]*>([\s\S]*?)<\/div>/i.exec(html);
    var whenText = whenMatch ? stripTags(whenMatch[1]) : "";
    var dateStr = "";
    var timeStr = "";
    var sunriseStr = "";
    var sunsetStr = "";
    if (whenText) {
        var dateM = /(\d{2}\.\d{2}\.\d{4})/.exec(whenText);
        if (dateM) { dateStr = dateM[1]; }
        var dataM = /Data\s+(\d{1,2}:\d{2})/i.exec(whenText);
        if (dataM) { timeStr = dataM[1]; }
        var riseM = /Sunrise\s+(\d{1,2}:\d{2})/i.exec(whenText);
        if (riseM) { sunriseStr = riseM[1]; }
        var setM = /Sunset\s+(\d{1,2}:\d{2})/i.exec(whenText);
        if (setM) { sunsetStr = setM[1]; }
    }

    var dots = [];
    var reporting = 0;
    var totalSensors = 0;
    var dotsBlock = /<span[^>]*class=["'][^"']*dots[^"']*["'][^>]*>([\s\S]*?)<\/span>/i.exec(html);
    if (dotsBlock) {
        var ariaM = /(\d+)\s+of\s+(\d+)\s+sensors/i.exec(dotsBlock[0]);
        if (ariaM) {
            reporting = parseInt(ariaM[1], 10);
            totalSensors = parseInt(ariaM[2], 10);
        }
        var dotRe = /<i([^>]*)>/gi;
        var dm;
        while ((dm = dotRe.exec(dotsBlock[1])) !== null) {
            var cls = extractAttr(dm[1], "class");
            if (cls.indexOf("gap") !== -1) {
                continue;
            }
            dots.push(cls.indexOf("off") === -1);
        }
        if (totalSensors === 0) {
            totalSensors = dots.length;
            for (var di = 0; di < dots.length; di++) {
                if (dots[di]) { reporting += 1; }
            }
        }
    }

    var articleRe = /<article[^>]*class=["'][^"']*reading[^"']*["'][^>]*>([\s\S]*?)<\/article>/gi;
    var cards = [];
    var am;
    while ((am = articleRe.exec(html)) !== null) {
        var body = am[1];
        var lblM = /<h2[^>]*>([\s\S]*?)<\/h2>/i.exec(body);
        var bigM = /<div[^>]*class=["'][^"']*big[^"']*["'][^>]*>([\s\S]*?)<\/div>/i.exec(body);
        var gaugeM = /<div[^>]*class=["'][^"']*gauge[^"']*["'][^>]*>/i.exec(body);
        var rangeM = /<div[^>]*class=["'][^"']*range[^"']*["'][^>]*>([\s\S]*?)<\/div>/i.exec(body);

        var spans = [];
        if (rangeM) {
            var spRe = /<span[^>]*>([\s\S]*?)<\/span>/gi;
            var sm;
            while ((sm = spRe.exec(rangeM[1])) !== null) {
                spans.push(stripTags(sm[1]));
            }
        }

        var bigSplit = splitValueSmall(bigM ? bigM[1] : "");
        var gaugeTag = gaugeM ? gaugeM[0] : "";
        cards.push({
            label: lblM ? stripTags(lblM[1]) : "",
            formatted: bigSplit.formatted,
            small: bigSplit.small,
            scale: extractAttr(gaugeTag, "data-scale"),
            unitType: extractAttr(gaugeTag, "data-unit"),
            value: toNumber(extractAttr(gaugeTag, "data-v")),
            lo: toNumber(extractAttr(gaugeTag, "data-lo")),
            hi: toNumber(extractAttr(gaugeTag, "data-hi")),
            spans: spans
        });
    }

    if (cards.length < 4) {
        throw new Error("Could not parse primary readings from index.html");
    }

    function cardByScale(scaleName, fallbackIdx) {
        for (var ci = 0; ci < cards.length; ci++) {
            if (cards[ci].scale === scaleName) {
                return cards[ci];
            }
        }
        return cards[fallbackIdx];
    }

    var tempCard = cardByScale("temp", 0);
    var humCard = cardByScale("pct", 1);
    var windCard = cardByScale("speed", 2);
    var rainCard = cardByScale("rain", 3);

    var tempLo = parseRangeLoHi(tempCard.spans[0] || "");
    var tempHi = parseRangeLoHi(tempCard.spans[1] || "");
    var humLo = parseRangeLoHi(humCard.spans[0] || "");
    var humHi = parseRangeLoHi(humCard.spans[1] || "");

    var windUnit = labels.speed || "";
    var windDir = "";
    if (windCard.small) {
        if (windUnit && windCard.small.indexOf(windUnit) === 0) {
            windDir = windCard.small.slice(windUnit.length).trim();
        } else {
            var wParts = windCard.small.split(/\s+/);
            if (wParts.length >= 2) {
                windDir = wParts[wParts.length - 1];
                windUnit = wParts.slice(0, wParts.length - 1).join(" ");
            } else {
                windUnit = windCard.small;
            }
        }
    }
    var windAvgText = (windCard.spans[0] || "").replace(/^Avg\s+/i, "").trim();
    var gustSplit = parseRangeLoHi((windCard.spans[1] || "").replace(/^Gust\s+/i, ""));

    var rainRateText = (rainCard.spans[0] || "").replace(/^Rate\s+/i, "").trim();
    var maxRateText = (rainCard.spans[1] || "").replace(/^Max rate\s+/i, "").trim();

    var secondary = [];
    var secRe = /<div[^>]*class=["']([^"']*\bsensor\b[^"']*)["'][^>]*>([\s\S]*?)<\/div>/gi;
    var secM;
    while ((secM = secRe.exec(html)) !== null) {
        var secCls = secM[1];
        var secBody = secM[2];
        var btnM = /<span[^>]*class=["'][^"']*\bbtn\b[^"']*["'][^>]*>([\s\S]*?)<\/span>/i.exec(secBody);
        var valM = /<span[^>]*class=["'][^"']*\bval\b[^"']*["'][^>]*>([\s\S]*?)<\/span>/i.exec(secBody);
        var rngM = /<span[^>]*class=["'][^"']*\brng\b[^"']*["'][^>]*>([\s\S]*?)<\/span>/i.exec(secBody);
        var valSplit = splitValueSmall(valM ? valM[1] : "");
        var rngText = rngM ? stripTags(rngM[1]) : "";
        var rngParts = rngText.split(/\s*[–-]\s*/);
        secondary.push({
            key: stripTags(btnM ? btnM[1] : "").toLowerCase().replace(/\s+/g, "_"),
            label: stripTags(btnM ? btnM[1] : ""),
            value: toNumber(valSplit.formatted),
            formatted: valSplit.formatted,
            unit: valSplit.small,
            minFormatted: rngParts.length > 1 ? rngParts[0].trim() : "",
            maxFormatted: rngParts.length > 1 ? rngParts[1].trim() : rngText,
            highlight: secCls.indexOf("is-hot") !== -1
        });
    }

    return {
        version: 1,
        station: {
            title: title,
            location: title,
            hardware: hardware,
            altitude: altitude,
            lat: toNumber(cfg.lat),
            lon: toNumber(cfg.lon)
        },
        updated: {
            epoch: toNumber(cfg.dataTime),
            time: timeStr,
            date: dateStr,
            sunrise: sunriseStr,
            sunset: sunsetStr
        },
        config: {
            forecast: cfg.forecast !== false,
            forecastDays: toNumber(cfg.forecastDays) || 3,
            nwsAlerts: cfg.nwsAlerts !== false,
            amberGust: toNumber(cfg.amberGust) !== null ? toNumber(cfg.amberGust) : 40,
            amberPop: toNumber(cfg.amberPop) !== null ? toNumber(cfg.amberPop) : 80
        },
        units: {
            temp: { type: units.temp || tempCard.unitType || "degree_F", label: labels.temp || tempCard.small || "°F" },
            speed: { type: units.speed || windCard.unitType || "mile_per_hour", label: labels.speed || windUnit || "mph" },
            rain: { type: units.rain || rainCard.unitType || "inch", label: labels.rain || rainCard.small || "in" },
            humidity: { type: "percent", label: humCard.small || "%" }
        },
        primary: {
            outTemp: {
                label: tempCard.label || "Outside temp",
                value: tempCard.value,
                formatted: tempCard.formatted,
                unit: tempCard.small || labels.temp || "°F",
                unitType: tempCard.unitType || units.temp || "degree_F",
                lo: tempCard.lo,
                loFormatted: tempLo.formatted,
                loTime: tempLo.time,
                hi: tempCard.hi,
                hiFormatted: tempHi.formatted,
                hiTime: tempHi.time
            },
            outHumidity: {
                label: humCard.label || "Humidity",
                value: humCard.value,
                formatted: humCard.formatted,
                unit: humCard.small || "%",
                unitType: "percent",
                lo: humCard.lo,
                loFormatted: humLo.formatted,
                loTime: humLo.time,
                hi: humCard.hi,
                hiFormatted: humHi.formatted,
                hiTime: humHi.time
            },
            windSpeed: {
                label: windCard.label || "Wind",
                value: windCard.value,
                formatted: windCard.formatted,
                unit: windUnit,
                unitType: windCard.unitType || units.speed || "mile_per_hour",
                dir: windDir,
                dirDeg: null,
                avg: windAvgText,
                gust: windCard.hi,
                gustFormatted: gustSplit.formatted,
                gustTime: gustSplit.time
            },
            rain: {
                label: rainCard.label || "Rain today",
                value: rainCard.value,
                formatted: rainCard.formatted,
                unit: rainCard.small || labels.rain || "in",
                unitType: rainCard.unitType || units.rain || "inch",
                rate: rainRateText,
                maxRateFormatted: maxRateText
            }
        },
        secondary: secondary,
        sensors: {
            reporting: reporting,
            total: totalSensors,
            dots: dots
        }
    };
}

function fetchStationData(rawBaseUrl, onSuccess, onError) {
    var base = normalizeBaseUrl(rawBaseUrl);
    var bust = "?_=" + Date.now();

    xhrGetJson(base + "/current.json" + bust, null, function (json) {
        if (json && json.primary && json.primary.outTemp) {
            onSuccess(json, "json", base);
            return;
        }
        fetchFromHtml();
    }, function () {
        fetchFromHtml();
    });

    function fetchFromHtml() {
        xhrRequest(base + "/index.html" + bust, null, function (html) {
            try {
                var parsed = parseIndexHtml(html);
                onSuccess(parsed, "html", base);
            } catch (e) {
                if (onError) {
                    onError("Parse failed: " + e);
                }
            }
        }, function (err) {
            if (onError) {
                onError("Unable to reach " + base + " (" + err + ")");
            }
        });
    }
}

function fetchForecast(stationData, onDone) {
    if (!stationData || !stationData.station) {
        onDone([]);
        return;
    }
    var lat = toNumber(stationData.station.lat);
    var lon = toNumber(stationData.station.lon);
    if (lat === null || lon === null) {
        onDone([]);
        return;
    }

    var units = stationData.units || {};
    var tempType = (units.temp && units.temp.type) || "degree_F";
    var speedType = (units.speed && units.speed.type) || "mile_per_hour";
    var rainType = (units.rain && units.rain.type) || "inch";

    var t = tempType === "degree_C" ? "celsius" : "fahrenheit";
    var speedMap = {
        km_per_hour: "kmh", km_per_hour2: "kmh",
        meter_per_second: "ms", meter_per_second2: "ms",
        knot: "kn", knot2: "kn"
    };
    var w = speedMap[speedType] || "mph";
    var p = (rainType === "mm" || rainType === "cm") ? "mm" : "inch";
    var pLabel = p === "mm" ? "mm" : ((units.rain && units.rain.label) || "in");
    var daysCount = Math.min(Math.max((stationData.config && stationData.config.forecastDays) || 3, 1), 5);

    var url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max," +
        "wind_speed_10m_max,wind_gusts_10m_max" +
        "&temperature_unit=" + t + "&wind_speed_unit=" + w + "&precipitation_unit=" + p +
        "&timezone=auto&forecast_days=" + daysCount;

    xhrGetJson(url, null, function (fc) {
        if (!fc || !fc.daily || !fc.daily.time) {
            onDone([]);
            return;
        }
        var d = fc.daily;
        var out = [];
        var weekdays = ["SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"];
        for (var i = 0; i < d.time.length; i++) {
            var parts = String(d.time[i]).split("-");
            var dt = new Date(parseInt(parts[0], 10), parseInt(parts[1], 10) - 1, parseInt(parts[2], 10));
            var code = d.weather_code[i];
            out.push({
                name: weekdays[dt.getDay()] || d.time[i],
                sky: WMO[code] || ("Code " + code),
                hi: d.temperature_2m_max[i],
                lo: d.temperature_2m_min[i],
                rain: d.precipitation_sum[i],
                pop: d.precipitation_probability_max[i],
                wind: d.wind_speed_10m_max[i],
                gust: d.wind_gusts_10m_max[i],
                pUnit: pLabel
            });
        }
        onDone(out);
    }, function () {
        onDone([]);
    });
}

function fetchNwsAlerts(stationData, onDone) {
    if (!stationData || !stationData.station) {
        onDone([]);
        return;
    }
    var lat = toNumber(stationData.station.lat);
    var lon = toNumber(stationData.station.lon);
    if (lat === null || lon === null) {
        onDone([]);
        return;
    }
    var url = "https://api.weather.gov/alerts/active?point=" + Number(lat).toFixed(4) + "," + Number(lon).toFixed(4);
    xhrGetJson(url, { "Accept": "application/geo+json" }, function (j) {
        var features = (j && j.features) || [];
        var list = [];
        for (var i = 0; i < features.length; i++) {
            if (features[i] && features[i].properties) {
                list.push(features[i].properties);
            }
        }
        list.sort(function (a, b) {
            return (SEVERITY[b.severity] || 0) - (SEVERITY[a.severity] || 0);
        });
        onDone(list);
    }, function () {
        onDone([]);
    });
}

function computeCondition(stationData, forecastList, alertList) {
    if (alertList && alertList.length > 0) {
        var top = alertList[0];
        var isRed = (SEVERITY[top.severity] || 0) >= 2;
        var more = alertList.length > 1 ? " (+" + (alertList.length - 1) + " MORE)" : "";
        return {
            level: isRed ? "red" : "amber",
            label: isRed ? "RED ALERT" : "COND AMBER",
            banner: (isRed ? "RED ALERT • " : "CONDITION AMBER • ") + String(top.event || "WEATHER ALERT").toUpperCase() + more
        };
    }

    if (forecastList && forecastList.length > 0 && stationData) {
        var today = forecastList[0];
        var cfg = stationData.config || {};
        var units = stationData.units || {};
        var sLabel = (units.speed && units.speed.label) || "";
        var amberPop = toNumber(cfg.amberPop) !== null ? toNumber(cfg.amberPop) : 80;
        var amberGust = toNumber(cfg.amberGust) !== null ? toNumber(cfg.amberGust) : 40;
        var why = [];

        if (today.pop !== null && today.pop >= amberPop) {
            why.push("RAIN " + fmtNum(today.rain, today.pUnit === "mm" ? 1 : 2) + " " + today.pUnit.toUpperCase() + " (" + fmtNum(today.pop) + "%)");
        }
        if (today.gust !== null && today.gust >= amberGust) {
            why.push("GUSTS TO " + fmtNum(today.gust) + (sLabel ? " " + sLabel.toUpperCase() : ""));
        }
        if (why.length > 0) {
            return {
                level: "amber",
                label: "COND AMBER",
                banner: "CONDITION AMBER • TODAY: " + why.join(" • ")
            };
        }
    }

    return {
        level: "nominal",
        label: "NOMINAL",
        banner: "ALL ATMOSPHERIC SENSORS NOMINAL"
    };
}
