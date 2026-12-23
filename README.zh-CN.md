# SHealth Tweak

[English](README.md)

一个 LSPosed 模块，用来打开 Samsung Health 的调试和隐藏功能，并放宽部分设备和地区限制。手表功能还支持 Samsung Health Monitor 和 Galaxy Watch Manager。

## 功能

- **开发者模式**：直接打开 Samsung Health 的调试功能，并显示「关于」页里的开发者设置入口。默认开启。
- **地区伪装**：把 Samsung Health 识别到的账号地区改成所选地区。
- **隐藏功能**：尝试显示动画报告、跑鞋里程、相机 OCR、生命体征和活力等入口。
- **Health Assist 与 ScanMeal**：放宽部分设备和地区限制。功能是否可用仍取决于三星服务器。
- **围经期自评**：显示自评和重测入口，不会修改已有的周期记录。
- **手表血压兼容**：让非三星手机也能尝试启用手表血压。需要官方应用、兼容手表和袖带校准，不会伪造测量数据。睡眠呼吸暂停还会检查手表固件和地区，不一定能解锁。
- **隐藏桌面图标**：开启后从桌面隐藏本模块，仍可从 LSPosed 打开设置并恢复图标。

## 升级到 2.0.2

2.0.2 换用了新包名 `dev.alt0191.shealthtweak`，旧版无法直接覆盖升级。请先卸载旧模块，再安装新版，然后在 LSPosed 中重新启用并勾选作用域。原来的开关也需要重新设置。

## 安装和使用

1. 安装 APK，并在 LSPosed 中启用 `dev.alt0191.shealthtweak`。
2. 至少勾选 **Samsung Health**。使用手表功能时，再勾选 **Samsung Health Monitor** 和 **Galaxy Watch Manager**。
3. 打开 SHealth Tweak，选择需要的功能。
4. 点击 **应用并重启**，让相关应用重新加载设置。

## 下载

请从 [GitHub Releases](https://github.com/alt-0191/shealth-tweak/releases/latest) 下载最新 APK。

## 兼容性

- Android 10 或更高版本，需要 LSPosed。
- 支持 Samsung Health 7.x 国际版，中国大陆版不可用。
- 手表血压功能主要针对 Samsung Health Monitor 1.5.4.004 和 Galaxy Watch Manager 2.2.11。
- 部分功能取决于三星账号、地区、服务器和手表固件。三星更新应用后，相关功能可能需要等待模块适配。

## 构建

```bash
./gradlew testDebugUnitTest assembleRelease
```

## 许可

MIT
