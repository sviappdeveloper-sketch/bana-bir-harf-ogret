#!/bin/bash
# Bildirim akisini gercek bir Android'de dener; sonuclar shots/ klasorune yazilir.
mkdir -p shots; LOG=shots/sonuc.txt; : > $LOG; FAIL=0
P=com.sviapp.birharfogret.test; N=com.sviapp.birharfogret
shot() { sleep 2; adb exec-out screencap -p > shots/$1.png; }
topact() { adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'; }
check() { if echo "$2" | grep -q "$3"; then echo "OK   $1" >> $LOG; else echo "HATA $1 :: $2" >> $LOG; FAIL=1; fi; }
fire() { adb shell am broadcast -n $P/$N.AlarmReceiver --ei slot $1 >/dev/null; sleep 4; }
adb root; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0
adb shell settings put global hide_error_dialogs 1
adb shell service call alarm 3 s16 Europe/Istanbul >/dev/null; adb shell setprop persist.sys.timezone Europe/Istanbul
adb shell date 122616002026.00; sleep 1
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n $P/$N.MainActivity >/dev/null; shot 01_ana_izinsiz
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell appops set $P SCHEDULE_EXACT_ALARM allow
adb shell am start -W -n $P/$N.MainActivity >/dev/null; shot 02_ana
for t in 0 1 2 3 4; do adb shell am start -S -W -n $P/$N.MainActivity --ei detail $t >/dev/null; shot 1${t}_detay; done
adb shell am start -S -W -n $P/$N.MainActivity --ei detail -2 >/dev/null; shot 15_ayarlar
adb shell input swipe 500 1900 500 300 200; shot 16_ayarlar_alt
adb shell input keyevent HOME; sleep 1
for t in 0 2 3 4 1; do
  fire $((t*2)); check "acikken tam ekran tur $t" "$(topact)" ReminderActivity; shot 2${t}_bildirim
  adb shell input keyevent BACK; sleep 1; check "geri tusu kapatmiyor tur $t" "$(topact)" ReminderActivity
done
tap() { adb shell input tap 540 1500; sleep 1; }
tap; check "dokununca sonraki kelime, ekran acik" "$(topact)" ReminderActivity; shot 25_kelime2
adb shell input keyevent HOME; sleep 2
check "cikinca bildirim duruyor" "$(adb shell dumpsys notification --noredact | grep "pkg=$P" | head -1)" "$P"
adb shell date 122616062026.10; adb shell am broadcast -a android.intent.action.TIME_SET -n $P/$N.BootReceiver >/dev/null; sleep 8
check "okunmayan 5 dk sonra geri geliyor" "$(topact)" ReminderActivity
# Kalan dokunuslar: 5. kelimeye kadar acik, sonra kapanir
sleep 1; adb shell uiautomator dump /sdcard/u.xml >/dev/null; check "kaldigi kelimede" "$(adb shell cat /sdcard/u.xml)" 'text="Read"'; check "okunus gorunuyor" "$(adb shell cat /sdcard/u.xml)" 'text="riid"'
sleep 1; tap; tap; tap; shot 26_kelime5
check "5. kelime ekranda" "$(topact)" ReminderActivity
tap; sleep 1
case "$(topact)" in *ReminderActivity*) echo "HATA son dokunus kapatmadi" >> $LOG; FAIL=1;; *) echo "OK   son dokunus kapatiyor" >> $LOG;; esac
fire 4; tap; sleep 1
case "$(topact)" in *ReminderActivity*) echo "HATA hadis dokununca kapanmadi" >> $LOG; FAIL=1;; *) echo "OK   hadis tek dokunusla kapaniyor" >> $LOG;; esac
[ -z "$(adb shell dumpsys notification --noredact | grep "NotificationRecord.*pkg=$P")" ] && echo "OK   okununca bildirimi kaldiriyor" >> $LOG || { echo "HATA bildirim kaldi" >> $LOG; FAIL=1; }
# Gercek alarm: 17.00 ayet tekrari, ekran kapaliyken
adb shell input keyevent SLEEP; sleep 1
adb shell date 122616592026.45; sleep 25
check "17.00 alarmi kilitli ekranda aciliyor" "$(topact)" ReminderActivity
check "ekran uyaniyor" "$(adb shell dumpsys power | grep mWakefulness=)" Awake; shot 30_kilitli
# Ertesi gun: yeni icerik
adb shell date 122709002026.00; sleep 1
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; shot 31_yeni_gun
adb shell uiautomator dump /sdcard/u.xml >/dev/null
check "gun donunce yeni icerik" "$(adb shell cat /sdcard/u.xml)" "Easy, Difficult"
adb shell date 123009002026.00; sleep 1; fire 2; shot 32_gun5_1; tap; tap; shot 33_gun5_3; tap; tap; shot 34_gun5_5
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; adb shell date 122809002026.00; tap; fire 6; shot 35_gun3_soz
adb logcat -d -b crash > shots/crash.txt
grep -q $N shots/crash.txt && { echo "HATA cokme var" >> $LOG; FAIL=1; } || echo "OK   cokme yok" >> $LOG
cat $LOG; exit $FAIL
