import QtQuick
import QtQuick.Layouts
import org.kde.plasma.core as PlasmaCore
import org.kde.plasma.plasmoid

Item {
    id: compact

    required property var rootItem
    required property var theme

    readonly property bool isVertical: Plasmoid.formFactor === PlasmaCore.Types.Vertical
    readonly property var stationData: rootItem.stationData
    readonly property var prim: stationData && stationData.primary ? stationData.primary : null
    readonly property string tempStr: prim && prim.outTemp
        ? (prim.outTemp.formatted + (prim.outTemp.unit || ""))
        : (rootItem.loading ? "SYNC" : "–")
    readonly property string windDirClean: prim && prim.windSpeed && prim.windSpeed.dir && prim.windSpeed.dir !== "N/A" && prim.windSpeed.dir !== "None"
        ? prim.windSpeed.dir
        : ""
    readonly property string windStr: prim && prim.windSpeed && prim.windSpeed.formatted !== "N/A"
        ? (windDirClean ? (prim.windSpeed.formatted + " " + windDirClean) : (prim.windSpeed.formatted + (prim.windSpeed.unit ? " " + prim.windSpeed.unit : "")))
        : ""
    readonly property bool showWind: !isVertical && Plasmoid.configuration.compactShowWind && windStr.length > 0

    Layout.minimumWidth: isVertical ? 36 : pillRow.implicitWidth + 4
    Layout.minimumHeight: isVertical ? pillCol.implicitHeight + 4 : 26
    Layout.preferredWidth: isVertical ? -1 : pillRow.implicitWidth + 6
    Layout.preferredHeight: isVertical ? pillCol.implicitHeight + 6 : -1

    // Horizontal panel LCARS pill
    RowLayout {
        id: pillRow
        visible: !compact.isVertical
        anchors.centerIn: parent
        height: Math.min(compact.height - 4, 30)
        spacing: 3

        // Left rounded LCARS cap colored by alert state
        Rectangle {
            Layout.preferredWidth: 16
            Layout.fillHeight: true
            topLeftRadius: height / 2
            bottomLeftRadius: height / 2
            color: compact.theme.alertLevel === "red"
                ? compact.theme.red
                : (compact.theme.alertLevel === "amber" ? compact.theme.peach : compact.theme.bPeach)

            Rectangle {
                anchors.centerIn: parent
                width: 6
                height: 6
                radius: 3
                color: rootItem.lastError.length > 0 ? compact.theme.ember : "#000000"
                opacity: rootItem.loading ? 0.45 : 0.85
            }
        }

        // Dark LCARS telemetry readout
        Rectangle {
            Layout.fillHeight: true
            Layout.preferredWidth: readRow.implicitWidth + 14
            color: compact.theme.bg
            border.width: 1
            border.color: compact.theme.frame

            RowLayout {
                id: readRow
                anchors.centerIn: parent
                spacing: 7

                Text {
                    text: compact.tempStr
                    color: compact.theme.text
                    font.family: compact.theme.fontFamily
                    font.pixelSize: Math.max(12, Math.min(18, Math.round(pillRow.height * 0.58)))
                    font.weight: Font.DemiBold
                    font.letterSpacing: 0.6
                }

                Rectangle {
                    visible: compact.showWind
                    width: 2
                    height: 11
                    color: compact.theme.frame
                }

                Text {
                    visible: compact.showWind
                    text: compact.windStr
                    color: compact.theme.bSky
                    font.family: compact.theme.fontFamily
                    font.pixelSize: Math.max(11, Math.min(14, Math.round(pillRow.height * 0.45)))
                    font.weight: Font.Normal
                    font.letterSpacing: 0.6
                }
            }
        }

        // Right rounded LCARS cap
        Rectangle {
            Layout.preferredWidth: 10
            Layout.fillHeight: true
            topRightRadius: height / 2
            bottomRightRadius: height / 2
            color: compact.theme.bMist
        }
    }

    // Vertical panel LCARS badge
    ColumnLayout {
        id: pillCol
        visible: compact.isVertical
        anchors.centerIn: parent
        width: Math.min(compact.width - 4, 52)
        spacing: 2

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 8
            topLeftRadius: 4
            topRightRadius: 4
            color: compact.theme.alertLevel === "red" ? compact.theme.red : compact.theme.bPeach
        }

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: vText.implicitHeight + 6
            color: compact.theme.bg
            border.width: 1
            border.color: compact.theme.frame

            Text {
                id: vText
                anchors.centerIn: parent
                text: compact.tempStr
                color: compact.theme.text
                font.family: compact.theme.fontFamily
                font.pixelSize: 12
                font.weight: Font.DemiBold
            }
        }

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 6
            bottomLeftRadius: 3
            bottomRightRadius: 3
            color: compact.theme.bMist
        }
    }

    MouseArea {
        anchors.fill: parent
        acceptedButtons: Qt.LeftButton | Qt.MiddleButton
        hoverEnabled: true
        cursorShape: Qt.PointingHandCursor
        onClicked: function (mouse) {
            if (mouse.button === Qt.MiddleButton) {
                rootItem.refreshAll();
            } else {
                rootItem.expanded = !rootItem.expanded;
            }
        }
    }
}
