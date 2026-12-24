# 荣耀通透控件 SDK 集成说明

## 来源与版本

- 文档：<https://developer.honor.com/cn/docs/translucent/guides/integration>
- API 参考：<https://developer.honor.com/cn/docs/translucent/reference/api-reference>
- SDK：Translucent Component Kit `11.0.0.134`
  - 下载：<https://contentplatform-drcn.hihonorcdn.com/developerPlatform/hnvisualeffect-11.0.0.134/hnvisualeffect-11.0.0.134.aar>
  - 仓库文件：`deps/hnvisualeffect-11.0.0.134.aar`
  - SHA-256：`60fda147e308baa57168845d2e6d2ca03c77defc16ab7e73466bec2d42f4d8fc`
- Skill 包：<https://contentplatform-drcn.hihonorcdn.com/developerPlatform/uikit_hnvisual/uikit_hnvisual.zip>
  - SHA-256：`3146aff036557f2c97148ba1a6c19c172352d073525997f008d651ad1fcd5352`
- 运行时依赖（SDK 内部引用，但 AAR 未打包）：
  - `deps/androidx-dynamicanimation-1.0.0.aar`（`HnScalingEffect` 引用），SHA-256 `ce005162c229bf308d2d5b12fb6cad0874069cbbeaccee63a8193bd08d40de04`
  - `deps/androidx-collection-1.1.0.jar`（`AnimationHandler` 引用），SHA-256 `632a0e5407461de774409352940e292a291037724207a787820c77daf7d33b72`

## 构建集成（无 Gradle）

AAR 的清单只有 `package`，没有组件/权限，无需合并清单。`prepare.py` 负责：

1. 把 `deps/*.aar` 解包到 `out/aar/<name>/`；
2. 以应用 `res/` 为底，合并各 AAR 的 `res/` 到 `out/res/`，重名文件追加 `_aar` 后缀（当前为 `values/strings.xml`）；
3. `build.sh` 与 `.github/workflows/build.yml` 把 `out/aar/*/classes.jar` 加入 ECJ classpath 与 D8 输入，资源目录改为 `out/res/`。

## 代码接入

- `Appearance.wrap(Main, View nav)` 直接调用 `HnVisualEffectLayout` / `HnGlassEffect`，配置：
  - `setFollowSystemSettings(true)`、`setAdaptToBackground(true)`
  - `setWidgetSize(HnWidgetSize.SMALL)`、`setSceneType(HnSceneType.GENERAL)`
  - `host.setRadius(dp(31))`
  - 异常时回退为普通导航背景。
- `Motion.Rail` 在 `nativeGlass` 时不再画底板和外框（只画选中项滑块），避免遮挡容器下方的玻璃效果。

## 遇到的问题与处理

1. **点击底部导航直接闪退**
   - 崩溃：`java.lang.NoClassDefFoundError: androidx.collection.SimpleArrayMap`
   - 栈：`HnVisualEffectLayout.dispatchTouchEvent → HnScalingEffect.handleActionDown → SpringAnimation.start → AnimationHandler`
   - 处理：加入 `deps/androidx-collection-1.1.0.jar`。
2. **AAR 资源合并冲突**
   - AAR 自带 `res/values/strings.xml` 与应用的 `strings.xml` 同名，直接合并会覆盖应用资源（缺 `@string/desc`）。
   - 处理：`prepare.py` 对重名文件加 `_aar` 后缀。
3. **液态玻璃观感问题（遮挡 + 深浅色 + 通透度）**
   - 设备实测 SDK 配置：`support=true config=true level=0(高端) material=2(液态玻璃) mode=3 liquid=true`，走高端液态玻璃分支；框架类 `HnMaterialManager`/`HnLiquidGlassMaterial` 存在且 `setHnMaterial(View, HnMaterial, HnMaterialOpt)` 签名匹配。
   - 遮挡修复：`Frost` 弹窗内容根布局背景改为透明、`Appearance.chip` 被玻璃包裹时清空背景、滚动内容 `clipToPadding=false` 可滚到导航栏下；去掉无效的 `setBackgroundBlurRadius`（v26/v27 截图逐字节相同，模糊来自 SDK 材质本身）。
   - 深浅色修复：SDK 用 `targetView.getContext()` 的 Configuration `uiMode` 取浅/深色，系统深色+应用浅色时玻璃仍深灰；`Appearance.forGlass()` 用 `createConfigurationContext` 覆盖 `uiMode` 以匹配应用外观设置。
   - 通透度：弹窗改用 `BIG + IMMERSIVE` 液态玻璃预设（模糊 32dp、更透明）并 `setInteractive(true)`；导航/按钮保持 `SMALL + GENERAL`。
   - 备注：SDK 公开 API 只提供预设（材质/尺寸/场景），折射 0.3、厚度 0.62 由系统预设决定，不能单独调；"玻璃感"在近白纯渐变背景上不明显，原生界面背后是壁纸或滚动内容。
4. **版本号**
   - 1.10.0：versionCode 32（思源宋体 Song 字体 + Plans 进度条/滑块更新，保留 1.9.3 的玻璃修复）；此前 versionCode 31 为合并 Plans 的版本。此前 1.9.3：versionCode 30（versionName 1.9.3；含弹窗玻璃层与遮挡修复、弹簧动效、编辑弹窗/按钮样式调整与时长选择局部刷新）；此前 1.9.2 SDK 集成版为 versionCode 16。

## 验证

```bash
bash build.sh
adb install -r out/FocusPad.apk
```

安装后点底部「待办 / 锁机 / 统计」不闪退即通过；玻璃效果需在设备上目视检查。

## 后台保活与到点收尾

- `Keep extends DeviceAdminService`（清单注册 `android.app.action.DEVICE_ADMIN_SERVICE`）：设备所有者身份下由系统绑定并保持连接，进程按前台/重要级对待，避免切后台或息屏后被系统优先回收。
- 单次专注到点由 `Schedule.arm()` 设 `AlarmManager` `RTC_WAKEUP` 精确闹钟（action `local.focuspad.END`），`Restore` 收到后结束 journal、清理计划并恢复策略；`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` 会重新 arm 或立即收尾。手动结束、每日计划失败时 `disarm` 清掉闹钟。
- `DevicePolicyManager` 没有电池优化白名单接口，所以后台保活走 DeviceAdminService 绑定 + 精确闹钟，不依赖电池白名单。
