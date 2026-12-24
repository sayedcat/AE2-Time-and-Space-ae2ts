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

分子剪刀用于改造已适配的其他模组装置。对应模组需实际安装。

## 通用流程

1. 潜行持剪刀右键已适配的原装置，将其转为被时间侵蚀或渗透的状态。
2. 手持普通或扩展共轭样板供应器右键改造装置，消耗一个供应器完成嵌入。

[共轭样板供应器](conjugate_providers.md)
3. 接入供电且有频道的 ME 网络，打开装置的样板界面。多数无原生菜单的装置直接右键打开；保留原生菜单的装置需使用其样板按钮。普通提供36槽，扩展72槽。
4. 放入加工样板，按一次真实配方编码输入与准确输出，保留必要的数据组件。
5. 按原模组要求搭建基座、注入器、法阵等，并满足能源、魔源、灵气、催化剂与等级条件，再由终端下单。

## 已适配的主要装置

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
## Powah 充能台

<AE2TSItem id="powah:energizing_orb" optional={true} compact={true} />

按通用流程嵌入共轭样板供应器，放入单次充能配方的加工样板。充能台从 Applied Flux 网络提取配方尚缺的 FE，无需充能棒。供电不足时保留进度，补足后自动回传产物。网络不会用 AE 电量代付。

能量换算为 1 EU = 2 AE = 4 RF = 10 J = 4 FE。Powah 配方已用 FE 计价，按实际需求等额扣除。
