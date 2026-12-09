# 🌱 EvolvingMC

### 当怪物开始偷偷研究你的打法……

> 你用剑砍了十分钟，第二天，僵尸举起了盾牌。  
> 你靠弓箭放风筝，远处的身影却越跑越快。  
> 你搭起高塔想喘口气，低头看见墙上有东西正在往上爬。

**EvolvingMC** 是一个会“观察玩家习惯”的 Minecraft 生存 Mod。世界会经历五个阶段，怪物会针对你的近战、远程、搭高与格挡习惯发生变异；中期猎潮与裂殖区将压力推到顶点，而遗迹中的物资、猎化核心与反制装备，会让你重新掌握主动。

<p align="center">
  <img src="src/main/resources/assets/evolvingmc/textures/item/hunter_blade.png" width="48" alt="猎手重刃">
  <img src="src/main/resources/assets/evolvingmc/textures/item/quake_hammer.png" width="48" alt="震地战锤">
  <img src="src/main/resources/assets/evolvingmc/textures/item/suppression_arrow.png" width="48" alt="抑制箭">
  <img src="src/main/resources/assets/evolvingmc/textures/item/adaptive_chestplate.png" width="48" alt="适应胸甲">
  <img src="src/main/resources/assets/evolvingmc/textures/item/raid_core.png" width="48" alt="猎化核心">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-green" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/NeoForge-21.1.268%2B-blue" alt="NeoForge">
  <img src="https://img.shields.io/badge/Java-21-orange" alt="Java 21">
  <img src="https://img.shields.io/badge/Version-0.1.0--alpha-purple" alt="Alpha">
</p>

---

## ✨ 核心特色

### 🧠 怪物真的会“针对你”

不是简单增加血量，而是根据你的战斗习惯出现不同变种：

| 变异体 | 擅长 | 反制方式 |
|---|---|---|
| 🛡️ **盾卫** | 正面减伤、周期抗性 | 绕后，或用震地战锤破防 |
| 💨 **疾猎者** | 高速接近、减轻箭矢伤害 | 抑制箭减速后近战处理 |
| 🧗 **攀袭者** | 沿墙攀爬、偷袭高处玩家 | 击退、远程点杀、抑制箭压制 |
| 👑 **猎化统领** | 高生命、召唤援军 | 先清援军，再集火统领 |

长期不用某种打法，对应的适应权重会逐渐衰减——你随时可以换套路。

### 🪜 五个阶段，像剧情一样推进

**原生期 → 异动期 → 猎化期 → 反制期 → 均衡期**

获得铁锭、钻石、击败统领或制作反制武器都可以推动世界演化；即使一直摸鱼，天数保底也会让世界继续变化。中期最危险，后期则靠成型的 Build 重新变得爽快。

### 🌊 三波猎潮与统领战

猎潮会在预警后分三波进攻，第三波出现猎化统领。统领在 75% 与 40% 生命时会召唤援军。

击败统领可获得猎化核心；也可以手持核心右键，主动开启后期契约挑战。难度不会随次数无限膨胀。

### 🏕️ 随机遗迹与探索奖励

主世界会随机生成三类小型遗迹：

- 🎒 **旅人补给站**：无守卫，适合前期补给；
- 🏚️ **废弃哨站**：有守卫，产出矿石、附魔武器与箭矢；
- 🕯️ **空壳神龛**：变异精英镇守，可能开出核心、附魔钻石装备与适应护甲。

用「猎手情报」可以定位已经生成但尚未领取奖励的遗迹。

### 🛠️ 一套完整的反制装备

- **猎手重刃**：对变异体额外造成 35% 伤害；
- **震地战锤**：范围击退，正面击破盾卫架势；
- **抑制箭**：减速并压制疾猎、攀爬能力；
- **适应护甲**：套装提供变异伤害减伤与概率吸收；
- **镇域锚**：保护基地周边，阻止裂殖扩散与孢囊孵化。

### 🫶 对新手友好的失败保护

- 连续两次被同类变异击杀，重生后获得一次对应反制补给；
- 显示上次死亡坐标，装备仍可按原版规则找回；
- 两次猎潮失败后提供一次性核心保底，避免卡关；
- 玩家建设区块默认受到保护，变异怪默认不能破坏建筑。

---

## 🎮 安装

1. 安装 **Minecraft Java 版 1.21.1** 对应的 **NeoForge 21.1.268+**；
2. 准备 **Java 21**；
3. 将 `evolvingmc-0.1.0-alpha.jar` 放入 `.minecraft/mods`；
4. 使用 NeoForge 配置启动游戏，无需额外前置 Mod。

Windows 默认模组目录：

```text
%appdata%\.minecraft\mods
```

> 本 Mod 不支持基岩版、网易版、Fabric 或其他 Minecraft 版本。

---

## 📖 更多文档

- [完整 README](README.md)：玩法、配方、配置与项目结构
- [Wiki 首页](https://gitee.com/cyrus2002/evolving-mc/wikis/Home)：玩家攻略、服主指南与开发文档
- [在线玩法图鉴](https://37o6xpsswwnjifc7moj.traesite.cn)

管理员测试指令：

```mcfunction
/evolving status
/evolving stage 2
/evolving raid start
```

---

## 🧑‍💻 从源码构建

```bash
git clone https://gitee.com/cyrus2002/evolving-mc.git
cd evolving-mc
./gradlew build
```

产物位于：

```text
build/libs/evolvingmc-0.1.0-alpha.jar
```

---

## ⚠️ 当前状态

本项目处于 **Alpha 0.1.0**：

- 单人、局域网与专用服务器基础运行已验证；
- 编译、JAR 元数据、配方与服务器启动已通过检查；
- 客户端手感、多人长期运行与部分中断场景仍需实测；
- 猎潮暂为单区域会话，服务器重启不恢复未完成波次；
- 其他 Mod 的生物暂不会自动获得全部变异。

欢迎通过 Issue 反馈 Bug、平衡建议或好玩的整活瞬间。

---

<p align="center">
  <strong>愿你的箱子永远有面包，愿你的高塔不会刷出攀袭者。</strong><br>
  🌱
</p>

> 本项目为非官方 Minecraft Mod，与 Mojang、Microsoft 和 NeoForge 团队无隶属关系。Minecraft 与 Java Edition 是 Mojang AB 的商标。
