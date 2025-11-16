# HCR Points Mod

一个基于Minecraft Forge 1.20.1的模组，实现了据点占领系统和玩家积分功能。

## 功能特性

### 据点系统
- 据点创建和管理
- 占领进度跟踪
- 占领范围可视化（客户端）
- 据点信息HUD显示

### 积分系统
- 玩家占领据点时获得积分
- 持续占领据点时定期获得积分
- 积分排行榜显示
- 客户端实时显示玩家积分

## 命令

- `/hcr point create <name>` - 创建一个新的据点
- `/hcr point remove <name>` - 删除指定名称的据点
- `/hcr point list` - 列出所有据点
- `/hcr point clear` - 清除所有据点和玩家积分
- `/hcr pointsall` - 显示积分排行榜

## 技术实现

### 核心组件

1. **CapturePointManager** - 服务端据点管理器
2. **ClientCapturePointManager** - 客户端据点管理器
3. **PlayerScoreManager** - 玩家积分管理器
4. **PacketHandler** - 网络数据包处理器
5. **HUDRenderer** - 客户端HUD渲染器

### 网络通信

- **SyncCapturePointsPacket** - 同步据点信息到客户端
- **SyncPlayerScorePacket** - 同步玩家积分到客户端

## 编译和部署

1. 使用 `./gradlew build` 编译项目
2. 生成的jar文件位于 `build/libs/` 目录
3. 将jar文件放入Minecraft的mods目录

## 版本信息

- Minecraft版本: 1.20.1
- Forge版本: 47.4.0
- 模组版本: 1.5.0
- 作者: Hydroceder