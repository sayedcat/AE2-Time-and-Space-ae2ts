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

光刻机把完美的单晶硅加工成**芯片基底**，供后续制作机械芯片。初次使用可以手动刻一片，熟悉图案后再装上螺旋转子批量加工。

## 光路连接与产物收集

用[调度器](structure_scheduler.md)搭好光刻机，找到那块亮黄色的[浮光方块](shimmering_block.md)，在它旁边放个箱子收成品。

把浮光引到感光端口。到达端口时，光强得**至少有 10**。光束经过多次转向后，以到达机器时的强度为准。

## 螺旋转子自动光刻

1. 手持螺旋转子，右键浮光方块。
2. 换成完美的单晶硅，再右键同一块浮光方块。
3. 等机器刻好，到旁边的箱子里取芯片基底。转子可以反复用，下次直接放硅就行。

## 手动光刻步骤

不装转子，放入完美的单晶硅后空手右键浮光方块，打开面板。

1. 在 JEI 里找到芯片基底配方，先看清哪一步需要旋转硅片。
2. 用上下箭头选行，**从右往左**切刻。白格已经刻掉，黑格会留下来。
3. 按配方旋转硅片，刻完剩下的部分。最后对一遍黑白图案，再点**导出芯片**。

拿到基底就可以去[激光加工中心](laser_processing_center.md)做机械芯片了。

## 单晶硅与螺旋转子配方

<Recipe id="ae2ts:smelting/half_doped_monocrystalline_silicon" />

<Recipe id="ae2ts:smelting/ultrapure_monocrystalline_silicon" />

<Recipe id="ae2ts:spiral_rotor" />
