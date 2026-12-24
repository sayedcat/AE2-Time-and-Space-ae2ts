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

## 母岩获取

在时间坍缩立场内部，将真实透镜或导入光束照到闪闪发光的卢克斯母岩，累计100游戏刻后转为无瑕空间水晶母岩。

[时间坍缩立场](time_collapse.md)

其他维度、较低档卢克斯母岩和普通环境亮度均不满足此转换条件。断光暂停累计，未加载时不补进度。前一阶段的赛特斯到卢克斯转换时间不会直接继承。

光路搭建见透镜指南。

[透镜指南](lenses.md)

## 四个生长阶段

<ItemGrid>
  <ItemIcon id="ae2ts:spatial_crystal_bud" />
  <ItemIcon id="ae2ts:spatial_crystal_seedling" />
  <ItemIcon id="ae2ts:spatial_crystal_plant" />
  <ItemIcon id="ae2ts:spatial_crystal_cluster" />
</ItemGrid>

嫩苗 → 苗簇 → 成苗 → 成熟晶簇。

无瑕空间母岩只在时间坍缩立场维度中自然生长，没有额外光照要求；在其他维度保留方块但不自然产簇。

每次被服务器自然随机刻选中后，有1/5概率随机选择六面之一。空气或完整水源可长出嫩苗；已有空间晶簇需朝向匹配才能推进一个阶段。成熟后不再升级，母岩不会因生长退化。

---

## 采集结果

以下指满足采集等级、非爆炸等普通工具采集。时运不会增加这些数量。

| 阶段 | 普通采集 |
| --- | --- |
| 嫩苗 | 1份空间水晶粉 |
| 苗簇 | 1份空间水晶粉 |
| 成苗 | 1份空间水晶粉 |
| 成熟晶簇 | 4个空间水晶 |

精准采集返回所采阶段本体，不同时额外给予表中水晶或粉末。

## 加速与直接生产

空间母岩只接受原版自然随机刻选中的生长调用，不支持 AE 生长加速器或时间接口将其自然生长直接加速。

片状时间、追赶、超越接口可以采用独立的直接产晶路径；这不推进世界中的晶簇阶段，也不改变母岩只能在立场内自然生长的规则。普通生产费用见时间与追赶接口，高级与无限模式见超越接口。

[时间与追赶接口](time_interfaces.md)

[超越接口](surpass_interface.md)
