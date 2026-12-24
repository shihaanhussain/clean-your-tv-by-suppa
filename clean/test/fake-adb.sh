#!/bin/sh
# A pretend TV for test.sh. Its state is in $FAKE: all, off, home, front, and switches: refuse, breaks, gone, wifi, crash.
[ "$1" = connect ] && exit 0
shift 2 # -s TV
[ -f "$FAKE/gone" ] && exit 1
[ "$1" = get-state ] && { echo device; exit 0; }
[ "$1" = shell ] || exit 1
shift; c="$*"; echo "$c" >> "$FAKE/said"
list() { sed 's/^/package:/' "$1"; }
case "$c" in
  "pm list packages") list "$FAKE/all" ;;
  "pm list packages -d") list "$FAKE/off" ;;
  "pm list packages -e") grep -vxF -f "$FAKE/off" "$FAKE/all" | sed 's/^/package:/' ;;
  "pm list packages -3") echo package:com.my.game ;;
  "dumpsys package") while read -r p; do echo "  Package [$p] (1a2b):"; [ "$p" = com.maker.core ] && echo "    flags=[ SYSTEM PERSISTENT HAS_CODE ]" || echo "    flags=[ SYSTEM HAS_CODE ]"; done < "$FAKE/all" ;;
  "dumpsys meminfo") printf 'Total PSS by process:\n    210,000K: com.maker.ads (pid 1)\n     50,000K: com.maker.ads:push (pid 2)\n     90,000K: tv.samba.ssm (pid 3)\nTotal PSS by OOM adjustment:\n    999,000K: Native\n' ;;
  "dumpsys wifi") echo "Wi-Fi is enabled"; cat "$FAKE/wifi" 2>/dev/null ;;
  "dumpsys window") echo "  mCurrentFocus=Window{12ab u0 $(cat "$FAKE/front")}" ;;
  "cmd package resolve-activity"*) echo "priority=0"; cat "$FAKE/home" ;;
  "cmd package query-activities"*) echo "2 activities found:"; echo "  com.maker.home/.Main"; [ -f "$FAKE/hook" ] && echo "  tv.suppa.home/.HomeActivity" ;;
  "cmd package query-services"*) echo "  com.maker.inputs/.Hdmi" ;;
  "cat /proc/meminfo") printf 'MemTotal:        1900000 kB\nMemAvailable:     200000 kB\n' ;;
  "df -k /data") printf 'Filesystem 1K-blocks Used Available Use%% Mounted on\n/dev/x 8000000 7400000 600000 93%% /data\n' ;;
  "settings get secure default_input_method") echo com.maker.keys/.Ime ;;
  "settings get"*) echo null ;;
  "settings list"*) echo "a=b" ;;
  "getprop ro.product.model") echo "Pretend 1" ;;
  getprop*) echo x ;;
  "input keyevent KEYCODE_HOME") if [ -f "$FAKE/breaks" ] && grep -qxF "$(cat "$FAKE/breaks")" "$FAKE/off"; then echo com.blank/.Nothing > "$FAKE/front"; elif [ -f "$FAKE/hook" ]; then echo tv.suppa.home/.HomeActivity > "$FAKE/front"; elif [ -f "$FAKE/stuck" ]; then echo com.blank/.Nothing > "$FAKE/front"; else cat "$FAKE/home" > "$FAKE/front"; fi ;;
  "logcat -b crash -c") rm -f "$FAKE/crashed" ;;
  "logcat -b crash -d") [ -f "$FAKE/crash" ] && grep -qxF "$(cat "$FAKE/crash")" "$FAKE/off" && echo "E AndroidRuntime: Process: com.android.systemui, PID: 9" ;;
  nohup*) [ -f "$FAKE/noguard" ] || echo 4321 ;;
  "pm disable-user --user 0 "*) p=${c##* }; [ -f "$FAKE/refuse" ] && { echo "SecurityException"; exit 0; }; echo "$p" >> "$FAKE/off" ;;
  "pm enable "*) p=${c##* }; grep -vxF "$p" "$FAKE/off" > "$FAKE/o"; mv "$FAKE/o" "$FAKE/off" ;;
esac
exit 0
