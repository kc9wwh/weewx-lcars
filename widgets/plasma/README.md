# LCARS Weather Console (KDE Plasma 6 Widget)

A native KDE Plasma 6 (`Plasma/Applet`) weather telemetry widget styled with the `weewx-lcars` **Titan.DS** palette, designed for Bazzite (KDE Kinoite) and other Plasma 6 desktops.

It installs strictly into `~/.local/share/plasma/plasmoids/` via `kpackagetool6` without modifying any immutable system files.

## Features

- **Panel & Desktop modes**:
  - **Panel pill**: Compact LCARS bar displaying current temperature and wind speed/direction with an alert-colored status cap. Click to open the full LCARS console popup; middle-click to refresh.
  - **Desktop telemetry panel**: Resizable LCARS console with optional left elbow rail (`WX • 01`), primary 2x2 gauges (Outside Temp, Humidity, Wind, Rain Today), secondary sensor rows with coral highlight wire, and 3-day Open-Meteo projection.
- **Immediate compatibility + structured JSON feed**:
  - Fetches `current.json` from your `weewx-lcars` site first.
  - Automatically falls back to parsing `index.html` if your server hasn't been upgraded to a version with `current.json` yet.
- **Live weather condition states**:
  - Evaluates active US National Weather Service (`api.weather.gov`) alerts and Open-Meteo daily forecast thresholds (`amberGust` / `amberPop`) to switch dynamically between **Nominal**, **Condition Amber**, and **Red Alert**.

## Install / Upgrade on Bazzite

```bash
./widgets/plasma/install.sh
```

To add it:
1. Right-click your desktop or panel → **Enter Edit Mode** → **Add Widgets…**
2. Search for **LCARS Weather Console** and add it to your desktop or panel.
3. Right-click the widget → **Configure LCARS Weather Console…** to set your `weewx-lcars` URL (defaults to `https://wx.roskos.me`), refresh interval, and display options.

You can also test it in a standalone window:

```bash
plasmawindowed org.roskos.lcarsweather
```

*(Note: After upgrading an already-loaded widget, restart `plasmashell` or log out and back in for Plasma to reload updated QML files.)*

## Uninstall

```bash
./widgets/plasma/install.sh --uninstall
```
