#!/bin/bash
# plain.sh <name>: the app as a phone runs it, with no test attached: typing switched on, the "Try it" screen, a line
# typed with its keyword, and a picture of what stands there.
P=co.slashtype.android; X=$(adb shell wm size | grep -o '[0-9]*x' | tr -d x)
adb shell am force-stop $P.test; adb shell am force-stop $P
adb shell run-as $P mkdir -p no_backup; adb shell run-as $P touch no_backup/agreed
adb shell settings delete secure enabled_accessibility_services; sleep 1
adb shell am start -W -n $P/.MainActivity; sleep 3
adb shell settings put secure enabled_accessibility_services $P/$P.TypeService; adb shell settings put secure accessibility_enabled 1; sleep 3
adb shell dumpsys accessibility | grep -E 'ervices:|touchExploration' | cut -c1-260; adb logcat -d | grep -iE 'accessib|slashtype|TYPED' | cut -c1-240 | tail -25
adb logcat -c
adb shell input keyevent HOME; sleep 1; adb shell am start -W -n $P/.MainActivity; sleep 3
adb exec-out screencap -p > "$1-home.png"
adb shell input tap $((X * 84 / 100)) $((X * 345 / 1000)); sleep 4
adb shell input text 'ok%s/late%sbye%s/'; sleep 3
adb exec-out screencap -p > "$1.png"
adb logcat -d -s TYPED:D AndroidRuntime:E | cut -c1-240 | tail -40
