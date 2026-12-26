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
adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 1; shot 01_ana_izinsiz
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell appops set $P SCHEDULE_EXACT_ALARM allow
adb shell am start -W -n $P/$N.MainActivity >/dev/null; shot 02_ana
for t in 0 1 2 3 4 8; do adb shell am start -S -W -n $P/$N.MainActivity --ei detail $t >/dev/null; shot 1${t}_detay; done
for d in 2 4 5 6 7; do adb shell am start -S -W -n $P/$N.MainActivity --ei detail -$d >/dev/null; shot 7${d}_ayar; done
adb shell input keyevent HOME; sleep 1
for t in 0 2 3 4 1; do
  fire $((t*2)); check "acikken tam ekran tur $t" "$(topact)" ReminderActivity; shot 2${t}_bildirim
  adb shell input keyevent BACK; sleep 1; check "geri tusu kapatmiyor tur $t" "$(topact)" ReminderActivity
done
tap() { adb shell input tap 540 1500; sleep 1; }
tap; check "dokununca sonraki kelime, ekran acik" "$(topact)" ReminderActivity; shot 25_kelime2
adb shell input keyevent HOME; sleep 2
check "cikinca bildirim duruyor" "$(adb shell dumpsys notification --noredact | grep "pkg=$P" | head -1)" "$P"
adb shell date 122616082026.00; adb shell am broadcast -a android.intent.action.TIME_SET -n $P/$N.BootReceiver >/dev/null; sleep 8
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
adb shell am force-stop $P; adb shell date 122709002026.00; sleep 1
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; shot 31_yeni_gun
adb shell uiautomator dump /sdcard/u.xml >/dev/null
check "gun donunce yeni icerik" "$(adb shell cat /sdcard/u.xml)" "Easy, Difficult"
adb shell date 123009002026.00; sleep 1; fire 2; shot 32_gun5_1; tap; tap; shot 33_gun5_3; tap; tap; shot 34_gun5_5
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; adb shell date 122809002026.00; tap; fire 6; shot 35_gun3_soz
# "Okudun mu?" ve takip
gone() { case "$(topact)" in *ReminderActivity*) echo "HATA $1" >> $LOG; FAIL=1;; *) echo "OK   $1" >> $LOG;; esac; }
ui() { adb shell rm -f /sdcard/u.xml; adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml; }
adb shell am force-stop $P; adb shell date 123112292026.00; sleep 1
adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 1; adb shell input keyevent HOME; sleep 1
adb shell date 123112292026.52; sleep 25
check "12.30 sorusu saatinde geliyor" "$(topact)" ReminderActivity; check "once Kur'an sorusu" "$(ui)" "Kur'an okudun mu"; shot 40_soru
adb shell input keyevent BACK; adb shell input tap 540 600; sleep 1; check "cevapsiz kapanmiyor" "$(topact)" ReminderActivity
adb shell input tap 540 2050; sleep 2; gone "Henuz degil kapatiyor"
fire 11; check "Henuz degil sonrasi yine Kur'an soruyor" "$(ui)" "Kur'an okudun mu"
adb shell input tap 540 1500; sleep 2; gone "Okudum kapatiyor"
fire 12; check "sonra ayeti soruyor" "$(ui)" "ayetini okudun mu"; shot 41_soru_ayet
fire 4; check "yeni bilgi sorunun onune geciyor" "$(ui)" "Buh\|Müslim"; adb shell input tap 540 1500; sleep 2
check "bilgiden sonra soru geri geliyor" "$(ui)" "ayetini okudun mu"; sleep 1; adb shell input tap 540 2050; sleep 2; gone "soru kapandi"
adb shell am start -W -n $P/$N.MainActivity >/dev/null; shot 42_ana_isaretli; check "ana ekranda 2 okundu" "$(ui)" "Bugün 2 bilgi"
adb shell am start -S -W -n $P/$N.MainActivity --ei detail 5 >/dev/null; shot 43_kuran
for i in 1 2 3; do adb shell input swipe 500 2000 500 500 200; done; shot 44_kuran_alt; check "bugun okundu yazisi" "$(ui)" "Sonraki sayfa"
adb shell am force-stop $P; adb shell date 010209002027.00; sleep 1
adb shell am start -S -W -n $P/$N.MainActivity --ei detail 5 >/dev/null; shot 45_kuran_s2; check "ertesi gun 2. sayfa" "$(ui)" "2. sayfa"
for i in 1 2 3 4 5 6 7 8; do adb shell input swipe 500 2000 500 500 200; done; sleep 1; ui > shots/ui.xml
B=$(grep -o 'text="Okudum"[^>]*bounds="[^"]*"' shots/ui.xml | grep -o '\[[0-9,]*\]\[[0-9,]*\]' | tr -c '0-9\n' ' '); set -- $B
[ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 1; check "uygulamada Okudum sayiliyor" "$(ui)" "Bugün 1 bilgi"
adb shell am start -S -W -n $P/$N.MainActivity --ei detail -3 >/dev/null; shot 46_takip; ui > shots/ui.xml
check "takip bugun" "$(cat shots/ui.xml)" "✓ Okudu"; check "takip dun: cevapsiz okumadi" "$(cat shots/ui.xml)" "Okumadı: Kur"
# Aliskanlik ekle, saatinde sor, takibe isle
tapon() { ui > shots/ui.xml; set -- $(grep -o "text=\"$1\"[^>]*bounds=\"[^\"]*\"" shots/ui.xml | head -1 | grep -o '\[[0-9,]*\]\[[0-9,]*\]' | tr -c '0-9\n' ' '); [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 1; }
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; sleep 2; ui > shots/ui.xml
check "ana ekran kaymiyor" "$(grep -o 'class="android.widget.ScrollView"[^>]*scrollable="[a-z]*"' shots/ui.xml)" 'scrollable="false"'
tapon "Takip"; tapon "Alışkanlıklar"; tapon "Alışkanlık ekle"; sleep 1; adb shell input text "Su%sic"; sleep 1; shot 80_form; tapon "Kaydet"
adb shell am start -S -W -n $P/$N.MainActivity --ei detail -7 >/dev/null; shot 81_aliskanlik; check "aliskanlik eklendi" "$(ui)" "Su ic"
adb shell am force-stop $P; adb shell date 010217592027.20; sleep 1; adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 2; adb shell input keyevent HOME; sleep 50; check "aliskanlik saatinde soruyor" "$(ui)" "Yapmadım"; shot 82_aliskanlik_soru
adb shell input tap 540 1500; sleep 2; gone "Yaptim kapatiyor"
adb shell am start -S -W -n $P/$N.MainActivity --ei detail -3 >/dev/null; shot 83_takip; check "aliskanlik takipte" "$(ui)" "✓ Yaptı"
adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; sleep 2; shot 84_ana; check "menude dort sayfa" "$(ui)" "Kitaplık.*Notlar.*Takip"
adb shell wm size 720x1280; adb shell wm density 320; sleep 2; adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; sleep 2; shot 85_kucuk; adb shell wm size 1080x2340; adb shell wm density 480; sleep 2; adb shell am start -S -W -n $P/$N.MainActivity >/dev/null; sleep 2; shot 86_360dp
check "360dp ekranda kaymiyor" "$(ui | grep -o 'class="android.widget.ScrollView"[^>]*scrollable="[a-z]*"')" 'scrollable="false"'; adb shell wm size reset; adb shell wm density reset; sleep 2
# Nadir kelimeler, kitaplik, okuyucu, okuma daveti, notlar
adb shell am force-stop $P; adb shell date 010309002027.00; sleep 1; adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 2; adb shell input keyevent HOME
fire 18; check "nadir kelime tam ekran" "$(topact)" ReminderActivity; shot 90_nadir; sleep 1; tap; tap; shot 91_nadir3; tap; tap; tap; sleep 1; gone "nadir kelimeler 5 dokunusta kapaniyor"
adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 1; check "nadir kelime sayildi" "$(ui)" "Bugün 1 bilgi"; adb shell input keyevent HOME
fire 20; check "okuma daveti" "$(ui)" "Buradan oku.*Kendi kitabımı okudum.*Bugün değil"; shot 92_davet
tapon "Buradan oku"; sleep 2; check "kitap secilmemisse kitaplik acilir" "$(ui)" "Edebiyat\|Kendi kitabımı okudum"; shot 93_kitaplik
adb shell input swipe 540 1900 540 500 300; shot 94_kitaplik_alt
tapon "Kürk Mantolu Madonna"; sleep 1; check "kitap bolumleri" "$(ui)" "Okumaya başla"; shot 95_bolumler
tapon "Okumaya başla"; sleep 3; shot 96_okuyucu; check "geri sayim" "$(ui)" "0*9:5"
tapon "A+"; tapon "A+"; adb shell input swipe 540 1900 540 500 300; adb shell input swipe 540 1900 540 500 300; sleep 1; shot 97_okuyucu_buyuk; Y1=$(ui | grep -o 'class="android.widget.TextView"[^>]*bounds="[^"]*"' | md5sum)
tapon "Not"; sleep 1; adb shell input text "Guzel%sbir%ssayfa"; sleep 1; shot 98_not_yaz; tapon "Kaydet"; tapon "KAYDET"
adb shell input keyevent HOME; sleep 1; adb shell am force-stop $P; adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 2; tapon "Kitaplık"; check "kaldigi yer" "$(ui)" "Devam et"; shot 99_devam; tapon "Devam et"; sleep 2; shot 99b_kaldigi_yer
Y2=$(ui | grep -o 'class="android.widget.TextView"[^>]*bounds="[^"]*"' | md5sum); check "ayni satirdan devam" "$Y2" "${Y1%% *}"
# Sureyi 9 dk 50 sn yapip bitisi gor
adb shell am force-stop $P; adb shell "run-as $P sed -i 's/name=\"readSec\" value=\"[0-9]*\"/name=\"readSec\" value=\"585\"/' shared_prefs/app.xml"
adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 2; tapon "Kitaplık"; tapon "Devam et"; sleep 20; check "10 dakika dolunca okundu" "$(ui)" "✓ Okundu"; shot 9a_okundu
tapon "‹"; tapon "Notlar"; check "not kayitli" "$(ui)" "Guzel bir sayfa"; shot 9b_notlar
tapon "Takip"; shot 9c_takip; check "kitap takipte" "$(ui)" "Kitap.*✓ Okudu"
adb shell input keyevent HOME; fire 20; gone "okunduysa kitap sorulmuyor"
tapon_nutuk() { adb shell am start -S -W -n $P/$N.MainActivity --ei detail -8 >/dev/null; sleep 2; for i in 1 2; do adb shell input swipe 540 1900 540 400 300; done; sleep 1; tapon "Nutuk"; sleep 3; }
tapon_nutuk; shot 9d_nutuk; check "402 bolumlu kitap aciliyor" "$(ui)" "Okumaya başla"
# 30 gunluk icerik: 10, 16, 29, 30. gunler ve basa donus
day() { adb shell am force-stop $P; adb shell date $1; sleep 1; adb shell am start -W -n $P/$N.MainActivity >/dev/null; sleep 2; }
day 010407002027.00; check "10. gun" "$(ui)" "Pray, Near"; adb shell input keyevent HOME; fire 2; shot 60_gun10_kelime
day 011007002027.00; check "16. gun" "$(ui)" "Truth, Guess"; adb shell input keyevent HOME; fire 0; shot 61_gun16_ayet
day 011607002027.00; adb shell input keyevent HOME; fire 4; shot 62_gun22_hadis
adb shell am start -S -W -n $P/$N.MainActivity --ei detail 2 >/dev/null; shot 63_gun22_detay
day 012307002027.00; adb shell am start -S -W -n $P/$N.MainActivity --ei detail 4 >/dev/null; shot 64_gun29_tavsiye
day 012407002027.00; check "30. gun" "$(ui)" "Study, Book"
day 012507002027.00; check "31. gun basa doner" "$(ui)" "Knowledge, Read"
adb shell am force-stop $P; adb shell am start -n $P/$N.MainActivity >/dev/null; sleep 0.9; adb exec-out screencap -p > shots/50_acilis.png; sleep 2; check "acilis kapaniyor" "$(ui)" "Takip"
adb shell input keyevent HOME; sleep 1; adb shell input swipe 540 2000 540 400 200; sleep 2; adb exec-out screencap -p > shots/51_simge.png; adb shell input keyevent HOME
adb logcat -d -b crash > shots/crash.txt
grep -q $N shots/crash.txt && { echo "HATA cokme var" >> $LOG; FAIL=1; } || echo "OK   cokme yok" >> $LOG
cat $LOG; exit $FAIL
