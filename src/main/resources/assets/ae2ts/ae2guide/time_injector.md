---
navigation:
  parent: index.md
  title: 时间注入器
  icon: ae2ts:time_injector
item_ids:
  - ae2ts:time_injector
---

<AE2TSItem id="ae2ts:time_injector" />

# 时间注入器

时间注入器是第一台分子级加工设备，内部可储存 8M FE，也能从 ME 网络取用 AE 电量。

<Recipe id="ae2ts:time_injector" />

装了应用通量（Applied Flux）的话，注入器会先用网络里的 FE。FE 不够，再用 AE 电量补上。

## 加工等级与配方兼容性

加工精度从低到高依次是分子、原子、原子核、电子、夸克。高等级机器也能使用低等级配方。

从注入器升到[时间镌刻机](time_engraver.md)，再升到[超时空装配单元](processing_machines.md)，同一份低级配方每跨一级，最多同时加工的份数乘 16，耗时缩到原来的 1/4，最短 1 游戏刻。

两座大型加工结构采用固定时长。[工厂核子](factory_nucleus.md)每批 5 游戏刻，[维度立方](dimension_cube.md)每批 1 游戏刻。

