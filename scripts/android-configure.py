#!/usr/bin/env python3
"""Patches the freshly generated Capacitor 8 Android project (run after `npx cap add android`)."""
import os, re, shutil, sys, json

PKG = 'com.tguard.wallet'
A = 'android'
def rd(p): return open(p, encoding='utf-8').read()
def wr(p, s): open(p, 'w', encoding='utf-8').write(s)

# --- SDK levels (Google Play: target API 36 from 31 Aug 2026) ---
vp = f'{A}/variables.gradle'
v = rd(vp)
for k, val in (('minSdkVersion', 24), ('compileSdkVersion', 36), ('targetSdkVersion', 36)):
    v, n = re.subn(rf'{k}\s*=\s*\d+', f'{k} = {val}', v)
    if n != 1: sys.exit(f'variables.gradle: {k} not found')
wr(vp, v)

# --- versioning ---
run = os.environ.get('GITHUB_RUN_NUMBER', '1')
ver = json.load(open('package.json'))['version']
bp = f'{A}/app/build.gradle'
b = rd(bp)
b, n1 = re.subn(r'versionCode\s+\d+', f'versionCode {int(run) + int(os.environ.get("VERSION_CODE_OFFSET", "0"))}', b)
b, n2 = re.subn(r'versionName\s+"[^"]*"', f'versionName "{ver}"', b)
if n1 != 1 or n2 != 1: sys.exit('build.gradle: versionCode/versionName not found')

# --- release signing from environment (no fallback passwords) ---
if 'signingConfigs' not in b:
    b += '''

android {
    signingConfigs {
        release {
            def ks = System.getenv('KEYSTORE_PATH')
            if (ks) {
                storeFile file(ks)
                storePassword System.getenv('KEYSTORE_PASS')
                keyAlias System.getenv('KEY_ALIAS')
                keyPassword System.getenv('KEY_PASS')
            }
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            debuggable false
            minifyEnabled false
            shrinkResources false
        }
    }
}
'''
# --- androidx.biometric (fingerprint unlock plugin) ---
if 'androidx.biometric:biometric' not in b:
    b, n = re.subn(r'(\ndependencies\s*\{)', r'\1\n    implementation "androidx.biometric:biometric:1.1.0"', b, count=1)
    if n != 1: sys.exit('build.gradle: dependencies block not found')
# --- Trust Wallet Core (native C++/Rust engine), from GitHub Packages (needs a read token: GPR_USER / GPR_TOKEN) ---
WALLET_CORE_VERSION = '4.6.0'
# real phones only (ARM): drops the x86 emulator copies of the native libraries, roughly halving the APK
if 'abiFilters' not in b:
    b += '''

android {
    defaultConfig {
        ndk { abiFilters 'arm64-v8a', 'armeabi-v7a' }
    }
}
'''
if 'com.trustwallet:wallet-core' not in b:
    b, n = re.subn(r'(\ndependencies\s*\{)', r'\1\n    implementation "com.trustwallet:wallet-core:%s"' % WALLET_CORE_VERSION, b, count=1)
    if n != 1: sys.exit('build.gradle: dependencies block not found (wallet-core)')
wr(bp, b)
WC_REPO = '''
        maven {
            url = uri("https://maven.pkg.github.com/trustwallet/wallet-core")
            credentials {
                username = System.getenv("GPR_USER") ?: "token"
                password = System.getenv("GPR_TOKEN")
            }
            content { includeGroup "com.trustwallet" }
        }'''
done = False
for gp, pat in ((f'{A}/settings.gradle', r'(dependencyResolutionManagement\s*\{[^{}]*repositories\s*\{)'),
                (f'{A}/build.gradle', r'(allprojects\s*\{\s*repositories\s*\{)')):
    if not os.path.exists(gp): continue
    g = rd(gp)
    if 'maven.pkg.github.com/trustwallet' in g: done = True; break
    g, n = re.subn(pat, lambda m: m.group(1) + WC_REPO, g, count=1)
    if n == 1: wr(gp, g); done = True; print('wallet-core repo added to', gp); break
if not done: sys.exit('could not add the wallet-core maven repository (no allprojects/dependencyResolutionManagement repositories block)')

# --- Java sources ---
jd = f'{A}/app/src/main/java/' + PKG.replace('.', '/')
os.makedirs(jd, exist_ok=True)
for f in ('MainActivity.java', 'TGKeystore.java', 'TGClipboard.java', 'TGBiometric.java', 'TGWalletCore.java'):
    shutil.copy(f'android-src/{f}', f'{jd}/{f}')
# TEST BUILD ONLY (manual workflow sets this): allow screenshots. Never set for release/Play builds.
if os.environ.get('ALLOW_SCREENSHOTS') == '1':
    mj = f'{jd}/MainActivity.java'
    src = rd(mj)
    src, n = re.subn(r'^.*FLAG_SECURE.*\n', '', src, flags=re.M)
    if n < 1: sys.exit('MainActivity: FLAG_SECURE line not found')
    wr(mj, src)
    print('TEST BUILD: screenshots allowed')
xd = f'{A}/app/src/main/res/xml'
os.makedirs(xd, exist_ok=True)
for f in ('data_extraction_rules.xml', 'backup_rules.xml'):
    shutil.copy(f'android-src/{f}', f'{xd}/{f}')


# --- launcher icon (T-Guard identity) ---
res = f'{A}/app/src/main/res'
for d in [x for x in os.listdir('android-src/icons') if os.path.isdir('android-src/icons/'+x)]:
    os.makedirs(f'{res}/{d}', exist_ok=True)
    for f in os.listdir(f'android-src/icons/{d}'):
        shutil.copy(f'android-src/icons/{d}/{f}', f'{res}/{d}/{f}')
fg_xml = f'{res}/drawable-v24/ic_launcher_foreground.xml'
if os.path.exists(fg_xml): os.remove(fg_xml)
os.makedirs(f'{res}/mipmap-anydpi-v26', exist_ok=True)
for n in ('ic_launcher', 'ic_launcher_round'):
    wr(f'{res}/mipmap-anydpi-v26/{n}.xml', '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background"/>
    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
</adaptive-icon>
''')

# --- google-services.json ---
gs = os.environ.get('GOOGLE_SERVICES_JSON', '').strip()
if os.path.exists('google-services.json'):
    shutil.copy('google-services.json', f'{A}/app/google-services.json')
elif gs:
    wr(f'{A}/app/google-services.json', gs + '\n')
else:
    print('::warning::google-services.json missing — push notifications will not work')

# --- manifest ---
mp = f'{A}/app/src/main/AndroidManifest.xml'
m = rd(mp)
for perm in ('POST_NOTIFICATIONS', 'CAMERA'):
    if perm not in m:
        m = m.replace('<application', f'<uses-permission android:name="android.permission.{perm}" />\n    <application', 1)
m = re.sub(r'android:allowBackup="[^"]*"', '', m)
m = m.replace('<application', '<application android:allowBackup="false" android:dataExtractionRules="@xml/data_extraction_rules" android:fullBackupContent="@xml/backup_rules"', 1)
# Capacitor 8 / edge-to-edge: configChanges must include density
def addcc(mo):
    cc = mo.group(1)
    return 'android:configChanges="' + cc + ('|density' if 'density' not in cc else '') + '"'
m, n = re.subn(r'android:configChanges="([^"]*)"', addcc, m, count=1)
if n != 1: sys.exit('manifest: configChanges not found')
if 'default_notification_channel_id' not in m:
    m = m.replace('</application>', '    <meta-data android:name="com.google.firebase.messaging.default_notification_channel_id" android:value="tguard_transactions" />\n    </application>', 1)
wr(mp, m)
print('android project configured')
