---
navigation:
  parent: index.md
  title: 时间存储元件
  icon: ae2ts:time_storage_cell_1k
item_ids:
  - ae2ts:time_storage_cell_1k
  - ae2ts:time_storage_cell_4k
  - ae2ts:time_storage_cell_16k
  - ae2ts:time_storage_cell_64k
  - ae2ts:time_storage_cell_256k
  - ae2ts:time_storage_cell_1m
  - ae2ts:time_storage_cell_4m
  - ae2ts:time_storage_cell_16m
  - ae2ts:time_storage_cell_64m
  - ae2ts:time_storage_cell_256m
  - ae2ts:time_storage_cell_long_max
  - ae2ts:creative_time_cell
  - ae2ts:time_storage_component_1k
  - ae2ts:time_storage_component_4k
  - ae2ts:time_storage_component_16k
  - ae2ts:time_storage_component_64k
  - ae2ts:time_storage_component_256k
  - ae2ts:time_storage_component_1m
  - ae2ts:time_storage_component_4m
  - ae2ts:time_storage_component_16m
  - ae2ts:time_storage_component_64m
  - ae2ts:time_storage_component_256m
  - ae2ts:time_storage_component_long_max
---

<ItemGrid>
  <ItemIcon id="ae2ts:time_storage_cell_1k" />
  <ItemIcon id="ae2ts:time_storage_cell_4k" />
  <ItemIcon id="ae2ts:time_storage_cell_16k" />
  <ItemIcon id="ae2ts:time_storage_cell_64k" />
  <ItemIcon id="ae2ts:time_storage_cell_256k" />
  <ItemIcon id="ae2ts:time_storage_cell_1m" />
  <ItemIcon id="ae2ts:time_storage_cell_4m" />
  <ItemIcon id="ae2ts:time_storage_cell_16m" />
  <ItemIcon id="ae2ts:time_storage_cell_64m" />
  <ItemIcon id="ae2ts:time_storage_cell_256m" />
  <ItemIcon id="ae2ts:time_storage_cell_long_max" />
  <ItemIcon id="ae2ts:creative_time_cell" />
</ItemGrid>

# 时间存储元件

<AE2TSQuote author="-蓝猫">
时间-现在都被我支配在这小小的磁盘之中
</AE2TSQuote>

---

时间存储元件用来保存机器加工时收集的时间。先把它装进 ME 网络，再配置时间接口，就可以用存下的时间加速机器或生产物资。

## 时间收集与用量换算

1. 找一台能正常跑配方的机器，比如熔炉。选一个[时间接口或追赶接口](time_interfaces.md)，也可以用[超越接口](surpass_interface.md)。
2. 用[向量](vector.md)把块状接口连到机器上。用接口片的话，直接贴在机器上就行。
3. 给接口接好 ME 网络，选“输入时间”。想连烧好的铁锭也收回来，就选“输入时间与物品”。先别开“输出时间”。
4. 放入原料和燃料，让熔炉烧完一份，看看网络里多了多少时间。

收集量按配方的基础加工时间计算，每游戏刻折合 500 mB。比如一份配方原本要跑 200 刻，就能收 100,000 mB，也就是 100 B。

> 同一台机器同时启用收集和加速时，两项功能都会暂停。机器仍会正常加工，但网络里的时间不会增减。

要把时间从一张盘挪到另一张，可以用 [IO 端口](spacetime_io_port.md)。

## 合成存储器的安装与更换

手持时间存储组件，右键合成单元，就能把 1 个组件嵌进去，得到同容量、同系列的合成存储器。各系列支持的容量如下。

- 原版 AE 合成单元支持 1K 至 256K。
- MEGA 合成单元支持 1M 至 256M。
- Omni 的普通、复杂、量子合成单元都支持 1K 至 256M。

只有对应系列提供同容量的合成存储器时，才能嵌入组件。请等 CPU 完成当前任务后再更换，原组件会自动返还。空手潜行右键可直接取出组件。拆除并重新放置合成存储器后，原组件仍会保留。

## 引力科技存储盘的拆解

1K、4K、16K、64K、256K 的引力子存储盘和 FE 能量盘都可以拆。先清空，再拿着盘潜行使用，就能拿回做盘时用的组件。拆 FE 盘还会拿回物品存储外壳和能量接收器。

旧盘没记下用过哪种组件时，会还给你普通组件。能否使用 FE 盘仍取决于引力科技对 Applied Flux 的加载要求。
