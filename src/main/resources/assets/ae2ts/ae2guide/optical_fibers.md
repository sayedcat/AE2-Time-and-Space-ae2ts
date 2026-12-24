---
navigation:
  parent: index.md
  title: 光导纤维
  icon: ae2ts:optical_fiber
item_ids:
  - ae2ts:optical_fiber
  - ae2ts:covered_optical_fiber
  - ae2ts:smart_optical_fiber
  - ae2ts:dense_optical_fiber
  - ae2ts:dense_covered_optical_fiber
---

# 光导纤维

<ItemGrid>
  <ItemIcon id="ae2ts:optical_fiber" />
  <ItemIcon id="ae2ts:covered_optical_fiber" />
  <ItemIcon id="ae2ts:smart_optical_fiber" />
  <ItemIcon id="ae2ts:dense_optical_fiber" />
  <ItemIcon id="ae2ts:dense_covered_optical_fiber" />
</ItemGrid>

## 频道容量

五种纤维均按 AE 线缆部件放置。细纤维可安装对应总线，致密纤维沿原生致密线缆的部件限制；智能型提供已用频道指示。

| 类型 | 频道上限 |
| --- | --- |
| 普通、包层、智能 | 4 |
| 致密、致密包层 | 8 |

启用频道时，上限不会随 AE 全局频道倍率升高。全局关闭频道时沿对应 AE 配置行为。

## 立场外

处于立场外部时，可当正常AE线缆使用并传递频道。

## 时间坍缩立场内

将纤维放在真实透镜光束或导入光束的接收位置，用纤维连接设备。普通环境亮度、萤石或没有实际命中纤维的光束，不提供光能。

每个受光位置每 tick 提供“入射强度 × 50000 FE等值”的独立光能预算，用来支付 AE 网络实际费用。

同一位置取实际最强入射，不把重叠光路重复叠加；独立受光位置可以贡献预算。前方不透明接收物会挡住后方光束，不会因同一条光路穿过多个纤维就无条件多次计能。

当刻未使用的光能消失，断光后网络会失去对应供能与频道能力。完整流程见时间坍缩立场。

[时间坍缩立场](time_collapse.md)
