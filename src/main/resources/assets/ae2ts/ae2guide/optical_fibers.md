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

光导纤维在时间坍缩立场外可以当普通 AE 线缆使用。在立场内，它还能**利用照到纤维上的光束为 AE 网络供能**。

## 纤维类型与频道容量

| 类型 | 频道上限 |
| --- | --- |
| 普通、包层、智能 | 4 |
| 致密、致密包层 | 8 |

五种纤维都和 AE 线缆一样放置。想在纤维上装总线，就用能装对应总线的细纤维。致密型能装哪些部件，和 AE 致密线缆一样。想一眼看出用了几个频道，可以换智能型。

开启频道时，哪怕整合包调高了 AE 全局频道倍率，纤维仍按表里的上限算。全局关掉频道时，就跟随 AE 的设置。

## 立场内的网络连接

1. 先按[时间坍缩立场](time_collapse.md)里的步骤，把光引进来，或在里面搭好[透镜](lenses.md)。
2. 把纤维放到光束**真正照到的那一格**，再用纤维接上设备。环境亮度和经过相邻方块的光束都无法供能。
3. 设备没亮，先沿着光往回看。前面有不透明的接收物，后面的纤维就接不到这束光了。

## 光能计算与供能限制

每个受光位置，每刻能替网络支付相当于**入射强度 × 50000 FE** 的费用。比如强度 8 的光照到纤维上，这一刻就能抵 400000 FE。网络用多少算多少，剩下的不会存到下一刻。

同一格同时收到强度 8 和 5 的光，只算较强的 8。想多供些能量，可以让不同位置各自接到光。沿着同一束光多铺几节纤维，不能保证每节都算一份。

断光后，对应的供能和频道能力也会一起消失。如果网络只在夜间离线，建议检查外部透镜是否依赖日光。
