#!/bin/sh
# clean.sh: see what's on an Android or Google TV, and switch off what you don't want. Nothing is ever uninstalled.
#
#   sh clean.sh scan   TV              what's on it, what's bloatware, what slows it down. Changes nothing.
#   sh clean.sh backup TV              saves its app lists, home screen and settings. Changes nothing on the TV.
#   sh clean.sh off    TV app [app..]  switches these off (6 at most), checks Home, and turns them back on if it broke.
#   sh clean.sh undo   TV [app..]      turns these back on; without a name: everything this tool switched off.
#   sh clean.sh check  TV              Home opens, nothing crashed, what's off now and wasn't before.
#
# TV is its address, 192.168.1.20 or 192.168.1.20:41234 (Wireless debugging), or an adb serial.
# The backup and the undo list are in clean/backup/<TV>. Keep them.
export MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*'
HERE=$(cd "$(dirname "$0")" && pwd)
[ -n "$ADB" ] || { ADB=adb; command -v adb >/dev/null 2>&1 || ADB=$HERE/../windows/platform-tools/adb.exe; } # where get-adb.bat puts it
LIST=${SUPPA_LIST:-$HERE/apps.tsv}
WAIT=${SUPPA_WAIT:-3}
TAB=$(printf '\t')

die() { echo "$*" >&2; exit 1; }
usage() { sed -n '4,8p' "$0" | sed 's/^# *//'; exit 1; }
CMD=$1; TV=$2
[ -n "$CMD" ] && [ -n "$TV" ] || usage
shift 2
case "$TV" in *.*.*.*:*) ;; *[!0-9.]*) ;; *.*.*.*) TV=$TV:5555 ;; esac
command -v "$ADB" >/dev/null 2>&1 || [ -x "$ADB" ] || die "adb is missing: get Google's platform-tools first (Windows: windows/get-adb.bat, Mac: brew install --cask android-platform-tools)."
case "$TV" in *:*) "$ADB" connect "$TV" >/dev/null 2>&1 ;; esac
[ "$("$ADB" -s "$TV" get-state 2>/dev/null | tr -d '\r')" = device ] || die "Can't reach $TV. Is it on, on this network, with debugging on and this computer allowed?"

tv() { "$ADB" -s "$TV" shell "$@" </dev/null 2>/dev/null | tr -d '\r'; }
DIR=${SUPPA_BACKUP:-$HERE/backup}/$(printf %s "${TV%%:*}" | tr -c 'A-Za-z0-9._-' _)
OFF=$DIR/switched-off.txt

lists() { # the TV's own answers, read once
  T=$(mktemp -d) || die "No room for a temporary folder."
  trap 'rm -rf "$T"' EXIT
  tv pm list packages | sed -n 's/^package://p' | sort -u > "$T/all"
  tv pm list packages -d | sed -n 's/^package://p' | sort -u > "$T/off"
  tv pm list packages -3 | sed -n 's/^package://p' | sort -u > "$T/mine"
  tv dumpsys package > "$T/dump"
  grep -q . "$T/all" && grep -q 'Package \[' "$T/dump" || die "Lost the TV while reading its apps. Nothing was changed. Run it again."
  # what must stay on, whatever its name is: found on this TV, not guessed
  { home | sed 's#/.*##'
    homes
    tv settings get secure default_input_method | sed 's#/.*##'
    tv settings get secure enabled_accessibility_services | tr ':' '\n' | sed 's#/.*##'
    # everything that plays HDMI or the aerial
    tv "cmd package query-services --brief -a android.media.tv.TvInputService" | sed -n 's#^ *\([A-Za-z0-9_.]*\)/.*#\1#p'
    # apps Android keeps running: switching those off doesn't last
    awk '/^ *Package \[/ { n=$0; sub(/.*Package \[/,"",n); sub(/\].*/,"",n) } /flags=\[.* PERSISTENT / && n!="" { print n }' "$T/dump"
  } | grep -E '^[A-Za-z0-9_]+(\.[A-Za-z0-9_]+)+$' | sort -u > "$T/needed"
}

# every app that can be the home screen: the way back too
homes() { tv "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME" | sed -n 's#^ *\([A-Za-z0-9_.]*\)/.*#\1#p'; }
home() { tv "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME" | grep / | tail -1 | tr -d ' '; }

front() { tv dumpsys window | sed -n 's/.*mCurrentFocus=.* \([A-Za-z0-9_.]*\/[A-Za-z0-9_.$]*\).*/\1/p' | tail -1; }

# package names in; out: verdict, package, name, why, on or off, MB in use
classify() {
  touch "$T/pss"
  awk -F"$TAB" -v OFS="$TAB" '
    FILENAME==ARGV[1] { if ($0 !~ /^#/ && NF>=4) { if ($1 ~ /\*$/) { q=substr($1,1,length($1)-1); pre[q]=$2 FS $3 FS $4 } else one[$1]=$2 FS $3 FS $4 } next }
    FILENAME==ARGV[2] { needed[$1]; next }
    FILENAME==ARGV[3] { mine[$1]; next }
    FILENAME==ARGV[4] { off[$1]; next }
    FILENAME==ARGV[5] { mb[$1]=$2; next }
    { p=$1; a=""; best=0
      if (p in one) a=one[p]; else for (q in pre) if (index(p,q)==1 && length(q)>best) { best=length(q); a=pre[q] }
      split(a, f, FS); name=(a=="" ? p : f[2]); v=(a=="" ? "unknown" : f[1]); why=(a=="" ? "nothing known about it: leave it on unless you know it" : f[3])
      if (p in needed) { v="never"; why="this TV uses it for its home screen, inputs, keyboard or the system itself" }
      else if (v=="unknown" && p in mine) { v="yours"; why="somebody installed it: only you know if you use it" }
      print v, p, name, why, (p in off ? "off" : "on"), mb[p]+0 }' "$LIST" "$T/needed" "$T/mine" "$T/off" "$T/pss" -
}
verdict() { echo "$1" | classify; } # one app

group() { # the apps with one verdict that are on, the hungriest first
  awk -F"$TAB" -v v="$1" '$1==v && $5=="on"' "$T/table" | sort -t"$TAB" -k6,6nr -k3,3 |
    awk -F"$TAB" '{ printf "  %-34s %6s  %s\n      %s\n", substr($3,1,34), ($6>0 ? $6 " MB" : ""), $2, $4 }'
}

scan() {
  lists
  tv dumpsys meminfo > "$T/mem"
  # memory by app, all of its processes together
  awk '/Total PSS by process/ {on=1; next} /Total PSS by OOM/ {on=0}
       on && /K: / { k=$1; gsub(/[,K:]/,"",k); p=$2; sub(/:.*/,"",p); m[p]+=k } END { for (p in m) printf "%s\t%d\n", p, m[p]/1024 }' "$T/mem" > "$T/pss"
  classify < "$T/all" > "$T/table"

  echo "THE TV"
  echo "  $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"
  echo "  Home screen: $(home)"
  echo
  echo "WHAT SLOWS IT DOWN"
  tv cat /proc/meminfo | awk '/MemTotal/ {t=$2} /MemAvailable/ {a=$2} END { if (t) { p=int(100*a/t); printf "  Memory: %.1f GB, %d%% free. %s\n", t/1048576, p, (p<20 ? "Tight: apps get closed and start again slowly." : "Fine.") } }'
  tv df -k /data | awk 'NR>1 && $2>0 { p=int(100*$4/$2); printf "  Storage: %.1f GB free of %.1f GB. %s\n", $4/1048576, $2/1048576, (p<15 ? "Nearly full: remove apps you installed and never use." : "Fine."); exit }'
  awk -F"$TAB" '$1=="off" && $5=="on" {n++; m+=$6} END { printf "  Bloatware that is on: %d apps, using %d MB right now.\n", n, m }' "$T/table"
  a=$(tv settings get global window_animation_scale); case "$a" in null|'') a=1.0 ;; esac
  echo "  Animations: ${a}x. Android's own setting in Developer options; 0.5x feels quicker."
  echo "  Using the most memory:"
  sort -t"$TAB" -k6,6nr "$T/table" | awk -F"$TAB" '$6>0 && ++i<=6 { printf "    %5d MB  %s\n", $6, $3 }'
  echo
  echo "BLOATWARE, safe to switch off"; group off
  echo
  echo "ONLY IF YOU DON'T USE IT: ask first"; group ask
  echo
  echo "INSTALLED BY SOMEBODY: only they know if they use it"
  awk -F"$TAB" '$1=="yours" && $5=="on"' "$T/table" | sort -t"$TAB" -k6,6nr -k2,2 | awk -F"$TAB" '{ printf "  %-41s %s\n", $2, ($6>0 ? $6 " MB" : "") }'
  echo
  echo "NOT KNOWN: left alone"
  awk -F"$TAB" -v all="$1" '$1=="unknown" && $5=="on" { if (all=="all" || $6>=10) printf "  %-41s %s\n", $2, ($6>0 ? $6 " MB" : ""); else n++ } END { if (n) printf "  and %d small ones (to see them: scan TV all)\n", n }' "$T/table"
  echo
  awk -F"$TAB" '$5=="off" {n++} $1=="never" {k++} END { printf "%d apps the TV needs are never touched. %d are off already.\n", k, n }' "$T/table"
}

backup() {
  mkdir -p "$DIR" || die "Can't write to $DIR."
  if [ -s "$DIR/apps-off.txt.ok" ]; then echo "The first backup is kept: $DIR"; return; fi
  tv pm list packages | sort > "$DIR/apps-all.txt"
  tv pm list packages -d | sort > "$DIR/apps-off.txt"
  tv pm list packages -e | sort > "$DIR/apps-on.txt"
  home > "$DIR/home.txt"
  for s in system secure global; do tv settings list $s > "$DIR/settings-$s.txt"; done
  tv getprop > "$DIR/device.txt"
  grep -q '^package:' "$DIR/apps-all.txt" && grep -q / "$DIR/home.txt" || die "The backup isn't complete, so nothing will be changed. Run it again."
  date > "$DIR/apps-off.txt.ok"
  echo "Saved: $DIR"
}

# where the Home button lands. Not what Android calls the home screen: some home screens take the button another way
land() { tv input keyevent KEYCODE_WAKEUP; tv input keyevent KEYCODE_HOME; sleep "$WAIT"; front | sed 's#/.*##'; }
works() { [ "$(land)" = "$1" ] || { sleep "$WAIT"; [ "$(land)" = "$1" ]; }; }

on() { tv pm enable "$1" >/dev/null; ! tv pm list packages -d | grep -qxF "package:$1"; }

switch_off() {
  [ $# -gt 0 ] || die "Which apps? Give their package names, 6 at most."
  [ $# -le 6 ] || die "6 at a time at most: with a small group you can tell which one it was."
  for p in "$@"; do case "$p" in *[!A-Za-z0-9._]*|'') die "Not a package name: $p" ;; esac; done
  lists
  [ -s "$DIR/apps-off.txt.ok" ] || die "Back up first: sh clean.sh backup $TV"
  for p in "$@"; do
    grep -qxF "$p" "$T/all" || die "$p isn't on this TV. Nothing was changed."
    case "$(verdict "$p")" in never*) die "$p stays on: $(verdict "$p" | cut -f4). Nothing was changed." ;; esac
  done
  # Android forgets a Wi-Fi network when the app that saved it goes: the TV would drop off the network
  wifi=$(tv dumpsys wifi | grep -o 'cname=[^ ]*' | sed 's/^cname=//' | sort -u)
  for p in "$@"; do printf '%s\n' "$wifi" | grep -qxF "$p" && die "$p saved this TV's Wi-Fi network: switching it off would disconnect the TV. Nothing was changed."; done
  was=$(land)
  homes | grep -qxF "${was:-none}" || die "The Home button doesn't open a home screen even now (in front: ${was:-nothing}). Sort that out first. Nothing was changed."
  tv logcat -b crash -c
  # if this computer drops out halfway, the TV turns the group back on by itself after two minutes
  new=; for p in "$@"; do grep -qxF "$p" "$T/off" || new="$new $p"; done
  guard=$(tv "nohup sh -c 'sleep 120; for p in$new; do pm enable \$p; done' >/dev/null 2>&1 & echo \$!" | grep -E '^[0-9]+$' | tail -1)
  [ -n "$guard" ] || die "The TV can't keep its own way back, so nothing was changed."
  done_=
  for p in "$@"; do
    grep -qxF "$p" "$T/off" && { echo "  already off  $p"; continue; }
    tv pm disable-user --user 0 "$p" >/dev/null
    if tv pm list packages -d | grep -qxF "package:$p"; then done_="$done_ $p"; echo "$p" >> "$OFF"; echo "  off          $p"; else echo "  this TV refuses to switch off $p"; fi
  done
  [ -n "$done_" ] || { tv kill "$guard"; echo "Nothing changed."; return; }
  if works "$was" && ! tv logcat -b crash -d | grep -qE 'Process: (com.android.systemui|system_server|com.google.android.gms)'; then
    tv kill "$guard"; by_hand
    echo "Home still opens and nothing crashed. Try the remote, sound and inputs before the next group."
  else
    echo "Home or the system didn't come through. Turning this group back on."
    for p in $done_; do on "$p" && forget "$p"; done
    tv kill "$guard"; by_hand
    works "$was" && die "It works again, and these are on as before:$done_"
    die "They're on again:$done_. If Home still doesn't open, pull the TV's plug for ten seconds."
  fi
}

by_hand() { sort -u "$OFF" 2>/dev/null | sed 's/^/adb shell pm enable /' > "$DIR/undo-by-hand.txt"; } # works from any computer with adb
forget() { [ -f "$OFF" ] && { grep -vxF "$1" "$OFF" > "$OFF.new"; mv "$OFF.new" "$OFF"; }; }

undo() {
  [ $# -gt 0 ] || { [ -s "$OFF" ] || { echo "This tool has nothing switched off on $TV."; return; }; set -- $(sort -u "$OFF"); }
  bad=0
  for p in "$@"; do if on "$p"; then forget "$p"; echo "  on   $p"; else bad=1; echo "  still off: $p"; fi; done
  by_hand
  return $bad
}

check() {
  h=$(land); r=0
  if homes | grep -qxF "${h:-none}"; then echo "Home opens $h"; else r=1; echo "Home does NOT open a home screen (in front: ${h:-nothing})"; fi
  c=$(tv logcat -b crash -d | grep -o 'Process: [A-Za-z0-9_.]*' | sort | uniq -c | sort -rn | head -5)
  [ -n "$c" ] && { echo "Crashed lately:"; echo "$c"; } || echo "No crashes."
  if [ -s "$DIR/apps-off.txt" ]; then
    n=$(tv pm list packages -d | sort | grep -vxF -f "$DIR/apps-off.txt" | sed 's/^package:/  /')
    echo "Off now, and on before the cleanup:"; echo "${n:-  none}"
  fi
  if [ -s "$OFF" ]; then
    back=$(tv pm list packages -e | sed 's/^package://' | grep -xF -f "$OFF")
    [ -z "$back" ] || { echo "This TV turned these back on by itself:"; echo "$back" | sed 's/^/  /'; }
  fi
  return $r
}

case "$CMD" in scan) scan "$@" ;; backup) backup ;; off) switch_off "$@" ;; undo) undo "$@" ;; check) check ;; *) usage ;; esac
