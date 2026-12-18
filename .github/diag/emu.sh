#!/bin/bash
# يركّب نسخة الفحص في محاكي أندرويد، يفتح الخريطة، ويسجّل كل طلب وخطأ وصورة
O=$1; mkdir -p $O
P=sa.abunawaf.lanshrati
APK=$(find android/app/build/outputs -name '*.apk' | head -1)
adb shell getprop ro.build.version.release > $O/android.txt
adb shell dumpsys package com.google.android.webview | grep -m2 versionName >> $O/android.txt
adb shell dumpsys package com.android.webview | grep -m2 versionName >> $O/android.txt
cat $O/android.txt
adb shell wm size 1024x600; adb shell wm density 160
adb install -r -g "$APK" || adb install -r "$APK"
adb shell pm grant $P android.permission.ACCESS_FINE_LOCATION || true
adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION || true
adb emu geo fix 46.6753 24.7136
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
sleep 25
adb emu geo fix 46.6754 24.7137
adb exec-out screencap -p > $O/1-home.png
PID=$(adb shell pidof $P | tr -d '\r')
echo "pid=$PID"
SOCK=$(adb shell cat /proc/net/unix | grep -o "webview_devtools_remote_[0-9]*" | head -1)
echo "sock=$SOCK"
adb forward tcp:9222 localabstract:$SOCK
sleep 2
python3 .github/diag/cdp.py $O 2>&1 | tee $O/cdp.txt
adb exec-out screencap -p > $O/3-final.png
adb logcat -d | grep -iE "chromium|webview|lanshrati|AndroidRuntime" | tail -300 > $O/logcat.txt
true
