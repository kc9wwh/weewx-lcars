import QtQuick
import QtQuick.Layouts

import org.kde.plasma.core as PlasmaCore
import org.kde.plasma.plasmoid

import "../code/weather.js" as Weather

PlasmoidItem {
    id: root

    property var stationData: null
    property var forecastList: []
    property var alertList: []
    property var conditionInfo: ({ level: "nominal", label: "NOMINAL", banner: "ALL ATMOSPHERIC SENSORS NOMINAL" })
    property string dataSourceLabel: "WAIT"
    property string effectiveBaseUrl: Weather.normalizeBaseUrl(Plasmoid.configuration.siteUrl)
    property string lastError: ""
    property string lastSyncedText: ""
    property bool loading: false

    LcarsTheme {
        id: lcarsTheme
        alertLevel: root.conditionInfo.level
    }

    Plasmoid.backgroundHints: Plasmoid.formFactor === PlasmaCore.Types.Planar
        ? PlasmaCore.Types.NoBackground
        : PlasmaCore.Types.DefaultBackground

    preferredRepresentation: Plasmoid.formFactor === PlasmaCore.Types.Planar
        ? fullRepresentation
        : compactRepresentation

    Plasmoid.title: stationData && stationData.station && stationData.station.title
        ? stationData.station.title
        : i18n("LCARS Weather Console")

    toolTipMainText: {
        if (stationData && stationData.primary && stationData.primary.outTemp) {
            var t = stationData.primary.outTemp;
            return (stationData.station.title || "LCARS Weather") + " · " + t.formatted + (t.unit || "");
        }
        return i18n("LCARS Weather Console");
    }

    toolTipSubText: {
        if (!stationData || !stationData.primary) {
            return lastError.length > 0 ? lastError : i18n("Fetching weather telemetry...");
        }
        var p = stationData.primary;
        var parts = [
            "Humidity " + p.outHumidity.formatted + (p.outHumidity.unit || "%"),
            "Wind " + p.windSpeed.formatted + " " + (p.windSpeed.unit || "") + (p.windSpeed.dir ? " " + p.windSpeed.dir : ""),
            "Rain " + p.rain.formatted + (p.rain.unit || ""),
            conditionInfo.label
        ];
        if (stationData.updated && stationData.updated.time) {
            parts.push("Data " + stationData.updated.time);
        }
        return parts.join(" • ");
    }

    compactRepresentation: CompactRepresentation {
        rootItem: root
        theme: lcarsTheme
    }

    fullRepresentation: FullRepresentation {
        rootItem: root
        theme: lcarsTheme
    }

    function updateCondition() {
        conditionInfo = Weather.computeCondition(stationData, forecastList, alertList);
    }

    function refreshExtras(data) {
        var cfg = (data && data.config) || {};
        var wantFc = Plasmoid.configuration.showForecast && cfg.forecast !== false;
        var wantAlerts = Plasmoid.configuration.showAlerts && cfg.nwsAlerts !== false;

        if (wantFc || wantAlerts) {
            Weather.fetchForecast(data, function (fc) {
                forecastList = wantFc ? fc : [];
                updateCondition();
            });
        } else {
            forecastList = [];
            updateCondition();
        }

        if (wantAlerts) {
            Weather.fetchNwsAlerts(data, function (alerts) {
                alertList = alerts;
                updateCondition();
            });
        } else {
            alertList = [];
            updateCondition();
        }
    }

    function refreshAll() {
        loading = true;
        var targetUrl = Plasmoid.configuration.siteUrl;
        Weather.fetchStationData(targetUrl, function (data, sourceKind, baseUrl) {
            loading = false;
            lastError = "";
            stationData = data;
            dataSourceLabel = sourceKind;
            effectiveBaseUrl = baseUrl;

            var now = new Date();
            var hh = String(now.getHours()).padStart(2, "0");
            var mm = String(now.getMinutes()).padStart(2, "0");
            lastSyncedText = hh + ":" + mm;

            updateCondition();
            refreshExtras(data);
        }, function (errMsg) {
            loading = false;
            lastError = errMsg || "Fetch failed";
        });
    }

    Timer {
        id: pollTimer
        interval: Math.max(60, Plasmoid.configuration.refreshSeconds) * 1000
        repeat: true
        running: true
        onTriggered: root.refreshAll()
    }

    Connections {
        target: Plasmoid.configuration
        function onSiteUrlChanged() { root.refreshAll(); }
        function onShowForecastChanged() {
            if (root.stationData) { root.refreshExtras(root.stationData); }
        }
        function onShowAlertsChanged() {
            if (root.stationData) { root.refreshExtras(root.stationData); }
        }
    }

    Plasmoid.contextualActions: [
        PlasmaCore.Action {
            text: i18nc("@action", "Refresh Weather")
            icon.name: "view-refresh"
            onTriggered: root.refreshAll()
        },
        PlasmaCore.Action {
            text: i18nc("@action", "Open Weather Console…")
            icon.name: "internet-web-browser"
            onTriggered: Qt.openUrlExternally(root.effectiveBaseUrl)
        }
    ]

    Component.onCompleted: refreshAll()
}
