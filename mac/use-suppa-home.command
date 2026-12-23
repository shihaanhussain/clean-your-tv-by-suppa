#!/bin/bash
# Make SuppA the home screen again (preserves any other accessibility services).
set -e
. "$(dirname "$0")/_common.sh"
backup_home_and_a11y
A shell cmd package set-home-activity "$SUPPA_PKG/.HomeActivity" >/dev/null
a11y_enable_suppa
A shell input keyevent KEYCODE_HOME
echo "SuppA is the home screen again."
