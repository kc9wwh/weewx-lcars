import QtQuick
import QtQuick.Layouts
import org.kde.plasma.core as PlasmaCore
import org.kde.plasma.plasmoid

Item {
    id: full

    required property var rootItem
    required property var theme

    readonly property bool isPlanar: Plasmoid.formFactor === PlasmaCore.Types.Planar
    readonly property real bgAlpha: Math.max(0.0, Math.min(1.0, (Plasmoid.configuration.backdropOpacity || 0) / 100.0))
    readonly property bool wideMode: width >= 460 && Plasmoid.configuration.showRail
    readonly property real gap: 5

    readonly property var stationData: rootItem.stationData
    readonly property var station: stationData && stationData.station ? stationData.station : ({})
    readonly property var updated: stationData && stationData.updated ? stationData.updated : ({})
    readonly property var prim: stationData && stationData.primary ? stationData.primary : null
    readonly property var secondary: stationData && stationData.secondary ? stationData.secondary : []
    readonly property var sensorDots: stationData && stationData.sensors && stationData.sensors.dots ? stationData.sensors.dots : []

    readonly property var secColors: [theme.bLav, theme.bSlate, theme.bDark, theme.frame, theme.bMist, theme.bLav, theme.bSlate]
    readonly property var secTextColors: ["#000000", theme.bDarkText, theme.bDarkText, theme.mist, "#000000", "#000000", theme.bDarkText]
    readonly property var fcColors: [theme.bPeach, theme.bLav, theme.bMist, theme.bLav, theme.bMist]

    Layout.minimumWidth: 320
    Layout.minimumHeight: 340
    Layout.preferredWidth: 660
    Layout.preferredHeight: 540

    // Backdrop with configurable Titan.DS black opacity (transparent by default)
    Rectangle {
        id: backdrop
        anchors.fill: parent
        radius: isPlanar ? 24 : 0
        color: full.bgAlpha > 0 ? Qt.rgba(0, 0, 0, full.bgAlpha) : "transparent"
        border.width: (isPlanar && full.bgAlpha > 0.05) ? 1 : 0
        border.color: Qt.rgba(full.theme.frame.r, full.theme.frame.g, full.theme.frame.b, 0.7)
        clip: true

        RowLayout {
            anchors.fill: parent
            anchors.margins: 10
            spacing: full.gap

            // ================= LEFT LCARS RAIL (Wide Desktop / Large Popup) =================
            ColumnLayout {
                id: leftRail
                visible: full.wideMode
                Layout.minimumWidth: 98
                Layout.preferredWidth: 98
                Layout.maximumWidth: 98
                Layout.fillHeight: true
                spacing: full.gap

                LcarsElbow {
                    Layout.fillWidth: true
                    Layout.fillHeight: false
                    Layout.minimumHeight: 46
                    Layout.preferredHeight: 46
                    Layout.maximumHeight: 46
                    position: "top"
                    fillColor: full.theme.rail
                    railWidth: 78
                    barHeight: 20
                    outerRadius: 30
                    innerRadius: 14
                    labelText: "WX • 01"
                    labelColor: full.theme.railText
                    fontFamily: full.theme.fontFamily
                }

                // REFRESH button
                Rectangle {
                    Layout.preferredWidth: 78
                    Layout.fillHeight: false
                    Layout.minimumHeight: 30
                    Layout.preferredHeight: 30
                    Layout.maximumHeight: 30
                    color: refreshMouse.containsMouse ? Qt.lighter(full.theme.bPeach, 1.1) : full.theme.bPeach

                    Rectangle {
                        x: 5; y: 5; width: 4; height: 4
                        color: "#000000"
                    }
                    Text {
                        anchors.right: parent.right
                        anchors.bottom: parent.bottom
                        anchors.rightMargin: 7
                        anchors.bottomMargin: 4
                        text: rootItem.loading ? "SYNC..." : "REFRESH"
                        color: "#000000"
                        font.family: full.theme.fontFamily
                        font.pixelSize: 12
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                    }
                    MouseArea {
                        id: refreshMouse
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: rootItem.refreshAll()
                    }
                }

                // WEB UI button
                Rectangle {
                    Layout.preferredWidth: 78
                    Layout.fillHeight: false
                    Layout.minimumHeight: 30
                    Layout.preferredHeight: 30
                    Layout.maximumHeight: 30
                    color: webMouse.containsMouse ? Qt.lighter(full.theme.bLav, 1.1) : full.theme.bLav

                    Rectangle {
                        x: 5; y: 5; width: 4; height: 4
                        color: "#000000"
                    }
                    Text {
                        anchors.right: parent.right
                        anchors.bottom: parent.bottom
                        anchors.rightMargin: 7
                        anchors.bottomMargin: 4
                        text: "WEB UI"
                        color: "#000000"
                        font.family: full.theme.fontFamily
                        font.pixelSize: 12
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                    }
                    MouseArea {
                        id: webMouse
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: Qt.openUrlExternally(rootItem.effectiveBaseUrl)
                    }
                }

                // Condition status tile
                Rectangle {
                    Layout.preferredWidth: 78
                    Layout.fillHeight: false
                    Layout.minimumHeight: 30
                    Layout.preferredHeight: 30
                    Layout.maximumHeight: 30
                    color: full.theme.alertLevel === "red"
                        ? full.theme.red
                        : (full.theme.alertLevel === "amber" ? full.theme.peach : full.theme.bDark)

                    Text {
                        anchors.right: parent.right
                        anchors.bottom: parent.bottom
                        anchors.rightMargin: 7
                        anchors.bottomMargin: 4
                        text: rootItem.conditionInfo.label
                        color: full.theme.alertLevel === "nominal" ? full.theme.bDarkText : "#000000"
                        font.family: full.theme.fontFamily
                        font.pixelSize: 11
                        font.weight: Font.DemiBold
                        font.letterSpacing: 0.9
                    }
                }

                // Filler bar
                Rectangle {
                    Layout.preferredWidth: 78
                    Layout.fillHeight: true
                    Layout.minimumHeight: 20
                    color: full.theme.frame

                    Text {
                        anchors.right: parent.right
                        anchors.bottom: parent.bottom
                        anchors.rightMargin: 7
                        anchors.bottomMargin: 6
                        text: full.station.altitude ? ("ALT " + String(full.station.altitude).toUpperCase()) : "LCARS"
                        color: full.theme.mist
                        font.family: full.theme.fontFamily
                        font.pixelSize: 11
                        font.letterSpacing: 0.9
                        elide: Text.ElideRight
                        width: 64
                        horizontalAlignment: Text.AlignRight
                    }
                }

                LcarsElbow {
                    Layout.fillWidth: true
                    Layout.fillHeight: false
                    Layout.minimumHeight: 46
                    Layout.preferredHeight: 46
                    Layout.maximumHeight: 46
                    position: "bottom"
                    fillColor: full.theme.rail
                    railWidth: 78
                    barHeight: 20
                    outerRadius: 30
                    innerRadius: 14
                    labelText: full.station.hardware ? String(full.station.hardware).toUpperCase() : "TITAN.DS"
                    labelColor: full.theme.railText
                    fontFamily: full.theme.fontFamily
                }
            }

            // ================= MAIN CONTENT COLUMN =================
            ColumnLayout {
                Layout.fillWidth: true
                Layout.fillHeight: true
                spacing: full.gap

                // Top LCARS bar (Wide shows segmented bar; Narrow shows compact elbow bar + actions)
                RowLayout {
                    Layout.fillWidth: true
                    Layout.fillHeight: false
                    Layout.minimumHeight: 20
                    Layout.preferredHeight: 20
                    Layout.maximumHeight: 20
                    spacing: full.gap

                    Rectangle {
                        visible: !full.wideMode
                        Layout.preferredWidth: 56
                        Layout.fillHeight: true
                        topLeftRadius: 10
                        bottomLeftRadius: 10
                        color: full.theme.rail

                        Text {
                            anchors.centerIn: parent
                            text: "WX·01"
                            color: full.theme.railText
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            font.letterSpacing: 1.0
                        }
                    }

                    Rectangle {
                        Layout.fillWidth: true
                        Layout.fillHeight: true
                        color: full.theme.rail

                        Text {
                            visible: !full.wideMode
                            anchors.verticalCenter: parent.verticalCenter
                            anchors.left: parent.left
                            anchors.leftMargin: 8
                            text: rootItem.conditionInfo.label
                            color: full.theme.railText
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            font.letterSpacing: 1.0
                        }
                    }

                    Rectangle {
                        Layout.preferredWidth: 76
                        Layout.fillHeight: true
                        color: full.theme.bPeach
                        visible: full.wideMode
                    }

                    // Narrow-mode inline REFRESH button
                    Rectangle {
                        visible: !full.wideMode
                        Layout.preferredWidth: 54
                        Layout.fillHeight: true
                        color: narrowRefMouse.containsMouse ? Qt.lighter(full.theme.bPeach, 1.1) : full.theme.bPeach
                        Text {
                            anchors.centerIn: parent
                            text: rootItem.loading ? "..." : "SYNC"
                            color: "#000000"
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            font.letterSpacing: 0.8
                        }
                        MouseArea {
                            id: narrowRefMouse
                            anchors.fill: parent
                            hoverEnabled: true
                            cursorShape: Qt.PointingHandCursor
                            onClicked: rootItem.refreshAll()
                        }
                    }

                    // Narrow-mode inline WEB button
                    Rectangle {
                        visible: !full.wideMode
                        Layout.preferredWidth: 44
                        Layout.fillHeight: true
                        color: narrowWebMouse.containsMouse ? Qt.lighter(full.theme.bLav, 1.1) : full.theme.bLav
                        Text {
                            anchors.centerIn: parent
                            text: "WEB"
                            color: "#000000"
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            font.letterSpacing: 0.8
                        }
                        MouseArea {
                            id: narrowWebMouse
                            anchors.fill: parent
                            hoverEnabled: true
                            cursorShape: Qt.PointingHandCursor
                            onClicked: Qt.openUrlExternally(rootItem.effectiveBaseUrl)
                        }
                    }

                    Rectangle {
                        Layout.preferredWidth: full.wideMode ? 48 : 22
                        Layout.fillHeight: true
                        color: full.theme.bLav
                    }

                    Rectangle {
                        Layout.preferredWidth: 20
                        Layout.fillHeight: true
                        topRightRadius: 10
                        bottomRightRadius: 10
                        color: full.theme.bMist
                    }
                }

                // Alert or Error Banner
                Rectangle {
                    visible: rootItem.lastError.length > 0 || full.theme.alertLevel !== "nominal"
                    Layout.fillWidth: true
                    Layout.fillHeight: false
                    Layout.preferredHeight: bannerText.implicitHeight + 10
                    Layout.maximumHeight: bannerText.implicitHeight + 12
                    topLeftRadius: 14
                    bottomLeftRadius: 14
                    color: rootItem.lastError.length > 0 && !full.stationData
                        ? full.theme.steelDeep
                        : (full.theme.alertLevel === "nominal" ? full.theme.steelDeep : full.theme.alertBg)

                    Text {
                        id: bannerText
                        anchors.fill: parent
                        anchors.leftMargin: 14
                        anchors.rightMargin: 10
                        verticalAlignment: Text.AlignVCenter
                        wrapMode: Text.WordWrap
                        text: rootItem.lastError.length > 0
                            ? ("TELEMETRY WARNING • " + rootItem.lastError.toUpperCase())
                            : rootItem.conditionInfo.banner
                        color: (rootItem.lastError.length > 0 && full.theme.alertLevel === "nominal")
                            ? full.theme.text
                            : "#000000"
                        font.family: full.theme.fontFamily
                        font.pixelSize: 13
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                    }
                }

                // Scrollable telemetry viewport
                Flickable {
                    id: flick
                    Layout.fillWidth: true
                    Layout.fillHeight: true
                    Layout.minimumHeight: 120
                    contentWidth: width
                    contentHeight: contentCol.implicitHeight
                    clip: true
                    boundsBehavior: Flickable.StopAtBounds

                    ColumnLayout {
                        id: contentCol
                        width: flick.width
                        spacing: 12

                        // Console Header
                        RowLayout {
                            Layout.fillWidth: true
                            Layout.fillHeight: false
                            Layout.topMargin: 4
                            spacing: 10

                            ColumnLayout {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                spacing: 2

                                Text {
                                    text: "ATMOSPHERIC SENSOR ARRAY"
                                    color: full.theme.mist
                                    font.family: full.theme.fontFamily
                                    font.pixelSize: 11
                                    font.letterSpacing: 2.0
                                }

                                Text {
                                    Layout.fillWidth: true
                                    text: full.station.title ? String(full.station.title).toUpperCase() : "CONNECTING..."
                                    color: full.theme.accent
                                    font.family: full.theme.fontFamily
                                    font.pixelSize: full.width < 400 ? 24 : 30
                                    font.weight: Font.DemiBold
                                    font.letterSpacing: 1.0
                                    elide: Text.ElideRight
                                }
                            }

                            ColumnLayout {
                                Layout.fillHeight: false
                                Layout.alignment: Qt.AlignRight | Qt.AlignVCenter
                                spacing: 4

                                // Sensor status dots
                                Rectangle {
                                    visible: full.sensorDots.length > 0
                                    Layout.alignment: Qt.AlignRight
                                    implicitWidth: dotsRow.implicitWidth + 14
                                    implicitHeight: 16
                                    color: Qt.rgba(full.theme.charcoal.r, full.theme.charcoal.g, full.theme.charcoal.b, Math.max(0.65, full.bgAlpha))

                                    Row {
                                        id: dotsRow
                                        anchors.centerIn: parent
                                        spacing: 3
                                        Repeater {
                                            model: full.sensorDots
                                            Row {
                                                required property bool modelData
                                                required property int index
                                                spacing: 3
                                                Rectangle {
                                                    width: 5
                                                    height: 5
                                                    radius: 2.5
                                                    anchors.verticalCenter: parent.verticalCenter
                                                    color: modelData ? full.theme.text : full.theme.slate
                                                }
                                                Item {
                                                    visible: index % 4 === 3 && index < full.sensorDots.length - 1
                                                    width: 4
                                                    height: 5
                                                }
                                            }
                                        }
                                    }
                                }

                                Text {
                                    Layout.alignment: Qt.AlignRight
                                    text: full.updated.time
                                        ? ("DATA " + full.updated.time + (full.updated.date ? " • " + full.updated.date : ""))
                                        : "AWAITING TELEMETRY"
                                    color: full.theme.mist
                                    font.family: full.theme.fontFamily
                                    font.pixelSize: 12
                                    font.letterSpacing: 1.2
                                }
                            }
                        }

                        // Primary 2x2 Readings Grid
                        GridLayout {
                            Layout.fillWidth: true
                            Layout.fillHeight: false
                            columns: contentCol.width < 340 ? 1 : 2
                            columnSpacing: 16
                            rowSpacing: 12
                            visible: full.prim !== null

                            // 1. Outside Temp
                            ReadingCard {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                theme: full.theme
                                capColor: full.theme.bPeach
                                labelText: full.prim ? full.prim.outTemp.label : "OUTSIDE TEMP"
                                valueText: full.prim ? full.prim.outTemp.formatted : "–"
                                unitText: full.prim ? full.prim.outTemp.unit : ""
                                scaleKind: "temp"
                                scaleUnit: full.prim ? full.prim.outTemp.unitType : "degree_F"
                                rawVal: full.prim ? full.prim.outTemp.value : null
                                rawLo: full.prim ? full.prim.outTemp.lo : null
                                rawHi: full.prim ? full.prim.outTemp.hi : null
                                leftMeta: full.prim && full.prim.outTemp.loFormatted
                                    ? ("LO " + full.prim.outTemp.loFormatted + (full.prim.outTemp.loTime ? " · " + full.prim.outTemp.loTime : ""))
                                    : ""
                                rightMeta: full.prim && full.prim.outTemp.hiFormatted
                                    ? ("HI " + full.prim.outTemp.hiFormatted + (full.prim.outTemp.hiTime ? " · " + full.prim.outTemp.hiTime : ""))
                                    : ""
                            }

                            // 2. Humidity
                            ReadingCard {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                theme: full.theme
                                capColor: full.theme.bMist
                                labelText: full.prim ? full.prim.outHumidity.label : "HUMIDITY"
                                valueText: full.prim ? full.prim.outHumidity.formatted : "–"
                                unitText: full.prim ? full.prim.outHumidity.unit : "%"
                                scaleKind: "pct"
                                scaleUnit: "percent"
                                rawVal: full.prim ? full.prim.outHumidity.value : null
                                rawLo: full.prim ? full.prim.outHumidity.lo : null
                                rawHi: full.prim ? full.prim.outHumidity.hi : null
                                leftMeta: full.prim && full.prim.outHumidity.loFormatted
                                    ? ("LO " + full.prim.outHumidity.loFormatted + (full.prim.outHumidity.loTime ? " · " + full.prim.outHumidity.loTime : ""))
                                    : ""
                                rightMeta: full.prim && full.prim.outHumidity.hiFormatted
                                    ? ("HI " + full.prim.outHumidity.hiFormatted + (full.prim.outHumidity.hiTime ? " · " + full.prim.outHumidity.hiTime : ""))
                                    : ""
                            }

                            // 3. Wind
                            ReadingCard {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                theme: full.theme
                                capColor: full.theme.bDark
                                labelColor: full.theme.bDarkText
                                labelText: full.prim ? full.prim.windSpeed.label : "WIND"
                                valueText: full.prim ? full.prim.windSpeed.formatted : "–"
                                unitText: full.prim
                                    ? (full.prim.windSpeed.unit + (full.prim.windSpeed.dir ? " " + full.prim.windSpeed.dir : "")).trim()
                                    : ""
                                scaleKind: "speed"
                                scaleUnit: full.prim ? full.prim.windSpeed.unitType : "mile_per_hour"
                                rawVal: full.prim ? full.prim.windSpeed.value : null
                                rawLo: 0
                                rawHi: full.prim ? full.prim.windSpeed.gust : null
                                leftMeta: full.prim && full.prim.windSpeed.avg
                                    ? ("AVG " + String(full.prim.windSpeed.avg).toUpperCase())
                                    : ""
                                rightMeta: full.prim && full.prim.windSpeed.gustFormatted
                                    ? ("GUST " + full.prim.windSpeed.gustFormatted + (full.prim.windSpeed.gustTime ? " · " + full.prim.windSpeed.gustTime : ""))
                                    : ""
                            }

                            // 4. Rain Today
                            ReadingCard {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                theme: full.theme
                                capColor: full.theme.bCoral
                                labelText: full.prim ? full.prim.rain.label : "RAIN TODAY"
                                valueText: full.prim ? full.prim.rain.formatted : "–"
                                unitText: full.prim ? full.prim.rain.unit : ""
                                scaleKind: "rain"
                                scaleUnit: full.prim ? full.prim.rain.unitType : "inch"
                                rawVal: full.prim ? full.prim.rain.value : null
                                rawLo: null
                                rawHi: null
                                leftMeta: full.prim && full.prim.rain.rate
                                    ? ("RATE " + String(full.prim.rain.rate).toUpperCase())
                                    : ""
                                rightMeta: full.prim && full.prim.rain.maxRateFormatted
                                    ? ("MAX " + full.prim.rain.maxRateFormatted)
                                    : ""
                            }
                        }

                        // Secondary Sensors Section
                        ColumnLayout {
                            Layout.fillWidth: true
                            Layout.fillHeight: false
                            spacing: 8
                            visible: Plasmoid.configuration.showSecondary && full.secondary.length > 0

                            SectionBar {
                                Layout.fillWidth: true
                                theme: full.theme
                                capColor: full.theme.bDark
                                labelColor: full.theme.bDarkText
                                title: "ADDITIONAL SENSORS"
                            }

                            GridLayout {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                columns: contentCol.width >= 440 ? 2 : 1
                                columnSpacing: 16
                                rowSpacing: 6

                                Repeater {
                                    model: full.secondary
                                    RowLayout {
                                        required property var modelData
                                        required property int index
                                        Layout.fillWidth: true
                                        Layout.fillHeight: false
                                        Layout.minimumHeight: 26
                                        Layout.preferredHeight: 26
                                        Layout.maximumHeight: 26
                                        spacing: 0

                                        Rectangle {
                                            Layout.preferredWidth: 102
                                            Layout.preferredHeight: 26
                                            color: modelData.highlight
                                                ? full.theme.bPeach
                                                : full.secColors[index % full.secColors.length]

                                            Rectangle {
                                                x: 4; y: 4; width: 3; height: 3
                                                color: modelData.highlight
                                                    ? "#000000"
                                                    : full.secTextColors[index % full.secTextColors.length]
                                            }
                                            Text {
                                                anchors.right: parent.right
                                                anchors.bottom: parent.bottom
                                                anchors.rightMargin: 7
                                                anchors.bottomMargin: 3
                                                width: 88
                                                horizontalAlignment: Text.AlignRight
                                                elide: Text.ElideRight
                                                text: String(modelData.label || "").toUpperCase()
                                                color: modelData.highlight
                                                    ? "#000000"
                                                    : full.secTextColors[index % full.secTextColors.length]
                                                font.family: full.theme.fontFamily
                                                font.pixelSize: 11
                                                font.weight: Font.DemiBold
                                                font.letterSpacing: 0.9
                                            }
                                        }

                                        Rectangle {
                                            Layout.fillWidth: true
                                            Layout.minimumWidth: 10
                                            Layout.preferredHeight: 2
                                            color: modelData.highlight ? full.theme.coral : full.theme.wire
                                        }

                                        Text {
                                            Layout.leftMargin: 8
                                            text: (modelData.formatted || "–") + (modelData.unit ? " " + modelData.unit : "")
                                            color: full.theme.text
                                            font.family: full.theme.fontFamily
                                            font.pixelSize: 19
                                            font.weight: Font.DemiBold
                                        }

                                        Text {
                                            Layout.leftMargin: 8
                                            visible: (modelData.minFormatted || modelData.maxFormatted) ? true : false
                                            text: modelData.minFormatted && modelData.maxFormatted
                                                ? (modelData.minFormatted + " – " + modelData.maxFormatted)
                                                : String(modelData.maxFormatted || "").toUpperCase()
                                            color: full.theme.dim
                                            font.family: full.theme.fontFamily
                                            font.pixelSize: 11
                                            font.letterSpacing: 0.6
                                        }
                                    }
                                }
                            }
                        }

                        // Forecast Section
                        ColumnLayout {
                            Layout.fillWidth: true
                            Layout.fillHeight: false
                            spacing: 8
                            visible: Plasmoid.configuration.showForecast && rootItem.forecastList.length > 0

                            SectionBar {
                                Layout.fillWidth: true
                                theme: full.theme
                                capColor: full.theme.bPeach
                                labelColor: "#000000"
                                title: "LONG-RANGE PROJECTION"
                                showEndCap: true
                            }

                            GridLayout {
                                Layout.fillWidth: true
                                Layout.fillHeight: false
                                columns: contentCol.width >= 430 ? Math.min(3, rootItem.forecastList.length) : 1
                                columnSpacing: 8
                                rowSpacing: 8

                                Repeater {
                                    model: rootItem.forecastList.slice(0, 3)
                                    RowLayout {
                                        required property var modelData
                                        required property int index
                                        Layout.fillWidth: true
                                        Layout.fillHeight: false
                                        Layout.minimumHeight: 64
                                        Layout.preferredHeight: 68
                                        Layout.maximumHeight: 82
                                        spacing: 4

                                        Rectangle {
                                            Layout.preferredWidth: 42
                                            Layout.fillHeight: true
                                            topLeftRadius: 14
                                            bottomLeftRadius: 14
                                            color: full.fcColors[index % full.fcColors.length]

                                            Text {
                                                anchors.horizontalCenter: parent.horizontalCenter
                                                anchors.bottom: parent.bottom
                                                anchors.bottomMargin: 6
                                                text: modelData.name
                                                color: "#000000"
                                                font.family: full.theme.fontFamily
                                                font.pixelSize: 13
                                                font.weight: Font.DemiBold
                                                font.letterSpacing: 0.9
                                            }
                                        }

                                        Rectangle {
                                            Layout.fillWidth: true
                                            Layout.fillHeight: true
                                            color: Qt.rgba(full.theme.panel.r, full.theme.panel.g, full.theme.panel.b, Math.max(0.55, full.bgAlpha))

                                            ColumnLayout {
                                                anchors.fill: parent
                                                anchors.margins: 7
                                                spacing: 2

                                                Text {
                                                    Layout.fillWidth: true
                                                    text: String(modelData.sky || "").toUpperCase()
                                                    color: full.theme.sky
                                                    font.family: full.theme.fontFamily
                                                    font.pixelSize: 11
                                                    font.letterSpacing: 0.9
                                                    elide: Text.ElideRight
                                                }

                                                Text {
                                                    text: Math.round(modelData.lo) + "° / " + Math.round(modelData.hi) + "°"
                                                    color: full.theme.text
                                                    font.family: full.theme.fontFamily
                                                    font.pixelSize: 19
                                                    font.weight: Font.DemiBold
                                                }

                                                Text {
                                                    Layout.fillWidth: true
                                                    text: "POP " + Math.round(modelData.pop || 0) + "% • W " + Math.round(modelData.wind || 0) + " (" + Math.round(modelData.gust || 0) + ")"
                                                    color: full.theme.dim
                                                    font.family: full.theme.fontFamily
                                                    font.pixelSize: 10
                                                    font.letterSpacing: 0.5
                                                    elide: Text.ElideRight
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom LCARS Bar
                RowLayout {
                    Layout.fillWidth: true
                    Layout.fillHeight: false
                    Layout.minimumHeight: 20
                    Layout.preferredHeight: 20
                    Layout.maximumHeight: 20
                    spacing: full.gap

                    Rectangle {
                        Layout.fillWidth: true
                        Layout.fillHeight: true
                        color: full.theme.rail

                        Text {
                            anchors.verticalCenter: parent.verticalCenter
                            anchors.left: parent.left
                            anchors.leftMargin: 10
                            anchors.right: parent.right
                            anchors.rightMargin: 8
                            elide: Text.ElideRight
                            text: {
                                var parts = [];
                                if (full.updated.sunrise && full.updated.sunset) {
                                    parts.push("RISE " + full.updated.sunrise + " • SET " + full.updated.sunset);
                                }
                                if (rootItem.lastSyncedText) {
                                    parts.push("SYNC " + rootItem.lastSyncedText);
                                }
                                return parts.join(" • ") || "WEEWX-LCARS TELEMETRY";
                            }
                            color: full.theme.railText
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.letterSpacing: 1.0
                        }
                    }

                    Rectangle {
                        Layout.preferredWidth: 54
                        Layout.fillHeight: true
                        color: full.theme.bLav

                        Text {
                            anchors.centerIn: parent
                            text: rootItem.dataSourceLabel.toUpperCase()
                            color: "#000000"
                            font.family: full.theme.fontFamily
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            font.letterSpacing: 1.0
                        }
                    }

                    Rectangle {
                        Layout.preferredWidth: 20
                        Layout.fillHeight: true
                        topRightRadius: 10
                        bottomRightRadius: 10
                        color: full.theme.bMist
                    }
                }
            }
        }
    }

    // Inline reusable section header bar
    component SectionBar: RowLayout {
        property var theme
        property color capColor
        property color labelColor: "#000000"
        property string title
        property bool showEndCap: false

        Layout.fillHeight: false
        Layout.minimumHeight: 18
        Layout.preferredHeight: 18
        Layout.maximumHeight: 18
        spacing: 4

        Rectangle {
            Layout.preferredWidth: 18
            Layout.preferredHeight: 18
            topLeftRadius: 9
            bottomLeftRadius: 9
            color: capColor
        }
        Rectangle {
            Layout.preferredHeight: 18
            Layout.preferredWidth: secLbl.implicitWidth + 16
            color: capColor
            Text {
                id: secLbl
                anchors.centerIn: parent
                text: title
                color: labelColor
                font.family: theme.fontFamily
                font.pixelSize: 11
                font.weight: Font.DemiBold
                font.letterSpacing: 1.2
            }
        }
        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 18
            color: theme.frame
        }
        Rectangle {
            visible: showEndCap
            Layout.preferredWidth: 18
            Layout.preferredHeight: 18
            topRightRadius: 9
            bottomRightRadius: 9
            color: theme.frame
        }
    }

    // Inline reusable primary reading card
    component ReadingCard: ColumnLayout {
        property var theme
        property color capColor
        property color labelColor: "#000000"
        property string labelText
        property string valueText
        property string unitText
        property string scaleKind
        property string scaleUnit
        property var rawVal
        property var rawLo
        property var rawHi
        property string leftMeta
        property string rightMeta

        spacing: 4

        RowLayout {
            Layout.fillWidth: true
            Layout.fillHeight: false
            Layout.minimumHeight: 20
            Layout.preferredHeight: 20
            Layout.maximumHeight: 20
            spacing: 4

            Rectangle {
                Layout.preferredWidth: 20
                Layout.fillHeight: true
                topLeftRadius: 10
                bottomLeftRadius: 10
                color: capColor
            }
            Rectangle {
                Layout.fillWidth: true
                Layout.fillHeight: true
                color: capColor
                Text {
                    anchors.verticalCenter: parent.verticalCenter
                    anchors.left: parent.left
                    anchors.leftMargin: 8
                    text: String(labelText || "").toUpperCase()
                    color: labelColor
                    font.family: theme.fontFamily
                    font.pixelSize: 12
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.2
                    elide: Text.ElideRight
                    width: parent.width - 14
                }
            }
        }

        Row {
            Layout.fillWidth: true
            spacing: 5
            Text {
                id: valLbl
                text: valueText
                color: theme.text
                font.family: theme.fontFamily
                font.pixelSize: 34
                font.weight: Font.DemiBold
                lineHeight: 0.95
            }
            Text {
                anchors.baseline: valLbl.baseline
                text: unitText
                color: theme.mist
                font.family: theme.fontFamily
                font.pixelSize: 14
                font.letterSpacing: 0.6
            }
        }

        LcarsGauge {
            Layout.fillWidth: true
            Layout.fillHeight: false
            Layout.minimumHeight: 26
            Layout.preferredHeight: 26
            Layout.maximumHeight: 26
            kind: scaleKind
            unitType: scaleUnit
            value: rawVal
            lo: rawLo
            hi: rawHi
            fillColor: theme.gaugeFill
            bandColor: theme.coral
            tickColor: theme.slate
            trackColor: theme.charcoal
            knobColor: theme.text
        }

        RowLayout {
            Layout.fillWidth: true
            Layout.fillHeight: false
            spacing: 6
            Text {
                text: leftMeta
                color: theme.dim
                font.family: theme.fontFamily
                font.pixelSize: 11
                font.letterSpacing: 0.6
                elide: Text.ElideRight
                Layout.fillWidth: true
            }
            Text {
                text: rightMeta
                color: theme.dim
                font.family: theme.fontFamily
                font.pixelSize: 11
                font.letterSpacing: 0.6
                horizontalAlignment: Text.AlignRight
            }
        }
    }
}
