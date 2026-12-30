---
navigation:
  parent: index.md
  title: 共轭样板供应器
  icon: ae2ts:conjugate_pattern_provider
item_ids:
  - ae2ts:conjugate_pattern_provider
  - ae2ts:extended_conjugate_pattern_provider
---

<Row>
  <AE2TSItem id="ae2ts:conjugate_pattern_provider" />
  <AE2TSItem id="ae2ts:extended_conjugate_pattern_provider" />
</Row>

# 共轭样板供应器

| 类型 | 样板槽 |
| --- | --- |
| 普通 | 36 |
| 扩展 | 72 |

## 普通发配

接入供电且频道可用的 ME 网络，放入编码样板，将可接收材料的机器或装配器连接到有效输出面。配方实际材料、机器容量、锁定与阻挡设置仍须满足，供应器不制造样板宣称但实际配方不存在的产物。

## 网络桥接与机器标记

开启网络桥接，并在机器标记格放入支持的工作机器图标。标记指定目标机器类型。

目标机器仍需实际加工和能源。返回路径只回收样板输出身份匹配且可从目标产物库存抽取的资源，不任意抽走输入与升级卡。

## 巨构入口

在工厂核子或维度立方规定的位置组成有效结构后，供应器切换为结构入口：停用普通样板供应、远程投料与产品回收，保留自身样板和库存；右键仍打开对应界面。结构失效后恢复普通供应器功能。

维度立方开启分子解螺旋模式后，可向其中一个入口直接投料。机器从该入口的网络扣除每批 256 个熵，返料也从该入口回网。普通加工样板保留在供应器内，切回普通加工模式后恢复使用。

[工厂核子](factory_nucleus.md)

[维度立方](dimension_cube.md)

## 嵌入机器

经过分子剪刀改造的装置，可右键嵌入普通或扩展供应器。嵌入后使用该装置专用投料与回收流程。

[分子剪刀](molecular_scissors.md)
