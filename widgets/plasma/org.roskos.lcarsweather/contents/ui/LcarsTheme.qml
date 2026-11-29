import QtQuick

QtObject {
    id: theme

    property string alertLevel: "nominal" // "nominal" | "amber" | "red"

    readonly property bool isRed: alertLevel === "red"
    readonly property bool isAmber: alertLevel === "amber"

    // Titan.DS base tokens (matching skins/LCARS/lcars.css)
    readonly property color bg: "#000000"
    readonly property color frame: "#313749"
    readonly property color slate: "#54596e"
    readonly property color lavender: "#6f748c"
    readonly property color mist: "#98a0b8"
    readonly property color charcoal: "#1f2229"
    readonly property color panel: "#16181d"
    readonly property color navy: "#243b55"
    readonly property color steelDeep: "#2b4e66"
    readonly property color steel: "#3e6f92"
    readonly property color sky: "#78c0e8"
    readonly property color peach: "#f29d7d"
    readonly property color coral: "#ef7257"
    readonly property color red: "#d75331"
    readonly property color rust: "#915e4b"
    readonly property color ember: "#3d2c2e"
    readonly property color text: "#d6d9e4"
    readonly property color dim: "#8a90a6"

    // Role tokens (swapped dynamically by alert state)
    readonly property color rail: isRed ? red : slate
    readonly property color railText: isRed ? "#000000" : text
    readonly property color accent: isRed ? coral : peach
    readonly property color bPeach: isRed ? coral : peach
    readonly property color bCoral: isRed ? red : coral
    readonly property color bLav: isRed ? "#f6c2ae" : lavender
    readonly property color bMist: isRed ? peach : mist
    readonly property color bDark: isRed ? ember : steelDeep
    readonly property color bDarkText: isRed ? "#f6c2ae" : text
    readonly property color bSlate: isRed ? ember : slate
    readonly property color bSky: isRed ? peach : sky
    readonly property color gaugeFill: isRed ? red : steel
    readonly property color wire: isRed ? ember : frame
    readonly property color alertBg: isRed ? red : peach

    readonly property string fontFamily: {
        var fams = Qt.fontFamilies();
        if (fams.indexOf("Antonio") !== -1) {
            return "Antonio";
        }
        if (fams.indexOf("Noto Sans Condensed") !== -1) {
            return "Noto Sans Condensed";
        }
        if (fams.indexOf("Nimbus Sans Narrow") !== -1) {
            return "Nimbus Sans Narrow";
        }
        return Qt.application.font.family;
    }
}
