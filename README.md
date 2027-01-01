# Mèo Keys

[Tiếng Việt](README.vi.md)

A Vietnamese and English system keyboard with a little cat that reaches out and taps the keys as you type. Switch to a bunny, a panda, or a frog from the keyboard toolbar.

![The cat reaches across the Android keyboard to tap Q](docs/android-paw.png)

*Actual recording from the Android app.*

## Download and install

### Android 8 and up

**[Download the Android 0.2.3 debug APK](https://github.com/koryudev/meo-keys-releases/releases/download/v0.2.3/MeoKeys-android-0.2.3-debug.apk)** · [Release notes](https://github.com/koryudev/meo-keys-releases/releases/tag/v0.2.3)

This preview was tested on a Samsung phone running Android 17. It restores the cat’s reach while Battery Saver is on. The APK can be downloaded without signing in. Application source access is private.

1. Open the APK on your phone. If Android asks, allow installs from the browser or file manager opening it. You can turn that permission off after installing.
2. Open **Mèo Keys** and tap **1. Bật Mèo Keys** to enable the keyboard in system settings. Review and confirm the Android prompt.
3. Go back and tap **2. Chọn Mèo Keys** to switch to it. In the practice field, select **VI** and type `Chaof banj` to get **Chào bạn**.
4. To turn it off, switch to another keyboard and disable Mèo Keys in Android keyboard settings. To remove it, use **Settings → Apps → Mèo Keys → Uninstall**.

Updates need the same signing certificate as the installed APK. If Android reports a signature mismatch, stop and get the update from the original source.

APK SHA-256: `7d26c7d5aa7a04dd5ee008e2ca16d6510a4b9e482348a23693dabc61c5cdefbf`

### iOS 16 and up

**There is no iOS download yet.** The iOS source includes a host app and a Custom Keyboard Extension. A Simulator build needs full Xcode and an iOS runtime. An iPhone requires a signed device build. See [Build iOS](#build-ios) for the source workflow.

## Typing with Telex

- Select **VI** for Vietnamese Telex or **EN** for plain English keys.
- Try `Tieengs Vieetj` → **Tiếng Việt**, `dduwowngf` → **đường**, or `nguoiwf` → **người**.
- Use `s f r x j` for tones and `z` to clear marks in the current word. Repeat a modifier to type it literally, as in `ass` → **as**.
- Tap **↻** beside the character’s name to switch mascots. Hold **⌫** to keep deleting.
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
