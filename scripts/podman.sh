#!/usr/bin/env bash
# Rootless Podman development & build wrapper for weewx-lcars (WeeWX skin + Android widget).
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
REPO="$PWD"
IMAGE="${LCARS_DEV_IMAGE:-localhost/weewx-lcars-dev:latest}"
GRADLE_VOL="${LCARS_GRADLE_VOL:-weewx-lcars-gradle-cache}"

if ! command -v podman >/dev/null 2>&1; then
  echo "Error: podman is required on PATH." >&2
  exit 1
fi

ensure_image() {
  if ! podman image exists "$IMAGE"; then
    echo "==> Building $IMAGE from Containerfile"
    podman build -t "$IMAGE" -f "$REPO/Containerfile" "$REPO"
  fi
}

run_c() {
  ensure_image
  podman volume inspect "$GRADLE_VOL" >/dev/null 2>&1 || podman volume create "$GRADLE_VOL" >/dev/null
  local tty_flags=()
  if [[ -t 0 && -t 1 && "${1:-}" == "__tty__" ]]; then
    tty_flags=(-it)
    shift
  elif [[ "${1:-}" == "__tty__" ]]; then
    shift
  fi
  podman run --rm "${tty_flags[@]}" \
    --userns=keep-id \
    -v "$REPO:/workspace:Z" \
    -v "$GRADLE_VOL:/cache/gradle" \
    -w /workspace \
    "$IMAGE" "$@"
}

repo_version() {
  python3 -c "import re; print(re.search(r'VERSION = \"([^\"]+)\"', open('install.py').read()).group(1))"
}

usage() {
  cat <<'EOF'
Usage: scripts/podman.sh <command>

Commands:
  build-image               Build (or rebuild) the local Podman dev image
  shell                     Open an interactive bash shell inside the container
  test-skin                 Run scripts/test-render.sh against WeeWX 5 inside the container
  build-skin                Build dist/weewx-lcars-*.zip inside the container
  test-android              Run Android JVM unit tests inside the container
  build-android [variant]   Build Android APK (variant: debug [default] or release) into dist/
  build-all                 Run test-skin, build-skin, test-android, and build-android debug
  exec <cmd...>             Run an arbitrary command inside the container
EOF
}

cmd="${1:-}"
case "$cmd" in
  build-image)
    podman build -t "$IMAGE" -f "$REPO/Containerfile" "$REPO"
    ;;
  shell)
    run_c __tty__ /bin/bash
    ;;
  test-skin)
    run_c env WORK=/tmp/lcars-test scripts/test-render.sh
    ;;
  build-skin)
    run_c scripts/build.sh
    ;;
  test-android)
    run_c gradle -p widgets/android testDebugUnitTest --no-daemon
    ;;
  build-android)
    variant="${2:-debug}"
    ver="$(repo_version)"
    mkdir -p "$REPO/dist"
    case "$variant" in
      debug)
        run_c gradle -p widgets/android assembleDebug -PappVersion="$ver" --no-daemon
        apk_src="$REPO/widgets/android/app/build/outputs/apk/debug/app-debug.apk"
        ;;
      release)
        run_c gradle -p widgets/android assembleRelease -PappVersion="$ver" --no-daemon
        if [[ -f "$REPO/widgets/android/app/build/outputs/apk/release/app-release.apk" ]]; then
          apk_src="$REPO/widgets/android/app/build/outputs/apk/release/app-release.apk"
        else
          apk_src="$REPO/widgets/android/app/build/outputs/apk/release/app-release-unsigned.apk"
        fi
        ;;
      *)
        echo "Unknown variant '$variant' (expected debug or release)" >&2
        exit 1
        ;;
    esac
    cp "$apk_src" "$REPO/dist/weewx-lcars-android-${ver}.apk"
    cp "$apk_src" "$REPO/dist/weewx-lcars-android.apk"
    echo "Built dist/weewx-lcars-android-${ver}.apk and dist/weewx-lcars-android.apk"
    ;;
  build-all)
    "$0" test-skin
    "$0" build-skin
    "$0" test-android
    "$0" build-android debug
    ;;
  exec)
    shift
    if [[ $# -eq 0 ]]; then
      usage >&2
      exit 1
    fi
    run_c "$@"
    ;;
  *)
    usage
    exit 1
    ;;
esac
