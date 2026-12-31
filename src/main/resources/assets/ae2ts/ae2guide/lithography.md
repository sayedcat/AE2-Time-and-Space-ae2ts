---
navigation:
  parent: index.md
  title: 光刻机
  icon: ae2ts:chip_substrate
item_ids:
  - ae2ts:half_doped_monocrystalline_silicon
  - ae2ts:ultrapure_monocrystalline_silicon
  - ae2ts:etched_monocrystalline_silicon
  - ae2ts:spiral_rotor
  - ae2ts:chip_substrate
---

# 光刻机

把完美的单晶硅刻成**芯片基底**，供[激光加工中心](laser_processing_center.md)制作机械芯片。

## 自动切刻

1. 用[调度器](structure_scheduler.md)搭建光刻机，在[浮光方块](shimmering_block.md)旁放一个箱子收料。
2. 向感光端口引光，确保端口收到的浮光强度**至少为 10**。
3. 手持一个螺旋转子右键浮光方块，再手持完美的单晶硅右键同一方块。机器会自动切刻并导出，转子可重复使用。

## 手动切刻

不装转子时，空手右键打开面板。按 JEI 的芯片基底配方，用上下箭头选行，从右向左切刻，按步骤旋转硅片。白格已刻，黑格保留。核对图案后点击**导出芯片**。

## 材料配方

<Recipe id="ae2ts:smelting/half_doped_monocrystalline_silicon" />

<Recipe id="ae2ts:smelting/ultrapure_monocrystalline_silicon" />

<Recipe id="ae2ts:spiral_rotor" />
