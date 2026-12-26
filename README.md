# Astral Weave · 星织

一款为 **Minecraft 26.1 / NeoForge** 制作的原创冒险与科技向模组：开采星辉矿石，建造**星辉凝织机**，把星辉碎片和紫水晶凝织成星辉锭，再锻造星辉镐、可冲刺斩敌的**星步之刃**、追踪星标方块的**星图罗盘**，并调配**星辉灵药**。

![星织模组预览](docs/preview/items_preview.png)

- 模组 ID：`astralweave`
- 版本：`1.0.0`
- 目标游戏版本：Minecraft `26.1`（依赖声明范围 `[26.1,26.2)`）
- 加载器：NeoForge `26.1.0.19-beta` 或同系列更新版本（依赖声明范围 `[26.1.0.19-beta,)`）
- 构建插件：NeoForge 官方 ModDevGradle `2.0.151`（要求 `>= 2.0.134`）
- Java：25
- 许可证：MIT

## 安装

1. 安装 Minecraft 26.1 对应的 NeoForge `26.1.0.19-beta`（或同一 26.1.x 系列的更新兼容版本）。默认构建使用 `Minecraft 26.1 + NeoForge 26.1.0.19-beta`；同一份源码也已针对 `Minecraft 26.1.2 + NeoForge 26.1.2.130` 编译并通过 GameTest。
2. 将 [astralweave-1.0.0.jar](build/libs/astralweave-1.0.0.jar) 放入游戏目录的 `mods/` 文件夹。
3. 启动游戏。模组没有额外的前置依赖，客户端与专用服务器均可加载。

## 玩法

### 1. 采集星辉

- **星辉矿石**与**深层星辉矿石**会自然生成在主世界地下：每区块 5 次矿脉尝试，矿脉大小 6，高度范围 Y=-48～64，按所在岩层替换石头或深板岩。
- 必须使用**铁镐或更高级的镐**采集。普通采集掉落**星辉碎片**，受时运影响；精准采集会掉落矿石本身。用熔炉或高炉烧炼矿石也可得到星辉碎片。
- 星辉碎片同时也是凝织机的燃料，请留足库存。

### 2. 制作星辉凝织机

工作台合成，材料为铁锭、紫水晶碎片、红石块和**高炉**：

```text
I A I      I = 铁锭
R F R      A = 紫水晶碎片
A I A      R = 红石块
           F = 高炉
```

### 3. 使用星辉凝织机

- 放置后右键打开界面（176×190 的自定义面板，带实时星辉能量条、凝织进度条和数值读数）。
- 槽位布局：**左上为原料 A，右上为原料 B，左下为燃料，右侧金色标记槽为产物**；下方为玩家背包与快捷栏。
- 界面左侧竖条显示当前星辉储量（上限 1000），中间横条显示当前配方进度，进度条下方显示 `当前星辉/1000`。
- 只有放入匹配配方的原料后机器才会工作；有配方且星辉不足时会自动消耗燃料。原料被取走、配方改变或产物槽无法容纳产物时，进度会重置。
- 方块有 `LIT` 状态：工作时正面纹理点亮、发出 10 级光照，并可作为比较器信号源（输出当前星辉储量对应的模拟信号）。

**燃料**

| 燃料 | 每份提供星辉 |
| --- | ---: |
| 星辉碎片 | 240 |
| 紫水晶碎片 | 120 |

**凝织配方**

| 产物 | 原料 A（左上） | 原料 B（右上） | 耗时 | 消耗星辉 |
| --- | --- | --- | ---: | ---: |
| 星辉锭 ×1 | 星辉碎片 ×2 | 紫水晶碎片 ×1 | 8 秒（160 tick） | 120 |
| 星辉镐 ×1 | 星辉锭 ×3 | 钻石 ×1 | 12 秒（240 tick） | 240 |
| 星步之刃 ×1 | 星辉锭 ×2 | 紫水晶块 ×1 | 11 秒（220 tick） | 200 |
| 星辉灵药 ×1 | 萤石粉或紫水晶碎片 ×2 | 紫水晶碎片 ×2 | 10 秒（200 tick） | 160 |

> 凝织配方按 A、B 两个槽位分别匹配，不能交换；配方只在凝织机中生效，不显示在配方书里。配方由数据包 JSON 驱动（类型 `astralweave:astral_condensing`），可以用数据包添加、修改或移除。

### 4. 其他工作台合成

| 物品 | 配方 | 说明 |
| --- | --- | --- |
| 星辉锭块 | 3×3 星辉锭 | 可作信标基座；也可反向拆成 9 个星辉锭 |
| 星辉镐 | `III` / ` S ` / ` S ` | I=星辉锭，S=木棍 |
| 星步之刃 | `I` / `I` / `S` | I=星辉锭，S=木棍 |
| 星图罗盘 | ` A ` / `ACA` / ` F ` | A=紫水晶碎片，C=指南针，F=星辉碎片 |

### 5. 星辉装备与奇物

- **星辉镐**：1800 耐久、采掘速度 9、附魔等级 18，可采掘钻石镐能采的全部方块；用星辉锭修复，可正常附魔。
- **星步之刃**：一把能冲刺的剑。右键朝视线方向最多瞬移 **8 格**，路径上所有存活的敌对生物各受 **7 点伤害**；不会穿墙，冷却 **3.5 秒（70 tick）**，生效时消耗 1 点耐久并播放末影粒子与传送音效。具备剑类附魔与耐久属性（材料攻击加成 4、攻击速度修正 -2.4）。
- **星图罗盘**：右键搜索并锁定最近的“星标方块”，在聊天栏报告坐标与距离。搜索范围为水平 **64 格**、垂直 **±32 格**，只检查已加载区块。星标方块由 `astralweave:star_anchors` 方块标签定义，默认包含**星辉凝织机、磁石、避雷针、信标**（数据包可扩展）。锁定信息写入物品的 `lodestone_tracker` 组件，锁定时物品带附魔光效；再次右键可复核锁定目标（128 格内），**潜行 + 右键**清除锁定。搜索到目标时会播放磁石锁定的音效。
- **星辉灵药**：最多堆叠 16，饮用耗时 1.6 秒，饮用后获得**生命恢复 II 6 秒、伤害吸收 I 12 秒、夜视 30 秒**。即使饥饿值已满也可饮用；不返还玻璃瓶。

### 6. 进度

模组内置 4 个进度：根进度“星织”（获得星辉碎片）、分支“织星成锭”“绘制星图”“刃尾拖曳星光”。游戏内提供简体中文与英文两套完整本地化。

## 配方速查

```text
星辉凝织机              星辉锭块                 反向拆解
I A I                   ###                     ### ×1 → 9 个星辉锭
R F R                   ###
A I A                   ###

星辉镐                  星步之刃                 星图罗盘
I I I                   I                        . A .
. S .                   I                        A C A
. S .                   S                        . F .
```

（`.` 表示空格）

## 验证

项目使用 NeoForge 的 **GameTest** 框架做服务端集成验证，测试文件为 [AstralGameTests.java](src/main/java/com/astralweave/test/AstralGameTests.java)，由模组主类注册到 `RegisterGameTestsEvent`：

1. `astral_condenser_crafts_astral_ingot`：在真实世界中放置凝织机，放入 2 星辉碎片、1 紫水晶碎片和 1 星辉碎片燃料，等待 190 tick 后断言产物为星辉锭、原料与燃料耗尽、剩余星辉为 120、方块熄灭。
2. `astral_condenser_capped_refuel`：构造 900 星辉的临界状态并投入碎片，断言星辉被钳制为 1000、燃料恰好消耗 1 个、不会溢出；同时断言满/空星辉时比较器输出分别为 15/0。
3. `recipes_match_expected_results`：通过服务端 `RecipeAccess` 校验凝织星辉锭配方的时间与星辉消耗，并验证工作台星步之刃、星辉锭块配方及产物，以及星辉矿石的熔炉烧炼配方。
4. NeoForge 自带的 `minecraft:default` 环境测试。

本机最后一次运行结果：在默认目标 `Minecraft 26.1 + NeoForge 26.1.0.19-beta` 下，服务端共加载 `1529` 条配方，`4 GAME TESTS COMPLETE IN 823.7 ms`，`All 4 required tests passed :)`，随后 `build` 成功。该版本此前也在 `Minecraft 26.1.2 + NeoForge 26.1.2.130` 上完成过兼容编译与 GameTest。全部 15 张 PNG（6 个物品、8 张方块纹理、1 张 176×190 GUI 贴图）均已生成，并通过模型/贴图引用与尺寸校验。

资源修复后还通过 ModDevGradle 的开发客户端进入了实际世界作目视检查：物品栏图标、手持物、星辉矿石、星辉锭块和放置的星辉凝织机均显示正确的像素纹理，未见紫黑缺失模型，日志也没有缺失模型/物品定义告警，见[客户端实机截图](docs/preview/client_verified.png)。凝织机的自定义容器界面按 26.1 的 `GuiGraphicsExtractor` / `AbstractContainerScreen` API 编写、注册并编译通过，但本次目视检查未打开该界面逐项点检；若在整合包中发现界面显示问题，请以日志/截图反馈。

## 从源码构建

环境准备：

- JDK 25（Gradle toolchain 指向 Java 25；仅安装旧版 JDK 时 Gradle 会尝试自动下载工具链）。
- 首次构建需联网下载 Gradle 9.2.1、NeoForge 26.1.0.19-beta 及 ModDevGradle 2.0.151 依赖。项目已包含 Gradle Wrapper。

在项目根目录执行：

```powershell
.\gradlew.bat build
```

Windows PowerShell 中也可以使用本机已安装的 Gradle 9.2.1：

```powershell
gradle --no-daemon build
```

产物位于 `build/libs/astralweave-1.0.0.jar`。其他常用任务：

```powershell
.\gradlew.bat runClient           # 启动开发客户端
.\gradlew.bat runServer           # 启动开发专用服务器（需先在 run/eula.txt 接受 EULA）
.\gradlew.bat runGameTestServer   # 无头运行所有 GameTest 后自动退出
.\gradlew.bat clean build         # 清理后重新构建
```

### 网络受限环境的说明

在本项目的制作环境中，`services.gradle.org` 与 `maven.neoforged.net` 无法直连。因此本机改用已安装的 Gradle 9.2.1，并通过 [neoforged-mirror.init.gradle](gradle/neoforged-mirror.init.gradle) 把 Gradle 的 NeoForged Maven 请求重定向到官方 CDN `neoforged.forgecdn.net`：

```powershell
& 'C:\tools\gradle-9.2.1\bin\gradle.bat' --no-daemon --no-configuration-cache `
  --init-script gradle/neoforged-mirror.init.gradle --console=plain build
```

运行 GameTest 时，NeoFormRuntime 还会单独下载 `binarypatcher-4.0.12-fatjar.jar`；本机已将它缓存到 `~/.gradle/caches/neoformruntime/artifacts/net/neoforged/installertools/binarypatcher/4.0.12/`。正常联网环境不需要以上镜像步骤；若仍想使用镜像，把该 init 脚本放在命令行即可。

## 项目结构

```text
src/main/java/com/astralweave/
├─ AstralWeave.java                 模组入口、注册表与 GameTest 注册
├─ AstralWeaveClient.java           客户端入口与菜单界面注册
├─ block/AstralCondenserBlock.java  凝织机方块：朝向、点亮、比较器、ticker
├─ block/entity/AstralCondenserBlockEntity.java  机器逻辑、燃料、能量与 NBT
├─ client/AstralCondenserScreen.java  自定义 GUI 绘制
├─ item/AstralCompassItem.java      星图罗盘
├─ item/StarStepSwordItem.java      星步之刃
├─ menu/AstralCondenserMenu.java    服务端/客户端共享容器菜单
├─ recipe/                          自定义双输入凝织配方与序列化器
├─ registry/                        方块、物品、方块实体、菜单、配方、标签注册
└─ test/AstralGameTests.java        GameTest 集成测试

src/main/resources/
├─ assets/astralweave/              方块状态、方块/物品模型定义、16×16 贴图、GUI 贴图、中英文语言文件
└─ data/astralweave/                配方、进度、战利品表、世界生成、生物群系修饰器、标签

src/main/templates/META-INF/neoforge.mods.toml   NeoForge 元数据模板（Gradle 展开占位符）
tools/generate_assets.py            纯 Python 标准库生成全部 PNG 与预览图
tools/generate_data.py              生成全部 JSON 资源并校验引用
docs/preview/                       物品、方块、GUI 预览图
gradle/neoforged-mirror.init.gradle 可选的构建镜像辅助脚本
```

## 技术要点

- 使用 ModDevGradle `net.neoforged.moddev` 2.0.151 与 Gradle 9.2.1；`runGameTestServer`、`generateModMetadata` 均为插件标准用法。
- 26.1 的 `Identifier`、`RecipeAccess`、`RecipeSerializer` 记录式 `MapCodec`/`StreamCodec`、`ItemStackTemplate`、`ItemStack.OPTIONAL_CODEC`、`ValueInput`/`ValueOutput`、`GuiGraphicsExtractor` 等新 API 均已按实际的 NeoForge `26.1.0.19-beta` 与 `26.1.2.130` 类签名编译，无 Mixin，也不依赖内部实现。
- 机器数据通过 `ContainerData` 同步三组整数（星辉、进度、最大进度）；物品栏、进度、星辉持久化在方块实体中，读档时对能量与槽位做边界清洗。
- 配方完全由数据包驱动，可在 `data/<namespace>/recipe/*.json` 中按 `astralweave:astral_condensing` 类型扩展；输入计数 1–64、耗时 1–1200 tick、星辉 0–1000。
- 自带 GameTest 注册面向 26.1 的环境注册表：`RegisterGameTestsEvent.registerEnvironment` + `registerTest`，不依赖旧版 `@GameTest` 注解；测试实例类型通过 `MapCodec` 注册到 `TEST_INSTANCE_TYPE`，与注册表同步兼容。

## 重新生成资源

项目已包含构建所需的全部资源，通常无需重新生成。若修改了生成脚本：

```powershell
python tools/generate_assets.py   # 重绘所有 PNG 到 src/main/resources，并刷新 docs/preview
python tools/generate_data.py     # 重新生成所有 JSON 并校验交叉引用
```

需要 Python 3.10+；资源脚本仅使用标准库。执行后建议重新运行 `.\gradlew.bat runGameTestServer` 与 `build`。
