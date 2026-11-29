import QtQuick
import QtQuick.Controls
import QtQuick.Layouts

import org.kde.kirigami as Kirigami
import org.kde.kcmutils as KCM

KCM.SimpleKCM {
    id: configGeneral

    property alias cfg_siteUrl: siteUrlField.text
    property alias cfg_refreshSeconds: refreshSpin.value
    property alias cfg_showForecast: forecastCheck.checked
    property alias cfg_showAlerts: alertsCheck.checked

    Kirigami.FormLayout {
        TextField {
            id: siteUrlField
            Kirigami.FormData.label: i18n("weewx-lcars URL:")
            placeholderText: "https://wx.roskos.me"
            Layout.fillWidth: true
            inputMethodHints: Qt.ImhUrlCharactersOnly
        }

        Label {
            text: i18n("Base URL of your weewx-lcars site. Fetches current.json first and falls back to index.html.")
            font: Kirigami.Theme.smallFont
            opacity: 0.72
            wrapMode: Text.WordWrap
            Layout.fillWidth: true
        }

        SpinBox {
            id: refreshSpin
            Kirigami.FormData.label: i18n("Refresh interval (seconds):")
            from: 60
            to: 3600
            stepSize: 30
            editable: true
        }

        CheckBox {
            id: forecastCheck
            Kirigami.FormData.label: i18n("Open-Meteo forecast:")
            text: i18n("Show 3-day projection when station coordinates are available")
        }

        CheckBox {
            id: alertsCheck
            Kirigami.FormData.label: i18n("Weather alerts:")
            text: i18n("Check NWS alerts and forecast thresholds for Amber / Red alert")
        }
    }
}
