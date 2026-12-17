#!/bin/bash
# تجربة: هل المساعد يتحمّل لو صفحته طاحت؟ (نقتل محرك الصفحة ونشوف)
set -x
OUT=$1; mkdir -p $OUT
P=sa.abunawaf.shatranj
shot(){ adb exec-out screencap -p > $OUT/$1.png; }
adb root; sleep 3
adb install -r fake.apk
adb install -r shatranj.apk
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell settings put secure enabled_accessibility_services $P/sa.abunawaf.shell.ChessA11y
adb shell settings put secure accessibility_enabled 1
adb shell am start -n fake.chess/.Main; sleep 4
adb logcat -c
adb logcat -v time > $OUT/logcat.txt &
LC=$!
adb shell am start-foreground-service -n $P/sa.abunawaf.shell.BubbleService
sleep 25; shot 1-linked
PID1=$(adb shell pidof $P); echo "PID1=$PID1" | tee -a $OUT/summary.txt
adb shell ps -A -o PID,RSS,NAME | grep -i -E "sandboxed|$P" | tee -a $OUT/summary.txt
R=$(adb shell ps -A -o PID,NAME | grep -i sandboxed | awk '{print $1}' | head -1)
adb shell dumpsys meminfo $R | grep -E "TOTAL" | head -2 | tee -a $OUT/summary.txt
echo "--- marks before kill:" >> $OUT/summary.txt; grep MARKS $OUT/logcat.txt | tail -3 >> $OUT/summary.txt
# نقلتين قبل القتل عشان نعرف الوضع الأصلي
adb shell am broadcast -a fake.MOVE --es m e2e4; sleep 6
adb shell am broadcast -a fake.MOVE --es m e7e5; sleep 12; shot 1b-premoves
echo "--- PRE:" >> $OUT/summary.txt; grep -E "FAKE|TREE|SCAN" $OUT/logcat.txt | tail -12 >> $OUT/summary.txt
R=$(adb shell ps -A -o PID,NAME | grep -i sandboxed | awk '{print $1}' | head -1)
# نقتل محرك الصفحة (مثل ما يسوي النظام لما تخلص الذاكرة)
sleep 5; adb shell dumpsys meminfo $R | grep -E "TOTAL PSS" | tee -a $OUT/summary.txt
adb shell kill -9 $R; echo "killed renderer $R" | tee -a $OUT/summary.txt
sleep 15; shot 2-after-kill
PID2=$(adb shell pidof $P); echo "PID2=$PID2" | tee -a $OUT/summary.txt
# نلعب نقلتين في التطبيق الوهمي ونشوف المساعد يتابع
adb shell am broadcast -a fake.MOVE --es m g1f3; sleep 6
adb shell am broadcast -a fake.MOVE --es m b8c6; sleep 20; shot 3-after-moves
adb shell am broadcast -a fake.MOVE --es m f1c4; sleep 6
adb shell am broadcast -a fake.MOVE --es m g8f6; sleep 20; shot 4-after-moves2
PID3=$(adb shell pidof $P); echo "PID3=$PID3" | tee -a $OUT/summary.txt
kill $LC
adb shell dumpsys window windows | grep -E "mCurrentFocus|Window #" | head -20 >> $OUT/summary.txt
{ echo "--- MARKS after kill:"; awk '/killed|Render|died|FATAL|PANEL|MARKS/' $OUT/logcat.txt | true; grep -E "FAKE|PANEL|MARKS|SCAN|Render process|FATAL|AndroidRuntime|Process: sa.abunawaf|has died" $OUT/logcat.txt | grep -v "SF error" | uniq | tail -150; } >> $OUT/summary.txt
cat $OUT/summary.txt
