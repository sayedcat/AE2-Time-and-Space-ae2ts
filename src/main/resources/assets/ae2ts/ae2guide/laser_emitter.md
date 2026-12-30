---
navigation:
  parent: index.md
  title: 激光发射器
  icon: ae2ts:laser_emitter
item_ids:
  - ae2ts:laser_emitter
  - ae2ts:half_doped_monocrystalline_silicon
  - ae2ts:ultrapure_monocrystalline_silicon
  - ae2ts:chip_substrate
  - ae2ts:mechanical_chip
  - ae2ts:spiral_rotor
---

# 激光发射器

发射口朝向放置者，支持六向放置。在激光加工工厂中，发射口朝下，底座从上方的感光端口接收有色光。空手右键可查看实际入射光、当前步骤的要求和剩余刻数。加工时会出现旋转聚焦环、步骤指示灯和向下扫描的光束。

<Recipe id="ae2ts:progression/laser_emitter" />

## 单晶硅

<Recipe id="ae2ts:smelting/half_doped_monocrystalline_silicon" />

<Recipe id="ae2ts:smelting/ultrapure_monocrystalline_silicon" />

## 芯片基底

用调度器搭建光刻机，将一片完美的单晶硅送入浮光方块，旁边放置接收成品的容器。让顶部感光端口接收到强度至少为 10 的光，右键结构打开光刻机。

在 JEI 查询芯片基底的配方，悬停步骤即可查看对应的 16×16 图案。白格表示已刻蚀，黑格表示保留。行号从上往下数，每行从最右侧开始，每格耗时 8 刻。用上下箭头选行，达到指定格数后暂停，刻满一行会自动停止。

核对成品图案，然后点击“导出芯片”。图案不一致时会导出蚀刻过的单晶硅。

## 螺旋转子与自动切刻

<Recipe id="ae2ts:spiral_rotor" />

手持螺旋转子或完美的单晶硅右键浮光方块即可放入，也可以用漏斗或管道输入。至少 1 个转子就能自动切刻，转子可重复使用，数量不影响速度。空手右键查看进度。潜行空手右键浮光方块可以取回一组转子。

在成型且光强达到 10 时，机器会自动换行、旋转硅片并从右往左切刻，每格 10 刻。断光时保留进度，恢复供光后继续。装入转子前已手动切刻的硅片仍需手动完成并导出。

浮光方块旁需要有可接收成品的容器。容器满时，机器保留成品并自动重试，成功导出后才使用下一片硅片。

## 序列加工

用调度器搭建总长 4 格的激光加工工厂，两端分别设为接入和输出模式，中间两个顶部端口保持感光模式。将芯片基底从接入端送入，成品从输出端取出。

光强以发射器实际接收到的数值为准，晶格能随当前光强计算。详见[透镜与光路](lenses.md)。

断光、频率或光强不符时，基底在工位等待，当前步重新计时。已完成的步骤随物品保存。完成第一步后，履带会将基底送往下一工位，同一工位不会连续计两步。
