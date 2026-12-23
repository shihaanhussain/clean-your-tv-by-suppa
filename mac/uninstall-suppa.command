#!/bin/bash
# Put the original home screen back, then remove SuppA.
"$(dirname "$0")/use-original-home.command" || exit 1
. "$(dirname "$0")/_common.sh"
A uninstall tv.suppa.home && echo "SuppA removed."
