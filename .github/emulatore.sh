S=/tmp/shots; P=com.marco90.mlgpstest
snap() { adb exec-out screencap -p > $S/emu-$1.png; }
tab() { adb shell input tap $1 2230; sleep 3; }
adb install -g app/build/outputs/apk/release/app-release.apk
adb shell settings put secure location_mode 3
adb logcat -c
adb shell am start -W -n $P/.MainActivity
for i in $(seq 12); do adb emu geo fix 12.4964 41.9028 60 12; sleep 1; done
snap 1stato
tab 405; snap 2satelliti
tab 675; snap 3cielo
tab 945; snap 4registro
adb shell input tap 540 906; sleep 4; snap 5registra
adb shell input tap 1020 210; sleep 2; snap 6menu
adb shell input tap 800 500; sleep 3; snap 7impostazioni
adb shell input swipe 540 1800 540 600; sleep 2; snap 7bis; adb shell input keyevent BACK; sleep 1
adb shell input tap 945 2230; sleep 2; adb shell input tap 540 720; sleep 3; snap 9fermato
adb shell input tap 755 210; sleep 2; snap 10scuro
for i in 1 2 3 4 5 6; do adb shell input tap 135 2230; adb shell input tap 675 2230; done; sleep 2; snap 8rapido
adb shell pidof $P > $S/pid.txt
adb logcat -d | grep -E "AndroidRuntime|FATAL|$P" | tail -80 > $S/logcat.txt
