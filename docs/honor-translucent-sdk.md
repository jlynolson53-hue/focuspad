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
3. **液态玻璃效果不明显（已定位并修复遮挡）**
   - 设备：荣耀 ROD2-W69，MagicOS 11.0.0（Android 17）。应用内实测 SDK 配置：`support=true config=true level=0(高端) material=2(液态玻璃) mode=3 liquid=true`，走的是高端液态玻璃分支，没有降级。
   - 根因（应用侧遮挡）：
     1. `Frost` 弹窗把内容根布局设了 0xba/0xa8 不透明度的背景，玻璃层被盖住；
     2. 弹窗窗口没有开启跨窗模糊（`setBackgroundBlurRadius`）；
     3. `Appearance.chip` 给按钮自身画了 tint 背景，同样遮挡玻璃；
     4. 滚动内容被 padding 裁剪，不会滚到导航栏下方，玻璃背后只有纯渐变背景。
   - 修复（versionCode 25）：弹窗内容背景透明并恢复 `setBackgroundBlurRadius(dp(30))`；chip 被玻璃包裹时背景清空；`clipToPadding=false` 让内容可滚到导航栏下；玻璃参数保持 LIQUID/BIG（弹窗）与 SMALL+GENERAL（导航/按钮）。
   - 说明：荣耀原生界面背后是壁纸/内容，通透效果建立在可模糊的背景上；纯色或近白渐变背景上玻璃本身就不会明显。
4. **版本号**
   - 1.9.3：versionCode 25（versionName 1.9.3；含弹窗玻璃层与遮挡修复、弹簧动效、编辑弹窗/按钮样式调整与时长选择局部刷新）；此前 1.9.2 SDK 集成版为 versionCode 16。

## 验证

```bash
bash build.sh
adb install -r out/FocusPad.apk
```

安装后点底部「待办 / 锁机 / 统计」不闪退即通过；玻璃效果需在设备上目视检查。
