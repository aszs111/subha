#!/bin/bash
set -x
OUT=shots; mkdir -p $OUT
PKG=com.adel.subha
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml $OUT/ui.xml >/dev/null 2>&1
  b=$(python3 - "$1" <<'PY'
import re,sys
t=sys.argv[1]; s=open('shots/ui.xml',encoding='utf-8').read()
for n in re.findall(r'<node [^>]*>', s):
    if ('text="%s"'%t) in n or ('content-desc="%s"'%t) in n:
        x1,y1,x2,y2=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()); print((x1+x2)//2,(y1+y2)//2); break
PY
)
  [ -n "$b" ] && adb shell input tap $b; [ -n "$b" ]
}
adb shell settings put global hide_error_dialogs 1
adb install -r app.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb shell am start -n $PKG/.MainActivity; sleep 8
shot 00_tip1
tap_text "التالي"; sleep 1; shot 00_tip2
for i in 1 2 3; do tap_text "التالي"; sleep 0.7; done; shot 00_tip5
tap_text "التالي"; sleep 0.7; tap_text "التالي"; sleep 0.7; shot 00_tip7
tap_text "لا تُظهر التلميحات مرة أخرى"; sleep 1
shot 01_main
adb shell input swipe 864 500 864 2000 600; sleep 1.5; shot 01b_one_long_swipe
for i in 1 2 3 4 5 6; do adb shell input swipe 864 600 864 1500 500; sleep 0.3; done
sleep 1; shot 02_after_swipes
for i in 1 2 3; do tap_text "تسبيحة (اضغط مطولًا للتصفير)" || adb shell input tap 160 2050; sleep 0.5; done
adb shell input tap 160 2050; sleep 0.15; shot 02b_tap_mid; sleep 1; shot 02c_after_taps
adb shell input swipe 160 2050 160 2050 1200; sleep 1; shot 02d_long_press_reset
tap_text "تراجع"; sleep 1; shot 02e_undo
# حفظ موضع الوقوف ثم الاستئناف منه
tap_text "هل يُزاد على القدر المحدد في الأذكار؟"; sleep 1.5; shot 02e2_faida
adb shell input keyevent 4; sleep 1
tap_text "حفظ العدد"; sleep 1.5; shot 02f_save_dialog
tap_text "احفظ ما وصلتَ إليه"; sleep 1.5; shot 02g_saved
adb shell input swipe 160 2050 160 2050 1200; sleep 1; shot 02h_reset_again
tap_text "حفظ العدد"; sleep 1.5; shot 02i_list
tap_text "سُبْحَانَ اللهِ"; sleep 1.5; shot 02j_resumed
adb shell input swipe 864 700 864 820 2500 &
sleep 1.6; shot 03_mid_drag; wait; sleep 1
for i in $(seq 1 20); do adb shell input swipe 864 600 864 1500 400; done
sleep 1; shot 04_near_target
for i in $(seq 1 6); do adb shell input swipe 864 600 864 1500 400; done
sleep 2.5; shot 05_auto_next
tap_text "العدّ بالصوت"; sleep 2; shot 05b_mic_permission
adb shell input keyevent 4; sleep 1
# نقرتان على الذكر = الفضل
adb shell "input tap 330 520; sleep 0.12; input tap 330 520"; sleep 1.5; shot 05c_fadl
adb shell input keyevent 4; sleep 1
# ضغطة مطولة على الذكر = قائمة الأذكار
adb shell input swipe 330 520 330 520 900; sleep 2; shot 06_adhkar
adb shell input keyevent 4; sleep 1
tap_text "الخرزات" || adb shell input tap 864 1200; sleep 2; shot 07_beads
tap_text "كهرمان" && sleep 1 && adb shell input keyevent 4 && sleep 1 && shot 08_amber
tap_text "الإعدادات" || adb shell input tap 80 170; sleep 2; shot 09_settings
adb shell input swipe 540 1800 540 700 400; sleep 1; shot 10_settings2
adb shell input keyevent 4; sleep 1
# تفعيل العدّ بزرَّي الصوت من الإعدادات (المفتاح الرابع)
tap_text "الإعدادات" || adb shell input tap 80 170; sleep 2
adb shell input tap 120 1084; sleep 2; shot 11_volkeys_on
adb shell dumpsys activity services $PKG | grep -i KeyCounter | head -3
adb shell input keyevent 4; sleep 1
shot 12_before_keys
adb shell dumpsys media_session | grep -iE "subha|Volume|active=|priority|Media button session|playback" | head -30
# التطبيق في الخلفية والشاشة مضاءة
adb shell input keyevent 3; sleep 2
for i in 1 2; do adb shell input keyevent 24; sleep 0.6; done
adb shell dumpsys audio | grep -A2 "STREAM_MUSIC" | head -4
adb shell am start -n $PKG/.MainActivity; sleep 2; shot 12b_after_bg_keys
# إطفاء الشاشة ثم ضغط زر رفع الصوت ٣ مرات وخفضه مرتين
adb shell input keyevent 26; sleep 2
adb shell dumpsys power | grep -i "mWakefulness=" | head -1
adb shell dumpsys audio | grep -iE "state:started|state:paused|state:stopped|usage=USAGE_MEDIA" | head -6
adb logcat -c
for i in 1 2 3; do adb shell input keyevent 24; sleep 0.6; done
for i in 1 2; do adb shell input keyevent 25; sleep 0.6; done
adb shell dumpsys audio | grep -A2 "STREAM_MUSIC" | head -4
adb logcat -d | grep -iE "SubhaKeys|volume" | tail -15
sleep 1; adb shell input keyevent 224; sleep 1; adb shell wm dismiss-keyguard; sleep 2
shot 13_after_screen_off_keys
adb shell dumpsys notification --noredact | grep -A3 "com.adel.subha" | grep -iE "android.title|android.text" | head -4
# والشاشة مضاءة داخل التطبيق
for i in 1 2; do adb shell input keyevent 24; sleep 0.6; done
sleep 1; shot 14_keys_screen_on
tap_text "إيقاف العدّ بزرَّي الصوت"; sleep 2; shot 15_keys_toggled_off
adb shell dumpsys activity services $PKG | grep -c KeyCounterService
# زر العدّ الدوّار: سحب أفقي يديره ولا يعدّ
shot 15a_before_spin
adb shell input swipe 600 1930 260 1930 200; sleep 1.5; shot 15b_after_spin
# أشكال الخرز الجديدة
adb shell input tap 940 1300; sleep 2; shot 16_styles
for i in 1 2 3 4; do adb shell input swipe 300 1300 900 1300 300; sleep 0.8; done; shot 17_styles_more
for i in $(seq 1 20); do adb shell input swipe 300 1300 900 1300 300; sleep 0.6; done; shot 18_styles_end
adb shell input swipe 760 1300 760 1300 900; sleep 2; shot 19_after_long
adb shell pidof $PKG || echo "APP DIED"
adb logcat -d | grep -A20 "FATAL EXCEPTION" | head -40 > $OUT/crash.txt
exit 0
