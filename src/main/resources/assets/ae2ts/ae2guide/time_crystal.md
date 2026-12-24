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

从 fallen star 中取得模板与种子，再将赛特斯母岩转化为时间水晶母岩，即可开始培育时间水晶。

## 寻找 fallen star

主世界的 fallen star（`ae2ts:fallen_star`）中心放置着 <ItemLink id="ae2ts:anti_entropy_block" />。

主世界每个50×50区块（800×800格）区域随机选择一处，必定安排一次生成尝试，不再受AE原版陨石的位置或生成概率限制。实际生成仍需符合主世界群系与高度条件。结构位于高空，随新区块生成，已生成区块不会回填，挖掉后不会重生。消逝指北针分步搜索周围32个生成区域，默认约2.56万格。

使用[消逝指北针](vanishing_compass.md)寻找附近最近的完整结构。挖掉中心熵语方块后，指针会转向下一处尚未采集的结构。旧版已生成结构不会自动替换，其中心时间水晶母岩仍可被指北针识别。

## 采集熵语方块

用镐挖掘熵语方块，可以获得：

| 掉落物 | 数量 | 概率 |
| --- | --- | --- |
| <ItemLink id="ae2ts:time_press" /> | 1 | 100% |
| <ItemLink id="ae2ts:entropy_whisper_seed" /> | 1 | 40% |

种子为额外独立掉落，时运不影响概率或数量。精准采集也不会掉落熵语方块本身。

## 使用熵语之种

手持熵语之种，右键赛特斯石英母岩，按品质降一级转化：

| 原方块 | 转化结果 |
| --- | --- |
| 无瑕的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_flawed_time_crystal_mother_rock" /> |
| 有瑕的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_cracked_time_crystal_mother_rock" /> |
| 开裂的赛特斯石英母岩 | <ItemLink id="ae2ts:entropy_reduced_damaged_time_crystal_mother_rock" /> |
| 损坏的赛特斯石英母岩 | <ItemLink id="ae2:fluix_block" /> |

成功转化消耗1个种子，创造模式不消耗；主手、副手均可使用。普通赛特斯水晶块和时间水晶母岩不接受再次转化。

## 培育时间水晶

时间水晶母岩会在相邻空位逐步长出晶芽、晶簇，成熟后可采集时间水晶。母岩需要留出生长空间。

有瑕、开裂、损坏的时间水晶母岩会在成功生长时有概率继续退化；无瑕的时间水晶母岩需用时间注入器获得，生长时不会退化。

母岩生长的晶簇不受时运影响。
