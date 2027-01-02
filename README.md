# Mèo Keys

[Tiếng Việt](README.vi.md)

A Vietnamese and English system keyboard with a little cat that reaches out and taps the keys as you type. Switch to a bunny, a panda, or a frog from the keyboard toolbar.

![The cat reaches across the Android keyboard to tap Q](docs/android-paw.png)

*Actual recording from the Android app.*

## Download and install

### Android 8 and up

**[Download the Android 0.2.6 debug APK](https://github.com/koryudev/meo-keys/releases/download/v0.2.6/MeoKeys-android-0.2.6-debug.apk)** · [Release notes](https://github.com/koryudev/meo-keys/releases/tag/v0.2.6)

This debug preview adds a smiley key beside **123** with 29 emoji and makes portrait keys taller. Tap **ABC** to return to letters. You can download the APK without signing in.

1. Open the APK on your phone. If Android asks, allow installs from the browser or file manager opening it. You can turn that permission off after installing.
2. Open **Mèo Keys** and tap **1. Bật Mèo Keys** to enable the keyboard in system settings. Review and confirm the Android prompt.
3. Go back and tap **2. Chọn Mèo Keys** to switch to it. In the practice field, select **VI** and type `Chaof banj` to get **Chào bạn**.
4. To turn it off, switch to another keyboard and disable Mèo Keys in Android keyboard settings. To remove it, use **Settings → Apps → Mèo Keys → Uninstall**.

Updates need the same signing certificate as the installed APK. If Android reports a signature mismatch, stop and get the update from the original source.

APK SHA-256: `351fcee6220bafde9e69cb7466833fc2d19aa23dc4d018547914d483944985a3`

### iOS 16 and up

**[Download the iOS 0.2.5 Simulator preview](https://github.com/koryudev/meo-keys/releases/tag/ios-v0.2.5-simulator)** for an Apple silicon Mac with Xcode and an iOS Simulator runtime. The app was installed and launched in Simulator. Installing on a physical iPhone requires a signed device build. See [Build iOS](#build-ios) for the source workflow.

## Typing with Telex

- On Android, tap the **VI/EN** button next to the mascot name to switch between Vietnamese Telex and English.
- Android follows the system touch vibration setting and plays a short Mèo Keys click in Ring mode. Holding Delete gives one pulse and one click at the start of the repeat.
- Tap the toolbar microphone to open an enabled voice keyboard, such as Google Voice Typing. That keyboard handles audio according to its own settings. Use Android’s keyboard switcher to return to Mèo Keys if needed.
- Try `Tieengs Vieetj` → **Tiếng Việt**, `dduwowngf` → **đường**, or `nguoiwf` → **người**.
- Use `s f r x j` for tones and `z` to clear marks in the current word. Repeat a modifier to type it literally, as in `ass` → **as**.
- Tap **↻** beside the character’s name to switch mascots. Hold **⌫** to keep deleting.
- On Android, Gray Wolf flicks its ears and silently howls during a burst of typing. Matcha Frog blows a bubble that pops when you type a period. Brown Bear lands with a heavier tap and a short ripple.
- To try it on a computer, open [the browser demo](demo/index.html) or [the mascot preview](artifacts/linh-vat.html) from the checked-out folder.

## Privacy and power

Telex runs on the device. Mèo Keys uses a short section of text around the cursor to apply accents and keeps no typing history. Android requests no Internet permission, and the iOS extension does not request Full Access.

The mascot stops rendering after the typing effect ends. On Android, Battery Saver lowers the frame rate while the mascot reaches. If system animations are off, the mascot stays still. iOS uses a static mascot in Low Power Mode. [Samsung measurements](artifacts/HIEU-NANG.md) · [0.2.3 Samsung verification](artifacts/SAMSUNG-TAY-MEO.md)

## Build Android

Use Android SDK 36 and JDK 17 or newer. Set `ANDROID_HOME` to the SDK location or set up the SDK in Android Studio.

```sh
cd android
./gradlew :app:assembleDebug :app:lintDebug
```

The build writes `android/app/build/outputs/apk/debug/app-debug.apk`.

## Build iOS

Open [MeoKeys.xcodeproj](ios/MeoKeys.xcodeproj), choose the **MeoKeys** scheme, select an iPhone Simulator and click **Run**. For a physical iPhone, use the same signing Team for the app and keyboard extension. If you need to change bundle IDs, use an extension bundle ID that starts with the app bundle ID.

After installing, go to **Settings → General → Keyboard → Keyboards → Add New Keyboard → Mèo Keys**. Use the globe key to switch to Mèo Keys in the practice field. [Detailed instructions in Vietnamese](README.vi.md#build-ios)

## Tests

[Telex tests](tests/check.sh) check 265 expected outcomes and compare 4,096 inputs across Java, Swift, and JavaScript. [Verification report (Vietnamese)](artifacts/KIEM-THU.md)
