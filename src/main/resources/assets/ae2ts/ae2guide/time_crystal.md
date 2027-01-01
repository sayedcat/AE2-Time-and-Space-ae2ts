---
navigation:
  parent: index.md
  title: 时间水晶、熵语方块与熵语之种
  icon: ae2ts:time_crystal
item_ids:
  - ae2ts:time_crystal
  - ae2ts:anti_entropy_block
  - ae2ts:entropy_whisper_seed
  - ae2ts:time_press
  - ae2ts:entropy_reduced_flawed_time_crystal_mother_rock
  - ae2ts:entropy_reduced_cracked_time_crystal_mother_rock
  - ae2ts:entropy_reduced_damaged_time_crystal_mother_rock
  - ae2ts:entropy_increased_flawless_time_crystal_mother_rock
  - ae2ts:time_crystal_spore
  - ae2ts:time_crystal_sprout
  - ae2ts:time_crystal_plant
  - ae2ts:time_crystal_cluster
  - ae2ts:time_crystal_dust
---

<Row>
  <ItemImage id="ae2ts:anti_entropy_block" scale="4" />
  <ItemImage id="ae2ts:entropy_whisper_seed" scale="4" />
  <ItemImage id="ae2ts:time_crystal" scale="4" />
</Row>

<AE2TSQuote author="-蓝猫">
时间似潮水般奔涌
</AE2TSQuote>

---

# 时间水晶、熵语方块与熵语之种

培育时间水晶需要熵语之种和赛特斯石英母岩。建议先留一块品质较好的母岩，再带上镐和[消逝指北针](vanishing_compass.md)，到主世界高空寻找陨星（fallen star）。

## 陨星定位

指针会指向最近一座仍保留中心方块的陨星（`ae2ts:fallen_star`）。接近目标时注意上方， <ItemLink id="ae2ts:anti_entropy_block" /> 就在结构正中间。

挖掉中心方块，指针就会转向下一座。旧存档中，中心仍有时间水晶母岩的陨星也能被定位。

## 熵语方块的掉落物

用镐采集熵语方块时，掉落物如下。

| 掉落物 | 数量 | 概率 |
| --- | --- | --- |
| <ItemLink id="ae2ts:time_press" /> | 1 | 100% |
| <ItemLink id="ae2ts:entropy_whisper_seed" /> | 1 | 40% |

模板必定掉落，种子单独计算掉落概率。时运既不提高概率，也不增加数量。精准采集带不走熵语方块本身。如果这次没有获得种子，可以跟随指针前往下一座陨星。

## 熵语之种与母岩转化

手持熵语之种，右键赛特斯石英母岩。转化后品质会降一级，**损坏的母岩只会转化为福鲁伊克斯方块**，建议把种子留给品质更好的母岩。

| 原方块 | 转化结果 |
| --- | --- |
| 无瑕的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_flawed_time_crystal_mother_rock" /> |
| 有瑕的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_cracked_time_crystal_mother_rock" /> |
| 开裂的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_damaged_time_crystal_mother_rock" /> |
| 损坏的赛特斯石英母岩 | <ItemLink id="ae2:fluix_block" /> |

主手、副手都能用。成功一次消耗 1 颗种子，创造模式不消耗。普通赛特斯水晶块和已经转化过的时间水晶母岩都用不了种子。

## 时间水晶的生长与采集

把母岩放好，旁边至少留一面空着。等晶芽长成晶簇，再采收时间水晶。时运对这些晶簇没有加成。

有瑕、开裂和损坏的母岩每次成功生长都有机会继续退化。无瑕母岩能一直保持品质，适合留着长期种。

## 陨星生成范围与搜索限制

指北针会分步搜索周围 32 个生成区域，默认范围约 2.56 万格。主世界每片 50×50 区块（800×800 格）的区域都会随机选一处尝试生成一次，群系和高度合适才会成功。AE 原版陨石的位置和生成概率都不影响它。

老地图可以往没探索过的地方走。结构只随新区块生成，已经走过的区块不会补上，挖过的也不会重新长出来。
