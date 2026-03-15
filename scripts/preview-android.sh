#!/bin/zsh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
ADB="$SDK_ROOT/platform-tools/adb"
EMULATOR="$SDK_ROOT/emulator/emulator"
GRADLEW="$ROOT_DIR/gradlew"
APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
PACKAGE_NAME="com.wander.returnapp"
ACTIVITY_NAME="com.wander.returnapp.MainActivity"
DEFAULT_AVD="LoveAlbum_API35"
AVD_NAME="${ANDROID_AVD_NAME:-${1:-$DEFAULT_AVD}}"
EMULATOR_LOG="${TMPDIR:-/tmp}/return-android-preview-emulator.log"

require_cmd() {
  local path="$1"
  local label="$2"
  if [[ ! -x "$path" ]]; then
    echo "Missing $label at: $path" >&2
    exit 1
  fi
}

log() {
  echo "$@" >&2
}

require_cmd "$ADB" "adb"
require_cmd "$EMULATOR" "emulator"
require_cmd "$GRADLEW" "gradlew"

if ! "$EMULATOR" -list-avds | grep -Fxq "$AVD_NAME"; then
  echo "AVD not found: $AVD_NAME" >&2
  echo "Available AVDs:" >&2
  "$EMULATOR" -list-avds >&2
  exit 1
fi

device_serial_for_avd() {
  while read -r serial; do
    local avd
    avd="$("$ADB" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | head -n 1)"
    if [[ "$avd" == "$1" ]]; then
      echo "$serial"
      return 0
    fi
  done < <("$ADB" devices | awk 'NR > 1 && $2 == "device" { print $1 }')
  return 1
}

start_emulator_if_needed() {
  local serial
  if serial="$(device_serial_for_avd "$AVD_NAME")"; then
    log "Using running emulator: $serial ($AVD_NAME)"
    echo "$serial"
    return 0
  fi

  log "Starting emulator: $AVD_NAME"
  nohup "$EMULATOR" -avd "$AVD_NAME" -no-snapshot-save >"$EMULATOR_LOG" 2>&1 &

  for _ in {1..120}; do
    sleep 2
    if serial="$(device_serial_for_avd "$AVD_NAME")"; then
      log "Emulator connected: $serial"
      echo "$serial"
      return 0
    fi
  done

  log "Emulator failed to appear within timeout. Log: $EMULATOR_LOG"
  exit 1
}

wait_for_boot() {
  local serial="$1"
  log "Waiting for Android boot to complete on $serial"
  "$ADB" -s "$serial" wait-for-device >/dev/null
  for _ in {1..180}; do
    local boot_completed
    boot_completed="$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
    if [[ "$boot_completed" == "1" ]]; then
      "$ADB" -s "$serial" shell input keyevent 82 >/dev/null 2>&1 || true
      return 0
    fi
    sleep 2
  done

  log "Android boot did not complete within timeout on $serial"
  exit 1
}

build_and_install() {
  local serial="$1"
  log "Building debug APK"
  "$GRADLEW" :app:assembleDebug

  if [[ ! -f "$APK_PATH" ]]; then
    log "APK not found after build: $APK_PATH"
    exit 1
  fi

  log "Installing APK on $serial"
  "$ADB" -s "$serial" install -r "$APK_PATH"
}

launch_app() {
  local serial="$1"
  log "Launching app on $serial"
  "$ADB" -s "$serial" shell am start -n "$PACKAGE_NAME/$ACTIVITY_NAME" >/dev/null
  log "Preview ready on $serial"
}

main() {
  cd "$ROOT_DIR"
  local serial
  serial="$(start_emulator_if_needed)"
  wait_for_boot "$serial"
  build_and_install "$serial"
  launch_app "$serial"
}

main "$@"
