import QtQuick
import "../code/weather.js" as Weather

Item {
    id: root

    property string kind: "temp"
    property string unitType: "degree_F"
    property var value: null
    property var lo: null
    property var hi: null

    property color fillColor: "#3e6f92"
    property color bandColor: "#ef7257"
    property color tickColor: "#54596e"
    property color trackColor: "#1f2229"
    property color knobColor: "#d6d9e4"

    readonly property bool hasValue: Weather.toNumber(value) !== null
    readonly property real valFrac: hasValue ? Weather.gaugePercent(kind, unitType, value) / 100.0 : 0
    readonly property real loNum: Weather.toNumber(lo)
    readonly property real hiNum: Weather.toNumber(hi)
    readonly property bool hasRange: lo !== null && hi !== null && Weather.toNumber(lo) !== null && Weather.toNumber(hi) !== null && Number(hi) >= Number(lo)
    readonly property real loFrac: hasRange ? Weather.gaugePercent(kind, unitType, lo) / 100.0 : 0
    readonly property real hiFrac: hasRange ? Weather.gaugePercent(kind, unitType, hi) / 100.0 : 0

    implicitHeight: 26

    // 10-interval scale ticks matching lcars.css .gauge::before
    Item {
        id: trackArea
        anchors.left: parent.left
        anchors.right: parent.right
        anchors.leftMargin: 8
        anchors.rightMargin: 8
        anchors.top: parent.top
        anchors.bottom: parent.bottom

        Repeater {
            model: 11
            Rectangle {
                required property int index
                width: 1.5
                height: 5
                y: 0
                x: Math.round((trackArea.width - width) * (index / 10.0))
                color: root.tickColor
            }
        }

        Rectangle {
            id: track
            anchors.left: parent.left
            anchors.right: parent.right
            y: 9
            height: 7
            color: root.trackColor
        }

        Rectangle {
            id: fillBar
            visible: root.hasValue
            x: 0
            y: track.y
            height: track.height
            width: Math.max(0, trackArea.width * root.valFrac)
            color: root.fillColor
        }

        Rectangle {
            id: rangeBand
            visible: root.hasRange
            x: trackArea.width * root.loFrac
            y: 19
            height: 3
            width: Math.max(3, trackArea.width * (root.hiFrac - root.loFrac))
            color: root.bandColor
        }

        Rectangle {
            id: knob
            visible: root.hasValue
            width: 16
            height: 13
            radius: 7
            y: 6
            x: Math.max(-width / 2, Math.min(trackArea.width - width / 2, trackArea.width * root.valFrac - width / 2))
            color: root.knobColor
            border.width: 2
            border.color: "#000000"
        }
    }
}
