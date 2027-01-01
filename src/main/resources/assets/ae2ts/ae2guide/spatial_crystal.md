---
navigation:
  parent: index.md
  title: 空间水晶
  icon: ae2ts:spatial_crystal
item_ids:
  - ae2ts:spatial_crystal
  - ae2ts:spatial_crystal_dust
  - ae2ts:spatial_crystal_block
  - ae2ts:flawless_spatial_crystal_mother_rock
  - ae2ts:spatial_crystal_bud
  - ae2ts:spatial_crystal_seedling
  - ae2ts:spatial_crystal_plant
  - ae2ts:spatial_crystal_cluster
---

<Row>
  <AE2TSItem id="ae2ts:spatial_crystal" />
  <AE2TSItem id="ae2ts:flawless_spatial_crystal_mother_rock" />
</Row>

# 空间水晶

<AE2TSQuote author="-蓝猫">
手触摸上去，感觉都会被2维化
</AE2TSQuote>

---

**空间水晶母岩只在时间坍缩立场内自然生长。** 移到其他维度后，母岩仍会保留，但不会自然长出晶簇。

## 空间水晶母岩的转化

1. 准备一块[闪闪发光的卢克斯母岩](lux_crystal.md)。先看一眼名字，已经褪去亮色的就用不了了。
2. 进[时间坍缩立场](time_collapse.md)，让[透镜](lenses.md)的光束或从外面导入的光束照到母岩上。周围再亮也替代不了这束光。
3. 从这一步重新数 100 游戏刻，就能得到无瑕空间水晶母岩。前面做卢克斯母岩花的时间不算在内。断光只会暂停，区块没加载时也不会补进度。

## 自然生长条件与阶段

母岩转化完成后就可以移走光束。空间水晶的自然生长没有额外的亮度要求，也不会引起母岩退化。

<ItemGrid>
  <ItemIcon id="ae2ts:spatial_crystal_bud" />
  <ItemIcon id="ae2ts:spatial_crystal_seedling" />
  <ItemIcon id="ae2ts:spatial_crystal_plant" />
  <ItemIcon id="ae2ts:spatial_crystal_cluster" />
</ItemGrid>

嫩苗 → 苗簇 → 成苗 → 成熟晶簇。

尽量多留几面空气或完整水源。每次服务器的自然随机刻选中母岩，它有 1/5 的机会从六面里随机挑一面。挑到空位，可以长出嫩苗。挑到朝向匹配的空间晶簇，就往前长一个阶段。成熟后就可以收了。

---

## 采集工具与掉落物

用采集等级足够的工具正常挖掘，掉落数量如下。时运不会让你多拿几份。

| 阶段 | 普通采集 |
| --- | --- |
| 嫩苗 | 1份空间水晶粉 |
| 苗簇 | 1份空间水晶粉 |
| 成苗 | 1份空间水晶粉 |
| 成熟晶簇 | 4个空间水晶 |

带精准采集时，挖下来的就是对应阶段的晶簇本身，不会再额外掉水晶或粉末。

## 加速限制与接口产晶

空间母岩依靠原版自然随机刻生长。AE 生长加速器和时间接口都不能加快晶簇的自然生长。

想快些拿到成品，可以让片状的时间、追赶或超越接口直接生产水晶。这条路不改变眼前晶簇的生长阶段。普通生产的用量见[时间与追赶接口](time_interfaces.md)，高级和无限模式见[超越接口](surpass_interface.md)。
