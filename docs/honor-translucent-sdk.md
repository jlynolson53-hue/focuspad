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
3. **液态玻璃效果不明显（未完全解决）**
   - 设备：荣耀 ROD2-W69，MagicOS 11.0.0（Android 17）；系统通透已开（`transparency_value=100`、`transparency_material=2`、`systemui_current_transparent_mode=1`）。
   - 已做：子 View 透明、改为 `SMALL + GENERAL` 参数。
   - 现状：效果仍偏淡，待继续排查（可尝试显式 `setMaterialType(HnMaterialType.LIQUID_GLASS)`、调整 `setTransparencyLevel`、或改用 `HnGradientBlurEffect` 等）。
4. **版本号**
   - 1.9.3：versionCode 20（versionName 1.9.3；含弹窗玻璃层、弹簧动效、编辑弹窗/按钮样式调整与时长选择局部刷新）；此前 1.9.2 SDK 集成版为 versionCode 16。旧包（versionCode ≤ 12，或 CI 里仍是 1.8.1 的 artifact）在已装 16 的平板上安装会提示“此应用已存在较高版本”。

## 验证

```bash
bash build.sh
adb install -r out/FocusPad.apk
```

安装后点底部「待办 / 锁机 / 统计」不闪退即通过；玻璃效果需在设备上目视检查。
