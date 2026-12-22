set -x
A="adb shell"; S(){ adb exec-out screencap -p > o/$1.png; $A uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml o/$1.xml >/dev/null 2>&1; }
tap(){ python3 - "$1" <<'P'
import re,subprocess,sys
subprocess.run('adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml /tmp/u.xml',shell=True)
s=open('/tmp/u.xml').read()
for m in re.finditer(r'<node [^>]*>',s):
    n=m.group(0)
    if re.search(r'(text|content-desc)="[^"]*'+sys.argv[1],n):
        x=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]+)"',n).group(1)))); subprocess.run(['adb','shell','input','tap',str((x[0]+x[2])//2),str((x[1]+x[3])//2)]); print('TAP',sys.argv[1]); sys.exit()
print('MISS',sys.argv[1])
P
}
P=sa.abunawaf.lawhati
$A locksettings set-pin 1234
adb install -r o/lawhati-test.apk && $A pm grant $P android.permission.POST_NOTIFICATIONS
$A am start -W -n $P/sa.abunawaf.shell.MainActivity; sleep 8; S 1-login
# نشغّل القفل من ملف الإعدادات (نسخة التجربة موقّعة، فنحتاج صلاحية الجذر في المحاكي)
adb root; sleep 3; $A am force-stop $P
$A "sed -i 's#</map>#<boolean name=\"lock\" value=\"true\" /></map>#; s#<map />#<map><boolean name=\"lock\" value=\"true\" /></map>#' /data/data/$P/shared_prefs/lawhati.xml || true; ls -Z /data/data/$P/shared_prefs; cat /data/data/$P/shared_prefs/lawhati.xml" | tee o/prefs.txt
$A "[ -f /data/data/$P/shared_prefs/lawhati.xml ] || { echo '<map><boolean name=\"lock\" value=\"true\" /></map>' > /data/data/$P/shared_prefs/lawhati.xml; U=\$(stat -c %u /data/data/$P); chown \$U:\$U /data/data/$P/shared_prefs/lawhati.xml; restorecon /data/data/$P/shared_prefs/lawhati.xml; }"
$A am start -W -n $P/sa.abunawaf.shell.MainActivity; sleep 6; S 2-locked
$A input keyevent 4; sleep 2; S 3-cancelled
tap 'افتح'; sleep 3; S 4-ask-again
$A input text 1234; $A input keyevent 66; sleep 4; S 5-unlocked
$A input keyevent 3; sleep 4; $A am start -W -n $P/sa.abunawaf.shell.MainActivity; sleep 3; S 6-back-quick
$A input keyevent 3; sleep 66; $A am start -W -n $P/sa.abunawaf.shell.MainActivity; sleep 5; S 7-back-late
adb logcat -d -b crash > o/crash.txt
