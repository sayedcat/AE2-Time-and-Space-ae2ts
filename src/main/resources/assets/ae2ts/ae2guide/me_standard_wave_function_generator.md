---
navigation:
  parent: index.md
  title: ME标准波函数发生单元
  icon: ae2ts:me_standard_wave_function_generator
item_ids:
  - ae2ts:me_standard_wave_function_generator
---

# ME标准波函数发生单元

把白光或频率光转换成指定颜色的光。空手右键打开面板，选好频率后开始输出。

## 单方块换频

用[透镜](lenses.md)把光引到任意一面，在面板上选中一个入射面，再点目标颜色。光从**正对面**射出，强度减半并向下取整。例如从上方输入 13 点白光，选蓝光后，下方射出 6 点蓝光。

## 波函数发生中心

1. 用[调度器](structure_scheduler.md)搭建波函数发生中心。内部 5×5×5 留空，四个端口朝外，均设为感光模式。
2. 从顶部、左侧和右侧送入光束。右键正面的发生单元选择颜色，背面输出。
3. 点**跟随**可按三路总强度输出，也可拖动滑条限制强度。点**停止**关闭输出。

<Recipe id="ae2ts:progression/me_standard_wave_function_generator" />
