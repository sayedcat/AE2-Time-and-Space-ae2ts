---
navigation:
  parent: index.md
  title: ME标准波函数发生单元
  icon: ae2ts:me_standard_wave_function_generator
item_ids:
  - ae2ts:me_standard_wave_function_generator
---

# ME标准波函数发生单元

波函数发生单元可以把白光转换为指定频率的光，也能改变已有色光的频率。空手右键发生单元，选择入射面和目标颜色。

## 单个发生单元的频率转换

用[透镜](lenses.md)把光引到任意一面，在面板上点这一面，再点目标颜色。光会从**正对面**出去。

单个发生单元会把光强减半，零头舍去。比如从上面送入 13 点白光，选蓝光，下面就能接到 6 点蓝光。想给[激光加工中心](laser_processing_center.md)准备 4 点黄光，可以送入 8 点或 9 点光试试。

## 波函数发生中心的三路汇光

1. 用[调度器](structure_scheduler.md)搭建波函数发生中心。中间的 5×5×5 留空，四个端口朝外，都设成“感光”。
2. 面对正面的发生单元，从顶部、左边和右边送光。右键发生单元选颜色，到背面接输出。
3. 点**跟随**，输出强度会跟着三路光强之和变化。如果机器需要固定光强，可以拖动滑条设置上限。想关掉时点**停止**。

<Recipe id="ae2ts:progression/me_standard_wave_function_generator" />
