---
navigation:
  parent: index.md
  title: 分子剪刀
  icon: ae2ts:molecular_scissors
item_ids:
  - ae2ts:molecular_scissors
---

<AE2TSItem id="ae2ts:molecular_scissors" />

# 分子剪刀

分子剪刀可以改造部分模组的祭坛、法阵和加工设备。改造后装上[共轭样板供应器](conjugate_providers.md)，就能从 ME 终端提交合成订单。

## 装置改造与样板配置

1. 装好对应模组，找到下方支持的原装置。手持剪刀，潜行右键它，看到装置变成被时间侵蚀或渗透的状态，就能接着装供应器了。
2. 拿普通或扩展共轭样板供应器右键改造后的装置。装进去会用掉 1 个供应器。普通版能放 36 张样板，扩展版能放 72 张。
3. 接上有电、还有空闲频道的 ME 网络。右键装置找样板界面。如果打开的是原来的操作面板，就在面板里找样板按钮。
4. 先按**只做一次**的配方编码加工样板。原料、成品数量和物品携带的数据都要对得上，再把样板放进装置。
5. 检查原模组需要的基座、注入器和法阵有没有搭好，能源、魔源、灵气、催化剂和等级够不够。都齐了，再从终端下一单。

## 支持的装置

下面会显示你装过的模组里能用的几类装置。找不到对应的图标，先确认模组已加载。

<Row>
  <AE2TSItem id="create:mechanical_crafter" optional={true} compact={true} />
  <AE2TSItem id="draconicevolution:crafting_core" optional={true} compact={true} />
  <AE2TSItem id="mysticalagriculture:infusion_altar" optional={true} compact={true} />
  <AE2TSItem id="mysticalagriculture:awakening_altar" optional={true} compact={true} />
</Row>

<Row>
  <AE2TSItem id="ars_nouveau:enchanting_apparatus" optional={true} compact={true} />
  <AE2TSItem id="malum:spirit_altar" optional={true} compact={true} />
  <AE2TSItem id="occultism:golden_sacrificial_bowl" optional={true} compact={true} />
  <AE2TSItem id="occultism:dark_golden_sacrificial_bowl" optional={true} compact={true} />
</Row>

<Row>
  <AE2TSItem id="occultism:iesnium_sacrificial_bowl" optional={true} compact={true} />
  <AE2TSItem id="occultism:dark_iesnium_sacrificial_bowl" optional={true} compact={true} />
  <AE2TSItem id="occultism:eldritch_chalice" optional={true} compact={true} />
</Row>

<Row>
  <AE2TSItem id="naturesaura:nature_altar" optional={true} compact={true} />
  <AE2TSItem id="roots:grove_crafter" optional={true} compact={true} />
  <AE2TSItem id="roots:pyre" optional={true} compact={true} />
</Row>

<Row>
  <AE2TSItem id="forbidden_arcanus:hephaestus_forge_tier_1" optional={true} compact={true} />
  <AE2TSItem id="forbidden_arcanus:hephaestus_forge_tier_2" optional={true} compact={true} />
  <AE2TSItem id="forbidden_arcanus:hephaestus_forge_tier_3" optional={true} compact={true} />
</Row>

<Row>
  <AE2TSItem id="forbidden_arcanus:hephaestus_forge_tier_4" optional={true} compact={true} />
  <AE2TSItem id="forbidden_arcanus:hephaestus_forge_tier_5" optional={true} compact={true} />
</Row>

## Powah 充能台的供能要求

<AE2TSItem id="powah:energizing_orb" optional={true} compact={true} />

给充能台装好供应器，放入一份充能配方的加工样板。这次不用摆充能棒，充能台会直接从 Applied Flux 网络拿配方还缺的 FE。

如果进度走了一半就停下，先查网络里的 FE。哪怕 AE 电量还有很多，也不能替它付这笔电费。补足 FE 后会接着充，完成后自动把成品送回去。

其他能量的换算关系是 1 EU = 2 AE = 4 RF = 10 J = 4 FE。Powah 配方本来就写着 FE，照那个数准备就行。
