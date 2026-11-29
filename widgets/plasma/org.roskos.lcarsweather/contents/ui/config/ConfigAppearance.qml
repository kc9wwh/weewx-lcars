import QtQuick
import QtQuick.Controls
import QtQuick.Layouts

import org.kde.kirigami as Kirigami
import org.kde.kcmutils as KCM

KCM.SimpleKCM {
    id: configAppearance

    property alias cfg_showSecondary: secondaryCheck.checked
    property alias cfg_compactShowWind: compactWindCheck.checked
    property alias cfg_showRail: railCheck.checked
    property alias cfg_backdropOpacity: opacitySpin.value

    Kirigami.FormLayout {
        CheckBox {
            id: secondaryCheck
            Kirigami.FormData.label: i18n("Additional sensors:")
            text: i18n("Show secondary sensor rows (dew point, feels like, barometer, etc.)")
        }

        CheckBox {
            id: compactWindCheck
            Kirigami.FormData.label: i18n("Panel pill:")
            text: i18n("Show wind speed and direction alongside temperature in horizontal panels")
        }

        CheckBox {
            id: railCheck
            Kirigami.FormData.label: i18n("LCARS rail:")
            text: i18n("Show left LCARS elbow rail when the widget is wide enough")
        }

        RowLayout {
            Kirigami.FormData.label: i18n("Backdrop opacity:")
            spacing: Kirigami.Units.smallSpacing

            Slider {
                id: opacitySlider
                from: 0
                to: 100
                stepSize: 5
                value: opacitySpin.value
                onMoved: opacitySpin.value = Math.round(value)
                Layout.fillWidth: true
            }

            SpinBox {
                id: opacitySpin
                from: 0
                to: 100
                stepSize: 5
                textFromValue: function(val) { return val + "%"; }
                valueFromText: function(txt) {
                    var v = parseInt(txt, 10);
                    return isNaN(v) ? 0 : v;
                }
            }
        }

        Label {
            text: i18n("0% = transparent on desktop and panel popup; 100% = solid black.")
            font: Kirigami.Theme.smallFont
            opacity: 0.72
            wrapMode: Text.WordWrap
            Layout.fillWidth: true
        }
    }
}
