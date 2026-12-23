# SHealth Tweak

[中文](README.zh-CN.md)

An LSPosed module that unlocks debug and hidden features in Samsung Health and relaxes selected device and region restrictions. It also includes watch-related support for Samsung Health Monitor and Galaxy Watch Manager.

## Features

- **Developer mode**: Opens Samsung Health debug features and the developer settings entry in About. Enabled by default.
- **Region spoof**: Changes the Samsung Health account region to the selected country.
- **Hidden features**: Tries to show entries for animated reports, shoe mileage, camera OCR, vitals, and vitality.
- **Health Assist and ScanMeal**: Relaxes selected device and region checks. Availability still depends on Samsung's servers.
- **Perimenopause assessment**: Shows the assessment and retest entries without changing existing cycle records.
- **Watch blood-pressure compatibility**: Lets non-Samsung phones try to enable watch blood pressure. Official apps, a compatible watch, and cuff calibration are still required. Measurements are never fabricated. Sleep apnea also checks the watch firmware and region, so it may remain unavailable.
- **Hide launcher icon**: Hides the module from the launcher while keeping settings available from LSPosed.

## Upgrading to 2.0.2

Version 2.0.2 uses the new package name `dev.alt0191.shealthtweak`, so it cannot update an older installation directly. Uninstall the old module, install the new APK, then enable the new module and select its scopes again in LSPosed. Previous switches must also be configured again.

## Installation and use

1. Install the APK and enable `dev.alt0191.shealthtweak` in LSPosed.
2. Select **Samsung Health** at minimum. For watch features, also select **Samsung Health Monitor** and **Galaxy Watch Manager**.
3. Open SHealth Tweak and choose the features you want.
4. Tap **Apply and restart** so the related apps reload their settings.

## Download

Download the latest APK from [GitHub Releases](https://github.com/alt-0191/shealth-tweak/releases/latest).

## Compatibility

- Android 10 or newer with LSPosed.
- Samsung Health 7.x international. The mainland China version is not supported.
- Watch blood-pressure support targets Samsung Health Monitor 1.5.4.004 and Galaxy Watch Manager 2.2.11.
- Some features depend on the Samsung account, region, servers, and watch firmware. Samsung app updates may require a module update.

## Build

```bash
./gradlew testDebugUnitTest assembleRelease
```

## License

MIT
