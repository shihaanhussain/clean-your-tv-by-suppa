#!/bin/sh
# sh clean/test/test.sh: clean.sh against a pretend TV. Nothing real is touched.
HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
export ADB="$HERE/fake-adb.sh" SUPPA_WAIT=0; chmod +x "$ADB"; bad=0
new() { FAKE=$W/$1; SUPPA_BACKUP=$W/$1-backup; export FAKE SUPPA_BACKUP; mkdir -p "$FAKE"; : > "$FAKE/said"
  printf '%s\n' android com.android.systemui com.android.vending com.google.android.gms com.google.android.webview com.google.android.feedback tv.samba.ssm com.google.android.katniss com.netflix.ninja com.my.game com.maker.ads com.maker.core com.maker.inputs com.maker.keys com.maker.home com.sony.dtv.promos com.sony.dtv.demomode com.sony.dtv.sonyselect com.tcl.bi com.tcl.logkit > "$FAKE/all"
  echo com.sony.dtv.demomode > "$FAKE/off"; echo com.maker.home/.Main > "$FAKE/home"; echo com.maker.home/.Main > "$FAKE/front"; }
run() { OUT=$(sh "$HERE/../clean.sh" "$@" 2>&1); RC=$?; }
is() { if eval "$2"; then echo "ok    $1"; else echo "FAIL  $1"; echo "$OUT" | sed 's/^/        /'; bad=1; fi; }
off() { grep -qxF "$1" "$FAKE/off"; }
changed() { grep -qE 'pm (disable|enable|uninstall|clear)|settings put' "$FAKE/said"; }

new scan; run scan 10.0.0.9
is "scan works" '[ $RC = 0 ]'
is "scan changes nothing" '! changed && ! grep -q keyevent "$FAKE/said"'
is "scan says what slows it down" 'echo "$OUT" | grep -q "10% free. Tight" && echo "$OUT" | grep -q "Nearly full"'
is "all of an app's processes count together" 'echo "$OUT" | grep -qE "253 MB +com.maker.ads"'
is "bloatware is listed with its reason, the hungriest first" 'echo "$OUT" | sed -n "/^BLOATWARE/,/^ONLY/p" | sed -n 2p | grep -q "Samba TV.*87 MB.*tv.samba.ssm"'
is "voice search is asked about, not called bloatware" 'echo "$OUT" | sed -n "/^ONLY/,/^INSTALLED/p" | grep -q com.google.android.katniss'
is "somebody's own app is theirs to decide" 'echo "$OUT" | sed -n "/^INSTALLED/,/^NOT/p" | grep -q com.my.game'
is "an unknown app isn't suggested, but a hungry one is shown" 'echo "$OUT" | sed -n "/^NOT KNOWN/,\$p" | grep -q "com.maker.ads.*253 MB"'
is "what's off already isn't suggested again" '! echo "$OUT" | grep -q com.sony.dtv.demomode'
is "the TV's own parts aren't in any list" '! echo "$OUT" | sed -n "/^BLOATWARE/,\$p" | grep -qE "maker.(inputs|keys|home|core)|vending|webview"'

new nobackup; run off 10.0.0.9 tv.samba.ssm
is "nothing goes off without a backup" '[ $RC != 0 ] && ! off tv.samba.ssm && echo "$OUT" | grep -q "Back up first"'

new clean; run backup 10.0.0.9
is "the backup has the apps, the home screen and the settings" '[ $RC = 0 ] && [ -s "$SUPPA_BACKUP/10.0.0.9/apps-all.txt" ] && [ -s "$SUPPA_BACKUP/10.0.0.9/home.txt" ] && [ -s "$SUPPA_BACKUP/10.0.0.9/settings-secure.txt" ] && ! changed'
for p in com.android.systemui com.android.vending com.google.android.gms com.google.android.webview com.maker.home com.maker.inputs com.maker.keys com.maker.core; do run off 10.0.0.9 tv.samba.ssm $p; is "$p stays on, and nothing else in that group goes off" '[ $RC != 0 ] && ! off $p && ! off tv.samba.ssm'; done
run off 10.0.0.9 tv.samba.ssm "x;reboot"; is "a name that isn't a package name is refused" '[ $RC != 0 ] && ! off tv.samba.ssm && ! grep -q reboot "$FAKE/said"'
run off 10.0.0.9 not.on.this.tv; is "an app that isn't there is refused" '[ $RC != 0 ]'
run off 10.0.0.9 tv.samba.ssm com.google.android.feedback com.sony.dtv.promos com.sony.dtv.sonyselect com.tcl.bi com.tcl.logkit com.netflix.ninja; is "seven at once is refused" '[ $RC != 0 ] && ! off tv.samba.ssm'
run off 10.0.0.9 tv.samba.ssm com.google.android.feedback; is "a small group goes off and Home is checked" '[ $RC = 0 ] && off tv.samba.ssm && off com.google.android.feedback && echo "$OUT" | grep -q "Home still opens"'
is "the TV itself would put the group back if the computer dropped out" 'n=$(grep -n "nohup.*pm enable" "$FAKE/said" | cut -d: -f1 | head -1); d=$(grep -n "pm disable-user" "$FAKE/said" | cut -d: -f1 | head -1); k=$(grep -n "^kill 4321" "$FAKE/said" | cut -d: -f1 | head -1); [ -n "$n" ] && [ -n "$k" ] && [ "$n" -lt "$d" ] && [ "$d" -lt "$k" ]'
is "the undo is written down for any computer" 'grep -qx "adb shell pm enable tv.samba.ssm" "$SUPPA_BACKUP/10.0.0.9/undo-by-hand.txt"'
is "nothing is ever uninstalled" '! grep -qE "uninstall|pm clear" "$FAKE/said"'
run backup 10.0.0.9; is "a second backup never replaces the first" 'echo "$OUT" | grep -q "first backup is kept"'
run check 10.0.0.9; is "check lists what the cleanup switched off, not what was off before" '[ $RC = 0 ] && echo "$OUT" | grep -q tv.samba.ssm && ! echo "$OUT" | grep -q demomode'
grep -vxF com.google.android.feedback "$FAKE/off" > "$FAKE/o"; mv "$FAKE/o" "$FAKE/off"; run check 10.0.0.9; is "check tells when the TV turned one back on" 'echo "$OUT" | grep -A2 "back on by itself" | grep -q feedback'
run undo 10.0.0.9; is "undo turns on what this tool switched off, and only that" '[ $RC = 0 ] && ! off tv.samba.ssm && off com.sony.dtv.demomode'

new broken; run backup 10.0.0.9; echo com.tcl.bi > "$FAKE/breaks"; run off 10.0.0.9 com.tcl.bi com.tcl.logkit
is "a group that breaks Home goes back on by itself" '[ $RC != 0 ] && ! off com.tcl.bi && ! off com.tcl.logkit && echo "$OUT" | grep -q "works again"'
new crash; run backup 10.0.0.9; echo com.tcl.bi > "$FAKE/crash"; run off 10.0.0.9 com.tcl.bi
is "a group that crashes the system goes back on by itself" '[ $RC != 0 ] && ! off com.tcl.bi'
new wifi; run backup 10.0.0.9; echo 'ID: 0 cname=com.tcl.bi cuid=1' > "$FAKE/wifi"; run off 10.0.0.9 com.tcl.bi
is "the app that holds the Wi-Fi stays on" '[ $RC != 0 ] && ! off com.tcl.bi && echo "$OUT" | grep -q "Wi-Fi"'
new hook; run backup 10.0.0.9; touch "$FAKE/hook"; echo tv.suppa.home >> "$FAKE/all"; run off 10.0.0.9 com.tcl.bi
is "a home screen that takes the Home button its own way counts" '[ $RC = 0 ] && off com.tcl.bi && echo "$OUT" | grep -q "Home still opens"'
run off 10.0.0.9 com.maker.home; is "the TV's own home screen stays as the way back" '[ $RC != 0 ] && ! off com.maker.home'
run off 10.0.0.9 tv.suppa.home; is "so does the new one" '[ $RC != 0 ] && ! off tv.suppa.home'
new stuck; run backup 10.0.0.9; touch "$FAKE/stuck"; run off 10.0.0.9 com.tcl.bi
is "a Home button that was broken before is said first" '[ $RC != 0 ] && ! off com.tcl.bi && echo "$OUT" | grep -q "even now"'
new refuse; run backup 10.0.0.9; touch "$FAKE/refuse"; run off 10.0.0.9 com.tcl.bi
new noguard; run backup 10.0.0.9; touch "$FAKE/noguard"; run off 10.0.0.9 com.tcl.bi
is "without that guard nothing goes off" '[ $RC != 0 ] && ! off com.tcl.bi'
new refuse2; run backup 10.0.0.9; touch "$FAKE/refuse"; run off 10.0.0.9 com.tcl.bi
is "a TV that refuses is told as it is" 'echo "$OUT" | grep -q "refuses" && ! echo "$OUT" | grep -q "Home still opens"'
new gone; touch "$FAKE/gone"; run scan 10.0.0.9; is "a TV that can't be reached is said plainly" '[ $RC != 0 ] && echo "$OUT" | grep -q "reach"'
[ $bad = 0 ] && echo "all fine"; exit $bad
