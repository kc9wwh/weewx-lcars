import QtQuick

Item {
    id: root

    property string position: "top" // "top" | "bottom"
    property color fillColor: "#54596e"
    property real railWidth: 88
    property real barHeight: 20
    property real outerRadius: 34
    property real innerRadius: 18
    property string labelText: ""
    property color labelColor: "#d6d9e4"
    property string fontFamily: Qt.application.font.family

    implicitWidth: 130
    implicitHeight: 54

    onPositionChanged: canvas.requestPaint()
    onFillColorChanged: canvas.requestPaint()
    onRailWidthChanged: canvas.requestPaint()
    onBarHeightChanged: canvas.requestPaint()
    onOuterRadiusChanged: canvas.requestPaint()
    onInnerRadiusChanged: canvas.requestPaint()
    onWidthChanged: canvas.requestPaint()
    onHeightChanged: canvas.requestPaint()

    Canvas {
        id: canvas
        anchors.fill: parent
        antialiasing: true

        onPaint: {
            var w = width;
            var h = height;
            var ctx = getContext("2d");
            ctx.reset();
            ctx.clearRect(0, 0, w, h);
            if (w <= 0 || h <= 0) {
                return;
            }

            var rW = Math.min(root.railWidth, w);
            var bH = Math.min(root.barHeight, h);
            var rOut = Math.min(root.outerRadius, w, h);
            var rIn = Math.min(root.innerRadius, Math.max(0, w - rW), Math.max(0, h - bH));

            ctx.fillStyle = root.fillColor;
            ctx.beginPath();

            if (root.position === "bottom") {
                ctx.moveTo(rOut, h);
                ctx.lineTo(w, h);
                ctx.lineTo(w, h - bH);
                ctx.lineTo(rW + rIn, h - bH);
                if (rIn > 0) {
                    ctx.arc(rW + rIn, h - bH - rIn, rIn, Math.PI / 2, Math.PI, false);
                } else {
                    ctx.lineTo(rW, h - bH);
                }
                ctx.lineTo(rW, 0);
                ctx.lineTo(0, 0);
                ctx.lineTo(0, h - rOut);
                if (rOut > 0) {
                    ctx.arc(rOut, h - rOut, rOut, Math.PI, Math.PI / 2, true);
                } else {
                    ctx.lineTo(0, h);
                }
            } else {
                ctx.moveTo(rOut, 0);
                ctx.lineTo(w, 0);
                ctx.lineTo(w, bH);
                ctx.lineTo(rW + rIn, bH);
                if (rIn > 0) {
                    ctx.arc(rW + rIn, bH + rIn, rIn, -Math.PI / 2, -Math.PI, true);
                } else {
                    ctx.lineTo(rW, bH);
                }
                ctx.lineTo(rW, h);
                ctx.lineTo(0, h);
                ctx.lineTo(0, rOut);
                if (rOut > 0) {
                    ctx.arc(rOut, rOut, rOut, Math.PI, 1.5 * Math.PI, false);
                } else {
                    ctx.lineTo(0, 0);
                }
            }

            ctx.closePath();
            ctx.fill();
        }
    }

    Text {
        visible: root.labelText.length > 0
        text: root.labelText
        color: root.labelColor
        font.family: root.fontFamily
        font.pixelSize: 11
        font.weight: Font.DemiBold
        font.letterSpacing: 1.1
        elide: Text.ElideRight
        anchors.left: parent.left
        anchors.leftMargin: 12
        width: Math.max(0, Math.min(root.railWidth, root.width) - 18)
        y: root.position === "bottom"
            ? Math.min(parent.height - implicitHeight - 6, 8)
            : Math.max(6, parent.height - implicitHeight - 6)
    }
}
