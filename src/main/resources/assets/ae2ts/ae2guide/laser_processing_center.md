---
navigation:
  parent: index.md
  title: 激光加工中心
  icon: ae2ts:mechanical_chip
item_ids:
  - ae2ts:mechanical_chip
---

# 激光加工中心

让[光刻机](lithography.md)产出的芯片基底经过两次黄光照射，即可得到**机械芯片**。

## 搭建与加工

1. 在[调度器](structure_scheduler.md)里选择**激光加工工厂**。推荐总长 4 格，两端各占 1 格，中间正好有两个工位。
2. 沿履带箭头方向，将起点端口设为**接入**，终点设为**输出**，顶部保持**感光**。手持扳手按 Shift + 右键切换模式。
3. 用[波函数发生单元](me_standard_wave_function_generator.md)向两个顶部端口分别送入黄光。空手右键各工位的[激光发射器](laser_emitter.md)，确认实际收到的**光强恰好为 4**。
4. 两端各放一个箱子。将芯片基底放入接入端的箱子，每个工位照射 20 刻，成品送入输出端的箱子。

无光时基底直接通过，不计为完成一步。有光但颜色或强度不符时，基底会停下等待。
