# Touhou Little Maid AIC

这是基于 [Touhou Little Maid 1.21 的 ad41f45](https://github.com/TartaricAcid/TouhouLittleMaid/tree/ad41f45533cdb12cbe81746407e4c8ca17a7e1bd) 的 NeoForge 26.1.2 开发分支。请使用独立测试目录和新世界。未验证从旧版世界直接升级。

## 安装

- 使用 Java 25、Minecraft 26.1.2 和 NeoForge 26.1.2.126。客户端与独立服均需单独安装含 `flywheel_aic [1.0.7.5,1.1)` 的 [Flywheel-AIC](https://github.com/dalizi2333/Flywheel-AIC/tree/26.1.2/gpu-item-vertices) 和本模组。整个实例只放一份后端。官方 Flywheel 单独安装不能提供所需接口。
- 模组 ID 只有 `touhou_little_maid_aic`，与原 `touhou_little_maid` 互斥。物品、实体、模型、材质、翻译和数据包继续用 `touhou_little_maid` 命名空间。原有的直接绘制层、动画扩展与部分可选集成没有二进制兼容保证。
- 可选配套为 [YSM-AIC](https://github.com/dalizi2333/YesSteveModel/tree/codex/26.1.2-gpu-vertices/neoforge) 3.0.1-gpu-dev、[TaCZ-AIC](https://github.com/dalizi2333/TaCZ_Renovated/tree/codex/26.1.2-flywheel) 1.2.0 和 [SlashBlade-AIC](https://github.com/dalizi2333/SlashBlade_Resharped/tree/codex/26.1.2-flywheel) 2.2.3。使用这些模组时也要满足各自双端依赖。服务端无需安装光影或客户端图形库。

## 模型与联动

服主可用 [Flywheel-AIC 的会话外观](https://github.com/dalizi2333/Flywheel-AIC/blob/26.1.2/gpu-item-vertices/docs/protected-actors.md) 为 `touhou_little_maid:body` 按观察者和女仆实体 UUID 指定自制 FWS1/FWS2 模型。授权模型需要匹配当前基岩骨架的分组名。匹配时优先展示会话外观，继续使用女仆动作和装备挂点。撤权或不匹配时恢复已选的本地 YSM 角色或普通女仆。未授权客户端不接收该外观数据。

在自己的女仆背包界面点击 YSM 按钮，选择本地明文模型和纹理并确认。目录来自 YSM-AIC 的本地衣橱。选择原版可恢复女仆本来的模型。

**模型目录名和纹理序号会同步给服务器、写入女仆存档并发给跟踪者。** 不要用含隐私信息的目录名。每个观察者按自己的本地目录解析。没有同名模型、模型仍在加载或无法使用时显示女仆原外观。目录名一致不保证内容一致。这里不会发送 YSM 文件、查询付费授权或借用玩家的会话模型。服务器会复核 UUID、存活状态、距离、所有权和换装权限。玩家自己的衣橱偏好保持独立。

普通角色与家具走本分支的基岩模型动画和 Flywheel-AIC 静态网格。根据资源包的 `is_gecko` 标记读取相应动画文件，使用下游表达式、动作和弹簧实现。原有 GeckoLib 源码不参与构建。本分支没有修改或分发新版 GeckoLib。角色姿态、动作驱动和物品逻辑在宿主执行。世界绘制复用按需上传的网格，GUI、发光轮廓、光影包以及不适用的材质保留宿主路径。YSM 身体只在提交成功时接管，刚性握点不可用时保留宿主挂点。新版 YSM-AIC 在光影开启时将女仆身体送入实体和阴影阶段，参与场景光照、投影和景深。旧版 YSM-AIC 缺少提交接口时继续使用原调用。

## 构建与复测

构建时需要四份已构建的配套 JAR。默认查找相邻工作目录，可用 Gradle 属性覆盖。四份模组都只用作编译依赖。运行时将 Flywheel-AIC 作为独立 Mod 加载。使用不带 `-thin` 的产物。Nashorn 以独立模块保留，音频和 YAML 库由本项目的打包任务处理。

```powershell
./gradlew.bat check shadowJar "-PflywheelJar=$fw" "-PysmJar=$ysm" "-PtaczJar=$tacz" "-PslashbladeJar=$blade"
```

以下命令从 Flywheel-AIC 仓库根目录运行。变量是对应 JAR 的绝对路径。脚本创建临时独立服和客户端，原始日志、模型和截图只留在本机。将 `touhou_little_maid.offline` 设为 true 可跳过可选的下载列表联网刷新。

```powershell
$run = './neoforge/src/verification/actors/run.ps1'
$src = '../TouhouLittleMaid/verification'
& $run -Mode host -Sources "$src/actors" -Mods $maid,$fw -HostProperty touhou_little_maid.aic.host
& $run -Mode flywheel -Sources "$src/actors" -Mods $maid,$fw,$ysm
& $run -Mode flywheel -Sources "$src/catalog" -Mods $maid,$fw
# $isolatedConfig 指向一份独立的 yes_steve_model 目录，包含自备明文模型 custom/actor-local/ysm.json 及配套文件。
& $run -Sources "$src/ownership" -Mods $maid,$fw,$ysm -SecondViewer -ViewerAConfig $isolatedConfig
& $run -Mode flywheel -Sources "$src/equipment" -Mods $maid,$fw,$ysm,$blade,$tacz -Language zh_cn -Width 1280 -Height 720
```

[7 项单测](src/test/java/com/github/tartaricacid/touhoulittlemaid)检查动画文件、缺省值、实例隔离、时钟、包编解码、本地目录和双端类型边界。[真实场景](verification)分别覆盖任务与存档、目录逐组绘制、背包换装和武器联动。双客户端测试只把上述目录复制给 A，验证主人的选择可以读回，缺少本地模型的 B 保留普通身体、无权替主人改选。参考[主线实测与限制](https://github.com/dalizi2333/Flywheel-AIC/blob/26.1.2/gpu-item-vertices/docs/actor-rendering.md)。

目前未逐个比对所有人物与原版的动画、粒子、音效和特殊外观。未覆盖完整 Molang、第三方渲染回调、旧 KubeJS、Curios、JEI、Jade、Patchouli 等集成。AI 任务验证不包括外部聊天、语音服务和下载站。服务端保护模型的分发也未接入女仆通道。

## 许可

保留上游的[代码 MIT 声明](LICENSE)和[项目许可标记](gradle.properties) `MIT / CC BY-NC-SA 4.0`。模型、贴图、音频和第三方库按各自声明处理。此分支没有为这些资源另行授权。
