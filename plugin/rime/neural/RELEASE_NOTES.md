# 发布说明

## 主程序 v0.1.8 — 2026-12-12

主程序完整版本：`v0.1.8-0-gd4b962ac`，构建与标签提交：`d4b962acd175044b92b48eed3f0e3cecf26a707a`。

- 空格左右滑动进入拼音编辑并将拼音栏放大到 1.5 倍；首次向右滑动从第一个字母后开始（如 `h|h`），后续滑动继续移动光标。点击定位与滑动使用同一串行操作队列。
- 剪贴板图片支持多选分享、加入中转站和批量删除副本，删除支持撤销；新增可选的图片长按菜单，保留已选图片。多选栏移到底部，勾选时不重绑整张卡片、不改变列表尺寸。
- 修复拥有媒体管理权限时截图清理仍逐张请求的问题：Android 11 及以上使用系统批量删除，每批最多 2000 项；清理原图继续保留剪贴板副本。
- 修复最近表情页在重复点击时换位及退出后刷新、快捷粘贴建议居中、窄屏标题与操作按钮重叠，以及键盘隐藏时遗留的剪贴板菜单和待分享任务。

| 主程序 APK 架构 | versionCode |
| --- | --- |
| armeabi-v7a | 161 |
| arm64-v8a | 162 |
| x86 | 163 |
| x86_64 | 164 |

验证：四种 ABI Debug 构建通过，39 项 JVM 单元测试通过，Android 回归测试源码编译通过。本次未安装 Debug，也未运行 instrumentation 测试或真实图库删除测试。四个 Release APK 均验证发布签名、ELF 架构、资源清单及 SHA-256；arm64 Release 已在现有手机同签名覆盖安装，保留原有数据和默认输入法。其他架构本次仅构建及静态验证。

增强 Rime 插件未更新，继续使用 [GitLab v0.1.6 的 arm64 插件](https://gitlab.com/xusu616/fcitx5-android-chinese-ime-lm/-/releases/v0.1.6/downloads/org.fcitx.fcitx5.android.plugin.rime.neural-v0.1.6-0-g665833f4-arm64-v8a-release.apk)，源码提交仍为 `665833f4e5d41bbb2cadbd4b2da16d8ac24ae6b3`。上述拼音编辑依赖该增强插件的可编辑拼音接口；普通插件和其他输入法继续使用原有方向键行为。本次不增加插件或其他架构的实机兼容性结论。

下载对应架构的主程序 APK，使用 `SHA256SUMS.txt` 校验文件。

## 主程序 v0.1.7-7-g206f72c7 — 2026-12-06

- APK 构建提交与发布标签目标为 `206f72c7f0c4abb0e6eee80c59a5c1844403a500`；仅发布主程序 `armeabi-v7a`、`arm64-v8a`、`x86`、`x86_64`，versionCode 分别为 `151`、`152`、`153`、`154`。
- 快速粘贴建议和展开工具栏均保留表情入口；恢复上次 Emoji/颜文字分类、页码和最近使用页，修复历史页缓存不刷新。
- 长按菜单使用带圆角的 Material 3 DropdownMenu，对齐旧系统菜单的 196dp 最小宽度、字体、图标间距与系统主题颜色；菜单本身不直接从键盘壁纸取色。
- 剪切板右上角新增截图原图清理，显示数量并二次确认；仅删除现存剪切板截图对应的系统原图，保留剪切板副本及固定状态，不纳入确认后新截的图片。
- 32 项 JVM 单元测试、独立包内存数据库的图片/固定记录保留测试通过；四种 ABI Release 已验签并核对 ELF/资源清单。未使用用户真实图库进行删除测试，不增加未验证架构的实机兼容性结论。
- 增强 Rime 插件未更新，继续使用 [GitLab v0.1.6 的 arm64 插件](https://gitlab.com/xusu616/fcitx5-android-chinese-ime-lm/-/releases/v0.1.6/downloads/org.fcitx.fcitx5.android.plugin.rime.neural-v0.1.6-0-g665833f4-arm64-v8a-release.apk)；版本及源码仍为 `v0.1.6-0-g665833f4` / `665833f4e5d41bbb2cadbd4b2da16d8ac24ae6b3`。

## 主程序 0.1.7 — 2026-11-24

- 本次仅更新主程序，**增强 Rime 插件没有更新**，不重复上传插件 APK。GitHub 和 GitLab 均继续使用 [GitLab v0.1.6 的插件 APK](https://gitlab.com/xusu616/fcitx5-android-chinese-ime-lm/-/releases/v0.1.6/downloads/org.fcitx.fcitx5.android.plugin.rime.neural-v0.1.6-0-g665833f4-arm64-v8a-release.apk)。插件源码提交仍为 `665833f4e5d41bbb2cadbd4b2da16d8ac24ae6b3`，完整版本仍为 `v0.1.6-0-g665833f4`，仅提供 `arm64-v8a`。
- 主程序提供 `armeabi-v7a`、`arm64-v8a`、`x86` 和 `x86_64`，versionCode 分别递增为 `151`、`152`、`153`、`154`。完整构建版本与提交见本次 Release 说明及 APK 元数据。
- 顶部出现图片或文字剪贴板建议时，左侧表情键临时恢复为箭头，支持建议与工具栏双向切换；建议用完或超时后恢复表情键。
- 长按快捷建议复用剪贴板列表的菜单：图片显示固定、复制、分享、删除四项，文字另外提供编辑。删除保留撤销操作，两个入口共用操作状态。
- 点击和长按绑定当前显示的条目；长按前刷新固定和删除状态，切换界面或输入框时关闭旧菜单，避免操作到刚更新的其他条目。
- 本次不增加插件或新架构的真机兼容性结论。构建与验证结果见本次 Release 说明。

## 主程序 v0.1.6-1-g5aee28a0 — 2026-11-23

- 本次仅更新主程序。增强 Rime 插件没有更新，继续使用上一版 `v0.1.6` Release 中的插件；本次不重复上传插件 APK。
- 主程序构建基线为 `5aee28a02d158346da77d470eab0f121e405bf77`，提供 `armeabi-v7a`、`arm64-v8a`、`x86` 和 `x86_64`，versionCode 分别为 `141`、`142`、`143`、`144`。
- 截图删除确认返回按请求与原编辑器恢复剪贴板窗口，切换输入框或应用时清理旧请求，避免全局时间窗口影响新输入会话。
- 保留构建时已有的剪贴板图片缩略图缓存和 Rime 拼音光标 API 显式代理修复。主题迁移测试已按当前 2.1 格式校验新增候选颜色。
- 已核对四个主程序 APK 的版本、ABI、newjks 签名及 SHA-256，Android Java/Kotlin 检查和 19 项单元测试通过；本次未重新构建插件或新增真机兼容验证。

## 0.1.6

- 主程序 Release 提供 `armeabi-v7a`、`arm64-v8a`、`x86` 和 `x86_64`，versionCode 分别为 `141`、`142`、`143`、`144`。
- 增强 Rime Release 使用 Rime 1.16.1，提供 `arm64-v8a`，versionCode 为 `142`。拼音栏点击编辑需要安装同一 `v0.1.6` 提交构建的 arm64 主程序和增强插件。
- 拼音栏用 `'` 标出自动音节边界。点击栏内拼音时字号放大至 1.5 倍，并在对应位置编辑。修复 Android 未将键盘上方的拼音栏纳入触摸区域的问题。
- 完整单字和混合简拼词按 Rime 记录的选词次数换位。自定义短语支持 `嗯哼=eh`、`有=u=3` 及原有 Tab 格式。
- Emoji 面板的 🚘 分类在 💧 旁增加 💦。
- arm64 真机独立原生回归覆盖候选学习、拼音光标和等号短语。触摸区域修复通过独立代码审查，真机点击验证待完成。

## 0.1.4 历史说明

### Rime Chinese IME LM 0.1.4 — host Fcitx5 0.1.3 / 048f581c / arm64-v8a

插件基础版本名为 `0.1.4`，基础版本码从 11 升至 12；按项目 ABI 编码规则，arm64 APK 的 versionCode 从 `112` 升至 `122`。Git 提交后缀和构建环境的显式覆盖仍保留。下文的 `0.1.3 / 112` 指兼容的官方主程序，不是本插件的新版本号。

本次增加跨排邻键、同音节两处误按、两步键位纠错及完整组合候选。修复滤镜默认配置区的读取，使各项功能可在方案 custom.yaml 中独立关闭；开关表见 [README](README.md#每项功能都可独立关闭)。交换搜索合并重复的前缀查找。保留原首选排序；“我再打点字”已进入完整候选，但尚不能稳定排到首位。模型仍为原 4M INT8 权重，未重新训练。

## 兼容范围 / Compatibility

**此 APK 仅适配以下已验证组合：**

- 官方 Fcitx5 Android：`0.1.3-0-g048f581c`，versionCode `112`。
- 主程序提交：`048f581c652367567b8ee5c28c5163b805288895`。
- 架构：`arm64-v8a`。
- 内含 Rime：1.16.1，匹配该版本官方预编译库及 Android 补丁。

**其他 Fcitx5 Android 版本、Debug 主程序及其他 CPU 架构尚不支持，请勿混装。** Rime 内部 C++ 接口存在版本和补丁依赖，不能只看 Android 版本或“Rime 1.x”判断兼容。

**This APK targets official Fcitx5 Android `0.1.3-0-g048f581c` (versionCode 112), Release, arm64-v8a only. Other host versions, Debug builds and architectures are unsupported.**

## 功能

- 离线 4M INT8 中文模型，权重文件 4,486,280 字节。
- 对 Rime 已有的生成句候选进行重排，保留前缀、补全、选词上屏和后续候选。
- 原版 Fcitx5 Android 主程序无需修改。
- Rime 方案开启 `translator/enable_correction: true` 后，可向模型提供内置纠错产生的候选；它仍不能保证修正所有拼写错误。
- 新增混合简拼词典候选：`shuo` 保留“说”首选，并补充“生活”等真实词条；同类 `shui → 社会`、`fan → 方案` 等 23 项诊断进入前 16 项。可用 `chinese_ime_lm/enable_mixed_abbreviations: false` 独立关闭；不依赖模型或拼写纠错总开关。

## 安装与启用

1. 确认主程序完整版本和 ABI，先备份 Rime 用户目录。
2. 安装本 APK，停用官方 Rime 插件，保留其安装和数据。
3. 将模型滤镜合并到所用方案的 `.custom.yaml`，放在 `uniquifier` 前；需要拼写纠错时再启用内置纠错。保留已有配置和注释。
4. 重新部署 Rime，并重启 Fcitx 实例。

增强插件包名：`org.fcitx.fcitx5.android.plugin.rime.neural`。详细配置和恢复步骤见 [README](README.md)。

## 已验证与限制

- Android 真机原生测试通过：滤镜构造、候选重排、词典保护、候选尾部和选词上屏。
- 开启内置纠错的雾凇方案副本中，`haoyourenma`、`wixihuanni` 得到“还有人吗”“我喜欢你”首选。这是个例验证，不是整体准确率评测。
- 在不含个人手写纠错规则的独立方案副本中，51 组键盘误按音节目标全部可达；`haijeyi` 首选“还可以”。另验证交换路径、原生/邻键/多误按/较远键位/交换/关闭共 6 组配置，24 项开关断言通过。生成了候选不等于一定首选，见 [纠错诊断](CORRECTION.md)。
- 0.1.4 此次验证使用独立 Android 原生程序；插件说明资源通过 Android 资源编译。完整 APK 的打包、安装及界面显示需用实际产物复核。
- 一次原生对照测试中，模型加载和推理后的额外 RSS 约 5.2 MiB；不包含输入法主程序和词库，具体占用随会话和设备变化。

## 授权与源码

原创神经重排集成代码采用 [MIT](LICENSE)。上游 Fcitx5 Android 文件及其修改保留 LGPL 声明；推理参考实现和权重保留 Apache-2.0，Rime 头文件保留 BSD-3-Clause，其他组件和词库保留各自授权。完整 APK 包含多种授权，范围见根目录 [NOTICE](../../../NOTICE)。

源码仓库：https://github.com/rD227/fcitx5-android-chinese-ime-lm
