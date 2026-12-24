set -eu
source /tmp/kit/env
rm -rf out
mkdir -p out/classes
python3 prepare.py
aapt package -f -M AndroidManifest.xml -S out/res -I "$K/res.jar" -F out/app.apk
"$J" -jar "$K/ecj.jar" -8 -proc:none -warn:none -classpath "$K/android.jar:$(echo deps/*.jar | tr " " ":"):$(echo out/aar/*/classes.jar | tr " " ":")" -d out/classes ./*.java
"$J" -cp "$K/r8.jar" com.android.tools.r8.D8 --min-api 28 --lib "$K/android.jar" --output out deps/*.jar $(echo out/aar/*/classes.jar) $(find out/classes -name '*.class')
cd out
aapt add app.apk classes.dex
python3 ../align.py
sign(){ "$J" -cp "$K/root/usr/share/java/*" com.android.apksigner.ApkSignerTool "$@"; }
sign sign --ks "$K/local.p12" --ks-pass file:"$K/pass" --out FocusPad.apk app.apk
sign verify --verbose FocusPad.apk
aapt dump badging FocusPad.apk | head -8
python3 ../verify.py
