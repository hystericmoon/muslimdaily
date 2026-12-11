#!/bin/bash
# usage: tools/measure_scroll.sh <build> <run>  (A55 RRCX5049JQF; results in $OUT, default /tmp/adwam-measure)
A="adb -s RRCX5049JQF"; P=id.haho.adwam.debug; S=${OUT:-/tmp/adwam-measure}; mkdir -p $S; [ -f $S/settings_xy ] || echo "979 180" > $S/settings_xy; B=$1; R=$2
$A shell am force-stop $P; sleep 1
$A shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
$A exec-out screencap -p > $S/shot_${B}_${R}_today.png
swipes(){ for i in 1 2 3 4 5; do $A shell input swipe 540 1700 540 700 250; sleep 0.6; $A shell input swipe 540 700 540 1700 250; sleep 0.6; done; }
grab(){ $A shell dumpsys gfxinfo $P > $S/gfx_${B}_${R}_$1.txt; }
$A shell dumpsys gfxinfo $P reset >/dev/null; swipes; grab today
# go to settings
if [ -f $S/settings_xy ]; then XY=$(cat $S/settings_xy); $A shell input tap $XY; sleep 2; fi
$A exec-out screencap -p > $S/shot_${B}_${R}_settings.png
$A shell dumpsys gfxinfo $P reset >/dev/null; swipes; grab settings
$A shell dumpsys battery | grep temperature | head -1 | sed "s/^/$B $R /" >> $S/temps.txt
