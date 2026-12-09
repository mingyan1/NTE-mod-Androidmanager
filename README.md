# 异环模组管理器

NTE / 异环（com.hottagames.yh.laohu）的模组管理工具，需要 Root 或 Shizuku 才能读写游戏的模组目录。

## 功能

- **已启用 / 未启用** 两个分类，分别读取游戏 `~mods` 目录和 `/storage/emulated/0/NTE mod/`
- 自动把同名的 `.pak` / `.ucas` / `.utoc` 合成一条记录，显示合计大小
- 停用：把三个文件打包成 `<名字>.zip` 移到 `NTE mod`；启用：解压回游戏目录
- 清除：删除该模组的全部文件
- 备注：给模组起自己的名字，列表里显示备注 + 原名
- 导入：选择 zip，递归查找其中的 pak/ucas/utoc 并写入游戏模组目录
- 支持 Root 与 Shizuku 两种提权方式，设置页可查看存储、通知权限

## 目录约定

| 用途 | 路径 |
| --- | --- |
| 已启用 | `/storage/emulated/0/Android/data/com.hottagames.yh.laohu/files/HT/Content/PatchPaks/~mods/` |
| 未启用 | `/storage/emulated/0/NTE mod/` |

## 构建

需要 JDK 21 与 Android SDK 37。

```bash
./gradlew :app:assembleDebug     # 调试包
./gradlew :app:assembleRelease   # 发布包，需要在 ~/.gradle/gradle.properties 配置 KEYSTORE_*
```

## 源码与许可

本项目以 **GNU General Public License v3.0** 发布，完整文本见 [LICENSE](LICENSE)。

界面与基础结构基于 [KernelSU Style UI Kit](https://github.com/chenaizhang/KernelSU-Style-UI-Kit) 修改，
修改内容见提交历史；如需分发本项目的衍生版本，请同样以 GPLv3 提供源码。

发布版本对应的源码地址：
<https://github.com/mingyan1/NTE-mod-Androidmanager>

## 免责声明

仅用于管理本地模组文件，不修改游戏本体。使用 Root 或 Shizuku 存在风险，请自行评估。
