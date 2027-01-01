---
navigation:
  parent: index.md
  title: 卢克斯水晶
  icon: ae2ts:lux_crystal
item_ids:
  - ae2ts:lux_crystal
  - ae2ts:lux_crystal_dust
  - ae2ts:lux_crystal_block
  - ae2ts:polished_lux_crystal_block
  - ae2ts:polished_lux_crystal_pillar
  - ae2ts:sparkling_lux_mother_rock
  - ae2ts:faded_lux_mother_rock
  - ae2ts:lustreless_lux_mother_rock
  - ae2ts:fully_dim_lux_mother_rock
  - ae2ts:lux_crystal_bud
  - ae2ts:sunlight_collecting_lux_crystal_seedling
  - ae2ts:lustrous_lux_crystal_plant
  - ae2ts:lux_crystal_cluster
---

<Row>
  <AE2TSItem id="ae2ts:lux_crystal" />
  <AE2TSItem id="ae2ts:sparkling_lux_mother_rock" />
</Row>

# 卢克斯水晶

<AE2TSQuote author="-蓝猫">
时间能到达的地方，光也能
</AE2TSQuote>

---

卢克斯水晶的培育分为两步。**转化母岩需要透镜光束，晶簇生长则取决于环境亮度。** 转化完成后，记得检查母岩周围的照明。

## 卢克斯母岩的转化

照着图把[透镜](lenses.md)架好，对准无瑕赛特斯母岩。光束累计照够 100 游戏刻，正常速度下大约 5 秒，就能得到闪闪发光的卢克斯母岩。

<AE2TSOpticalScene kind="certus" />

<AE2TSOpticalScene kind="lux" />

## 母岩品质与退化条件

<ItemGrid>
  <ItemIcon id="ae2ts:sparkling_lux_mother_rock" />
  <ItemIcon id="ae2ts:faded_lux_mother_rock" />
  <ItemIcon id="ae2ts:lustreless_lux_mother_rock" />
  <ItemIcon id="ae2ts:fully_dim_lux_mother_rock" />
</ItemGrid>

从左往右，依次是闪闪发光、褪去亮色、失去光泽和完全暗淡。

| 状态 | 退化条件 |
| --- | --- |
| 闪闪发光 | 定时检查光照不足 |
| 褪去亮色 | 成功生长后概率退化 |
| 失去光泽 | 成功生长后概率退化 |
| 完全暗淡 | 成功生长后概率变石英块 |

每隔 1200 游戏刻，第一档母岩会检查自身和六个相邻位置，取其中最高的环境亮度。只要亮度**至少为 8**，就能保住第一档。这一档不会因晶簇生长而退化。

一旦低于 8，母岩就会褪去亮色。从第二档起，每次成功推进生长，都有机会再退一档，概率和赛特斯母岩一样。完全暗淡后再退化，就只剩石英块了。

---

## 晶簇生长与亮度要求

<ItemGrid>
  <ItemIcon id="ae2ts:lux_crystal_bud" />
  <ItemIcon id="ae2ts:sunlight_collecting_lux_crystal_seedling" />
  <ItemIcon id="ae2ts:lustrous_lux_crystal_plant" />
  <ItemIcon id="ae2ts:lux_crystal_cluster" />
</ItemGrid>

幼芽 → 收集阳光的幼苗 → 迸发光泽的株体 → 成熟晶簇。

保住第一档只要亮度 8，**长晶簇却要亮度至少 13**。看的还是刚才那七格里最亮的一格。亮度在 8 到 12 之间时，母岩能保持品质，晶簇却不会继续生长。

给母岩留几面空位，空气和完整水源都行。每次随机刻尝试生长时，只会挑六面中的一面。挑到空位可以冒出幼芽，挑到已有的晶簇，朝向对得上才能接着长。

## 采集工具与掉落物

采集水晶时，建议等晶簇完全成熟，再用采集等级足够的工具挖掘。每簇基础掉落 4 个卢克斯水晶，带上时运还能多拿一些。

想要粉末，前三个阶段随便选一个，普通采集都会掉 1 份卢克斯水晶粉，时运不加量。想把某个阶段原样带走，就用精准采集。

## 空间水晶转化与接口产晶

要做[空间水晶母岩](spatial_crystal.md)，留一块**闪闪发光**的卢克斯母岩，拿到[时间坍缩立场](time_collapse.md)里再用光束照 100 游戏刻。已经退化的三档都用不了。

如果只想稳定收水晶，也可以让[片状接口](time_interfaces.md)花时间资源直接生产。这样做和母岩自己长晶簇互不影响。
