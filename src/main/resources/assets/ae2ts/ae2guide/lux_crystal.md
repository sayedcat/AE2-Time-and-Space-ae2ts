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

## 获取母岩

将真实透镜光束照到无瑕赛特斯母岩，累计100游戏刻后转为闪闪发光的卢克斯母岩。

<AE2TSOpticalScene kind="certus" />

<AE2TSOpticalScene kind="lux" />

安装方法见透镜与母岩转换。

[透镜与母岩转换](lenses.md)

## 四种母岩

<ItemGrid>
  <ItemIcon id="ae2ts:sparkling_lux_mother_rock" />
  <ItemIcon id="ae2ts:faded_lux_mother_rock" />
  <ItemIcon id="ae2ts:lustreless_lux_mother_rock" />
  <ItemIcon id="ae2ts:fully_dim_lux_mother_rock" />
</ItemGrid>

按上方从左到右依次为：闪闪发光、褪去亮色、失去光泽、完全暗淡。

| 状态 | 退化条件 |
| --- | --- |
| 闪闪发光 | 定时检查光照不足 |
| 褪去亮色 | 成功生长后概率退化 |
| 失去光泽 | 成功生长后概率退化 |
| 完全暗淡 | 成功生长后概率变石英块 |

最高档每1200t检查一次母岩及六个相邻位置中的最高环境亮度，低于8则降为褪去亮色。

其余三档在成功推进一次晶簇生长后，按赛特斯母岩的退化概率检查。退化按上述顺序进行；最高档不参与这项生长后随机退化。

---

## 四个生长阶段

<ItemGrid>
  <ItemIcon id="ae2ts:lux_crystal_bud" />
  <ItemIcon id="ae2ts:sunlight_collecting_lux_crystal_seedling" />
  <ItemIcon id="ae2ts:lustrous_lux_crystal_plant" />
  <ItemIcon id="ae2ts:lux_crystal_cluster" />
</ItemGrid>

幼芽 → 收集阳光的幼苗 → 迸发光泽的株体 → 成熟晶簇。

母岩及六个相邻位置中的最高环境亮度必须大于12，随机刻中的生长判定才可能推进。每次选择六面之一，空气或完整水源可产生幼芽；已有阶段需朝向匹配才升级。

## 采集

用满足采集等级的工具正常采集成熟晶簇，基础掉落4个卢克斯水晶，时运可增加数量。三个未成熟阶段普通采集各掉落1个卢克斯水晶粉，时运不增加粉末数量；精准采集可取得对应阶段本体。

## 后续用途

最高档卢克斯母岩在时间坍缩立场内受真实光束累计照射100t，可转为空间水晶母岩。其他三档不满足此转换条件。

[时间坍缩立场](time_collapse.md)

[空间水晶母岩](spatial_crystal.md)

片状接口也可直接付费产晶，该路径与自然晶簇生长分别运行；对应费用和数量见接口指南。

[片状接口](time_interfaces.md)
