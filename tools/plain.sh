#!/bin/bash
# plain.sh <name>: the app as a phone runs it, installed anew and with no test attached: typing switched on while the app
# is open, the "Try it" screen, a line typed with its keyword, and a picture of what stands there.
P=co.slashtype.android; X=$(adb shell wm size | grep -o '[0-9]*x' | tr -d x)
adb shell settings delete secure enabled_accessibility_services; adb uninstall $P; adb install out/app-debug.apk
adb shell run-as $P mkdir -p no_backup; adb shell run-as $P touch no_backup/agreed
adb shell am start -W -n $P/.MainActivity; sleep 5
adb shell settings put secure enabled_accessibility_services $P/$P.TypeService; adb shell settings put secure accessibility_enabled 1; sleep 4
adb shell dumpsys accessibility | grep -E 'ound services:|rashed services:' | cut -c1-120
adb shell input keyevent HOME; sleep 1; adb shell am start -W -n $P/.MainActivity; sleep 3
adb exec-out screencap -p > "$1-home.png"
adb shell input tap $((X * 84 / 100)) $((X * 345 / 1000)); sleep 5
adb shell input text 'ok%s/late%sbye%s/'; sleep 4
adb exec-out screencap -p > "$1.png"
adb logcat -d -s TYPED:D AndroidRuntime:E | cut -c1-240 | tail -40
