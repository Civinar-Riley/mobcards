# Mob Cards 生物卡牌

[English](README.en.md) | 中文

用可堆叠的卡牌捕捉生物，并在任意位置释放，完整保留生物状态。卡牌复用 [Bottled Mobs](https://github.com/Civinar-Riley/bottledmobs) 的生物数据格式与恢复逻辑，因此 Bottled Mobs 是必需依赖。

## 环境要求

- Minecraft 1.21.1
- NeoForge 21.1.268 及以上（21.1 系列）
- [Bottled Mobs](https://github.com/Civinar-Riley/bottledmobs) 1.4.7 及以上
- Java 21

## 玩法

- **捕捉：** 主手拿空卡右键或左键生物。卡牌从整叠中拆出一张，保存生物完整 NBT、自定义名称、变种、幼年状态；连同骑乘的生物会作为一整组收进同一张卡。
- **释放：** 主手拿装卡右键。对方块使用时，方块自身的交互优先；只有整组成员都成功进入世界后卡牌才会清空，失败时数据保留。
- **入罐：** 主手拿装卡右键 Bottled Mobs 的空罐，把卡内生物（含整组）转移进罐；空罐变成展示该生物的罐子，卡变回空白卡。
- **堆叠：** 空白卡最多 64 张；装了生物的卡为单张。
- **攻击：** 主手拿卡时不造成普通攻击；装卡只拦截攻击，不会误释放。副手卡牌不生效。

## 获取方式

- 纸加铜锭合成 4 张空白卡。
- 每位玩家首次以生存或冒险模式进入时获得 2 张空白卡。
- 地牢与废弃矿井的箱子有 8% 概率额外出现 1–2 张。
- 制图师学徒用 4 个绿宝石出售 2 张空白卡。

## 配置

`config/mobcards-server.toml`：

| 配置项 | 默认值 | 含义 |
| --- | --- | --- |
| `capture.allowGroupCapture` | `true` | 是否允许连同骑乘的生物整组捕捉 |
| `starter.starterCards` | `2` | 首次进服赠送的空白卡数量，`0` 为关闭 |

## 构建

Bottled Mobs 没有发布到公共 Maven，发行版 JAR 放在 `libs/` 中仅用于编译，不会打包进成品。

```
./gradlew build
```

开发客户端使用 `./gradlew runClient`，开发服务端使用 `./gradlew runServer`，游戏测试使用 `./gradlew runGameTest`。

## 许可证

MIT。生物捕捉数据与恢复逻辑由同样采用 MIT 的 Bottled Mobs 提供。
