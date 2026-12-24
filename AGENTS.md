## 光电照射7立方结构写入（2026-12-21）

- 用户确认7×7×7结构：十二棱含角68时间约束、149闪光玻璃、正面中心1控制器，内125空气。PhotoelectricStructure四水平朝向/高度边界及不强加载检测，空手右键实时判定；调度器复用材料预留与未用退款、权限和障碍保护补建。无新加工照射功能，GuideME同步。
- 隔离真实GameTest 1required全过，含四向搭壳成型/内部占位拒/玻璃替框拒及恢复，保存退出0；未专门实测新调度器扣料与客户端画面。完整build/test/check过，日志build/photoelectric-structure-server.log及build/photoelectric-structure-build.log。交付build/libs/ae2ts-3.2.jar，用户run未改。

## 光电照射结构JEI与连纹预览（2026-12-21）

- 新增独立JEI `ae2ts:photoelectric_structure` 分类/控制器与调度器催化入口/材料清单转移。PhotoelectricStructureWidget展示真实7×7×7模型、68/149/1材料、旋转缩放、剖视、Y−3..3分层，标注控制器下3层及贴地参考Y=1/Y=4；不强制贴地。
- JEI预览以实际方块烘焙模型和ConstraintCube连接邻居数据重算连接纹；玻璃内部相邻面剔除、不可覆盖实体，实体先绘后按变换深度绘玻璃，避免透明遮挡和断边。GuideME同步。
- `build/photoelectric-jei-final-build.log`完整build/test/check成功。客户端独立验证首次因隔离目录缺JEI依赖失败，补入项目现有JEI后客户端正常加载并退出0，但未生成预期截图/结果文件，故不宣称图形实机通过。用户run未改。

## 光电照射控制器外观写入（2026-12-21）

- 用户确认最终V8写入，新增 `ae2ts:photoelectric_irradiation_controller`。16×16三贴图与预览字节一致，绿色与顶部紫色改灰、正面紫色保留。水平朝向玩家，旋转镜像、中英名称、创造栏、镐挖与自身掉落齐；仅外观，功能配方未定。
- 资源JSON与贴图哈希验证通过，离线build含test/check成功，日志 `build/photoelectric-controller-build.log`，交付 `build/libs/ae2ts-3.2.jar`。未客户端实机目视，用户run未改。说明 `docs/photoelectric-controller.md`。

## MEKMM与闪电收集器接口联动（2026-12-21）

- 时间接口相邻带避雷针闪电收集器：每10刻时间接口/追赶/超越支付10B/50B/100B，回网络高压与超高压闪电各100/1000/5000。相邻MEKMM环境气体收集器：支付16B/64B/256B，回网络不稳定维度气体1000B/5000B/30000B；按Applied Mekanistics 1B=1000化学网络单位换算。方块扫六面、接口片扫贴面，有限模式空间/时间预检、失败不扣；超越无限沿原时间阈值补满。缺少可选模组时反射类不加载。
- 完整build/test/check通过，build/collector-link-build2.log；未实机端到端MEKMM/AE2LT收集器GameTest，用户run未改。说明docs/collector-linkage.md。

## 闪电加工机器接口加速（2026-12-21）

- 修AE2LT双tick机器世界频率维护刻抢占加速费用/同刻额度，LightningWorkTicks识别真实logic，将网络加工机器的维护世界刻只执行原生一次，加速留网络加工。催化器自身standalone设置选择路径，独立催化器虚拟时钟适配不改世界时间。原加工费用材料和红石等保。
- 带真实闪电/Thunderbolt隔离9required通过保存退出0，含五机器路径判定和既有三接口块片配置/1024熔炉精扣回归；未逐台完整闪电加工配方/独立催化器配方/客户端验收。首轮误认联网催化器注册项失败保，已改读取模式。完整build/test/check过，docs/lightning-interface-acceleration.md，用户run未改。

## 万象构序双向投料桥（2026-12-21）

- 对接21.3.0.9公开OmniBatch API：本模组精确CPU及时间阵列原生批量调用物质构筑井，矩阵MolecularBatchCraftingProvider按额度使用缩放样板；单份原生。向万象注册共轭供应器和空间阵列接收适配，严格验证槽总输入、输出及份数。空间加全批接收保证，原真实配方费用并行保，返还物不盲目倍增，类存在后延迟加载。仅compileOnly不入包。
- 带真实万象前置隔离GameTest 1required API测试供应器通过：4096准入/总输入8192输出12288/部分准入拒收模板保和close，保存退出0；非完整构筑井矩阵万象CPU驱动两巨构空间阵列端到端及取消恢复验证。build/omni-final-build.log完整build/test/check通过，早期Iterable.stream编译失败及可选配方缺依赖日志保。docs/omnisequence-dispatch.md，用户run未改。

## 核子与维度立方有序支线续投（2026-12-16）

- 用户优化两巨构断续投料。精确CPU面向内部共轭供应器批量交接不再限欧拉，普通时间阵列原生订单同样支持。有序游标最多64步安全前瞻，严格原生加工依赖检查与前序共享输入保留，巨量repeat压缩及pending存档兼容旧frames。有序瞬发等待返料可自适应续投。核子与维度立方瞬发批量不再被供应器已有任务的busy标志挡住，独立支线能进入各自多配方队列，原结构并发任务上限和输入校验保。天枢按真实调用和份数守同刻预算，空间批量守份数，回调前确立库存及waiting所有权，短抽取退款，模糊异常暂停。修供应器列表与CPU集合完成回调CME。机器加工并行/时长/费用和阵列2ms保护保，guide齐。
- 最终server目录25项required全过保存退出0，含两巨构瞬发双支线各4096完整交接/依赖等待/材料守恒/16384时间实扣，及19584格逆转时间阵列、四瞬发、天枢原生pool的交接额度/取消/无限来源短抽及消失/游标NBT与旧存档。absent目录无闪电及Thunderbolt9required全过。天枢host测试代理，未搭完整天枢，未用户全包完整超越接口树/新图形/性能基准。早期CME、busy阻挡独立支线及夹具时间源失败保。
- 完整强制build/test/check过，2.9 SHA256 EBE98BC5A48F1A3BBEC82A85516E700A574AB6D93BD7A4E9C519A3A53EB3C14B，package新增2变25同2996无删测试或新第三方依赖入包。docs/ordered-machine-dispatch-20261216.md，用户run及旧beta包未改。

## 天枢超算与维度立方批量投料（2026-12-16）

- 用户天枢多维核下单超越接口卡死，样板在维度立方。IDEA规划99至249ms但有35s落后，无现场栈不能定唯一根因。共轭供应器补Thunderbolt批量接口接既有原子收料，普通/扩展共用，缺省依赖内部类延迟加载，欧拉host类型防护，机器加工批次时长费用保，guide齐。
- server-final真实天枢pool与执行逻辑/成型核子及维度立方14required全过，含4096份单次交接/双支线同次发配汇合/比例溢出拒收/取消守恒/普通扩展供应器。absent2无闪电与Thunderbolt9required含原AE CPU订单全过，均存盘退出0。CPU host代理未搭完整天枢，手工计划未用户整包超越接口完整树，非卡死全解保证。首编译/夹具时长/可选类提前加载失败保并修。
- 完整build/test/check过，2.8 SHA256 39d60387e6cc36a2cf7ad81653961d3838852a8c3f0024e09492a6454fae385b，package新增2变13同2825无删除测试依赖入包，docs/tianshu-cube-batch-20261216.md。用户run及旧beta包未改。

## 三接口及怀表加速自查（2026-12-15）

- 修怀表定向target混入随机刻区域索引致目标位额外随机刻，targetIndex/区域dimensionIndex分离，randomRate统一区域索引，旧NBT自重建。优化watch倍率每次1查询/区块全局随机倍率快照/收集删重复排序。三接口倍率费用最高优先互斥去重保，guide齐。
- server19required真实三档块片配置/128256512炉进度与1024/足额精扣少1拒/同刻去重/母岩空间排除、怀表炉材料燃料/框内作物框外无/删恢复/存盘重载/TPS规则及新定向随机隔离全过退出0，完整build/test/check过。无全包全机器/性能基准/新图形验收，用户run未改。
- 2.7/beta1.7 SHA256 7024195f00b7b5ee010a0374190f756fe3db66e6fc80affdceeabba7f8ea0e08，docs/acceleration-watch-audit-20261215.md。

## 核子与维度立方显示及配方时长（2026-12-15）

- 用户明确并行只显示改核子4096/维度16834，MegastructureStatusScreen文字改，实际MachineTier.tasks/capacity保。目标4全部含继承duration固定5t，目标5固定1t，费用保，新批次生效旧在制剩余保，guide齐。
- server1required真实原生继承目录时长/其他层级/任务缓存限制保过，完整build/test/check过。无新客户端/实机产出计刻验收，用户run未改。
- 2.7/beta1.7 SHA256 789ecd5451a73929b237986b39dd18d1bb35ae6e17d6832327be40e65d999df7，docs/mega-duration-20261215.md。

## 空间阵列八角混装（2026-12-15）

- 用户MAX显示改9.2E（时间核心欧拉内存预览），空间5×5八角各可时间约束/中天，36边完整前提逐个计数，基础100M+每中天250M，8满2.1G。八中天瞬结门槛保。搭模块保已有时间约束角不覆盖，空角默认中天，guide表格0至8齐。
- server1required真实0至8混装/并行/错误边与缺角无加成过退出0，完整build/test/check过。未客户端图形/自动搭建扣料实测，用户run未改。
- 2.7/beta1.7 SHA256 b96157b5b44d90ec1a1744c0afa30ff395d812d86aa63bbdd0a0a3ee4f415cfd，docs/spatial-corner-mix-20261215.md。

## AE物品栏槽位边框同步（2026-12-15）

- 用户要求注入器删深色围边/物品栏按原版AE图，AeGuiTheme.inventory真实玩家槽坐标分组整组浅框/面板分隔/9A9FB4上沿，时间空间端口寰眼及三机器齐，空间样板原生贴图保。注入输入围边清为面板色。槽位置菜单交互生产保。
- client七页实际绘制截图目视过退出0（构造菜单非发包，装配夹具title错key原样），build完整build/test/check过，无全资源包/所有缩放验收，用户run未改。
- 2.7/beta1.7 SHA256 180e510df4a6bfa832cc0ddb2c5c679261bbbab9d17fc2844b0f28796176d782，docs/ae-slot-style-20261215.md。

## 时间阵列核心留空与信息页（2026-12-15）

- 自动搭建跳过背部15格核心位，已有占位不删。端口核心信息弹层四核可选/放置核心，右侧当前内嵌数量计算所选核内存并行预览。关机才放、仅空气、同核不耗、占位拒，SchedulerMaterials扣料退款/事件回滚，弹层隔离槽位操作，guide齐。旧占位需手拆。
- server3真实1required六向/生存扣1/重复/占位/缺料/开锁/选择全过；client实际弹层截图目视过（构造菜单，非点击发包整链），最终名宽微调编译未重拍，build-final完整build/test/check过。未重跑19584自动搭建，用户run未改。
- 2.7/beta1.7 SHA256 8c854575d5f1c005db3b53c9b3935878b7270928e5a9cd1a28f123a0c81fb40d，docs/time-array-core-placement-20261215.md。

## 无限原力隐藏创造栏（2026-12-15）

- 用户要求暂不进创造栏，删除Ae2ts创造栏INFINITE_FORCE入口，物品注册ID与功能保留，仍可命令获取。完整build/test/check通过，未客户端图形复验，用户run未改。
- 2.7/beta1.7 SHA256 88db864acebbcb0353c185e8e7bf4bfda7eab26f53703a306c51de0829268693，docs/infinite-force-hide-creative-20261215.md。

## 无限原力精细无符号手掌（2026-12-15）

- 用户批准V3无∞精细动漫肉色手写入，ForceHandMesh加载25个完整曲面姿态替换程序长方体，浅掌纹/指节/指甲，单帧约2.9万三角形，压缩13.15MB。初统一绑定指根拉扯已改完整帧修复，非骨骼动画。仅巨手去符号，物品图标保，服务端地图破坏规则保。
- client2实际张手握拳淡出目视/退出0，25帧边界索引有限值核验，build-final完整build/test/check过，无测试入包。淡出能见部分背面，未全包光影/低配帧耗验收，用户run未改。
- 2.7/beta1.7 SHA256 deb197a735c7a64eec9c3082507a09970a4c769a7f17d6656baaa5604cee3d12，docs/infinite-force-hand-20261215.md。

## 无限原力区块地图与捏碎（2026-12-15）

- 用户明确全高度含玩家致命，右键开17×17地表采样区块地图/框选/平移，服务器持物维度会话权限加载校验。投影中心放大→3D关节手地下伸出→握拳→120t起全高分批清除方块液体非玩家实体/玩家致命→完成30t淡出。掌中地表为采样视觉副本，未移动完整实际区块。单维度1任务/4ms扫描与2048变更预算/存档进度/卸载等待不强载，未加能耗冷却，guide齐。
- server1required真实最低基岩最高方块液体猪玩家相邻边界及时序/NBT过；client2真实渲染地图投影张手握拳截图目视过退出0（地图构造数据，非鼠标发包整链），完整build/test/check过。无全包光影/多人大区/重启恢复实测，用户run未改。
- 2.7/beta1.7 SHA256 a407cd03180d12c0a3dc77e3e182bc0ecdb04881418b44bb7299d116b91973d6，docs/infinite-force-ability-20261215.md。

## 无限原力物品栏配色（2026-12-15）

- 用户实际截图要求融入周边物品，V10改冷灰紫描边/奶油肉色分块明暗/银蓝紫∞，原32×32轮廓和alpha逐像素保。仅PNG变化，无模型功能改动。
- build完整build/test/check过，缩放预览目视，无新游戏图形验收，用户run未改。2.7/beta1.7 SHA256 f45fefbdc639507454035180478b0b78f1801c4f6214385bc29e8ffbfbc70eac，docs/infinite-force-texture-20261215.md。

## 无限原力基础物品（2026-12-15）

- 用户批准V9圆弧动漫肉色小手掌/加强紫色∞写入，ae2ts:infinite_force普通Item单件堆叠，中英名及创造栏分子剪刀后，generated模型/32×32透明贴图与批准PNG字节同。功能后定，无配方交互能力。
- 完整build/test/check过，未新客户端验收，用户run未改。2.7/beta1.7 SHA256 c2666ab41b52c01fa7685093f399ca6ea86ecbf067b1d44867da1e27143190c3，docs/infinite-force-item-20261215.md。

## 空间阵列并行单位一位小数（2026-12-15）

- 用户页面并行用单位留1位小数，SpatialScreens.parallelLabel按1000K/M/G/T/P/E与ROOT %.1f，2.1G/MAX9.2E。仅显示，build完整build/test/check过，无新图形验收，用户run未改。2.7/beta1.7 SHA256 3275da7f315936d18123c2924caaac11b1fdead90c04a8bfde9b7ace40e0e944，docs/spatial-parallel-units-20261215.md。

## 七类UI统一AE原生色板（2026-12-15）

- 用户七界面对齐AE终端。AeGuiTheme采原生CBCCD4/ADB0C4/9A9FB4/413F54/878FA5/F2F2F2，时间/空间端口及寰眼面板槽按钮共享，寰眼蓝底移除，空间搭建按钮一致；三机器panel及注入额外槽/配置面板映射色，PNG尺寸alpha保，样板原色贴图保，菜单布局点击及生产未改。
- client实际绘制七页截图目视完成退出0（客户端构造菜单，非网络交互；装配测试title key错不代表生产标题改），无全包光影资源包/所有hover倍率验收。texture-validation三PNG维度alpha同，build完整build/test/check过，无测试入包，用户run未改。
- 2.7/beta1.7 SHA2567ce98afcad194a0c357e93de0979e2e1a86d3fe1d4a0aaa1f346299dfc8f4f2c，docs/ae-ui-theme-20261215.md与build同名package.json。

## 时逝掠夺删无限提示（2026-12-15）

- 用户截图指定删除“超越无限模式沿用阈值补满规则”，仅停绘制该提示，其他条件与生产保；build完整build/test/check过，未图形复验，package仅JEI插件class变无新增删。2.7/beta1.7 SHA256 c20ab6454d22ddf8991662a9b48357252322442cad768d3f1b6e01515bf41234，docs/time-plunder-hint-trim-20261215.md，用户run未改。

## 时间盘IO双向许可（2026-12-15）

- 用户检查时间盘IO导入导出，超出为笔误。确TimeNetworkAccess未准IO致网络两向拒TimeKey，补在线IOPortBlockEntity许可含原AE与超时空，空/玩家源及非时间存储限制保，预算能耗满度原样guide齐。
- server7required真实两IO1234导出/空盘出槽、余37部分转源964/满不扣、反向37填满出槽网964/任意来源拒+旧IO过滤4卡六面频道物品回归过保存退出0；build完整build/test/check过。未客户端/无限盘/所有第三方IO或中途NBT退款，用户run未改。
- package仅TimeNetworkAccess.class与IOguide变无新增删，2.7/beta1.7 SHA25621900a6bb81454cca5631db0d046a0788f277b105ff052219df24fecb4f3304a，docs/time-io-audit-20261215.md。

## 时逝掠夺JEI仅时间接口（2026-12-15）

- 用户改接口资源生产→时逝掠夺，JEI注册过滤tier0及仅时间块/片催化入口，追赶超越配方功能保，语言guide及KubeJS文档齐。build-final完整build/test/check过，无本轮图形验收，用户run未改。
- 2.7/beta1.7 SHA256 d42b0361c75fe7ca6c7b6a307b8bafe8d288f00e37b043d9c31d810116fe9123，docs/time-plunder-jei-20261215.md及build同名package.json。

## 瞬发执行单元槽上限4（2026-12-15）

- 用户指定最多4；容器limit与菜单slot统一min(4,26-其他)，原生普通/Shift等受限，合计26保，旧超量不删仍拒运行可取出，guide齐。
- server2required普通/Shift4/重复100/余量守恒/24内存仅余2及原完整阵列回归过保存退出0；build完整build/test/check过，无独立客户端验收，用户run未改。
- package两class及guide变无新增删，2.7/beta1.7 SHA256aae0cb97e2ba75abaa9d403e9edc323bec4fc81ed6910ed87390882549a78335，docs/time-array-instant-limit-20261215.md。

## 阵列Shift交互与开关显示（2026-12-15）

- 用户报Shift安装不流畅/开关方块消失：单元只走对应槽，满/锁不回退背包快捷栏，部分余量原位，前零进展保护保；客户端菜单独立SimpleContainer避免BE外观更新清模块影响预测。TimeArrayMovingRings每刻2→64区段，通过公开blockChanged flags8按区段中心触发原版/Sodium优先重建，原隐藏与动画保。
- server2两required真实6互换600点击/空1装1/满和余量不跳槽+原完整阵列开关容量NBT背核网76掉落过保存退出0；client真实Sodium0.8.13在线菜单/关机12/10/4/50保/393格解除隐藏/重启动画completed过退出0，双截图目视。无用户全包Iris/六向高频开关/硬件Shift延迟保证。首次私有编译失败修公开API保日志。
- build完整build/test/check过，package菜单含两匿名类及MovingRings共4class变无新增删测试入包，其余同。2.7/beta1.7 SHA256987882d8bf5d4b23ba389650d3191ab1a57efcf3de325bb8af45f22301ec0dbc，docs/time-array-interaction-20261215.md，用户run未改。

## 递归阵列更换单元零容量Shift死循环（2026-12-15）

- IDEA run日志11:34末无Java crash，daemon证进程-805306369退出，不当具体定因；37524一次线程栈仅Gradle。明确代码缺陷：26共限占满其他种空槽cap0仍mayPlace，原版moveItemStackTo split0报true→quickMoveStack非空→clicked QUICK_MOVE while无进展死循环。修mayPlace容量>0与来源count不减返回EMPTY双防护，开关/核心/容量规则保。
- server.log2required真实6互换组合各100次clicked/满26守恒/空1装1及原19584核心容量开锁NBT双端网/76掉落全过保存退出0。build.log完整build/test/check过，无用户全包现场复验，非全部崩溃保证，用户run未改。
- package.json仅菜单及匿名槽2class变其余同无新增删测试入包，2.7/beta1.7 SHA2569b29252b60391523b067261e11786c2020fcadc3379c466aae3290411b8654e4，docs/time-array-shift-fix-20261215.md。

## 接口生产配方化（2026-12-14）

- 用户授权原生配方+JEI+KubeJS、引力母岩标记消耗适配。ae2ts:interface_production 55默认，六类型/三档/目标ID标签/周期费用数量固定产物优先级/母岩marker_per_item；移除停产无硬编码回退，旧母岩目录仅动态兼容。原阈值无限/FAA额外/组件精确退款NBT保，材料滑块独立。JEI六催化接口+目标固定产物/动态说明，guide和docs/interface-production-kubejs.md齐。
- server10真实AE19.2.19+GVT21.0.0.5-beta/NF265/Java21共66required全过保存退出0，配方替换删除实际产钻/codec网络与旧生产、标记退款重入、矿物坍缩齐。client3/4真实KubeJS381/Rhino91/JEI19.70脚本增2删2零失败及客户端字段/JEI查询全布局过退出0，实际分类截图目视；末坍缩/矿物文案仅编译未重拍。未测同连接reload刷新JEI/全部可选母岩/用户全包性能，零费边界修在server10但无单独夹具。早期夹具资源/依赖/文件锁失败保。
- build-final完整build/test/check过；package10变64新增2907同无删无测试新依赖。2.7/beta1.7同SHA2565c36ca6bd0401ce1d09980616b6c51c0269f841b465063262522886ee935aa73，docs/interface-production-recipes-20261214.md，用户实例未改。

## 每接口调度单滑块（2026-12-14）

- 用户删除统一TOML改左工具栏自拟双滑轨图标，最终输入输出共“接口调度速率”单滑块，0.1～100刻默认10松开提交，服务端权限范围校验，块片独立logic NBT，双同步兼容值一致。旧配置停读不删用户文件，模板标停guide齐，Clock相位守恒/其他加速FE备货保。
- server-final3required独立/范围/NBT/小数Clock/真实0.1传100守恒全过退出0；client-shared块片单滑块截图目视过退出0，夹具结果旧文案不算1024新证据，未真实释放发包整链；final-build完整build/test/check过。初夹具编译/双值旧断言失败修保。
- 2.7及beta1.7同SHA2569f80ffc3e3e8a9c9cf9eb7c044f0810dc7b83f1b7dd3f2afb9f860d22e3a14cc，docs/interface-transfer-ui-20261214.md；用户实例未改。
## 三接口加速自查优化（2026-12-14）

- 时间/追赶/超越块片共用加速优化：每供应接口倍率快照排序，删采集重复排序；母岩同刻记录每Level每刻清一次避免目标数平方清理；ACTIVE身份集防A→B→A嵌套重复付费。倍率费用最高优先/不降档/互斥去重原生加工规则保，非性能硬保证。
- tiers15required最终全过保存退出0，三档块片配置+128/256/512实际炉+1024/少1拒/精扣/同刻去重/母岩与空间排除；首派生夹具6项末尾写死tier3失败保修夹具过。final-build完整build/test/check过，未全包/图形/高负载或嵌套专门测试。前取消引力发配适配未实现。
- 2.7及beta1.7同SHA256cfac593b1a3bab4c837c7eb6211c6dd9ae6d4b65b0a14ca820a6933abb8852c9，docs/interface-acceleration-audit-20261214.md；用户实例未改。
## 时间阵列失效自动关机（2026-12-14）

- 用户已成型后拆块等失效立即关机。组成格变更单格合法校验、堵正面即时关，背核换占位亦关；修复不自启需手开。扫描发现原完整变缺失（含未加载）兜底关，无强载；首次未成型开机保等待。guide齐。
- server1required真实拆块立即关/修复不启/手动恢复/堵面关/双端解锁断网与模块容量守恒过保存退出0。后收紧背部占位失效仅静态+完整build/test/check过，未再游戏/客户端。IDEA旧崩溃仍未定未本轮复现，用户实例未改。
- 2.7及beta1.7同SHA25668a9d8cacfd50d98a1d76f86f2f9f766188c8bfc3e2db37ab7c7b644dbf4da60，docs/time-array-auto-off-20261214.md。
## 时间阵列开关机（2026-12-14）

- 用户仍崩溃改显式开关机，删离线换规则：默认关机/旧无字段也关，GUI按钮与NBT同步，关机可配置不扫描成型不接网；开机锁四槽红叉和背部核心手动BreakEvent，网络离线不解锁，再验证成型，未成型仍锁可关机。关机停动画清容量detach保任务材料，双端暴露面关闭/getGridNode屏蔽/断内部连；guide同步。空间端口原行为保。
- server1required默认关不扫无节点/核心容量/守恒/开锁/背部网/关双断网/掉落过退出0；client真实按钮红叉成型动画completed截图目视过退出0。初getGridNode未屏蔽失败保后过。final-build完整build/test/check过，最终初始暴露面收紧未再图形。非用户IDEA全包复现，崩溃仍无堆栈不能断言已解决。
- 2.7及beta1.7同SHA256d41fc166345ca4f0bd80ead0ff8b8e28647943efeeea30218d1d3d124c774b62，docs/time-array-power-20261214.md；用户运行实例未改。
## 单元离线更换与插入回调（2026-12-14）

- 用户四类单元只离线更换，networkOnline实时服务端锁mayPlace/mayPickup/点击/Shift/快捷交换/双击，15项数据在线同步，在线红叉提示及guide齐；背部接网也锁。回调去立即19584全扫，清容量沿10t刷新，同刻shell缓存/结构事件失效，NBT读抑制运行回调。
- server.log100次回调零扫描/带Level20次读恢复过；server-locked1required真实在线拒改守恒/离线安装/容量核心/NBT/掉落全过退出0。client在线同步四红叉截图目视动画completed过退出0，final-build完整build/test/check过。IDEA日志13:09:07止无崩溃堆栈，未断言全包崩溃根因已解决，未改用户实例。
- 外部版本已2.7保；ae2ts-2.7.jar和beta1.7同SHA256cd1dddde7d7f7294db1d00c47dd5bdbbaf573e4e88f30f4bab647c1b2a74d66e，旧2.6包未覆；docs/time-array-insert-fix-20261214.md。
## 时间阵列V6动画写入（2026-12-14）

- 用户修复预览约束连纹并授权V6，预览connected掩码齐。新TimeArrayV6Renderer三针393格147/123/123独立连纹缓存、120/40/12s，内环/10s波/反向蓝紫几何/核心脉冲，无外缘环流星，六向基矩阵共蓝图；原格仅视觉隐藏碰撞检测保。原生线条非浏览器辉光。客户端起始时间同步修，服务器仍重验。
- client-final实际成型/菜单/动画active/completed保存退出0截图目视；前两轮时间同步断言失败保，不计过。final-build完整build/test/check过。未六向逐向图形/失效截图/光影Sodium/帧耗时基准。缓存模型/无每帧世界扫，但393格每帧提交外面。
- 2.6及beta1.7同SHA2567fb2a651a1afcee3bdcc2ab09907d42518df651e67287eff67df22258b1aed41，docs/time-array-animation-20261214.md；用户实例未改。
## 时间阵列GuideME同步（2026-12-14）

- 用户本轮授权guide同步，time_array与structure_scheduler改六向新结构/背部核心/内嵌≤26+熵减50/掉落/双端接网/旧倍率与高级恰4瞬发，删旧顶部魔方20格要求，保目录item_ids及后续执行细节。
- build完整build/test/check过；package仅两guide变2907同无删class变，未图形排版或重跑游戏。2.6及beta1.7同SHA256340a30b97668c37a5986d1e95d9a6f16d4a34cc33fa8eb5b62266df4bb045d84，docs/time-array-guide-20261214.md；用户实例未改。
## 时间阵列内嵌与背部核心（2026-12-14）

- 背部反面15格默认时间约束，可手换四核；检测调度保核心，拆壳保核心。GUI四专用内嵌槽，内存/并行/瞬发合计≤26，熵减必须50，破端口掉全部内部材料/卸载保NBT。用户确认沿旧稳定4计算16逆转32倍率、2GiB/256及欧拉MAX，瞬发高级≤4恰4启用；低核装瞬发拒运行。guide保。
- 四核改BE六面AE节点，成型内部连正面端口，同网单CPU入口1频道；每10t六方向15格找唯一主机无强载，失效卸载重连处理。独立核心有零耗AE节点但不链接其他阵列。server-final1required实Shift上限守恒/四核容量瞬发门槛/NBT/背部供电同网/破端口76掉落全过退出0；client真实服务端菜单12/10/4/50同步/核心名/成型/completed过截图目视退出0。未全跨chunk重载切网/实际订单瞬发回归；首独立菜单空槽不计同步通过。
- final-build完整build/test/check过；package14变5新class2890同无删测试新依赖guide变。2.6及beta1.7同SHA256689288a6e7f4b8ecbd33e61099f3c1bdb7d541938d27df5ddd497dcf7ed1046a，docs/time-array-embedded-20261214.md；用户实例未改。
## 时间阵列秒针与磨制卢克斯配方（2026-12-14）

- 用户秒针123磨制空间→空间约束，总空间约束2385；位置/时分针/六向保，共享蓝图JEI自动齐。磨制空间块及其配方保。新增四卢克斯水晶块2×2→磨制卢克斯4，仿石砖；guide保。
- build完整build/test/check过，package仅蓝图变+新配方/2902同无删除class变，本轮未游戏验收。2.6及beta1.7同SHA256045f9406f17e101fa5d1196f8dd1006eb0babed2912f76c86755ac4c8267d79f，docs/time-array-second-hand-20261214.md；用户实例未改。
## 时间阵列三针材料（2026-12-14）

- 时间水晶块全换磨制时间；原导出26/28/30指针层短中长时分秒主体分别时间约束/磨制卢克斯/磨制空间，装饰保，19584坐标六向保，JEI共享蓝图同步，guide容量待定保。磨制卢克斯已有，新增polished_spatial_crystal_block银紫磨面16×16静态块/模型中英创造镐掉落齐，空间水晶块石切1:1。
- build完整build/test/check过；server.log1required真实六向全格搭建成型/数量/补扣/障碍空气回归过保存退出0。新纹理目视，未重跑图形JEI/石切GUI。数量磨时8015磨卢694时约2906空间4232空约2262卢1352磨空123+端口1。用户实例未改/旧材料需换。
- 2.6及beta1.7同SHA2569bc2cc6061cc4bb68a6ff2b26ed0045995221f3a379a774e9e024e4323e9a06f，docs/time-array-hand-materials-20261214.md。
## 时间端口六向放置（2026-12-14）

- 用户确认上下+四水平，时间端口六向FACING，玩家yaw/pitch反向最近方向，俯正面UP仰DOWN，阵列跟随平躺或立式，模型上下冰蓝正面齐。空间端口仍水平放置，仅补共用六状态缺模。蓝图UP原平铺/DOWN翻转/水平立式，逆变换及前方空气保，guide材料容量待定保。旧端口需拆重放。
- server.log1required真实六视角放置+六向19584块/逆变换/成型/补建扣料/障碍空气回归全过保存退出0；client六向模型sprite正面断言全PASS/completed退出0，最终角度实现后未重跑客户端（模型不变）；final-build完整build/test/check过。历史上下模型反转/上下文断言/并行资源缺蓝图失败保，不计过。非用户全包/鼠标硬件放置验收。
- 2.6及beta1.7同SHA256b4926c53c552b7806238cd64e66962c2d41ca57f444b28e4ead24b3c31b86fb4，docs/time-array-six-facing-20261214.md，用户实例未改。
## 时间阵列跟随端口立式朝向（2026-12-14）

- 用户确认冰蓝为时间端口正面，整阵列立式展开在背后，随原生四水平玩家摆放朝向，前方1格必须空气；堵塞拒成型/搭建不清块。原19584材料保，面宽高121厚16，端口前层中心背后15；顶面空间端口正面图案仍保。检测/搭建/拆卸/失效/防刷怪转换齐、JEI立式/Y±60齐，guide及容量待定不变。旧水平结构不自动迁移。
- build完整build/test/check过；server.log1required真实四向19584全格/补建扣料/障碍/前堵拒清空恢复全过保存退出0；client实际成型同步/JEIwidget截图立式目视/completed过保存退出0，非全包/手动四向放置JEI转移全流程。package8既有变2889同无删guide蓝图同无测试入包。
- 交付2.6及beta1.7同SHA2562d2f77bc4a5681b4f21e9826c61617aa2a7ea7927de24ecdefa85fc4f43c1e80，docs/time-array-facing-20261214.md；用户实例未改。
## 时间阵列半尺寸陨星结构（2026-12-14）

- 用户批准最后预览替换时间阵列，121×121×16，外19584+时间端口1，X/Z±60Y−15..0，逐格材质与半尺寸预览一致。端口仅顶面改空间端口正面，仍时间身份。共享蓝图检测/调度/拆卸/JEI，JEI分层尺寸材料齐，guide按用户原样保。旧结构不迁移清除、旧魔方要求和动画停。
- 内存/并行/瞬发待用户规定：容量EMPTY不能接单；旧GUI搭魔方与增减入口禁、显示待定，旧算法未重写，未验旧任务迁移。服务端读档重验客户端保同步。server.log1required真实调度器全19584格/成型无旧核/零容量/生存补1扣1/重复免费/障碍保过退出0。client.log实际JEI共载widget/成型同步/停旧动画/completed过保存退出0，截图目视；初缺JEI失败保，不计过。
- final-build完整build/test/check过；package11既有变2886同无新增删测试guide变化。版本2.6，build/libs/ae2ts-2.6.jar及beta-1.7同SHA256b62b5565e20145fce4568a52271a1603bb2452b62a8ed6c6a04b842910a160ca。docs/time-array-catcher-20261214.md。用户实例未改、非整包/手动JEI转移全流程验收。
## Fallen star独立50×50分区（2026-12-13）

- 用户改每50×50区块必定尝试并忽略AE陨石限制。spacing40→50/frequency1/sep0保，删除Structure整区AE排除及Regions预测扫描，保自身主世界群系/高度，非任意维度强放。指北针原读spacing和共用生成预测自动同步±32约25600格；guide齐，旧区块不回填。
- build/fallen-star-independent-20261213/server.log真实8required全过保存退出0：1600正负分区、16实际生成候选含至少4真实AE起点共存、低高度拒、原结构/掉落/指北针。build.log完整build/test/check过；包仅4条变2893同无新增删测试依赖。未图形/整包自然分布/旧存档跨分区全定位验收，用户实例未改。
- 保外部mod_version2.6，交付build/libs/ae2ts-2.6.jar与beta-1.7同SHA2562c461314dac1ca1fb8dbbafdd4e10622ec5b7c240ab0a0ed6c63581501f4cfee，docs/fallen-star-independent-20261213.md。仅MC1.21.1 NeoForge，非NovaEngineering1.12.2。

## 服务端关闭Spark后仍卡顿复查（2026-12-13）

- D:/NAST/nats-server-0.4.1 Spark backgroundProfiler已false，新崩溃无采样线程仍15:21:55 watchdog退出；根因未定，非已修复，旧Spark放大候选不能当解决结论。最新主线程Architectury拾取事件入口单快照不定罪，期间世界刻仍推进，watchdog比较getNextTickTime非证明固定函数卡死60s。
- 末9次5.58～8.521s间隔全部差24世界刻，RTS记录无24刻节流；AE2LT天枢139容器重复扫描与此前连续辐射死亡/出生搜索为候选非定因。离线掉落物36+定向1包括未加载，不支持清物品；Jade空库存异常被捕非主因证。服务器无ae2ts。当前仅剩Gradle JVM，未重启/改服务器/新采样。
- docs/server-tps-followup-20261213.md与build同名证据齐，准备可选gc/safepoint启动参数但未应用。下一轮单变量对照闲置/暂停发配/编码拾取及宿主负载；不高频全线程采样、不清盘删实体/禁watchdog。旧两报告已加后续更正入口。

## Fallen star40×40分区（2026-12-13）

- 用户改40×40区块，spacing与REGION_CHUNKS均80→40，640×640格一候选，AE同区排除保；其他高度/形状/核心掉落保。指北针仍±32区域读取新spacing约2万格，guide齐，旧区块不回填，候选密度4倍非实际保证。
- build/fallen-star-spacing-20261213/server.log8required分区/AE排除/结构与掉落/指北针全过保存退出0，build完整build/test/check过。package仅3条变/2717同无新增删测试入包。未图形全包/自然密度统计，用户实例未改。交付build/libs/ae2ts-beta-1.7.jar SHA256862a7fe30d6a05e2abaf2456d38ae124ba2eb0238308a28fdf514cbbf17354ad；docs/fallen-star-spacing-20261213.md。

## 融入时间的电路板动画（2026-12-13）

- 用户批准V1汇聚/脉冲写入，PNG与批准80帧图集字节同，16×16透明轮廓逐帧保，原生插值128t=6.4秒，无Java模型配方功能变。build/time-infused-circuit-animation-20261213/build.log完整build/test/check过，package仅PNG变新mcmeta/2718同，无删class。未游戏客户端验收，用户实例未改。交付build/libs/ae2ts-beta-1.7.jar SHA256a76b6f366499cfcfd4e66ad80145e72104e2e4fae8475e1b06fdc8327688fca1；docs/time-infused-circuit-animation-20261213.md。

## 反常种子指南删材料文字（2026-12-13）

- 用户截图指定删除镌刻阶段材料/32秒/16384FE整段文字，保Recipe显示与真实配方。build/anomalous-guide-trim-20261213/build.log完整build/test/check过，包仅该guide变无新增删class变化。未图形验收。交付build/libs/ae2ts-beta-1.7.jar SHA256d32831630495300d980d6c75407429ffc31306aea99cdd0992bbc70f93e9ed31，用户实例未改。

## 反熵选中与模板来源（2026-12-13）

- 准星反熵块冰蓝完整边框，客户端原生深度线条，不改材质碰撞。删本模组ae2:inscriber_presses扩充，神秘块不掉时间模板，原四模板/精准自身与反熵掉落保。
- build/anti-entropy-highlight-20261212/server2.log三required真实掉落与压印两次保模板全过保存退出0；初旧空模板全无配方断言失败保，隔离去两无关断言后实际加工过，生产配方未改。client.log/result实际准星边框及截图目视过退出0，build完整build/test/check过。用户外部版本改2.5保，交付正常2.5包复制beta1.7 SHA2563bf047dc51b92fd3e50b183e561f10de2a96e36e861eaeec8513c6edcbffdcfc；package.json含版本元数据，未测试入包/用户实例未改。docs/anti-entropy-highlight-20261212.md，非全包光影验收。

## 电路板与拓扑处理器动画（2026-12-12）

- 用户批准V1写入：空间电路板银紫折叠波、光学电路板金白扫描、拓扑处理器蓝金双相环绕。三PNG与批准图集字节同，60帧透明轮廓逐帧保，原生插值+2/1/2/1/2刻序共96t=4.8秒，无Java模型功能改动。
- build/circuit-effects-20261212/build.log完整build/test/check过，package仅三PNG变新三mcmeta/2713同无删class测试依赖。未游戏客户端验收，用户实例未改。交付build/libs/ae2ts-beta-1.7.jar SHA256dc00fdae1489088d08f0139ce3e3e6c03008d919bba83318863f6f7f54272a22；docs/circuit-effects-20261212.md。

## 三者指南合并（2026-12-12）

- 时间水晶/反熵方块/熵语之种合并time_crystal.md，模板同页入口，标题目录齐，寻找→掉落→转化→培育，旧种子页删除无悬链。build/time-crystal-guide-merge-20261212/build.log完整build/test/check过，包仅两guide变一旧页删无class变化；未图形排版/重跑游戏行为。交付build/libs/ae2ts-beta-1.7.jar SHA25604cd8affcadc42370ae4c859143a0f5b811be127a49e867ceb278c1ca7dca208；docs/time-crystal-guide-merge-20261212.md，用户实例未改。

## Fallen star反熵核心与掉落（2026-12-12）

- 用户指定新生成中心anti_entropy_block，原piece/MotherRoll存档和随机消耗保，100合法roll固定反熵核；旧世界不迁移。反熵块统一掉落time_press1+独立40%熵语之种1（用户反熵种子指现物品），无时运/精准分支无自身，爆炸仍survives_explosion。指北针实时/离线palette加新核保三旧母岩，移除失效/已采不复活/原40t动画保。时间水晶/种子/指北针guide齐。
- build/fallen-star-core-20261212/server4.log真实8required结构多变体旋转分chunk/最近移除下一目标/存档新旧palette/远搜不加载/1000组3工具固定源等价与40%统计全过保存退出0，build完整build/test/check过。首测试导入冲突/第二未锁掉落随机源/第三连续种子首值相关失败保，最终独立种子通过。未图形全包，package7既有变2710同无新增删测试入包。交付build/libs/ae2ts-beta-1.7.jar SHA2568e0767491d57c4f4dff719d2120ad45086cca1c59e31c0b33168c3544d84f01d；docs/fallen-star-core-20261212.md，用户实例未改。

## 熵语之种降级转化母岩（2026-12-12）

- 用户指定右键，AE无瑕→有瑕时间/有瑕→破裂时间/开裂→损坏时间/损坏→福鲁伊克斯块。物品ID纹理保，EntropyWhisperSeedItem成功setBlock后生存耗1创造不耗，主副手/重复与无关块拒/原生权限保，客户端仅预测，既有邻晶芽不主动处理，无新获取配方。指南目录齐。
- build/entropy-seed-conversion-20261212/server.log真实一综合required四档真实useOn/扣料/重复/无关/双手/创造/旁观冒险全过保存退出0；build完整build/test/check过。非硬件/用户全包/领地插件验收，package.json无删除测试入包。交付build/libs/ae2ts-beta-1.7.jar SHA256034cfdd4b3bb6bcb70488f7cdddf2d395883f172b5463d57a99722e429a0172b；docs/entropy-seed-conversion-20261212.md，用户实例未改。

## 熵语之种基础物品（2026-12-12）

- 用户批准V2恩特罗基底银紫冰蓝写入，普通Item ae2ts:entropy_whisper_seed默认64，中英名称/创造栏反常精华后，PNG与批准V2字节同、原生generated模型；无种植配方交互或新依赖条件，功能后定。
- build/entropy-whisper-seed-20261212/build.log完整build/test/check过，模型路径/语言/纹理一致核验；无新游戏或图形验收。package.json新增模型贴图两资源无删除测试依赖，反熵方块与接口配置保。交付build/libs/ae2ts-beta-1.7.jar SHA256c64de85ccad267cf89baf8af26f9e801c19d70f97bcb1ac9fde5abb39ae45c5e；docs/entropy-whisper-seed-20261212.md，用户实例未改。

## 反熵方块与流光（2026-12-12）

- 用户批准V5强化流动写入，功能后定。ae2ts:anti_entropy_block普通块/BlockItem64，中英名/创造栏约束后/镐采自身/硬3抗6金属声，无配方交互生产BE/tick。V3原AE接口边框+截图还原回纹蓝芯，V5透明流光叠静底，全部40帧逐像素同批准，边框静止；原生cutout与神秘块fullbright面数据/插值，2/1/2/1/2刻帧序共64t=3.2秒，非世界发光。
- build/anti-entropy-block-20261212/build.log完整build/test/check过；server.log1required真实注册/放置/掉落过保存退出0；client.log/client2.log/result实际模型与流动层/completed过退出0，两时间截图流纹变已目视。展示截图较设计板暗，非所有环境亮度等同保证，无全包/光影验收。package5既有变8新增2700同无删测试入包，详docs/anti-entropy-block-20261212.md。交付build/libs/ae2ts-beta-1.7.jar SHA2561567135ec6f3d169d5b18ee02788117a9c59825c2bb4172ffdeeda6bd39e48fd；用户实例未改。

## 接口材料输入输出间隔配置（2026-12-12）

- 用户确认游戏目录/服务器独立配置。COMMON config/ae2ts-interface-transfer.toml，materialTransfer.time/catchup/surpass各inputIntervalTicks/outputIntervalTicks默认10.0范围0.1～2147483647；块向量与片邻接双活跃刻时钟，小数累计/0.1每刻10轮/同刻去重/卸载不追赶/重载相位重置，原输入逐刻改10t。保每刻共享输入量、扫描上限与守恒；不改备货/回网/时间加速生产/FE桥。中文模板docs/ae2ts-interface-transfer.toml。
- build/interface-transfer-interval-20261212/server2.log22required实际默认配置/小数长间隔/真实10t向量与片接口回归、fast.log实际六项0.1两required同刻多发100守恒均过保存退出0。初片旧2t等待改隔离夹具12t；三旧倍率门槛断言与现行仅supports逻辑不符（本次未改），保失败不计过。完整build/test/check过，package.json无删除测试入包。非用户全包/GUI/高负载保证；详docs/interface-transfer-interval-20261212.md。交付build/libs/ae2ts-beta-1.7.jar SHA256aceecfd806ae9dd32b9348b3269de43e6859f7d655f390999d34b7d3cc6821e3；用户实例未改。

## 宇称怀表定向与框选（2026-12-12）

- 原TPS控制保，局部页全局随机刻1/32/64/128/256；定向Shift右键4→16→64→256→1024→恢复，原机器extraTick/时钟/去重/互斥/装配排除保，不扣网时间不与接口相乘。区域含两角点，独立1/4/16/32/64/128/256，下方倍率旁×删除，重叠最大，原随机规则保，只原生更新chunk不强载。每表UUID物品镜像+SavedData/64项，收起继续，手持蓝白框。跨存档不导入、创造复制同UUID共享，未设区域尺寸或硬耗时保证。
- build/parity-watch-regions-20261212/server2.log3required/regression.log11required真实服务端过保存退出0：倍率/边界/实际写盘/真实炉产铁与作物框内生长框外不动；client3.log/result真实界面/GUI3按钮范围/倍率与删除网络/completed过保存退出0，两截图目视。初语言刷新及启动等待测试失败保。final-build完整build/test/check过，包详情package.json，旧关闭匿名Screen$1被替换删除，无测试入包；非用户全包/硬件输入/性能保证，详docs/parity-watch-regions-20261212.md。交付build/libs/ae2ts-beta-1.7.jar SHA25632184c3f5428ac34ccb88ee35452965ef35e61da5e47beb0416ff37112fc2c99；用户实例未改。

## 反常种子改用时间水晶块（2026-12-12）

- 用户指定空间水晶块256→时间水晶块256，仅第四材料ID与指南变，其他材料/640t/实际16384FE/产物/条件保。JSON逐字段核验及完整build/test/check过；build/anomalous-seed-time-block-20261212/package.json确认仅两资源变、2695其余字节同无新增删class变化。未重跑游戏验收，用户实例未改。交付build/libs/ae2ts-beta-1.7.jar SHA256f75f5c91a9b42d36249ea0434c8fdfd4d0ad8754461ea9ad4830e857eed7786a；docs/anomalous-seed-time-block-20261212.md。

## 处理器镌刻基础4秒（2026-12-12）

- 用户改处理器4s，15条time_engraving处理器ticks160→80/指南齐，其他材料数量产物能耗保，反常种子640t不变，通用默认常量未改。build/engraver-four-seconds-20261212/build.log完整build/test/check过，包逐字段核验15JSON仅ticks变/指南变，2681其余字节同无class新增删测试依赖；未重跑游戏验收。交付build/libs/ae2ts-beta-1.7.jar SHA25624abf3b85d767500811a74b9636e4869abbc564a1b53f6ac03d05681885f6b70。docs/engraver-four-seconds-20261212.md；用户实例未改。

## 反常种子镌刻获取（2026-12-12）

- 用户指定终极精华16/256k时间组件2/充能红石水晶512/空间水晶块256→反常种子1，镌刻阶段640t/实际16384FE。JSON batch energy262144沿原非末位0除16，无改全局折扣；条件AppFlux+MA，指南真实配方入口齐。
- build/anomalous-seed-recipe-20261212/server.log实际双mod一综合required过保存退出0，四材料数量/640t/320tNBT恢复/639无产出/640种子1及耗尽材料和16384FE；模拟tick非真实32秒或GUI全包验收。build完整build/test/check过，package指南变新配方/2695字节同无class删测试依赖。交付build/libs/ae2ts-beta-1.7.jar SHA25641e35acdbbe57c128994a94479581943d6b390bbd100b36faf334d0900339a8e。docs/anomalous-seed-recipe-20261212.md；用户实例未改。

## 消逝指北针与反常物品指南（2026-12-12）

- 用户纠正仅写guide，未授权本轮改注册。按原文新增指北针/反常种子精华两页，蓝猫引言/分隔线/正文/灰底条件说明，目录及item_ids入口齐。Gravity Tech或AppFlux条件仅文案，生产注册与转换不改。
- build/item-guides-20261212/build.log完整build/test/check过，未图形排版验收；package仅index变新增两页/2693字节同无class变化。交付build/libs/ae2ts-beta-1.7.jar SHA25690062d9887be1f91397e67c5d9fe237689505bcc3bd8d4030f43d38955923793；docs/item-guides-20261212.md；用户实例未改。

## 反常作物与精华转FE（2026-12-12）

- 用户要求种子双模组条件注册/种植成熟基础1精华/入网销毁并尝试每个16384FE。Anomalous CropPlugin原生MA种植/作物/注册，种子与作物仅AppFlux+MA，精华保原注册；Tier1/resource基础secondary0，无获取新配方。Loaded隔离可选类，批准物品贴图保。NetworkStorage入口模拟只报告、真实返回消耗并向同网插FE，部分/满仓仍消耗不缓存返能；long每次上限MAX/16384，余量调用者保。无AppFlux不转，原mount重入拒保。
- build/anomalous-crop-20261212/server.log最终双模组一综合required过退出0：真实种植/成熟1精华返种/在线网模拟0、7→114688FE/部分100与满仓仍耗/long；base/ma-only/flux-only各一required真实种子作物缺注册过保存退出0。历史可选类NoClassDef修Loaded/模板屏障与测试编译缺前置失败保。未图形/全包/全部自动收获与FE实盘验收，详docs/anomalous-crop-20261212.md。
- build完整build/test/check过；package7既有变新5class3资源/2679同无删测试依赖。交付build/libs/ae2ts-beta-1.7.jar与ae2ts-2.4.jar同SHA256ebad57b8b5c17765e904c2c6059e950a06ea314d803025dbe9684186eec27663。用户实例未改。

## 反常种子与反常精华基础物品（2026-12-12）

- 用户批准最新V4命名写入，普通Item ae2ts:anomalous_seeds/anomalous_essence，默认64堆叠，中英名称齐，创造栏接指北针各一次。贴图与V4两PNG字节同（种子V3过曝、精华V4破碎核），原生generated模型，无种植/能源/配方功能或新强依赖。
- build/anomalous-items-20261212/build.log完整build/test/check过；语言JSON/模型路径/批准贴图一致校验过，无图形验收。package5既有变新增两模型两贴图/2677字节同无删测试依赖，前炉/镌刻/指北针保。正常ae2ts-2.4.jar复制交付build/libs/ae2ts-beta-1.7.jar SHA256c53cfef3787b187aca1426db39ae7e31a8fe20e794c66bdc1511879765ba03a4。docs/anomalous-items-20261212.md；用户实例未改。

## ECO与数据能源处理器镌刻适配（2026-12-12）

- 用户明确镌刻：盈能超导块→超导处理器9，数据水晶块→数据处理器4，均160t/现行100000FE，条件加载neoecoae/data_energistics。仅两JSON与指南，无Java改动。
- build/engraver-eco-data-20261212/server.log实际ECO21.3.1/Data3.4.5/AE19.2.20/LDLib2.2.49/NF265/Java21一综合required过正常退出0：物品/RecipeManager比例/缺能保料/80tNBT恢复再80t精确耗料产出与原折扣能耗；base.log无二mod条件跳过同required过退出0。first依赖不足未测试、second旧能耗期望错修测试后过，保日志。无GUI全包验收。
- build完整build/test/check过，package指南1变新两配方/2679字节同无删class变化测试依赖，保更多炉与指北针。正常ae2ts-2.4.jar复制交付build/libs/ae2ts-beta-1.7.jar SHA256816b31fd08023f1b50237b0fa8d922baca92305a4300b110e3572b6bf40e2df0。docs/engraver-eco-data-20261212.md；用户实例未改。

## 更多熔炉与联动炉时间收集（2026-12-12）

- 用户授权IronFurnaces，开发实装4.3.2与Allthemodium3.2.1。可选Pseudo IronFurnaceWorkMixin精确cookTime/factoryCookTime成功+1采500mB/通道/推进刻，普通及13基础ATM联动炉/工厂/烟熏高炉保，空转缺料堵塞发电0。共享时间分配与加速互斥保，无第三方依赖入包。
- build/iron-furnaces-time-20261212/server.log一综合required实13炉、每炉真实推进/缺燃料/堵塞/完成/空转与工厂并行/烟熏高炉/发电全过保存退出0；regression.log无附属128required全过退出0，build完整build/test/check过。直接原生tick完成夹具非全时长GUI全包验收；旧夹具无尽炉提前完成/升级需tick/切换dropContents缺料与上线前置失败保，详docs/iron-furnaces-time-20261212.md。
- package3既有变新1Mixin/2676字节同无删测试依赖；用户外部已改gradle.properties为2.4，未改回，正常成品ae2ts-2.4.jar复制交付build/libs/ae2ts-beta-1.7.jar SHA2564257ae386f0f8f3f8c42dfc17a043cd7adf4313fa6bbfcd0c0ef473cfe1d9abb。用户实例未改。

## 消逝指北针原生充能配方（2026-12-12）

- 用户最终1600AE，原生ae2:charger时钟1→消逝指北针1，原缓存/阈值/完成概率/倍率配置保。2000AE试写Mixin已删不交付，无Java/class改动，指南齐。
- build/vanishing-compass-recipe-20261212/server.log一综合required过保存退出0：真实配方加载/原生插入/1598AE拒/补2AE原生转换一件缓存0/成品提取；夹具反射doWork非自然等待/图形全包验收。build完整build/test/check过，package仅指南变新增配方/2677字节同无删class变化测试依赖。交付build/libs/ae2ts-beta-1.7.jar SHA2567187612d99d5fcd848af8ee7247b56a2a1fb131edb365f8055334ce0c45732a2。docs/vanishing-compass-recipe-20261212.md；用户实例未改。

## 消逝指北针40刻消逝动画（2026-12-11）

- 用户要求平时不转、每40t淡出再出现时指目标。客户端28刻静止全显+6刻smoothstep淡出+6刻淡入，34刻完全隐藏采方向/视角，每实体每显示上下文保持角度，转身同周期亦不动；无目标保原方向不转。仅指针独立透明pass改顶点alpha，底座外框保，服务器搜索/母岩切换不变。
- build/vanishing-compass-fade-20261211/client.log/result真实客户端opacity/40刻采样边界、实际转身quad位置同周期保持/隐藏边界变、真实移除转目标及completed全PASS正常保存退出0，三相截图已目视；边界测试模拟实体tick后恢复，非全视角/用户全包验收。build完整build/test/check过，package5既有条目变新Needle class/2672字节同无删测试依赖。
- 交付build/libs/ae2ts-beta-1.7.jar SHA2566c3ca6a90aff040486cd0f6c03b683a0c485950d813b87b6ebc22ea9cf57b540；docs/vanishing-compass-fade-20261211.md；用户实例未改。

## 消逝指北针追踪fallen_star（2026-12-11）

- 用户指定最近fallen_star、挖中心母岩后转下个。主世界水平距离候选排序，真实StructureStart/piece中心+实际母岩校验；未生成处原种子群系/AE排除预测，未加载chunk异步NBT读不生成。±32生成区域默认约4万格；移动>8格重查/完成200刻刷新/5刻同步，每玩家一推进全服4推进约2ms合作预算非硬保证。SavedData记已知/移除，实际LevelChunk成功换非母岩才失效，三档自然退化保/最终消失失效，存读档跳过/重放不复活。无目标或非主世界旋转。批准纹理不变、底座与断针拆分动态，复用AE四边形旋转不复用其目标服务。
- build/vanishing-compass-target-20261211/server.log7required全过正常保存退出0，原fallen4项与实际最近/移除换目标/保存恢复/负坐标磁盘/远处搜索不增chunk；client.log/result真实客户端目标包/动态模型quad/实际移除转另一完整结构/completed全PASS正常退出0，截图已目视。旧两客户端夹具分别非候选位置、固定第二目标误判超时保，不算过；第三轮真实候选及自然下一目标断言过。非全包/自然大范围游玩/所有手持姿态验收，细节限制docs/vanishing-compass-target-20261211.md。
- build完整build/test/check过。package5既有变新10正式class两模型/2660字节同无删除测试依赖，欧拉炉/聚合器/巨构保。交付build/libs/ae2ts-beta-1.7.jar SHA256fab5aff953a66b0324957986a37261044e08ecfae5b7b933340885a44b813e23；用户实例未改。

## 消逝指北针基础物品（2026-12-11）

- 用户批准V1写入，功能后定。普通Item ae2ts:vanishing_compass单堆叠，创造栏宇称怀表后，中英名称齐。正式贴图与批准稿字节同，静态模型精确合并base/pointer草案，银框暗紫盘面断针保，无配方/指向/交互功能。
- build/vanishing-compass-20261211/build.log完整build/test/check过；两语言解析及模型元素/贴图一致校验过，未图形客户端验收。package5既有条目变新模型贴图2/2658同无删无测试依赖，欧拉炉/聚合器产量保。交付build/libs/ae2ts-beta-1.7.jar SHA256b1d94b057802c62cb8d7383a45fbf57d04ab31354722400fc7a6ef8e0554482b。docs/vanishing-compass-20261211.md；用户实例未改。

## 物质聚合器接口三档产量（2026-12-11）

- 用户要求每10t时间10k/追赶1m/超越100m，仅改普通模式condenserYield；150B批费/无限逻辑保。两指南同步新产量，并纠正聚合器无限模式旧描述以符合现行代码。
- build/condenser-yields-20261211/server.log隔离真实AE19.2.17/NF21.1.265/Java21原接口128required全过保存退出0，三档物质球/奇点新产量、少1mB/空间少1不扣、拆卸恢复/部分回网与无限门槛保。build完整build/test/check过，未图形/用户全包验收。package仅1class两指南变/2660字节同无新增删测试依赖；欧拉炉适配保。
- 交付build/libs/ae2ts-beta-1.7.jar SHA25625e856cbc5ff7cd9ccaaf52d04494c55a93160869a2a00fe97f8c740ee077de9，与正常构建同。docs/condenser-yields-20261211.md；用户实例未改。

## 欧拉单双万象合金炉批量投料（2026-12-11）

- 用户本轮明确授权炉优化，覆盖旧12月9日排除炉的范围。IDEA实装useless_mod2.4.6.12，原欧拉只认AEProcessingPattern与既有批量接口，炉专用样板退逐份。新可选UselessEulerBatch反射调用原生SmartDoublingPatterns与真实provider.pushPattern，单双炉普通/精确订单支持，已有倍率与long上限保；动态item-ID输出/复用输入/ordered保原路径，非任意BigInteger桥。原费用/材料预留/等待账本/65536额度保，TimeArrayCpuSchedulingMixin原样。
- build/useless-euler-20261211/verified.log真实useless/AE19.2.19/NF21.1.265/Java21共载7required全过保存退出0：四组合单次100万配方持200万铁，取消/原生PendingBatches重载再取消精确返料且重复不复制，移除样板拒收，单双炉真实8份完成。regression-pass.log无useless/AE19.2.17旧EulerThroughput与ArrayDispatch9required全过保存退出0。冷2ms预算夹具改预热分刻断言，未放宽生产；局部调用4.953..47.101ms非硬2ms保证，未用户全包/图形验收。历史失败与限制详docs/useless-euler-20261211.md。
- build完整build/test/check过；package3既有条目变新2正式class/2658字节同无删无测试依赖入包，原巨构特效保。交付build/libs/ae2ts-beta-1.7.jar SHA256c2a778f97d25f019c4752d462d8b64e4ad22731f2916c041d59185f09f5c1411，与正常jar同。用户run/mods/config/world未改。

## 宇称左螺旋八臂巨构（2026-12-11）

- 用户批准银河折翼V5写入独立宇称左螺旋，中央单ae2ts:parity_left_helix_hub中文改宇称左螺旋控制器。26524外块与批准V5逐坐标材质同，时间约束19354空间5992空间水晶1178，总26525；141×141高61，X/Z±70Y−31..29，中心26空。右键按需实扫成型及首错坐标，无BE/每刻扫描；调度器实际扣料补建/已有保/缺料障碍预检/原绑定取网/创造免费，不强加载。朝向仅贴图蓝图世界轴。JEI独立蓝图旋转分层材料清单转移/指南齐，生产功能动画待用户定义。
- build/parity-helix-20261211/checked.log1required综合全过保存退出0：实调度器建26524成型/缺1定位/生存扣1/重复免费/障碍/远距/未加载拒。首server测试导入冲突修。client-verified.log/result实JEI共载调度器建/成型/控制器/命名/completed全PASS退出0；实景/生产widget截图目视。首无JEI蓝图类缺，隔离补本地JEI后过；非手动JEI材料转移全流程/用户全包验收。
- build完整build/test/check过。package5既有变新11正式class+蓝图指南2643同无删无测试依赖，递归阵列及紫框class同。交付build/libs/ae2ts-beta-1.7.jar SHA256c10f41f7361147e4fe3ee33227683a60afa03e7caa9586b1e145a7cf3a65c56f。docs/parity-helix-20261211.md；用户实例未改。
## 紫框线条调亮（2026-12-11）

- 用户要求线条亮一点。SpatialStructureRenderer RGB177/116/255→210/166/255，外/内/辅助alpha190/110/65→245/185/120；线宽/范围/运动/遮挡保。build/spatial-fold-bright-20261211/build.log完整build/test/check成功。包逐条核对仅SpatialStructureRenderer.class变无新增删，其余同；未复跑图形客户端。交付build/libs/ae2ts-beta-1.7.jar SHA256321e8ab282e82955ef500f752309a4bae14913dae1395e8c59715900b4af1737。用户实例未改。
## 递归空间阵列高维紫框写入（2026-12-11）

- 用户批准V3写入。SpatialFoldGeometry同预览双5维投影32点80边×2+4辅助框48边共208线，72秒相位/五平面异速/透视+tanh椭球X/Y±46Z±33。固定数组向量复用，无外壳逐帧扫描。原生position-color/透明/深度LEQUAL/仅颜色写，实体原贴图与碰撞不变，不隐藏外壳；旧Moving visible恒false阻旧隐藏。包围盒95×95×69，160距离及视锥。成型即可启用，服务端只同步起始与状态，缺块停修复恢复，平滑时钟暂停静止。
- build/spatial-fold-20261211/server.log1required综合过保存退出0：72秒.01步460864顶点边界/真实壳成型破坏恢复同步。client.log/result实际客户端状态/31685块无隐藏/破坏停止/completed全PASS保存退出0，exterior/interior截图目视原材质和紫框正常。无用户全包/光影Sodium/稳定帧耗时基准。初编译Math歧义修，日志保。
- build及build-final完整build/test/check过。package6既有变新2class2640字节同无删无测试依赖。时间动画仅分派参数变逻辑保。交付build/libs/ae2ts-beta-1.7.jar SHA256da422ab1b52ccb23caad109582ef009bffcf4dacb981c861d59de6ed7fcb6036。docs/spatial-fold-20261211.md；用户实例mods/config/world未改。
## 空间阵列搭建模块按钮（2026-12-11）

- 用户要求端口右下角“搭建模块”消耗身上方块。信息区右下/背包上方新增原生按钮，服务端当前菜单/身份/权限/距离校验。补建7样板框+5中天框，完整68样板8中天36时间约束，已有不扣不覆盖/保样板，缺料障碍预检不扣，成功位置计费未放退；重复完整免费。新增reserveInventory仅玩家主背包，手持绑定调度器不取网，旧调度器路径保，创造免费。
- build/spatial-module-button-20261211/server.log1required综合实菜单测试全过正常保存退出0：生存缺1不动/异物拒/112块准确扣尽/重复保511槽/补缺1扣1/远菜单拒；build完整build/test/check过。未图形截图/硬件点击验收。package7既有变新1正式class2638同无删无测试依赖。交付build/libs/ae2ts-beta-1.7.jar SHA25610eb8ac929c4e608a4d9779794a9407e951e8a0548387c4b2d74b829583224d8。docs/spatial-module-button-20261211.md；用户实例mods/config/world未改。
## 递归空间阵列七相拓扑（2026-12-11）

- 用户批准v10_center_port替换生产、抛弃旧动画。正式外壳31685块与预览外层逐坐标/材质同；X/Y±47、Z±34，水平95×69高95。7立体棱框必装68样板34816槽，5棱框选装8角中天+36时间约束；完整才计8启用原2.1G/瞬发，否则基础0.1G仍成型。无3框/旧六面核心要求。旧结构需重建，库存不迁移不清。
- 调度器补建固定壳+必装框仅缺块扣料/不覆盖；拆壳保两框。模块反推端口/实际68库存/节点连接改新偏移。旧动画渲染入口空实现、getter拒旧标记、服务器清同步，时间阵列动画保。JEI蓝图材料分层连纹/中英/指南齐。34816跨signed-short修菜单总槽/匹配数无符号读取。
- build/seven-phase-spatial-20261211/verified.log4required全过正常保存退出0：实壳/必装缺/完整选装与缺棱退/库存/末页/静态标记/生存调度扣料与不覆盖/十亿批堵塞存档守恒/100AE及打包恢复。checked重复电源连接夹具、final/isolated默认创造不扣料、diagnostic明确built=true未扣，显式生存verified通过；日志保。未图形客户端/用户全包验收，JEI无截图。
- build完整build/test/check成功。package17既有变/1JEI匿名class新/2627同无删无测试新依赖入包，MM与光路class同。交付build/libs/ae2ts-beta-1.7.jar SHA256a10b61bf1ddcb78d45ce7a6266f835ac6c4ad5deb74b02f05b91f27c624b54db。docs/seven-phase-spatial-20261211.md；用户实例mods/config/world未改。
## AE2MM1.4进世界类转换崩溃（2026-12-11）

- 用户三日志同链13:03:59Readying AE2 block entity，MmFactoryWorkMixin旧tick注入0/1根因本模组；1.4工厂/反应堆elapsed迁processTick(Controller,Controller,ServerLevel)，实际jar证；Mystic实测同迁processTick(ServerLevel)补双目标三Mixin仍require1保原写入采集。能源removeNode异常在初始化失败后退出保存，不吞异常/未证独立根因。用户包名beta1.9内部SNAPSHOT未得实际jar，不断言字节同。
- GeckoLib误解析自定义spatial_tri_axis/effects两JSON移structure_animations并改两加载器，数据逐字节保。真实用户MM1.4 SHA381e4fa2460d3bebfe3c1f0d0e81b1c1c419e73ca907ec1eef5286cea56d842b/AE19.2.20/NF21.1.265/Java21隔离verified2required过保存退出0，13处理器/九带块注册BE构造/198原姿态和效果周期拓扑；旧MM1.3同2过退出0。非用户全包/NF267图形或全部真实配方时间采集验收。
- 初默认AE17启动拒Gradle0非测试过，checked暴露Mystic+临时init缓存故障，final测试>10实体错误实际9修夹具后过，日志保。build完整build/test/check过，package仅5正式class变/两JSON纯移动2637文件同，无测试/新依赖，前光路优化保。交付build/libs/ae2ts-beta-1.7.jar SHAd09e0f7eef5419a23a81b5612c0dc5f591772059a3caaca4bb5444272effb8a8。docs/crash-mm-20261211.md；用户世界/mods/config未改。
## 多光路透镜/立场/光导受光性能（2026-12-11）

- 用户重点多光路卡顿更新慢。OpticalQueryCache按实际几何跨刻复用透镜方向/递归预算/照明/接收与导入首遮挡，区块监视有界，原生chunk写入前后/昼夜/射线/区块变更失效；私有光标记及level不误失效，中央日光允许私有透明标记。六向等价映射/暗方向免扫，外部场区块分桶；光导安全同刻复用，节点/连接增删含同网远程边失效，扣费仅受光弱引用来源，原节点当刻债/模拟/拆网守恒保。无强载/NBT缓存。
- server-release.log真实NF21.1.265/AE19.2.17/Java21共49required全过保存退出0；原包benchmark-baseline三专项全过退出0。64组128镜7轮中位67.6592→2.3566ms，含首次峰365.6565→164.7934ms；81纤1000频道2090.0369→1.513ms/受光33.7152→0.3004ms，局部隔离非整包FPS或硬预算。未图形客户端。初旧夹具完整入射chunk未维持/新夹具mounted混装失败均保，修夹具后过；中途镜拦截原本已过非修复穿镜。
- build完整build/test/check过；package10既有变4正式class新增2630文件同无删无测试/新依赖，CPU/创世纪等保。交付build/libs/ae2ts-beta-1.7.jar SHA2569db27cba2fa89ac47855a2fc26fb85342601fc5fa145bffb3f75a9151a20bb55。docs/optical-performance-20261211.md；用户run/mods/config/world未改。
## FTB路径点返回前存档出生点（2026-12-10）

- 用户指定FTB传送路径点回前存档出生点。GenesisWaypoints仅提交World，GenesisLedger entering或waypoint均落目标主世界公共出生点，旧请求Dimension/Pos不再覆盖，成功消耗请求；同存档路径点保原。不是床/重生锚。
- build/genesis-return-spawn-20261210/client.log/result实际集成客户端生产加速→独立创世纪→真实FTB管理器原生行脚本左键返回，41断言+completed全PASS正常保存退出0：spawn且非旧点坐标、请求消耗、铁100源盘0/金11桶8/钻7装备血13XP17/FTB队伍进度42→84领奖保。非硬件鼠标/全包验收。
- build完整build/test/check成功；package仅Ledger/Waypoints两class及指南3变，其余2809字节同，无新增删测试依赖，前飞行卸载修复保。交付build/libs/ae2ts-beta-1.7.jar SHA2567f40465025d0d5993352b26360ac50ecb1e999208c9cc673b90db8ee29cfcbac。docs/genesis-return-spawn-20261210.md；用户原run/mods/config/world未改。

## IDEA飞行卡顿/跃迁退出阻塞（2026-12-10）

- 用户明确IDEA开发环境。run原日志20:59:14坍缩后2170ms/52937ms落后，无Genesis准备记录，无当时栈不能全归因。原退出存档胸甲Tier5=光子超越(非第六超光速)，只证退出快照。原Entity.move无限位移扩AABB无预算/斜向体积巨；原FTL按栈身份会同数据同步重置，用户当时重置未证。
- TravelFlightMotion有限归一每物理步16格(20TPS约320格秒)，只查已加载chunk跨边本步0；Entity.move保护本地/服务端包，保碰撞。名义2/60刻×4无上限/跃迁65536连续100刻保。Session保存数据副本ItemStack.matches，真实内容/状态变化重置。Genesis取消重复全save，路径点return异步查future完成+原server校验；失败200刻冷却可再蓄积，服务端20刻进度HUD0..5/离条件清零/ready耗时日志。
- 原73mods/config+1.09GB世界副本dev-client实际ready后退出卡住，dev-threads栈ChunkMap.scheduleUnload callback→processUnloads忙循环serverCPU204s；完成saveFuture但生成ref非0立即重入同drain queue，starve释放任务。隔离中断保不称过。新ChunkUnloadRetry仅此条件延期后续pass真正ready再原生保存卸载，不丢dirty/清refs。影响原版卸载全局。
- build/genesis-performance-20261210/server.log16required全过保存退出0：原12+实际11351请求→16斜move约4.5ms局部、墙阻挡/超double/未加载目标不建chunk/480同数据装备替换保131072；真实ChunkHolder脏LevelChunk非零ref与完成future drain返回，ref释放前pending/dirty保，后原生save region read sections/不重复。first未加载夹具setPos会加载位置改查下一目标保first。
- client.log/result生产579模拟刻触发→实际创世纪→FTB点返回全库存FTB守恒过退出0。dev-fixed.log/result原IDEA mods/config/world副本共载实际installer光子→超光速、名义131072后实际客户端斜travel4次每步<=16最大0.575ms局部，之后真实server tick累计剩余阈值ready20ms，22:48:48旧服同秒所有维度保存退完22:48:56新服启动实际进入创世纪，甲胄保速度2，正常退出0。未复制kubejs额外目录/非全机器投料性能保证；计时前480用advance，非全29秒硬件输入；新进度走包未中文截图。
- build完整build/test/check过。package12条目变新4正式class2796字节同无删无测试依赖，CPU巨构引力等保。交付build/libs/ae2ts-beta-1.7.jar SHA25647916dd551b7703d4fc394ad6cd3febfbfdc4e1daffab7de8c34528cee1ab69f。docs/genesis-performance-20261210.md；原run/mods/config/world/log未写，证据先复制。

## FTB路径点跨存档返回（2026-12-10）

- 用户要求FTB路径点点击回原存档。可选Chunks2101.1.24管理器getGroups补关联存档组与原生RowPanel左键整行返回，带原点名/来源；纯文字可读，无编辑删除远端点；本存档原功能保。当前入口仅路径点管理器，未改大地图右键。每存档ae2ts-ftb-waypoints.dat出发及disconnect HEAD记录已加载非瞬时点最多8192；旧版需原存档开退一次，旧lineage可扫描同目录marker。Worlds列表新增兼容原记录。
- 客户端下一刻排队，服务端校验私有房主/lineage/真实点/无Pending，关闭容器snapshot+一次WaypointArrival提交后原生保存退出打开目标；PlayerList.load前原维度pos上方1，校维度Y边界、消耗arrival，保库存FTB/速度2。普通手动旧存档spawn保。未额外搜索安全落脚点。三compileOnly可选依赖不入包，专服无Chunks客户端Mixin不载。
- build/genesis-waypoints-20261210/client-verified.log/result实际Chunks1.1.24+FTBQ1.1.39+Teams1.1.12/Library1.1.40/AE19.2.17/NF21.1.265/Java21源真实建点→实际新建→真实FTB管理器原生行mousePressed左键→实际开源38断言+completed全过保存退出0。落40.5/121/40.5非spawn；铁100原盘0/金11桶8/钻7/FTB42→84领奖队伍保；最终文字截图目视。非硬件鼠标/全包全类型验收。server.log无FTB专服12required全过退出0；build完整build/test/check过。
- 首compile protected内部行+图标不存在改注入；client继承故障Pending夹具被正确拦未完整过，正常提交后client2等过；截图名称缺及图标遮名改纯文本后verified过。client-release与构建processResources并行缺dimension_type夹具失败保，独立verified同生产过。docs/genesis-waypoints-20261210.md。
- package6既有变7正式class新增2795字节同无删无测试/FTB入包，原CPU巨构引力等保。交付build/libs/ae2ts-beta-1.7.jar SHA25603e1c62401dea1f6ad76cb1bca5286ae2675aae6422f28791ad89be5ca1a487b，原实例mods/config/world未改。

## 创世纪独立存档跃迁与离线库存桥（2026-12-10）

- 用户最终撤回维度/强加载提议，回原方案：私人单人坍缩立场探针超光速>=65536连续100游戏刻触发，原世界保存退出停止运行，NORMAL随机种子独立“创世纪”按文件夹顺序编号。原2/60刻×4保。共享lineage玩家NBT/鼠标持物/会话锁，跨存档回主世界出生点，装备血量经验保、速度2；非复制背包，拒LAN/专服关联存档、缺ledger/身份错拒旧数据。
- AE GlobalPos加原存档标记，原生host/menu事务离线只取物，电池原收费+1AE/t维持，不加工/存入/自动合成。当前仅AE驱动器/ME箱BasicCellInventory盘+总线原版单箱木桶，每终端256来源，未知盘/子网/第三方容器/双箱拒准备。出发源必须真实加载在线，无强加载。容器精确可提取键/同容器去重、列表20刻缓存提交revision失效。
- 取物私有chunk副本，玩家结果+cursor+源chunk后态原子fsync ledger先提交后region回写flush，开服加载前幂等Pending恢复；未包裹MODULATE拒绝，未提交回滚，Pending防快照覆盖。仅桥事务保证，非任意实体/脚本/单独回档全局崩溃守恒。saves/.ae2ts-genesis与所有关联存档必须一起备份迁移，本模组不能从关联存档移除。FTB可选公共TeamData序列化含进度/领奖与队伍目录开服恢复，无依赖入包。
- client-final.log/result真实NF21.1.265/AE19.2.17/FTBQ2101.1.39/Teams1.1.12/Library1.1.40/Java21独立源→实际创建→实际重开源35断言+completed全过正常退出0：血13XP17钻7模块/持久数据，命名，FTB任务42→84往返/领奖记录；实盘铁100桥37+原生菜单63最终盘0背包100，木桶金19取11已提交未region故障注入后重开玩家11桶8Pending清。故障点注入非强杀断电；计时直接advance非实飞长途。server.log无FTB原12required全过保存退出0。非全用户包/第三方附件/完整FTB任务领奖UI测试。
- 历史first引用编译、client/client2和平回血误断、client3..6夹具设备卸载或AP背面未通电、client9桶未挂载保；client10暴露旧视图缓存修revision，client11及final全过。build完整build/test/check成功。package7既有变/17正式class+1目录新增/2776字节同无删无测试或新依赖，ClientModEvents javap归一声明指令同；CPU引力巨构等保。交付build/libs/ae2ts-beta-1.7.jar与正常jar字节同SHA256 9a6112541d4a1f4a48d22b1d80e4ae570975ae62b878b264a7f01ff98850fa92。docs/genesis-20261210.md；用户实例mods/config/world未改。

## 超光速初速2每3秒乘4（2026-12-10）

- 用户仅改超光速初速2格秒、每3秒×4其余保。TravelFtlFlight初值2/间隔60tick/shiftLeft2，静态档初值2，H中英和指南齐；18秒8192原逃逸提示，24秒131072跨65536原光速提示。无上限/停止重置/其他档/地面/安装/甲胄越界免保。
- build/ftl-fourfold-20261210/server.log12required全过保存退出0，59/60/360/480边界、1100次乘4超long/double及原10回归。client.log/result真实速度包8/实际travel0.4格/阈值HUD/重置全过保存退出0、光速截图目视，计时用advance模拟刻非长途全包。
- build.log完整build/test/check退出0；package仅2class+两语言+指南5变、2778其余字节同无新增删测试入包，保免伤。交付build/libs/ae2ts-beta-1.7.jar SHA2563cc0968aaa26fd710d020ddf61cd5d84e573453d35a8cc5004ebeaab5ad5394f。docs/ftl-fourfold-20261210.md，用户原mods/config/世界未改。

## 甲胄免坍缩立场越界伤害（2026-12-10）

- 用户要求穿戴免内部越界伤害。TimeCollapseDimension原每20刻球距>100的4点伤害分支仅穿胸槽ae2ts:hyperspacetime_travel_chestplate跳过，无模块要求；手持/背包/别的胸甲不免，直接虚空伤害保。两指南说明齐。
- build/travel-collapse-immunity-20261210/server.log5required全部过，含原维度/进入/基座与新四方向裸甲免/直接虚空仍伤/脱甲手持及钻石甲仍4点。退出保存卡于ChunkMap.processUnloads→stopServer，线程栈保shutdown-threads.txt，约两分钟后中断隔离会话，不能称server退出0或已定卸载根因。未全包图形验收。
- build.log完整build/test/check退出0；package仅1class+2指南变，其余2780条目字节同无新增删测试入包。交付build/libs/ae2ts-beta-1.7.jar SHA25639f97715be9d1d2645adec4c0b7936a1546a52fdc049ed4139d0c83779b0691b。docs/travel-collapse-immunity-20261210.md；用户原mods/config/世界未改。

## 超光速持续翻倍与HUD（2026-12-10）

- 用户改超光速持续飞行5秒×2无上限，8192/65536快捷栏上方文字。初速128使两阈值精确，100服务器刻翻倍（20TPS的5秒），30秒8192提示“即将达到最大逃逸速度”，45秒65536及以上替“即将达到光速”。服务端Weak玩家会话/BigInteger精确翻倍无玩法上限，飞行悬停计时，停止/落地/脱甲/换物/换维度重置，不写NBT；超过double数值只给引擎最大有限值，实际世界坐标/碰撞浮点限制保。其他五固定档/地面/扣返保。
- TravelFtlFlight/Client+FlightState单向同步，初始/翻倍/清除发实际包，客户端原probe travel读取服务端速度，HUD独立层常驻阈值、H页动态速度。server.log12required全过退出0含99/100/600/900边界、1100翻倍超long/double、重置及原10回归；计时通过advance实际逻辑模拟刻，非5500秒真实游玩。client.log/result真实同步/256实际travel/双阈值HUD/停止清除全过退出0，截图文字物品栏上方已目视。非全包长途或第三方移动规则实测。
- build/ftl-flight-20261210/build-final完整build/test/check退出0；package9既有变（Install内部javap指令声明同仅重编译元数据）新4正式class/2770其余字节同无删无测试入包。交付build/libs/ae2ts-beta-1.7.jar SHA256 356c50561e30257afed1f4fc07c17ed8262da9363d57b3b361a0563936c40bc0。docs/ftl-flight-20261210.md；原mods/config/世界未改。

## 甲胄模块安装返还与六档速度（2026-12-10）

- 用户要求引力探针+六速度之一，点击消耗身上模块安装/返旧速度/探针独立不返，速度自定。新增TravelArmorModules/Network，胸甲CUSTOM_DATA保存单真实SpeedStack+Tier与Probe/Gravity；服务器校验当前穿戴/存活非旁观/预期完整栈拒过时重复，主36槽及副手扣一个含创造，私有库存副本先完整模拟返还（原组件保）满包不动、末个来源可腾槽。探针独立永久、保等级，7行UI安装/缺料/已装及−/+引力1..20。
- 六地面原生胸槽移速倍率1.25/1.5/1.75/2/2.5/3，探针实际飞行32/40/48/64/80/96格秒20TPS三维归一/停步；不自授飞行，探针1级允许原飞行。已装探针优先原手持/背包，保下落/摔落免疫/原飞行租约，无新配方/防御仍0。指南新增travel_armor关联七物品与规则。
- build/travel-module-install-20261210/server.log10required全过保存退出0（新4/旧胸2/探针4）：六互换命名组件精确返/探针不丢/创造扣/伪造无甲旁观拒/NBT/满包与副手/真实六档装备属性及脱甲恢复。首9/10属性读原0.1，嵌入玩家夹具补原生doTick后过，生产未迎合。client.log/result H入口实际鼠标按钮/网络扣返每档守恒/实际注入travel六档位移及停步/保探针/调等级撤飞/脱甲关/小窗全过退出0，截图大小已目视。非全包/全部外部飞行/长途生产验收。
- build-final完整build/test/check退出0，package仅10既有变/新3正式class+指南，2765其余字节同无删无测试依赖入包。交付build/libs/ae2ts-beta-1.7.jar SHA256 8fe3b4ec054807797ebe9ad2e277f0b5c6b724b3701d043cc11783db509b3c5e。docs/travel-module-install-20261210.md；用户原mods/config/世界未改。

## 甲胄H键配置界面（2026-12-10）

- 用户要求默认H类似AAE盔甲配置。新增纯客户端TravelArmorClient/ConfigScreen，原生可改键H、IN_GAME，仅存活非旁观实际穿胸甲且无界面时开；H/改键/背包/Esc/×关、脱甲校验关。独立浅灰倒角/左胸甲/右六模块可点选，功能安装仍待定；无库存安装/网络包/物品数据写入，不引AAE依赖。
- build/travel-armor-ui-20261210/client.log/result实际AE19.2.17/NF21.1.265/Java21无AAE，原生KeyMapping.click生产入口/设置注册/H开关/J改键/聊天保护/脱甲关及无甲拒/小窗按钮/零属性全部通过正常保存退出0；最终截图大小清楚目视。首编译FormattedText类型修，首客户端脱甲断言失败补ClientTick即时校验、重复背景模糊改renderBackground，日志保留。非物理键盘/全包/AAE实共载验收。
- build-final完整build/test/check退出0；package仅两语言变新3客户端class，2770其余字节同无删无测试入包。交付build/libs/ae2ts-beta-1.7.jar SHA256 1983df2b2ecbcae9c558d7bdb74820780640fbf42198918986936c67f4118a04。docs/travel-armor-ui-20261210.md，原mods/config/世界未改。

## 六种速度模块基础物品写入（2026-12-10）

- 用户批准v5细纹稿先写入、功能后定。ModItem新增六原生普通Item及TRAVEL_ARMOR_MODULES列表，创造栏接胸甲按等级各一次；中英齐、六模型六PNG与v5字节同。默认64堆叠，无耐久/自定义行为；未加速度/能耗/护甲安装/配方，不引AAE依赖。
- build/armor-modules-20261210/build.log完整build/test/check退出0；client.log/result真实AE19.2.17/NF21.1.265/Guide21.1.22/Java21无AAE，六注册/烘焙图标/中文/创造一次/普通属性全通过保存退出0，modules-client.png已目视；非全包验收。
- package.json仅ModItem/Ae2ts外类/ClientModEvents元数据及两语言变、新六模型六图，2755其余字节同无删无测试依赖入包，胸甲/CPU/引力等保。交付build/libs/ae2ts-beta-1.7.jar与正式构建同，SHA256 93bf51eb7ede328ae5680289cfc8a2850df4eec359ad86a54ccc6542502fec7e。docs/armor-modules-20261210.md；用户原mods/config/世界未改。

## 六种盔甲速度模块外观（2026-12-10）

- 用户要求基底一点小纹理。最新docs/designs/travel-armor-modules/v5_subtle_texture在v4露出冰蓝白底加低对比淡蓝短纹/阶梯像素，各卡10至15像素；中央符号/投影/银边/蓝触点/alpha逐像素保，预览已目视，JAR不变，仍仅外观。
- 用户要求六卡边缘参考加速卡。最新docs/designs/travel-armor-modules/v4_acceleration_frame采用AE2实际card_speed银灰阶做左上亮/右下暗倒角，仅改AAE原外框坐标，冰蓝白底/中央符号/蓝触点/alpha逐像素保。六款/底图/模型草案/预览/核验齐，已目视，JAR不变，仍预览未写入。
- 最新用户把白基底改蓝白。最新稿docs/designs/travel-armor-modules/v3_ice_blue_white基底#CEE8F4冰蓝白，蓝触点、中央图案、外框与透明轮廓保；六款及预览已生成目视核验，JAR不变，仍仅外观。
- 用户最新要求基底白色、下方紫色改蓝。最新docs/designs/travel-armor-modules/v2_white_blue仅把六款露出灰底改冷白、底部紫色触点含暗接点映射蓝色；中央图案含紫色/投影、外框/alpha保。六独立PNG/模型草案/白蓝底图/预览齐，逐像素核验与JAR不变通过，已目视。仍仅外观未写入。
- 用户要求以AAE盔甲模块底层纹理设计第一/第二/第三宇宙速度、最大逃逸速度、光子超越、超光速六模块。docs/designs/travel-armor-modules/v1_aae_base直接用本机AdvancedAE1.6.11实际quantum_upgrade_base.png，保16×16 alpha/灰框/紫色触点/未覆盖底板，只在中央3..11区域加轨道/单箭/双级箭/破环/光子/双箭跃迁。前三紫、后三级灰蓝到冰白。六独立PNG/模型草案/原图参考/3×2预览/原尺寸条齐；脚本核验区域及成品JAR不变通过，最终预览已目视。
- 当前仅外观，未注册物品、定义速度/能耗/配方/装甲安装机制，未改正式资源与JAR。胸甲最新正式成品仍8f0cc77f…。

## 超时空旅行甲胄基础穿戴写入（2026-12-10）

- 用户批准v2铁钻融合先写基础穿戴，数值以后确定。新增TravelArmorRegistration独立ArmorMaterial与原生ArmorItem/CHESTPLATE，ID ae2ts:hyperspacetime_travel_chestplate；创造栏一次/中英名/原生装备音/图标和64×32材质与v2逐字节同。当前0护甲/韧性/击退、附魔能力0/修复空、未设耐久，均为待定占位；无配方或特殊功能。
- build/travel-armor-20261210/server.log真实AE19.2.17/NF21.1.265/Java21两required通过正常保存退出0：生存右键/互换旧甲/零属性/原生Shift穿脱/仅胸槽/玩家NBT自定义名/单物品守恒。首启动新接线重复注册已去重留first；second原生两零属性误断为空，仅修测试后最终过。client.log/result实际客户端使用、装备同步、原生层/图标/中文/创造一次通过正常退出0，armor-client.png正背目视。首测试相机两背已修、保first图；非全包或手动游玩全流程。
- build-final.log完整build/test/check退出0；package.json仅Ae2ts外类及ClientModEvents元数据/两语言变，新增注册class/模型/两贴图，2749其余字节同无删无测试依赖入包。交付build/libs/ae2ts-beta-1.7.jar与正式构建同，SHA256 8f0cc77fdb268374ff97ad863387e14b5d1ff21a4ae36f226315d3ba2e8dfce7。docs/travel-armor-20261210.md；用户原mods/config/世界未改。

## 超时空旅行甲胄外观预览（2026-12-10）

- 用户反馈v1脱离原版，要求铁与钻石结合。最新预览docs/designs/hyperspacetime-travel-armor/v2_iron_diamond：直接取本机1.21.1原版iron/diamond_layer_1同UV像素，铁为主体、钻石肩/领/小胸嵌片/下缘，保64×32UV与铁透明通道；原版三部位胸甲轮廓投影，正背斜视及两原图标对照。像素来源与透明一致断言通过、最终目视检查；仅设计未注册或改JAR。v1保留为历史稿。
- 用户要求先设计胸甲外观。草案在docs/designs/hyperspacetime-travel-armor/v1：银白护板、灰紫框、深灰槽、冰蓝菱形胸环、分段腹甲、短肩甲及背部脊柱；preview.png含正面/背面/穿戴斜视。可编辑cuboid尺寸与逐面材质保存在model.design.json，另有像素纹理、透明投影和生成脚本；已目视检查最终预览。
- 仅离线模型/材质设计，不是游戏截图或已绑定装备UV的成品；灰色人台不属于装备。未定义功能、注册装备、修改正式资源或构建替换JAR，等待用户外观反馈。

## 引力水晶按配置标记扣料（2026-12-10）

- 用户确认普通模式每晶1000物品，三档每批100万/1亿/50亿；无限模式不扣料直接产晶、保原时间门槛。TimePartAttachedProduction仅六引力目标执行标记规则，配置槽精确AEItemKey/去重/按槽一种足量整批不混扣，标记图标/配置量不耗/不乘量，只从网络取。满缓冲缺料缺时不扣，短取退实际材料与时间，拒退保原27槽私有持久缓冲，预留全退款容量，long五十亿跨槽保存，重入整tick guard。无限无标记/免料保原实际接收。
- build/gravity-marker-20261210/complete.log真实gvt21.0.0.5-beta/AE19.2.19/NF21.1.265/Java21共载25required全过保存退出0：六目标三档足费/少1mB与标记/非引力保原费、精确named标记拒plain/无配置/满输出/按槽后足量/回调重入、实际短取拒退NBT五十亿分段、无限无标记实际123。no-gravity22全过。首导入编译失败，checked/second测试普通库存不能供受限TimeKey未扣，改真实时间盘；third无限夹具接受所有产品容量不成立，收窄仅退款后final25过，再加严complete25过。实际时间短取双退款代码未独立注入测，未全包/图形/全第三方异常契约。
- build完整build/test/check退出0；package外类+2匿名元数据+指南4变/2749字节同无新增删无测试依赖，CPU/组件/引力卡等保。SHA2565d919315f0d040c250827ecbd9698161fbb08b0bb57416a43f1d07d2a6b17e16，交付build/libs/ae2ts-beta-1.7.jar。docs/gravity-marker-20261210.md；用户原mods/config/世界未改。

## 交付包命名偏好（2026-12-10）

- 用户要求继续以前打包方式。后续完整成品交付沿用build/libs/ae2ts-beta-1.7.jar，不再以专项功能名/日期命名交付文件；Gradle内部mod_version=1.0-SNAPSHOT及正常构建保持，不擅自递增版本。最新正式构建复制为该文件并SHA256核对相同4a25f536a969f83248e60417631ee844339f0bccbdab41655601364cbf33a58f。用户原实例mods未替换。

## 引力科技存储组件合成与返还（2026-12-10）

- 用户明确存储组件替代/合成/拆解范围。只读实查gvt21.0.0.5-beta五档graviton组件映射、BasicStorageCell来源/升级已有支持，audit修改前5required全过退出0（45替代含gvt14/30别名，50真实拆解120升级零失败）。发现五档fe_storage_cell虽可时间组件制作却无拆解配方。
- 新五条可选原生ae2:storage_cell_disassembly返物品外壳+同档AE组件+energy_acceptor，已有来源记录替为实际时间组件；条件gvt加载且appflux不加载同原制作。无Java生产变化，不扩展CPU嵌入/无限黑洞档位/便携规则，游戏指南与docs/gravity-components-20261209.md齐。
- build/gravity-components-20261209/checked.log6required综合全过正常保存退出0：60真实合成拆解/120升级0失败、45替代30别名；新20组两家族五档普通/时间真实存37引力子或FE拒拆/NBT保/准确提37后实际潜行拆解返全部材料。no-gravity.log5required全过退出0。未图形/全用户包/AppFlux实共载，原条件保持。
- build及build-final完整build/test/check退出0。package指南1既有变、新5JSON+1ZIP目录/2746其余字节同无删无class变化无测试依赖，保上轮引力卡接口与CPU。SHA2564a25f536a969f83248e60417631ee844339f0bccbdab41655601364cbf33a58f，交付build/gravity-components-20261209/ae2ts-gravity-components-20261210.jar。用户原mods/config/世界未改。

## 引力科技加速卡与接口水晶（2026-12-09）

- 用户要求超级加速卡适配引力加工工厂，接口产水晶支持黑洞白洞悖论母岩。原HyperspacetimeCard新增ae2_gvt:gravity_processing_factory单张上限；可选HyperGravityFactory/Buffer Mixin令原生step最后条件先检查、完整剩余FE扣费后原生扣料产物；中途安装按原整数步已付额扣余费，缓存与AE充能容纳完整批费、卸卡保已存高能源与NBT恢复普通步进。原并行/催化剂/引力子反引力子网络费用保。
- 三可选JSON映射black_hole→gravity_crystal、white_hole→antigravity_crystal、四档almost_flawless/flawed/chipped/damaged_budding_paradox→paradox_crystal。沿既有片状接口母岩生产三档30/300/1000B→1k/100k/5M与无限严格门槛/真实容量，保目标自然行为；不扩展块状母岩能力、不认黑白核心装饰块，指南齐。
- build/gravity-compat-20261209/final.log真实gvt21.0.0.5-beta/AE19.2.19/NF21.1.265/Java21共载31required全过正常保存退出0：12347FE余数/中途7步/缺1FE堵输出/20000003FE超缓存/卸卡高能NBT/真实AE引力子3反5红石7足费仅扣一次少费保料组件产物，六目标真实三档少1mB/缓冲NBT/目标保/无限实际123满仓与旧卡母岩回归。no-gravity.log25required全过退出0。checked/diagnostic两边界失败是测试替换配方第三方OWN/CACHE未失效，NBT证旧12347FE，只清测试缓存未改生产迎合。未全包/图形复测。
- build.log完整build/test/check退出0；package3既有变/新增2正式class3JSON/2739其余字节同无删无测试依赖，旧CPU投料保持。SHA2560fb69a1e27f5b3e6d91f4742e4218e2ae057da85ed75d7735438faa979a2c8f8；交付build/gravity-compat-20261209/ae2ts-gravity-compat-20261209.jar。用户原mods/config/世界未改，docs/gravity-compat-20261209.md。

## 投料与CPU耗时优化（2026-12-09）

- 用户授权优化，最后明确万象炉不做适配：停止炉专项、还原本轮炉测试修改，原炉生产支持保留不扩展。共轭供应器新增Euler Receiver仅真实已安装AEProcessingPattern，在线成型锁定/原料精确比/long边界检查，一份模板私有放大后交原acceptOrder，真实扣料/费用/输出/NBT保持；全批量通知AE2Utility。
- 新ArrayDispatchWork每池每服务器刻约2ms合作投料预算，实时活跃子份额+受整池限流订单下一刻优先；单次外部调用可超时，不是硬2ms全服保证。原65536次数顶保持。ArrayCraftingTasks原生/批量独立64探查轮转游标，真实任务值与移除；ExactCpuJob共享耗时预算。有序循环/动态样板等保原路径。
- compat-checked.log真实AE19.2.20/AE2Utility1.8.1/BatchCraft1.0.3共载39required全过保存退出0：核子/立方千万份一调用，等待=实收1千万且1真实task，局部1.4354/1.7216ms非全包倍率；精确65536机器NBT完整回料/拒收溢出红石/70后排/慢3ms双订单逐刻公平/原费用部分拒收重入回归。regression-final2.log原瞬发61required全过退出0，缺可选旧项沿原跳过。跨刻测试改等真实交接/全量产物，原数量种子工具费用断言保，长逐份工作台可更慢。
- expanded-fresh.log53中仅单炉断网前八份等待失败，其余52通过含本轮范围40（付费机器36+Euler4），整体退出1不称全组过。用户排除炉后scoped重跑有分子矩阵aNode/超级矩阵成型夹具间歇失败中断，不计通过；先前同范围均有过，未证唯一原因。原巨构瞬发固定135刻也曾间歇失败，保日志。非全用户包/图形/原录像全流程复测。详docs/feeding-cpu-optimization-20261209.md。
- build.log完整build/test/check退出0；package12既有变化8正式class新增2722字节同无删无测试依赖入包，旧规划渲染交感筛锤及炉生产兼容字节保。SHA256d4b278298ee7064bb2a2233755871a9dddb52fc1134283210e599b7efea829eb，交付副本build/feeding-cpu-optimization-20261209/ae2ts-feeding-cpu-20261209.jar。用户原mods/config/世界未改。

## 核子／立方视频投料严重卡顿诊断（2026-12-09）

- 用户时间卡死95.5s视频及图指D:/PCL2/.minecraft/versions/NAST hard/logs。原先凭FPS排除卡顿判断撤回；最新日志21:56:30起1846/2650/1832/2025/2612ms刻间隔，退出3307ms。化学规划4492ms含snapshot4409跨刻等待，非单次CPU耗时；无本次线程栈不定所有耗时来源。实例仍c9b922原jar，最新7de278也有四个投料class字节同缺陷。
- 新TimeStallDiagnosticGameTests真实Euler+两成型巨构原i02有限千万订单，原生循环65536交接：hollow11083.344ms、factory5815.298ms；两CPU新增等待=实机材料65536，后续真实回料守恒过。diagnostic-corrected.log6required正常保存退出0。首次夹具单execute仅1误期望65536失败留；修为原生重复调用未改生产。单轮含JIT非稳定倍率／用户同机耗时。隔离后来线程栈是GameTestPlayers类加载非用户卡顿证据。
- 已定位物理额度65536无总耗时，普通共轭逐份push每次重扫配方／比例／分配导致同步长循环。用户当前存档mining立方351,253,112三任务owner=CPU超越接口订单；两板9358*9+2304=86526，熵712*16+4096=15488均对CPUwaiting，left2 energy0，非吞料。CPU持6028959晶块及6012575待投i02、机无i02，后排饥饿可疑未全包证实。当前保存与录像末坐标不同不作同时快照。
- 原视频估时2169377h另显示异常未复现公式；AE2Utility历史pending_outputs不是真实账本，直回网缺其原回调未证卡顿根因。仅检测诊断，正式源码/JAR／用户mods/config/world均未改；docs/time-stall-diagnosis-20261209.md、build/time-stall-20261209证据保留。修复建议耗时切片+续投公平+巨构真实批量契约，尚未实施。

## 瞬发执行原生收费扩展（2026-12-09）

- 用户批准方案一：真实投料与原生费用／组件／概率／返还，限定完整在线逆转／欧拉四瞬发单元所选任务。新增 PaidImmediateWork 前后见证独占归属、外来材料撤销、NBT恢复授权与完成释放；ECO线程／物质构筑井批次沿原生UUID。每调用最多256原生步、全服每刻2048共享额度、约2ms合作预算，缺费／无进展／暂停停止，长配方可跨刻。
- 实测CS五机、LT两机及四矩阵、ECO单双工作站与矩阵、EAE与EAEP强化／超级／终极矩阵、Omni构筑井／分子中心／矩阵核心、Gravity加工工厂、useless单双炉、MM筛锤／酿造／8与64压印／世界／溶解／注魔／再构／赋能／充能／三阶段生长／自适应蚀刻。最终final-checked.log53required及regression-final.log61required全过正常保存退出0；缺可选mod旧测试原跳过，不当共载证据。原mm-final-first中断未算通过，新世界mm-final-fresh53全过。旧失败日志保留。
- 用户明确MM工厂与反应堆不要求，本轮专项支持／两Mixin／测试已移除，旧时间收集保留。Gravity双星为独立CPU非加工设备不宣称适配；MM聚合／蜂巢基因／乳胶与自适应其他模式未真实配方全测，乳胶仅独立提取、自适应SELF/FUSION禁加速。useless与LT2.1.5的RESEARCH_NOTE采集版本不兼容独立存在。非图形／全用户包验收。
- build/instant-expansion-20261208/build.log完整build/test/check退出0。package.json既有7条目变／新增8正式class／2719字节同无删除，无测试与第三方依赖入包；旧Planner／TimeCubeAnimationRenderer／SympatheticScreen／MM筛锤字节保。SHA2567de2780850b3e0b9f0494a9465a4f13369b4755ca2170084cfee657e016f3556。用户原mods/config/世界未改。docs/instant-expansion-20261208.md。

## 相同种子循环单轮乘完整次数（2026-12-08）

- 用户要求赛特斯1024=1轮×1024种子不变。既有trySeededCycle已一轮验证按整数放大账本；现将首轮+剩余重复规范为单repeat(body,rounds)，仅覆盖已证明种子循环范围，bootstrap/供料前缀不重复；通用scaleDelta/真实CPU耗能耗时投料次数/原NBT格式保留。
- 新真实AE样板编码归一赛特斯晶体磨粉/充能/两者+1000mB水→3晶体，普通及时间1/1024/10亿轮，2晶体种子只一次/全水费/完整任务及一个3步骤repeat；1024独立逐输入回放每3步NBT恢复守恒；第二测试bootstrap一次/缺燃料1/缺种子1。非用户实际64/16配比全包复跑。
- build/cycle-compression-20261208/final-batched.log67required全过正常保存退出0；checked/final旧界面阵列上线前置失败，独立planning_pattern_edit批次保原断言通过，未证空间重叠唯一根因/未改生产上线。首通用尾部合并方案审查收窄为显式循环局部，历史保留。可选旧测试缺mod仍跳过，未全包图形复测。
- build.log完整build/test/check退出0；package仅Planner.class变，2725其余字节同无新增删除测试入包。SHA256c9b9227f39ab4985597bb6dbf72b4d06cee747096e5aa0e5658f40af30c19e0c。用户原mods/config/世界未改。docs/cycle-compression-20261208.md。

## 回用规划过渡上限1024次（2026-12-08）

- 用户要求128→1024，新增独立MAX_REUSABLE_TRANSITIONS=1024；周期2..64/深度128/访问及时间预算不改。最近129状态限制历史，周期倒序先比最近、equalDelta直接四表键并集比差额去临时表；原完整账本/周期次数/前缀库存边界保持。
- 新五上游2/3/5/7/11批量+回用催化剂1024份（组合周期2310），before首夹具缺allPatterns身份校验失败留，补夹具before-corrected旧128稳定失败；checked65过但局部7942ms，优化后optimized.log65required全过正常保存退出0，独立2324次逐输入回放守恒/批次数；长场景含回放780ms单轮非稳定倍率/全包1秒保证，捕获图485ms42任务。隔离15秒配置，用户原1秒未改；可选旧测试缺mod仍跳过，本轮未全包/图形复测。
- build/planning-limit-1024-20261208/build.log完整build/test/check退出0。package仅Planner外类及7内部元数据重编译，内部javap归一常量池编号指令声明同，2718其余字节同，无测试入包/条目增删；巨构修复等保留。SHA2565b46787506017371909a6e902db87eda49545b3474b797ce0b5a0811fcb9aec7。用户原mods/config/世界未改。docs/planning-limit-1024-20261208.md。

## 整合包巨构距离裁剪/黑洞元件周期规划（2026-12-08）

- 用户视频及NAST hard原日志/存档确认时间阵列只剩基座、维度立方只剩框架。Sodium Extras1.0.8 TileDispatcher按控制器64水平/32垂直提前取消BER，动画实际地形已隐藏。新增可选GiantStructureDistanceMixin仅AccessPort/Hollow两真实BE类型绕该点裁剪，原160格/视锥仍保；TimeCube shouldRender改整结构AABB。真实近处加载后移远修前维度只框/修后完整，同机位截图及时间远处资源重载目视，实际白名单两类true普通箱false。时间修前图有相机过渡不当严格图对照。
- 原黑洞cell规划stable material cycle回退，原日志16.541s含16.290计算；实际132配方158键定位重力合金256铁+256尘+64种子→1024，上游批量余料周期波动。Planner有限crafted余料可跳到耗尽；连续两周期逐步全账本/真实次数一致才压缩，周期2..64/128过渡保护、available/produced前缀最低量限制及边界重算。未改缺料库存或权限。失败消息加产物。
- build/pack-audit-20261208/planning-final.log64required全过正常保存退出0，含新批量/真实比例/独立逐输入回放守恒及捕获图、旧规划循环多样板UI回归；可选缺mod按旧跳过。捕获图重放42任务/6缺料局部532ms非全包比例。fullpack-checked.log生产启动实际270mod副本+原世界副本真实网络工作线程黑洞规划成功42任务/5缺料（库存仍变化），原exactPlannerMaxSeconds=1保持，非菜单投料生产全流程；两巨构原世界截图目视正常保存退出0。
- 全包原JDTE加速长tick阻塞进入，线程栈MekMM气体收集等，测试副本仅test Mixin暂停JDTE onServerTickPost隔离；正式未带，不声称全加速性能已修。完整副本含Accelerated Rendering；较小渲染目录其开发字节码不兼容停用，不作该mod共载证据。TreeOfLight着色器缺失/指南/联网独立错误未归因本次。各失败日志保留，无生产trace。
- build.log完整build/test/check退出0；package.json仅Planner/TimeRenderer及匿名类元数据/Mixin列表变，新增DistanceMixin，2721其余逐字节同，无测试/暂停夹具入包；匿名类javap指令声明同。SHA25689d3ef47ac536a6bd21d7adefbffb0b4893df4f9aae706323c90a5446e90d930。原安装仍旧934203…，最新成品累积保留交感/关联合成功能。用户原包/mods/config/存档/录像未改。docs/pack-audit-20261208.md。

## ME交感神经全屏存储图（2026-12-08）

- 用户指定全屏磁盘/外部存储与资源连线、共享物品、多向拖动整组、平移缩放。新增StorageGraph/Scan/Layout/Menu/Network/Screen及可选JEI插件和指南，原3neural类接菜单与IActionHost；两语言11键。实际挂载节点表，IChestOrDrive按槽拆盘含空盘、总线显示目标方块；资源精确AEKey共享，连通分量整组拖动，位置当前界面刷新保留/重开不存档，空白平移/鼠标中心缩放/居中重排关闭。本地名称及完整数量hover，原六图/8频道/Jade字节保。
- 菜单打开每40tick扫描，每tick512条目/4来源/约2ms合作预算，单个第三方列表不可拆无硬上限；只枚举不提取/插入/重挂载/强载，片段及提交验证真实节点挂载。32768节点131072边受限提示；128节点512边分页预编码<=200k再全发送，客户端完整原子提交/拒旧序。空间索引新点避让/批量画线/屏外裁剪。子网只显示接入外部源、不展开内部磁盘，非挂载/离线/全局虚拟库存不显示。
- build/sympathetic-graph-20261208/server.log11required（新4+原7）全过正常保存退出0：真实3盘含空盘+总线木桶铁100+101+37单节点三边/只读/双向整组/独立组/保位/移除/组件/codec/原生菜单及断网距离拆除/原节点回归。client.log/result实际集成服原生开块+真实包+JEI中文全窗、双向拖组/平移缩放/移盘138/关闭PASS正常保存退出0，另130节点夹具原子分片拒旧测过。大小窗截图已目视，小窗是在原窗口内resize Screen的夹具非真实窗口漏画。首client挂载未就绪断言失败留first，修夹具等真实挂载后重过，非全包全第三方或人工点击全流程。
- build.log完整build/test/check退出0，package.json仅3既有neural类+两语言变/新增图类和指南，2707其余字节同无测试入包。SHA25634fc001075ca38f1e3192368d623e991d08849599f04e9a5f02823234cad6c66。用户run/mods/config/世界未改。docs/sympathetic-graph-20261208.md。

## 关联合成音效/读取/按钮数字箭头自检（2026-12-08）

- 用户五项自检。CycleGraphScreen有效按钮/分支/打开样板原生click音，空白拖动无；数字按图缓存紧凑+精确hover；边按图预构建/同起终点平行分离/标签避让/背景/箭头加深增大/实际缩放卡片裁剪/短倒置不画，保8192直线与未用虚线无样板卡。GraphPatternEditor条目按View缓存，最小0.8最大1.5面板可视夹边；保存关闭清空独立按钮，修第三槽清空重叠/分页整行误触/对象刷新索引/数量初始化写入/输入焦点；图标真实AEKey数量覆层，物品12K/64流体5B精确hover。
- PlanningPatterns片段内在线成员检查复用；View按匹配/完扫/页/编辑取出失效，无变不重发；当前槽/在线/权限实际操作保持。40required server.log正常退出0含72槽提供器View复用分页离线拒绝及原39。冷72槽2片约52ms含JIT仅记录无全包提速比例/单项硬时限承诺。
- build/graph-ui-audit-20261208/client.log/result中文真实客户端PASS退出0，PlaySoundEvent动作单声及空白拖动无，三标签同源并行/64.72M完整64722374/可读面板页清空小窗。首图数量深度被图标遮修重过留first，最终截图12K64目视。padded-regression.log客户端81/27空槽3/1物品水5000输出64原生编码/超限/内部槽保PASS正常退出0截图16/16/5B/64目视，非全包/服务端保存图形全流程。
- build.log完整build/test/check退出0；package仅5外类+EdgeLabel/Session，新增EdgeText/RenderEdge，其他2704字节同无测试入包。SHA2564846f2a51960057bcf7d3b3eccd7a20a571cfdb6089266bf9a7fbc0a1e534338。用户run/mods/config/世界未改。docs/graph-ui-audit-20261208.md。

## 图上样板编辑空槽误超限（2026-12-08）

- 用户截图终端3入1出但图编辑器空白报9/3。GraphPatternEditor误用原生稀疏列表长度（81/27预留）；解码后仅trim末尾null再校验9/3，保内部孔位/物品流体数，实际第10输入/4输出拒绝不丢。生产仅此类改。build/pattern-empty-slots-20261208/client.log/result真实客户端81/27仅3/1占用两水晶16+水5000→64输出/显示及原生保存编码准确/真实超限拒绝/内部slot8空位保PASS，截图目视正常保存退出0。首夹具Items误引用AE水晶编译失败改AEItems留first。build.log完整build/test/check退出0，package仅GraphPatternEditor.class变其余2709字节同无测试入包，SHA25633b0e6e07775128f46cf36facb4132921ad6cc2e73d2db0fbd4636a78c887caa。未全包/用户原样板文件/实际服务器保存包端到端，用户实例存档未改。docs/pattern-empty-slots-20261208.md。

## 关联合成去样板卡片（2026-12-08）

- 用户截图要求去样板图样留虚线。CycleGraphScreen删中间样板图标/卡片/文字及位置，改原料直接连产物，未采用0次仍虚线，原单次比/总量及点击改量保留。build/related-lines-20261208/client.log实际中文客户端三铁/三可点标签/0初始输入9/小窗返回PASS正常保存退出0，截图目视无卡片；build.log完整build/test/check过。package仅CycleGraphScreen.class变其余2709字节同无测试入包，SHA25689492b08b5aa952a9db29753bee07ef07e9190d289c6137c3f4e261439eb2850。用户实例存档未改。docs/related-lines-20261208.md。

## 关联合成补未采用样板与支路数量（2026-12-08）

- 用户要求三铁来源等多样板未采用也指向产物可改量。PlanCycleGraph新producer重载按实际任务产物+目标查询在线样板定义去重补0，实际任务优先/256配方512材料2048链接/不递归展开备选链，0支路不入可执行SCC。TimePlanning既有快照工作线程生成图并由Future交菜单，新摘要重载/原生TimePlan入口齐。PlanningPatternNetwork验证图中定义+产物及实时主产物索引在线样板（副产物可用），保权限限频。0强制支路不参与依赖阻塞，原批次/剩余补足/盈余账本保。AE2CT适配忽略0展示支路。
- 多生产者图材料→独立样板卡片→产物，0虚线未采用，点击输出量编辑/0初始修，resize适配/间距修，指南/中英帮助齐。build/related-branches-20261208/server.log39required全过退出0：新增三铁/0备选/分配9铁粒批次+1铁块批次→18铁锭/0禁用/整批盈余/包往返/256限/真实异步快照+在线授权伪造及同刻移除，原精确规划样板循环4097缓存回归。三铁使用真实AE加工样板非原生熔炉装配室端到端。首轮ExactCount对象equals断言误用，compareTo修重过留first。
- client.log/result中文实际图形三支路三可点输出/0输入9/小窗/返回菜单PASS正常保存退出0，最终截图目视；显示夹具非全网络重新规划按钮端到端。首图卡片靠近修间距重过。build.log完整build/test/check退出0，package.json2690字节同、仅相关类资源变、7内部类重编译元数据javap指令声明同，无测试或新增成品条目，MM/useless保。SHA2568f91f29750ba976fcf519648e98ae8f901b59eeeaf0b9757b828fd34be4a9a98。用户run/mods/config/世界未改，非全包/所有动态样板/AE2CT实共载。docs/related-branches-20261208.md。

## ae2mm 1.3筛子/粉碎锤指南崩溃修复（2026-12-08）

- 用户22.53.22报告明确MmSieveWorkMixin完整旧tick返回V找不到，GuideME方块预览创建BE触发，非CPU证据；报告MM1.2，用户随后提供MM1.3 SHA256804f2fd6f5b46ec64d377f1af0f477a40543a8713fa7c343f9a0c319db2f4adc。实查1.1两Work.tick返回void，1.3均boolean，其余参数相同。两Mixin改方法名tick，原progress字段精确写入/require1/采集计算保持，不压失败不改第三方加工最低20tick。
- build/crash-analysis-20261207-225322/server-1.3.log与server-1.1.log各9required全过正常保存退出0：旧AddonWorkAudit/WorkTime和新增筛子160/20周期/中途断电恢复/真实消耗输出扣能/末刻重置/取消、粉碎锤真实MACE原加工。筛子原生Catalog/Drop预置在途工作、锤原生Catalog/Entry从空闲，非完整第三方配方自动投料。实际ExDeorum3.12官方Modrinth下载SHA512核对仅隔离build。首轮锤同类注入失败、次轮缺ExDeorum未注册BE均留first/second；补依赖后8过再加严9过，未生产迎合。
- client.log/result PASS实际MM1.3+ExDeorum/AE19.2.19/Guide21.1.22/NF21.1.265/Java21两指南实际打开预览截图目视，正常保存退出0。build.log完整build/test/check退出0。package.json仅两Mixin.class变，其余2708条目字节同无测试依赖入包。SHA256934203cfb8dd889455f237b68515c0cb9bbaad8c8ff160a251977839c156089e。未报告1.2原jar/全包/所有可选机器依赖共载，用户run/mods/config/世界未改。docs/mm-sieve-crash-20261208.md。

## 四CPU视频规划深度优化（2026-12-07）

- 用户视频后授权深度优化。PlanningCatalog按真实NetworkCraftingProviders弱键缓存样板元数据/副产物，新增version mixin在原setLastModifiedOnTick单调递增，同刻多次增删也失效，不缓存材料权限。TimePlanning保持共享约2ms预算，step上限64→1024，新增snapshot/calculation/catalog/material分段日志。冷完整建索引，重复复用。
- Snapshot通用网络fuzzy实际键枚举+原input.isValid及真实IActionSource模拟提取，组件可接受才计入精确原料，不放宽严格样板或权限。玩家背包仍不自动供料，新中英说明网络可提取不含背包与缺料提示。未证明原视频AELIS是否背包供料/C9通识接口或OmniCells全组件规则复现。
- Chronology未计划三阶段显示核对中，不再缺料+0全满足；PlanningDisplay网格/头容量紧凑64.72M/6.37M/9.22E，完整账本tooltip保；小窗网格下移/隐藏重复底部状态详情避免按钮叠字，说明位置修。build/video-planning-optimization/checked.log31required全过正常保存退出0（4新增+原精确/规划/样板，缺可选原测试跳过），useless-regression15全过退出0。client-final实际中文三待算/缺料就绪/大小窗/hover/精确数截图目视PASS退出0，215含每帧deadline不是215独立场景。
- 真实4097输出冷4099步热2步，库存100→3重核、同刻换provider失效、named金锭原crafting允许90金粒用10实键/拒提取不算/严格processing拒绝、副产物/实际异步通过。最终冷热局部62.48/1.17ms，其他轮10.29/.28与5.04/.093受JIT，非全包倍数。最终异步597ms=快照540+计算56，非原视频7秒已提速保证。旧固定32测试tick时限及重试assert包装RuntimeException夹具失败留server各log，最终事件等完成过；首client语言未reload及小窗目视问题修重过。
- build.log完整build/test/check退出0，package规划外类+内部元数据/Accessor/Mixin两语言新增4键，新增4生产类，其余2686条目字节同无测试入包，useless兼容字节保留。SHA256b5095a14d0778cb3c4164584a8a09b0e9b5aff812c3a1837637b3766ffa71a7a。用户run/mods/config/存档/视频未改，未全包四CPU复跑。docs/video-planning-optimization-20261207.md。

## useless单/多方块万象合金炉精确CPU动态产物（2026-12-07）

- 用户提供useless1.21.1-2.4.6.11要求CPU投料适配。原炉/ME样板组件原生接料，动态输出注册在useless包装原生executeCrafting内，本模组ExactCpuJob独立push绕开。dynamic-before禁新增注册对照两炉真实40铁→20带组件纸回网但CPU仍一任务等待。新增可选UselessDynamicOutputs识真实DynamicComponentPattern/isItemIdOutput及Scaled两类倍率，仅成功push后按身份/槽/原键/ExactCount许可；同ID歧义等前项完，严格优先，无严格才已投料同ID许可，限等待与许可量，保真实组件、最终订单结算，严格返回也扣许可，NBT/取消清理。无useless直接空适配，未改炉等级/费用/并行或接其BigInteger即时API。
- build/useless-furnace-compat/checked-final.log实AE19.2.17/NF21.1.265/Java21+用户原useless含内嵌依赖15required全过正常保存退出0（11兼容+原Euler4）：完整时间阵列与useless真实完整多块，两炉原生/精确/动态/四倍动态CPU实际NBT/八份先接再断网炉NBT重连输出仅一次，有限真实扣料与产物BE原tick；许可歧义/数量/保存。regression-checked.log无useless31required全过正常退出0，原时轮量子两项缺mod跳过。非用户全包/图形/ECO时轮闪电共载/全第三方动态配方及化学流体或超long完成。旧已在途无许可不猜测补记，宜取消重下。
- 初编译路径/结构侵入/配方重复/动态编码夹具修正留日志；status原单炉waiting_tier测试升级，checked100/160延等250tick未改生产。verified/final断网夹具仅投一份及全局库存分网丢挂载，最终先投满8并合网重挂测存过。build.log完整build/test/check退出0，package仅ExactCpuJob变/新增兼容两class，其余2703条目字节同无测试或useless入包。SHA25695af0a8201c24948f173de7f716f1fd7a994bbe32b380ba157f0d2086d79fa29。用户run/mods/config/世界未改。docs/useless-furnace-compat-20261207.md。

## 空间/时间阵列合成与投料自检优化（2026-12-07）

- 用户要求两阵列性能/接收/投料自检。SpatialBatchDispatch原生路径在tick HEAD独立执行，原未计时间阵列共享额度；新测试spatial-before明确额度耗尽仍接料。现入口及候选前检查，成功交接扣一次，无额度保留材料下一刻续投。普通CPU规则/100AE每份/低于8单元10刻/容量保持。
- 新CraftingInputSnapshot只私有保存配方查询的键，复用AE模糊索引顺序，实际库存仅SIMULATE；空间原生批量与Euler原生批量去全量副本，Euler去额外ExactCount中间全表。精确原账本/无限提取退款保留。TimeArrayCraftingCpu额度查询一次遍历替stream/list，仍读实时暂停/忙闲，不用失效缓存，共享65536及普通3刻窗口保持。
- build/array-feeding-audit-20261207/spatial-checked.log10required、time-checked.log11required、continuity.log34required共55全过且正常保存退出0：实搭两阵列，25亿原木→100亿木板、源丢失/短取退款/退款拒收NBT/电量跌落；原生精确30亿批次/Long边界/部分拒收/重入/异常/取消/并发同刻暂停新增；0/1/7单元多级/70级/69等待尾任务/四容量续批及原空间21项含桶/掉落/离线。试投新增3对照含4096组件键/缺原料/容器/原库存无调制/Long回滚。批量接收器和网络库存为契约测试实现，非全第三方共载或图形客户端。
- 局部1000次试投4096无关键预热后旧39.319/42.120ms及103.49/103.43MB，新1.365/2.608ms及3.824/3.752MB，仅该环节不作全包TPS收益声明。首修spatial.log下一刻夹具八单元自动转换抢先，测试暂停至回调后恢复，最终过；保失败日志，未改生产迎合。
- build.log完整build/test/check退出0；package.json仅三生产外类/Euler两内部元数据变，新增Snapshot，其余2698条目字节同无测试入包。SHA256fc217ff268876b6780f89cde02aae7be4477e3a1da71ded55a691f6d64154fdf。用户run/mods/config/世界未改。docs/array-feeding-audit-20261207.md。

## ME交感神经单元正式写入/AE八频道/Jade（2026-12-07）

- 用户批准v6蓝白六面并指定AE设备Jade在线离线、六面8频道，后续功能待定。新增neural三类：独立水平朝玩家块/BE/注册，ae2ts:me_sympathetic_unit，六图逐字节确认稿、四向/物品/粒子/创造栏一次/中英/铁镐掉自身齐。普通AE节点六面开放、不致密不占自身频道、0额外闲置耗能，默认8频道同普通线（同一节点非48独立频道，遵循服主原生频道配置）。无GUI库存配方加工。节点NBT/owner保存、卸载拆除销毁/同BE重入重建。Jade可选沿TimeMachine插件真实node.isOnline服务端状态，原生本地化灰字，缺数据离线。
- build/me-sympathetic-unit/server.log实际Jade15.10.6/AE19.2.17/NF21.1.265/Java21七required全过正常保存退出0，no-jade.log无Jade同七过退出0：六向真实控制器/相邻接口+7消费者满8、9不超限/移除恢复、能力物理连接、拆除分网、断电状态/NBT真实owner/同BE重入/铁镐真实loot。client.log真实客户端+Jade11检查过退出0：六sprite/物品粒子/创造栏唯一/缺数据离线/原生射线serverData在线离线，online/offline截图已查看。未用户全包/所有配置模式，截图英文显示原生Device Online/Offline。
- 初夹具Void能力错传Direction编译失败，NBT原生延迟create前比较整tag失败，修为create后实际owner核验重过，失败日志保留；资源脚本GBK读语言改UTF8完成。build.log完整build/test/check退出0，package.json仅主类及元数据/Jade两类/两语言键/镐标签变化，新四生产class十资源，其余2514条目字节同，六图确认稿原字节，无测试入包。SHA256fa6c90bcbe11da66d214b3889087244a0dddbe1071e4ef38e2774ec0fbeb552e。用户run/mods/config/世界未改。docs/me-sympathetic-unit-20261207.md。

## ME交感神经恢复完整图案改蓝白（2026-12-07）

- 用户附v4完整立方图并要求换回此且内部蓝白。新增docs/designs/me-sympathetic-unit/v6_blue_white_nerve，user-reference留最新图；恢复v4六面完整神经及全部外壳，仅铜红/琥珀按原亮度改蓝/浅蓝/冰白，六面分别改30/32/32/32/34/34像素，全部非暖色像素保持。v5下半机壳方案不再用。
- 原尺寸六图/model草案/design脚本元数据/README/cube-preview及六面总览齐，已查看预览；仅外观机器设计功能待定，未写入正式资源或成品，原jar SHA256仍7264d5158bf8121fb149ba861047250197cf267e99e52148d72e5553747f4192。

## ME交感神经下半部EAE蓝白面板（2026-12-07）

- 用户附EAE下半壳截图，要求交感神经下半换此且绿色换蓝白。新增docs/designs/me-sympathetic-unit/v5_blue_white_lower，六面上8行逐像素保v4，下8行采用EAE原generics/front下8行，原绿条14像素按亮度改蓝/浅蓝/近白，其余灰壳不改；神经下部被替换，未压缩重绘上部。
- 原附件user-reference留存，原尺寸六图/替换区单图/model草案/design脚本元数据/README/preview已生成并查看。仅设计未写入正式资源或功能，成品SHA256仍7264d5158bf8121fb149ba861047250197cf267e99e52148d72e5553747f4192。

## EAE水晶装配机材质拆解展示（2026-12-07）

- 用户要求拆开展示EAE水晶装配机材质。只读本机ExtendedAE2.2.29原jar模型/贴图，提取至docs/references/eae-crystal-assembler/originals，manifest记原路径尺寸SHA；底部引用项目已有AE2 generics/bottom。textures.png展示前背共用侧底/顶部框/停机工作面/运行工作面四帧，working.gif原3tick帧=0.15秒共0.6秒。主体Y0..15、外框Y15..16，state纹理实际为顶部内嵌工作面，非正面。预览已查看，脚本可重建，无重绘/正式资源或用户实例改变。

## ME交感神经单元选回暖色六面微调（2026-12-07）

- 用户附图明确选回v2琥珀神经，要求六面都有且稍变。新增docs/designs/me-sympathetic-unit/v4_six_nerve_faces，user-reference.png留存本次原图；基于v2原16×16神经纹样，前后左右上下六张独立静态图均保完整神经，分别仅改6/8/7/6/8/8中央像素，保全部外框。新增胞体明暗/末梢细节和各面轻微分叉区别；最新选图覆盖前蓝白偏好，机器定位保持。
- design.py核六面不同、改动仅中央且每面<=10像素，preview含立方与六面已查看，model草案明确六向/particle，README/design.json齐。仍仅设计未注册或写入正式资源功能；瞬发单元不改，成品SHA256仍7264d5158bf8121fb149ba861047250197cf267e99e52148d72e5553747f4192。

## ME交感神经单元蓝白独立机器预览（2026-12-07）

- 用户纠正需本模组配色且此方块是机器。新增docs/designs/me-sympathetic-unit/v3_blue_white_machine，恢复银白/青蓝/深灰；沿原宇称枢纽/银匙AE外壳像素，正面神经核心舱/下控制条、侧面检修散热栅、顶部双路汇合、背部成对接口、底板，五张16×16静态各面差异。外圈逐点保持，已生成并查看preview/cube-preview/四面放大及参考对照，model草案/design脚本元数据齐。
- 仍仅机器外观设计，功能待用户定义，未注册或修改正式资源/成品。v2暖橙作历史；瞬发单元上一轮确认纹样保持，原发布jar SHA256仍7264d5158bf8121fb149ba861047250197cf267e99e52148d72e5553747f4192。

## 瞬发单元沿用青蓝纹样/交感神经重设计（2026-12-07）

- 用户明确要求瞬发执行单元沿用刚才ME交感神经v1材质，已将v1原PNG逐字节复制正式instant_execution_unit五张面贴图；原模型/朝向/功能不变。build/instant-texture-20261207/build.log完整build/test/check退出0，package.json仅五PNG变化/全等确认稿，其余条目相同无测试入包。SHA2567264d5158bf8121fb149ba861047250197cf267e99e52148d72e5553747f4192。未客户端游戏内目视，用户run/mods/config/世界未改。
- ME交感神经重新设计预览在docs/designs/me-sympathetic-unit/v2_amber_nerve：参考宇称左螺旋枢纽及银匙之孔原生AE壳体，保银白外壳/深灰凹边，银灰凹缘+琥珀橙胞体/铜红四分叉与下行轴突。16×16静态，正面中央以外原像素保持，侧顶复用银匙侧面；preview/cube-preview/三贴图/model草案/design脚本与元数据齐，已查看。新单元仅设计未注册或功能写入；v1保留历史并记录转用于瞬发单元。docs/instant-unit-texture-20261207.md。

## ME交感神经单元外观预览（2026-12-07）

- 用户要求新方块沿之前材质先设计预览。新增docs/designs/me-sympathetic-unit/v1，直接沿银匙之孔同AE分子装配室16×16银白外壳，中央3..12重绘银灰凹槽/青蓝双主干四末梢/中央短桥；外圈像素逐点保持，中央镜像对称。整立方体六面统一静态纹样，无发光动画。
- design.py沿既有单元像素脚本生成原贴图/透明cube-preview/1280×850 preview含同族中天与瞬发参照/model.preview.json/design.json/README；预览已查看。仅设计目录，未注册方块或指定功能/配方，未改src/main和成品。原发布jar SHA256仍6ebf6fb5f1e8efc10d389af67479f94dcef5b36a24c3006cc43e809c9c421dca。

## 调度器绑定后不限距离/维度（2026-12-07）

- 用户要求连接无线访问点后忽略距离维度。SchedulerMaterials改直接解析绑定GlobalPos的真实在线访问点，不扫描玩家附近同网信号、不比较距离维度；所有七类结构共用，旧绑定不迁移。绑定区块已加载/访问点存在在线/有效网格仍要求，IActionSource含玩家与绑定访问点，材料权限/建造权限/全量预约退款保留，不强加载。悬停中英与指南同步。
- build/scheduler-unlimited/server.log实际AE19.2.17/NF21.1.265/Java21共7required全过正常保存退出0：真实AE绑定菜单、百万格取料、真实玩家传下界无增幅器无中继用主世界网络42格实际搭建、缺一/并发障碍退款/跨维度副手与拒退入背包、拆访问点/断电/未加载绑定不强载/缺维度/存储拒绝；原五巨构/伊什塔尔四向/坍缩回归。首轮仅旧坍缩超范围失败期望不符新行为，修断言重过，first保留。非用户全包图形或第三方权限插件专项。
- build.log完整build/test/check退出0；package.json仅SchedulerMaterials/指南/两语言4条目变（两语言仅linked悬停键），其余2518条目字节同，无测试入包。SHA2566ebf6fb5f1e8efc10d389af67479f94dcef5b36a24c3006cc43e809c9c421dca。用户run/mods/config/世界未改。docs/scheduler-unlimited-20261207.md。

## 空间阵列低于八中天合成连续性（2026-12-07）

- 用户确认一批后停住及多级衔接慢。复现SpatialBatchDispatch.nativeTick每次固定前64项，69等待后第70个材料齐任务连续两次active=0，退回慢速单份；starvation-before.log26required有1失败退出1。改实际ExecutingCraftingJob弱键保存样板快照/游标，每次最多64项轮转，实时读进度兼容原生删任务，任务减少半数压缩快照。10刻/每份100AE与CPU费用/容量/八中天瞬间门槛及材料暂停取消保持。
- build/spatial-continuity/checked.log实际AE19.2.17/NF21.1.265/Java21共31required全过正常保存退出0：新增10与原空间21。0/1/7普通两级及7精确、70级每级1000份真实配方链、69等待后1000份两扫描接单、暂停不扣、0/7普通与7精确超三倍并行容量四批自动接续（7单元5,550,000,003原木→22,200,000,012木板）、拒收/NBT/恢复仅一次与后续订单，原能耗/容器/断电破结构/节点/调度等回归。最坏任务排序仅反射固定LinkedHashMap，真实结构/CPU配方投料回网，非手填产物。简单链修前已过；未用户全包/图形或全第三方CPU复现，不声称所有等待唯一根因。
- build.log完整build/test/check退出0。package.json仅SpatialBatchDispatch及Batch内部元数据/空间指南变化，新Scan，2518其余成品条目逐字节同，无测试入包。SHA2564a4718046fc7f9a28e9e34321366e84dbd0e71561372858b37342151cddbbc7b。用户run/mods/config/世界未改。docs/spatial-continuity-20261207.md。

## 片状接口作物/蘑菇/树苗生产（2026-12-06）

- 用户要求片状适配块状产资源。TimeCropProduction泛化TimeTechInterfaceHost，块状仍水平四面、片状仅朝向一个相邻目标且六向；复用实际树种/标签/MA产物、三档30/300/1000B及1k/100k/5m、整批真实扣费与返回缓冲、无限严格门槛及Long.MAX真实接受量。新增片状作物服务、生命周期清租约/目标唤醒，作物优先于接地矿物；生长查询可提前推进同刻去重以免网络tick顺序漏暂停。两指南同步。
- build/part-crop-compat/server.log实际ID1.33.4/Ars5.13.5/MA8.0.29及前置+RS2.0.9、AE19.2.17/NF21.1.265/Java21共57required全过正常保存退出0：新增片状18/旧片状16/块状作物8/树苗8/作物无限2/MA5。覆盖六向唯一目标、三档准确扣费产量、缺1mB/满缓冲/NBT、真实门瑞欧/绿色Ars、睡眠新目标唤醒、部分接收守恒/换目标/离线恢复、无限阈值/长数/部分接收与满仓释放/门槛丢失/模式改变/拆除/接地作物不产矿物。未图形客户端、用户全包或所有自定义树种。
- 初失败因测试模板尺寸/甘蔗缺水/北向盘柜正面不能接AE；first/second/diagnostic保留，修夹具后过，未改生产迎合。build.log完整build/test/check退出0。package.json仅8条目变化（共享/片状生产及内部类、块状构造调用描述符、两指南），2513其余条目逐字节同，无测试probe入包。SHA2564077b0e3f091e08a16037444608ef78119d60d14d09328a5d49a4f99bb4c0c31。用户run/mods/config/世界未改。docs/part-crop-compat-20261206.md。

## 光束渲染贴合受光方块（2026-12-06）

- 用户截图光束悬空，原LensRenderer仅画到最后空气格中心，CollapseLightRenderer遇下一阻挡直接break。新增客户端BeamContact对已知末端格原生选择形状求交，补画到实际受光面，半砖按真实高度；双柱旧挂载检查两格最近交点，自然耗尽不延长、未加载不读、原斜镜平面保持。无全程射线扫描或服务端光照/受光预算/范围规则变更。
- build/beam-contact/client-first.log基础实际客户端36PASS正常保存退出0：生产六向顶点精确到整块表面2.5格/无阻挡原2格，半砖交点；真实反射11→5/遮挡恢复/昼夜/支架/重装/实际关世界重载/拆根清光回归。近景补拍shimmer-blocked.png已目视光直达石块侧面无缝。未本轮光影共载或立场维度图形端到端，立场共用已验交点工具。
- build.log完整build/test/check过退出0；package.json仅LensRenderer/CollapseLightRenderer变，新增BeamContact，其余字节同无测试入包。SHA2563e098231e6632c114510b2578c650ebbcc0bbf81dff98bef63aa6e3b723304ae。用户run/mods/config/世界未改。docs/beam-contact-20261206.md。

## 块状接口作物标签/蘑菇/树苗产物（2026-12-06）

- 用户要求animal_food/crops/mushroom及树苗叶棍原木苹果、门瑞欧碎片/Ars门多山竹。TimeCropProduction新增c五单复数根及子标签（方块/对应物品）、蘑菇/树苗/杜鹃；TimeSaplingProducts读原TreeGrower六配置TreeConfiguration提供器及Ars真实an_stateprovider，不造树或按名称拼接。树苗自身/叶/棍/原木+真实叶掉落苹果等；门瑞欧显式额外结晶碎块，保叶浆果/两原木；仅绿色至高木额外mendosteen_pod。缓存弱注册表+重载清空同步。无法解析自定义树不付费，不声称尤克特拉希尔等自定义巨树已覆盖。
- 原四面/10刻/30-300-1000B/1k-100k-5m/整批空间真实付费/无限门槛长数保持。新增原生sapling.advanceTree/grower.growTree/mushroom.growMushroom付费冻结，缺费满仓离线恢复；非第三方任意写世界阻止。
- build/crop-tree-compat/vanilla-final.log14required过退出0（可选两项无mod跳过）；addons.log最终实际ID1.33.4/Ars5.13.5/MA8.0.29及前置+RS接口23required全过正常保存退出0：原版树/蘑菇与tag、实际menril/绿色Ars有限付款各产品1k、三档树产量、蘑菇骨粉暂停、NBT、原作物8/MA5/作物无限2回归。未图形或用户全包。
- 初夹具编译/缺RS，混全旧矿石套件5失败及MA过时299999缺料断言、等待偏一刻间歇失败均保日志；隔离原作物无限两测试，MA断言修现29999及精确10刻等待，未改生产迎合旧矿石。build.log最终build/test/check过；package.json仅TimeCropProduction/Mixin清单/指南变化，新解析类及5Mixin，无测试probe入包，其他条目字节同。SHA25650ecf103566453306f8737434b97b4de4ac2db9faf92881766cb210c8e638821。用户run/mods/config/世界未改。docs/crop-tree-compat-20261206.md。

## 帧率性能：原始long隐藏表/分帧解离网格/连杆复用（2026-12-06）

- 用户进一步要求帧率性能优化。时间/空间/解离三隐藏查询改fastutil原始long只读快照，减少地形编译逐格装箱，时间三表合一次volatile发布且查询区段仅当前隐藏、旧区段重建保留。解离26GPU网格分帧最多64模型/约1ms查询+1上传，同帧重复不推进、全部就绪隐藏，重载释放及恢复显示；运行复用矩阵朝向、24连杆LinkPose预存静态方向/长度和复用工作向量。时间阵列同帧共享准备预算一次。实际方块/轨迹/结构/配方CPU世界生成不改。
- build/render-performance-20261206/client.log最终真实基础客户端+JEI共116PASS正常保存退出0：20同帧时间准备预算/原860约束sprite/就绪恢复；空间全壳快照与端口；解离26网格30264索引等于原规则、逐帧上传限额/同帧不推进/四向隐藏及实际renderer/真实资源重载；连杆601×24原矩阵0.0001容差一致；Guide与门预览回归。未全包/实搭动态拍摄/光影Sodium共载。
- 本机局部基准同数据200万查询boxed44.208ms/59.642B次→primitive41.639ms/0B；24连杆10000帧17.617ms/1536.006B帧→13.374ms/0.006B帧，约24%仅该CPU工作。冷解离分31帧总26.010ms最大8.518ms含JIT/上传，重载29帧总2.236ms最大0.428ms；1ms非总上传硬上限，无整包FPS收益百分比承诺。首轮通过后增加连杆及公平基准，最终重跑通过。
- build.log完整build/test/check退出0；package.json仅五生产外类及内部元数据/新增Visibility和LinkPose，其余成品逐字节同无测试入包。SHA256 ea725a8c412db2fd00c099fd753837c43a8b71df0558605db23e4583487856bc。用户run/mods/config/世界未改。docs/render-performance-20261206.md。

## 自检：网格就绪切换/门遍历与JEI重载（2026-12-06）

- 用户要求本模组自检优化，本轮审近期结构/渲染/陨石及机器CPU路径。时间阵列原先隐藏环再准备GPU，现12方向全部准备才切换，重载失效恢复原显示，曲面同步延后，不改实体结构/轨迹/加工。门通孔改7942格惰性遍历，四向偏移合并一次offset，先验核心，蓝图同步初始化。门JEI按核心模型身份失效缓存，真实资源重载后重建，正常帧保缓存。
- build/self-audit-20261206/server.log独立AE19.2.17/NF21.1.265/Java21共22required全过正常保存退出0：门四向真实生存无线搭建/退款及7942格四向原坐标等价；原五巨构搭建/预约；陨石40/35/25与1600区域100%及AE排除/模板裁剪重载；TierMachine/Energy/Feeding/FactoryOrder/HollowOrder原加工/真实CPU/保存/堵塞长数量边界。非全第三方CPU/五机所有真实配方复跑。
- client.log真实客户端+JEI48检查通过正常保存退出0：生产renderer成型数据夹具冷启动不隐藏/12网格就绪隐藏/失效恢复、860真实约束面sprite准确；三Guide四场景回归；真实资源重载后同一门widget缓存重建，截图已目视。未实搭时间阵列或光影全周期；首轮测试变量重名编译失败保client-first，修后过。ShaderCompat旧夹具调用随参数更新但本轮未跑其光影。
- build.log完整build/test/check过退出0；package.json四生产外类及两内部元数据变化/新增迭代器内部类，其余条目字节同、611JSON语法过，无测试入包。SHA256006d1c42a2d0bbbed2b363450f9a2764838e5dd859b838c09349b985181746a3。用户run/mods/config/世界未改。无完整包性能百分比声明，前述Data/Embeddium独立冲突未改。docs/self-audit-20261206.md。

## 陨石80区块必刷/40-35-25母岩（2026-12-06）

- 用户要求80×80区块无原版AE陨石必刷，三概率40/35/25。原固定80区域和FallenStarRegions实际AE起点预测保持，structure_set频率0.6改1.0；FallenStarPiece中心母岩阈值50/90改40/75，对应损坏40%、开裂35%、有瑕25%。三外形等概率/高度/模板/旋转不改，Guide同步规则和概率。仅未生成区块，未扫描或补刷旧世界。
- build/fallen-star-update/server.log独立AE19.2.17/NF21.1.265/Java21四required全过正常保存退出0：1600正负区域频率全通过、真实主世界生成器有/无AE起点区域原生候选+群系拒绝/通过对照逐区块穷举、100随机值精确40/35/25、三模板四旋转跨区块反序放置/NBT/中心空腔/高度裁剪回归。非全包自然大范围统计或旧地形补刷。
- build.log完整build/test/check成功退出0；package.json仅FallenStarPiece.class、结构集合JSON、time_crystal指南三条目变化，其他字节同无测试入包。SHA256 b768c0841f9250b5882a3f3c5846fa0d173fb2e3cafbadb632616abba557bfb8。用户run/mods/config/世界未改。docs/fallen-star-update-20261206.md。

## 时间阵列旋转环连接纹理/立场Guide去核子（2026-12-06）

- 用户截图白环逐块边框，TimeCubeAnimationRenderer.prepareRings原传ModelData.EMPTY使约束模型全选mask0；现烘焙阶段按原上下环蓝图邻域调用ConnectedModel.connections传六向数据，缓存GPU路径保持，无逐帧读取/轨迹或实际方块改变。
- 用户要求立场Guide去黑洞核子：场景删核子、原三光纤及光束下移1直接接外壳底台；time_collapse图标改外壳，删核子item绑定和文字名称。实际维度基座生成/核子方块保留。
- build/ring-guide-fix/client.log实际基础客户端41检查通过正常保存退出0：生产prepareRings真实缓存860约束面全部sprite与蓝图掩码一致，696连接/164独立收边/88全内部；三Guide页真实编译打开及四场景工具栏/悬停/光束/真实光纤回归，立场无核子且光纤直接接基座，导出图已目视。未真实搭阵列或整周期/光影/全包验证。
- build.log完整build/test/check过退出0；package.json仅TimeCubeAnimationRenderer、GuideOpticalSceneCompiler、time_collapse.md变，新增邻域匿名类，其他条目字节同，无测试入包。SHA25695ed8edf53e1d81cd30a3f209962800271c20af2d514f33b6165d0199e411457。用户run/mods/config/世界未改。docs/ring-guide-render-fix-20261206.md。

## 伊什塔尔之门正式结构/JEI/调度器（2026-12-06）

- 用户要求按定稿图增加巨构，中心银匙之孔、JEI含假合成、调度器可搭建。正式blueprints/ishtar_gate.json逐格等于v19的34590格以中心归零+一个silver_keyhole，总34591，95×95×47；材料时间14482/立场16752/磨制时间2784/空间572/核心1。原银匙贴图及注册不变。
- 新IshtarGateStructure四水平朝向按核心归一、所有实块及中央13×13×47除核心空气核验；其余空隙允许额外块。SilverKeyhole无BE/节点/后台tick，空手右键报告成型；新增IshtarGateScheduler接普通/潜行调度器右键，既有权限/无线范围/全量材料预约、障碍拒绝和未用退款，不强加载/覆盖。无未指定加工/传送/禁刷功能。
- JEI可选新类别及真实模型整体/剖视/95层预览，核心和调度器催化剂；沿MultiblockPatternTransfer真实数量材料清单处理样板，含核心输入1/输出1，不注册真实配方。说明中英齐。
- build/ishtar-gate/server.log 3required全过正常退出0：真实生存玩家原生普通交互+有限无线库存完整四向搭建/缺一全拒/阻挡与中央孔/并发障碍退款/精确耗尽/重复/破块/边界；原五巨构搭建与预约退款回归。client.log真实JEI19.70+AE2JEI1.2.1六类实际传输、空白编码解码数量准确、门整体分层剖视真实widget渲染已目视且正常保存退出0。首轮编码过后夹具无关Jade断言缺库失败，client-first记录保留，移除无关调用重跑通过。非用户全包/第三方权限插件/人工JEI全流程声明。
- build.log完整build/test/check成功退出0；package.json仅SilverKeyholeBlock/StructureSchedulerItem/两语言变化，新增门结构/搭建/JEI类及蓝图，其他条目字节同，无测试入包。SHA256 7d6a1b467cbc32fde4bdf074105e5c67c7fae3c6e9d70f0a9a1da03aedd194a1。用户run/mods/config/存档未改。docs/ishtar-gate-20261206.md。

## 门最内侧方框改空间约束立方（2026-12-06）

- 用户要求最内侧框换空间约束立方。新增docs/designs/gate/v19_inner_space_frame，将v18中央方孔外围完整内层572块时间约束立方换ae2ts:space_constraint_cube；框原范围X-8..8/Y48..64/Z-2..2中已有坐标，不填空洞。时间约束立方降14482，立场外壳16752、磨制时间水晶块2784，总34590及95×95×47/中央13×13净空保持。
- 脚本验证仅指定框体材质替换，时间/空间均按原连接规则贴图，已生成轴测/正面/四材质清单/ID坐标及README并查看轴测。CURRENT指v19试配；仅设计，未改模组生产内容/世界。

## 门深色材质改立场外壳（2026-12-06）

- 用户要求“超时空越是立方换成立场外壳”，按上下文将v17全部16752块ae2ts:spacetime_constraint_cube替换ae2ts:field_shell。新增docs/designs/gate/v18_field_shell，时间约束立方15054/磨制时间水晶块2784及全部坐标保持，总34590，95×95×47及中央13×13净空保持。
- 脚本逐坐标验证仅指定材质替换，使用真实field_shell原贴图生成轴测/正面/材质清单、ID坐标及README，已查看轴测图。CURRENT指向v18试配，旧版保留，仅设计未改模组生产内容或用户世界。

## 门本模组方块材质试配（2026-12-06）

- 用户要求用本模组方块并列清单，经明确回复“整座门换成本模组方块，保留中央空洞”。新增docs/designs/gate/v17_mod_blocks，保持v16全部34590坐标/95×95×47完整尺寸/中央13×13前后贯通净空；ceramic→时间约束立方15054，dark→超时空约束立方16752，silver→磨制的时间水晶块2784，三种已有静态实心建筑方块，不用功能机器充当装饰。
- preview/front使用原生产16×16贴图，时间约束立方按ConstraintCubeConnections的同材质共面邻居及角规则选择原connected贴图，另两类cube_all；脚本验证总数/尺寸/全深度空洞，已查看轴测、正面及材质板。含design.py/blueprint.json注册ID坐标/materials.json/materials.png/README。仅设计试配，未用户确认实现/未游戏内搭建，不改模组源码资源成品或用户世界；CURRENT.md记录最新试配。

## 门最新缩回高度95格（2026-12-06）

- 用户要求等比例缩小至高度95格，当前方案v16_height95：v15三轴/构件厚度/间隙均缩至1/2，恢复v13精确布局，完整宽95×高95×深47格，含上下外伸尖角、不含距地空白，局部Y9..103共95层，34590块。内部32/16/8/4和方孔/八尖环保持。
- docs/designs/gate/v16_height95含脚本/坐标/轴测/标高正面/README，脚本验证v15缩半坐标与本版一致及三轴尺寸，已查看标高正面图。CURRENT.md更新指向v16，旧版本保留；仅设计未写入模组或改世界。

## 门整体两倍设计及高度（2026-12-06）

- 用户要求当前选定结构整体等比例2倍并指出垂直高度。新增docs/designs/gate/v15_double_scale，以v13完整坐标每个方块替换同材质2×2×2组，宽/高/深/厚度/间隙/八组尖角全部同步两倍，内构体保持32/16/8/4及方孔。完整原95×95×47格→190×190×94格；垂直高度190格含上下外伸尖角，不含距地空白；局部Y18..207共190层。34590→276720块。
- design.py内断言三轴尺寸均2倍、体积8倍，完整blueprint.json/README/轴测preview.png/标高front.png齐全，已查看两图。CURRENT.md指向v15，v13/v14保留；仅设计未写入模组或改游戏世界。

## 门当前选定参考恢复v13（2026-12-06）

- 用户在v14之后重新发图并说“还是这张图片吧”，当前后续设计基准恢复v13尖角嵌环：内部32/16/8/4边形及中央方孔、八组开放V形尖角嵌环、厚圆外壳。以本次附件为视觉参考，保存于docs/designs/gate/v13_pointed_arcs/selected-reference-20261206.png，精确坐标参考同目录blueprint.json。
- v14的81/27/9/3仅保留历史方案，不再作为当前选择。本次只确认设计参考，没有授权写入模组或增加功能。

## 门内部构体改为81/27/9/3（2026-12-06）

- 用户要求内部32/16/8/4改正81/27/9/3。新增docs/designs/gate/v14_ternary_polygons，四层由外至内正81边形/正27边形/正9边形/正三角形，顶点朝上；外接圆半径31/25/19/12及层级厚度沿用，中央孔随最内层改三角形，外厚圆壳/八组V形嵌环沿用v13。
- 已生成并查看preview.png轴测/front.png正面，design.py/blueprint.json/README齐全；81边形按正多边形几何后体素化，当前分辨率近圆，不将方块阶梯数当边数。v13保留。仅设计，未写入模组或改游戏世界。

## 门嵌环改为尖状设计（2026-12-06）

- 用户要求将参考门结构嵌入半圆环改为尖状。新增docs/designs/gate/v13_pointed_arcs，八组开放椭圆弧改为两直臂汇合的开放V形，尖角朝内穿隙、两端向外；沿原八方向、径向尖点33/端点47、前后端点±23、细截面及白深灰银灰配色，五层主体生成段保持。
- preview.png轴测及front.png正面、design.py、blueprint.json和README齐全，附件存user-reference.png，已查看轴测图确认折线尖角。v12原图及坐标保留。本次仅设计预览，无模组源码/资源/成品或游戏世界变动，未视作授权实现功能。

## ECO/闪电/本模组混合合成自检（2026-12-06）

- 用户视频10.64秒按0.5秒抽帧：1000桦木订单实际计划1008/约1.26KB、CPU有容量，切换后约8秒ECO提示“该预览已失效”。未取得原包服务端日志或完整视频逐操作复现，不认定唯一根因。另真实菜单复现ECO1000→本模组重新规划999，摘要999而result旧1000；chain-before.log明确失败。
- ExactOrderConfirmationMixin新精确请求取消旧job/清result，并可选调用ECO原重置清旧预览与优化，新摘要同步可转换提交视图；有序/超long沿原账本。自身摘要及待算使用自身界面，ExactConfirmScreenMixin开始包装只发本菜单一次，普通ECO界面/提交和真实失效保护保持。不放宽材料/权限/容量，不改配方CPU执行。
- build/mixed-crafting/checked.log全部15required过且正常退出0：真实ECOPlanningService/TimePlanning两规划×ECO/时轮/时间阵列三CPU六组合，ECO实际工作站1铁→铜、闪电模拟室铜+1高压闪电→金、真实成型核子2金→3钻石，目标9最终铁/闪电100→94、钻石9、中间铜金0、机器库存空和CPU闲置。附属输入交接/输出搬运为测试provider与搬运器，但产物全经真实BE配方能源原tick，不手填；核子原共轭投料回网。ECO三真实BE/真实集群无完整外壳，MBCalculator保护；时轮真实pool+managed节点代理host无完整机器；时间阵列/核子实搭且预加载。
- 同轮真实菜单ECO预览有效/抽走样板旧预览拒绝、本模组999实际扣999/取消返999；原ECO核子立方四项及阵列四项回归。regression.log不加载ECO原规划编辑12required全过退出0。client-verified.log实际共载客户端自身摘要不被残留ECO标记跳屏、实际Start处理器调用菜单一次、普通ECO摘要仍原界面，正常保存退出0/result.txt PASS，截图已查看；响应夹具非全包图形网络端到端。测试版本ECO21.3.1-beta2/AE2LT2.1.4-beta3/Thunderbolt2.0.3/AAE1.6.11/Glodium2.2/LDLib2.2.46.a、AE19.2.17/NF21.1.265/Java21。初AE2LT2.1.3被ECO依赖拒绝，改本地beta3副本无绕过。
- 早期夹具空流体0/重复回调连线/失败残留保护/漏locator崩溃/客户端构造参数均保失败日志不计过；ECO首组合500tick不足改3000后完成，不为超时改生产。缺可选配方/指南资源告警未改第三方。不声称完整用户包、所有版本配方循环或超long实际完成。
- build.log完整build/test/check退出0，package.json仅ExactOrderConfirmationMixin/ExactConfirmScreenMixin两class变，其余2497条目逐字节同，无测试入包；成品SHA256 3c2166440eea5fb5aa39dba75e0e025bde91db8fd112a45177524960307cf32b。用户run/mods/config/存档/视频未改。docs/mixed-crafting-eco-lightning-20261206.md。

## 门结构参考留存（2026-12-06）

- 用户要求“这张图以及结构先记住”。本次附件原图已留存于docs/designs/gate/v12_balanced_arcs/user-reference-20261206.png，作为后续门结构设计的视觉参考；本次仅记忆，不表示授权实现或增加功能。
- 图示“门 / 适中半环12”：悬空厚圆形外壳，内部32/16/8/4边四层同心多边形框，中央方形开口；白色主体、深色嵌槽、银灰边饰。八组细截面开放椭圆半环沿周向布置，弧腹穿隙、两端外伸；标注椭圆半轴14×23格、缩短外伸、减细截面。
- 对应已有设计目录docs/designs/gate/v12_balanced_arcs，保留原preview.png/front.png/design.py/blueprint.json；后续精确方块坐标以该blueprint.json核查，不从单张透视图臆造。原图SHA256：2e65fc90798198e8dbe8f5ebda13262e52058b47bf2e3d1c815b422a39269910。

## 银匙之孔外观写入（2026-12-06）

- 用户批准silver-keyhole/v1并说明功能后续指定。新增ae2ts:silver_keyhole普通水平朝向装饰方块/BlockItem，放置正面朝玩家，创造栏加入一次，金属声/硬度3抗爆6、镐采集自身掉落，中英名称齐全。三张16×16贴图逐字节复用确认稿，模型/四向blockstate/物品/particle齐全，无BE/AE节点/GUI/配方或新增功能。
- build/silver-keyhole/build.log完整build/test/check成功退出0。静态核验JSON/四朝向/注册及创造栏仅一次/原稿纹理字节相同；未启动客户端，不声称游戏内目视。package.json仅新增两类及资源、注册主类及内部类编译元数据/语言新增键/镐标签变化，其余成品条目字节同，无测试入包。SHA256 ed97eabcf45b43209ebbdb0b23fb51b57f66a8e4f5d81c10929bba237de64bea。用户run/mods/config/存档未改。

## 空间/时间阵列成型10格禁刷（2026-12-06）

- 用户要求解决两阵列周围刷怪。沿既有弱引用控制器索引扩展MegastructureSpawnProtection，成型空间阵列/时间阵列整个结构外包框（含内部）向六侧各扩10格保护；空间核查外壳/内部模块/区块已加载，时间核查外壳及上部核心。拆除/未成型不保护，不扫世界或强加载，不改投料/CPU。
- 沿原NeoForge两类生成检查事件，仅MONSTER；保动物及命令/刷怪蛋/转换/繁殖豁免，不删除已有怪。第三方直接addFreshEntity绕过事件不保证覆盖。
- build/array-spawn/server.log全部4required断言通过：真实搭建两阵列、内部/六侧10格禁止11格放行、缺模块/移除控制器恢复，以及原天眼/解离立方与事件过滤回归。非完整包客户端或自然刷新概率长测；测试服停Saving worlds未确认正常退出0，明确仅测试断言已过。
- build.log完整build/test/check成功且退出0；package.json仅三生产class变化，其余条目逐字节同，无测试入包。SHA256 6c3dc7fce1e7c766ace7150c4caee5ade3644b1fc5d953042cdd8b4b6c8017cd。用户run/mods/config/存档未改。docs/array-spawn-protection-20261206.md。

## 五级机器投料/配方/加工自检（2026-12-06）

- 用户要求注入器/镌刻机/装配/核子/立方全链自检优化。审计共用TierRecipeCatalog/TierLocalWork/TierNetworkWork及实际BE路径，发现allocate顺序贪心：条件[A或B]+[仅A]，库存A+B却失败。保贪心快速路径，失败时先单项库存足够检查（不足直接拒绝），再残余网络分配可重定向已占替代材料；long容量、无逐物品循环、仅返回模拟KeyCounter，实际扣料仍原事务。费用/容量/配方产量/CPU和配置开关不改。
- build/five-machine-audit/checked.log最终26required全过正常退出0：新增324组小库存可行性/守恒穷举、三本地真实BE重叠配方无电不扣料/付电后准确完成/读档无重复、核子立方tier4/5实际订单接收持久化；实际三级原生目录配方提前1刻不产/进度重载最终刻产量材料准确/现行容量。原TierMachine/TierEnergy/TierFeeding/FactoryOrder/HollowOrder/Euler/瞬发单反应物循环等23项通过：70独立配方、Long.MAX/溢出、堵塞限收/读档、时间费用/能源、真实CPU倍数单、拆除销毁、暂停。非所有附属共载/全部真实配方逐条/动态自定义Ingredient或图形客户端声明，未新增全第三方CPU复跑。
- 初28项有三项旧断言失败：TimeEngraverSixInput仍65536槽及旧shift容量、TimeInjectorCircuit仍每批16的旧规则；未改生产迎合。隔离配置移除两旧类，新增现行三级原生行为测试，旧失败记录verified.log保留。初AssemblyTimeProcessor独立漏AssemblyBoards依赖编译失败后从本配置移除，未算通过。final.log26过后增加单项缺料快速拒绝，checked.log再26过。五机专项目录无用户run/mods/config/世界变动。
- build.log完整build/test/check过。package.json仅TierRecipeCatalog及Entry/Snapshot三class变化，新增FlowEdge内部类，其余成品条目字节同，无测试入包。SHA25659c7cb497188154b7bb42461b0394f84cfb5f5ae5da79f97c51012cf58a1da65。docs/five-machine-work-audit-20261206.md。

## 天眼与解离立方成型10格禁刷（2026-12-06）

- 用户要求成型后结构周围10格含内部不刷新怪物。在两既有按世界弱引用控制器索引增加范围查询，仅范围命中时检查真实formed；天眼63×47×63（相对核心-31..31/-13..33）、立方49³随朝向外包框六方向各扩10。无世界扫描、强加载、额外费用或联网要求。核心卸载/拆除沿原索引移除，未成型不保护。
- 新MegastructureSpawnProtection接NeoForge SpawnPlacementCheck与PositionCheck，MONSTER类别且受保护置FAIL，覆盖自然/刷怪笼/巡逻/增援等走原事件的刷新。不删除已有怪，不拦普通动物/命令/刷怪蛋/转换/繁殖；第三方直接addFreshEntity绕过生成检查不保证覆盖。范围是结构外包框扩10，不是逐方块球面距离。
- build/spawn-protection/server.log两required全部通过，含真实10573格天眼及4080格立方四朝向、内部/六方向10格命中11格放行、事件总线实际两类事件×自然/刷怪笼/巡逻/增援拒绝、动物/手动豁免、破结构/移除核心恢复。测试手动注册天眼既有索引以免首tick加载时机干扰；不是自然刷怪概率长测或完整包客户端验证。测试完成后日志停Saving worlds尚未确认进程正常退出，不将其计为完整退出0；测试断言已明确全部通过。
- build.log完整build/test/check过且退出0。package.json仅两Invalidation类变化、新保护类，其余条目字节同，无测试入包。SHA256c67ad425a55eb34604f102e0ae65b1946b5ab3bd3f522ea9d102db4d3c96a0b8。用户run/mods/config/存档未改。docs/megastructure-spawn-protection-20261206.md。

## 核子/解离立方入口名称与EAEP天枢上传（2026-12-06）

- 用户要求供应器改名适配EAEP与天枢上传。实际javap核EAEP ProviderUploadUtil.listAvailableProvidersFromGrid和天枢discoverUploadTargets均过滤isVisibleInTerminal并读getTerminalGroup；两BE原成型时主动false，故仅文本改名不足。移除成型隐藏，仅保原PATTERN_ACCESS_TERMINAL设置。ConjugateLogic终端组优先玩家自定义名称，否则成型核子/立方以所属控制器原生完整翻译名+核心图标，未成型回原生邻接分组。普通36/扩展72同组，不改ID、槽位、结构/投料CPU或第三方代码。
- build/provider-upload/final.log实际EAEP1.6.4/EAE2.2.29/AE2LT2.1.3/Thunderbolt2.0.3/Glodium2.2、AE19.2.17/NF21.1.265/Java21，两个required通过并正常退出0：真实成型核子/4080立方双普通扩展入口，两原生发现列表均含两入口，名称等于核心名称；真实天枢终端菜单uploadToProvider消耗原编码槽并写普通入口，EAEP真实named upload按组名写普通或扩展真实槽且原编码槽空；自定义名称优先、手动隐藏保持。天枢测试直接调用真实私有写入方法并独立验discovery，非图形按钮端到端/JEI自动类别选名或所有新版本声明。首夹具原默认单入口东侧null补明确两入口；自定义setName参数编译修正后重过，失败轮不计。
- regression.log独立原Factory/Hollow14required全过并退出0，更新旧期望隐藏的两断言为可上传，其他加工/搭建/拆除边界原测试保持。build.log完整build/test/check过；package.json仅两BE/Logic及内部类8class变，其他条目字节同，无测试入包。SHA25657494ae7215958b2108fb4153dd88ce19fad82b736cc157032846a664a0918d7。用户run/mods/config/存档未改，测试build独立目录。docs/provider-upload-names-20261206.md。

## 游戏内原生配置入口（2026-12-06）

- 用户截图模组配置按钮灰色。原只注册ConfigSpec未注册IConfigScreenFactory。ClientModEvents.onClientSetup注册NeoForge原生ConfigurationScreen factory；ServerConfig开关补translation中英名称与tooltip，不改变服务端权限或配方逻辑。
- build/config-screen/client.log独立实际客户端通过容器扩展注册、factory创建原生屏幕、初始化渲染及正常退出0，result.txt PASS；config.png已目视Common/Server入口。测试从主菜单打开故SERVER未加载、Server按钮灰色为原生行为；须进入单人世界后查看该世界服务端配置，远程服务端仍由服主管理。本轮未实际世界内切换保存或远程同步目视，不声称覆盖。
- build.log完整build/test/check过。package.json仅两语言/ClientModEvents/ServerConfig4条目变化，其他成品字节同，无测试入包。SHA256735716fd0cab42f396dd9ed5b5f680639a57b5bca6f22e5de8ea51a4144f49e3。用户run/mods/config/世界未改。

## 时间组件替代服务端开关（2026-12-06）

- 用户要求服务端配置控制替代。新ServerConfig以ModConfig.Type.SERVER注册ae2ts-server.toml，allowTimeComponentSubstitution默认true、worldRestart。false时TimeComponentRecipes.expand保原数据不生成替代/升级别名，TimeCraftingEmbedding.target拒时间嵌入；replacement映射保持无条件以保旧盘/CPU来源和拆解返还。便携仍排除。
- NeoForge21.1.265实际ServerLifecycleHooks在首次配方加载后才loadConfigs SERVER，故记录配方加载时开关并于ServerStarting发现不一致时同步reloadResources等待完成再允许玩家加入；不一致才重载，避免切换单人存档时沿用上一世界初始配方。SERVER值原生同步客户端，文件默认config/ae2ts-server.toml、存档serverconfig可覆盖。要求修改后重启世界/服务器，不承诺在线文件热切配方。
- build/component-config/enabled.log实际SERVER=true独立GameTest过20条原生物品/流体磁盘配方（含便携拒绝）、CPU嵌入目标、时间来源返还；disabled-final.log实际文件false启动重载后同20条原材料保持/时间拒绝、升级别名移除、CPU嵌入拒绝和旧盘返时间通过。各1required全过正常退出0；早期测试包名Item被通配导入遮蔽编译失败已修。非全部可选模组/实际图形客户端同步目视或多个单人世界连续切换实测，不扩大声明。
- docs/time-component-server-config.md有使用说明。用户run/mods/config/存档未改，测试仅build独立目录。package.json仅主类及内部类/两适配辅助4class变化、ServerConfig新增，无测试入包，其他条目字节同。SHA256 c0a90618960e634118e66afb33dd5f05d04053b5b4e3fae6a3bd50c8b9daf587。

## 先修改分支数量再修改样板失效（2026-12-05）

- 用户视频仅末30秒抽帧核实，保存样板后退出确认菜单并提示 Edited branch pattern is offline or changed。数量约束按完整旧样板AEItemKey记录，Session.edit实际重新编码后未更新约束，导致重算找不到旧样板。
- ExactOrderConfirmation新增替换通知，实际写槽成功后迁移约束到新样板；Branch包另存选中产物key，按旧实际总产量/新每批产量向上取整，保持最终目标订单。新样板不再产原选中物品或样板被抽出则清旧约束；真实槽/会话/权限/旧栈复核保持，不改样板比例/CPU。多副产物用用户选中产物而非固定主产物。
- build/graph-edit-sequence/server.log独立12required全过并退出0：真实菜单目标10，第一次实际红石2→铁3编辑重算4批；分支锁7批21产；再次实际改钻石2→铁6后重算4批24产，缺8钻石/结余14，菜单保持有效。原分页/重放/编辑/原生编码/真实CPU分支余料及时间规划回归。未客户端视频逐操作重演或全包共载，副产物选择/产物改名/抽取清约束本轮代码处理未单独端到端验证，不声称全覆盖。
- build.log完整build/test/check通过。基线为用户当前build/libs/ae2ts-beta-0.9.jar（此前SNAPSHOT已不在），package.json仅接口/Session及外类/网络与两Mixin6class变化，其余逐字节同，无测试入包。新成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ec54fe19b024463fa61c9379e678f1d2c6a6d0bf903ab1c9fb4876e627bac6e1。用户run/mods/config/世界与视频未改。

## 其他模组CPU投料复核与AAE分配修复（2026-12-05）

- 用户要求再次自检优化，改用其他模组CPU。AddonFeedingGameTests真实构建核子/维度4080格结构+共轭供应器，原64铁→4金配方编码192→12倍数样板，每单两次384→24；分别原生普通/ExactCpuJob精确订单，再下单192→12于投料前取消、真实退料，核余额6016/产24及机器CPU闲置。三种实际第三方CPU类，不用AE原生CPU替代。
- AAE1.6.11发现确切生产缺陷：ExactCpuJob对AdvCraftingCPU界面剩余容量selector直接logic.trySubmitJob，不经集群分配真实子CPU，返回成功但activeCpus无任务。现按类型读取原cluster走原submitJob，由原集群创建/登记子CPU与预留bytes，既有ExactCpuAdmission只在真实成功后附账本。AAE普通路径不改，ECO/时轮路径保持。
- build/addon-feeding/quantum-fixed.log修前普通两项成功、精确两项提交后children为空失败。quantum-verified.log修后4required全过并退出0；wheel-verified.log实际AE2LT2.1.3+Thunderbolt2.0.3四required全过；eco-checked.log真实附件ECO21.3.1-beta2四required全过。合计12项含每项完成/后续提交/取消前扣192/取消后精确返192且不额外产出。NF21.1.265/AE19.2.17/Java21，AAE含Glodium2.2/LDLib2.2.46.a。非超long实际完成、巨型包、第三方全部版本/所有并行模式/图形客户端声明。本次未测已派材料后的CPU取消/全断网重载边界，沿原机器持料继续加工语义。
- 夹具限制：量子实际单块BE+原生cluster初始化/注册，首轮未初始化导致cluster=null；ECO实际三BE/真实集群与子CPU但未建完整外壳，需MBCalculator测试保护跨等待持续保留，初只保护首提交和后续提交会等待期间拆集群CPU_OFFLINE，失败不作成功；时轮真实pool+managed节点服务、代理host，不声称实际完整时轮机器搭建。三者都真实派发给成型本模组机器并经原网络产物流回，没有手填完成产物或账本。
- build.log完整build/test/check过；package.json成品仅ExactCpuJob.class变化，其余条目逐字节相同，无测试入包。SHA25689e044e361f60be62066beb707bda887d7c2452a4c7672eee6afd75113521c5a。保前轮投料校验/调度器/ECO置顶等，用户run/mods/config/世界未改。docs/addon-cpu-feeding-20261205.md。

## 核子与维度立方投料自检优化（2026-12-05）

- 用户要求对两机投料自行检测优化。共用 TierNetworkWork 旧实现只按产物一份或最大批量匹配，未核对样板声明输入比例，可接受错比例输入/只收实际整份导致 CPU 等待错量，也拒绝其他正确整数倍。现核对样板声明主输入、全部输出比例、实际交接必须完整整数批、无额外料；拒绝前不清调用方计数。优先精确原生输出量，再考虑倍数等价，保70条同源比例独立任务。支持任意正确整数倍，执行仍按原容量/每批FE/按份时间，不改 CPU 生命周期/撤单已派材料语义或拆机销毁规则。
- TierRecipeCatalog.available 先以真实库存饱和上界收窄二分，避免每次从Long.MAX试算；原allocate共享替代扣减与乘法溢出检查保持，饱和仅用于保守上界，无权威物料截断。未跑完整整合包毫秒性能基准，非全调度吞吐承诺。
- build/feeding-audit/verified.log 最终23 required全通过并正常退出0：新错比例/半份/夹杂拒绝且材料保留、3倍样板两份实际12料→18产、输出限收2/堵塞/读档/闲置无重复、共享替代/Long.MAX上界；核子和维度真实成型+共轭供应器+原生CPU 192铁→12金订单完成/剩6208/CPU闲置；原70配方独立/Long.MAX接单溢出保存/缺时间/每批能源/拆除清空/真实单份订单及瞬发单反应物循环、暂停读档等回归。NF21.1.265 AE19.2.17 Java21独立环境，无ECO/AAE/第三方CPU全覆盖或图形客户端目视。本轮未单独新增取消订单实测，不声称该覆盖。
- 初测试配置漏Euler夹具编译失败，补后21项有cube单反应物未成型失败；23项轮两倍数CPU和专项过仍瞬发单项失败。隔离旧空间后曾暴露夹具手动create节点撞AE原生初始化而崩溃。最终夹具清内部/加载区块、空中互不重叠位置并移除手动create，按原生生命周期23项全过；失败轮不计成功证据，未为夹具扩大生产成型权限。
- build.log完整build/test/check过。package.json仅TierNetworkWork和TierRecipeCatalog及内部类4class变化，其余成品逐字节相同，无测试入包。SHA256 07487e76bc49e11929b5705edafffdde2bbc16499fc4f18bd47f1a41aaa3fb36。保前轮调度器/ECO置顶及其他修改，用户run/mods/config/世界未改。docs/megastructure-feeding-audit-20261205.md。

## 调度器普通右键与 ECO beta2 合成置顶（2026-12-05）

- 用户确认视频问题为时间立方访问端口无法用调度器搭建。原 AccessPortBlock 普通持物右键始终消费，StructureSchedulerItem 又限定潜行。现持调度器时跳过端口默认交互，时间/空间两类端口普通右键及潜行均沿原建造路径；其他物品开菜单和其他核心潜行规则保持。保原范围/区块/权限/材料预约与退款检查，不强加载或覆盖障碍。中英 JEI 提示同步。
- ECO 附件 21.3.1-beta2 新增按网络 ECONetworkPinnedJobs，本模组 HEAD 重建 Repo 导致原方法内 ECO 包装不执行。TerminalPins 可选反射读取当前真实菜单 ECONetworkIdHost 与 getPinInfo，按 ECO 原排序优先网络记录、回退全局记录，无记录安全回退 MAX；TerminalGroups 保原实际 entry/serial/折叠与分区。无 ECO 或旧版无 API 仍用原生记录，不改 CPU/下单/通知包。
- build/eco-pin-beta2/client.log 真实附件 ECO beta2+AAE1.6.11/Glodium2.2/LDLib2.2.46.a、AE19.2.17/NF21.1.265/Java21 客户端通过并正常保存退出：真实联网菜单同步网络 ID、ECO 网络独有 pin 显示/其他网络隔离/完成保留/全局并存/清除，以及原终端分组、Shift稳定、搜索、真实指定变体抽取回归。测试经真实 ECO bindJobNetwork/handleJobStatus API 注入状态，非完整实际 ECO CPU 下单通知端到端；未用户整包逐操作或全版本声明。
- server.log 两项 required 全过并退出0：实际五种结构网络材料搭建；时间/空间改用玩家 gameMode 普通右键，缺一材料全程不放方块、补齐后完整结构且精确耗尽，另网络预约/中途失败退款/离线/范围/副手等原回归。无 ECO 的独立服务器亦正常启动。所有区块预加载夹具，不证明未加载区域可搭建；仍需足够空间/材料/信号。视频未给键盘状态，不能断言其唯一失败原因就是未潜行。
- build.log 完整 build/test/check 通过，package.json 仅两搭建类、TerminalGroups及内部类、两语言变化，新增 TerminalPins/内部记录；其余成品逐字节相同，无测试入包。SHA256 2c7dd8519351f9b57df1648e4169d07a32c1c16630cc43cdb426679bb87be640。用户 run/mods/config/世界与原附件未改，独立 build 测试目录。

## 关联合成线数量编辑与分支锁定（2026-12-05）

- 用户确认只改分支数量，目标订单不变，额外产物保留。CycleGraph线上保原每批比例并加本次总投入→总产出，点线标签开数量框，Enter/重新规划提交，Esc取消。非整批向上取整。服务器校验当前菜单/权限/时间计划/已规划完整样板key及真实输出，按输出量算执行次数，5刻节流。不会写样板或改变配方比例。
- PlanCycleGraph加完整样板身份，图自身127版本前缀兼容旧图读取；ExactOrderConfirmation保存本菜单分支执行数并重算，TimePlanning拷贝约束到快照worker。ExactPlanner显式受约束配方执行，其产物供后续原目标共享物料，原目标不额外读库存；指定配方不再被默认求解额外调用，少产会报告缺料。多约束按依赖顺序先上游；互相依赖约束暂拒绝并提示，非任意循环多锁定全支持。执行保有序witness直到所有额外工作结束，额外产物回网。旧约束样板离线/被改可能规划报错需重新打开；未声称任意循环/所有第三方配方全覆盖。
- graph-amount/server-verified.log全部12required通过：90目标→指定20次1→9产180，上游20次/40金/90结余，减5次缺45；真实菜单10目标修改7批后14材料11结余；真实AE CPU7次真实provider回调付14金回21铁并结束。原样板保存/重算/重放及规划回归。client-final.log真实基础客户端图标签/点击数量框/Esc仅关编辑/保菜单返回过，截图已目视。客户端为图响应夹具，服务端菜单/CPU另测；非用户整合包完整端到端。截图后仅补浮框z层与服务端5刻请求节流，build.log完整build/test过。无用户run/mods/config/世界改动。
- package.json仅图/规划/菜单/包相关类变，无测试入包，前轮配方/指南/化学品修复保持。SHA256 c9b8950c14ae61c1492c69114f52bb4b5aa935004d20b9d72750d12047130a42。

## 朋友整合包化学品流体下单（2026-12-05）

- 用户提供约953MB zip，全10879目录项列清单并只提logs/config/kubejs等排查；原日志停加载阶段无实际失败堆栈。相关差异Data3.4.5-SNAPSHOT+20261124-122301-77be116、AE19.2.20、JEI19.64.0.455、EAEP1.6.4.2、AppliedEnhancements1.1.8，原包AE2TS beta0.6。独立build用上述相关版本（AE2LT2.1.4-beta3/EAE2.2.43/Appmek1.6.3等）真实客户端复现0.01B非10mB。Data整数数量初始化抢先amountInitialized=true，未设置真实NumberEntryType；确认HEAD无条件取消。不能把此归因全为本模组单独错误，但本模组缺共载兼容。
- CraftAmountOrderScreenMixin改优先1100，updateBeforeRender包装前先按真实key初始化并设Data stock单位解析，尾按实际long有效性按钮；confirm包装入口按真实底层量直接原menu.confirm（int范围），大long交Data原入口，物品仍保原OrderAmountNetwork。无数据能源时不硬依赖；旧Data无stockAPI跳过。未改求解/CPU/物料。
- amount-before.log确实失败；amount-fixed3已化学品/水窗口过；amount-verified.log最终实际0.01B→10mB、服务端确认amount10两类均过且正常保存退出。encoding-final.log真实有线/无线普通/最大三轮JEI填入/空白支付编码/解码红石→10mB准确并正常退出；初空编码因Data默认NETWORK_STORAGE而测试仅放本地空白，补测试网络空白后过，不能宣称编码冲突修好。原包同配置确为网络取空白，可提示网络库存；尚未复现原视频所有编码故障。测试首次JEI19.70与Data不兼容、旧EAEP要求新JEI/测试重复库存/变量重名等失败明确不计成功。
- 未加载整包全部模组/脚本/用户世界端到端或实际化学机器最终产出；独立相关版本定位及数量菜单验证。用户zip/实例/run/mods/config/世界未改。build.log完整build/test通过，package.json仅CraftAmountOrderScreenMixin.class变化，无测试入包。SHA256 5da1677fc022c570f79187110c8352d779f2f58ab6c288c662dae3a4ac4e0128。

## 数据能源与万象构序母岩接口生产（2026-12-05）

- 用户要求适配。纠正先前将万象构序误认AE2OmniCells，下载实际omnisequence-transfinite21.3.0.7 modId=molecularmanipulator，四档星髓母岩→star_marrow_crystal。Data3.4.4四档budding_data_crystal_1..4→data_dust（真实成熟晶簇loot产物），失活0不映射。仅新增两可选数据映射和time_interfaces指南；沿原接口档位/费用/无限/拒收路径，无生产Java改动。
- mother-data-omni/server-verified.log真实Data3.4.4+万象21.3.0.7+AE19.2.19+EAE2.2.43+AppliedEnhancements1.1.6及前置共载全部22required通过并退出0。覆盖真实注册映射、三档片状接口产量/精确费用/缺1mB不生产、母岩保持、缓冲NBT、无限模式接收上限、拒收、原附着生产回归。首轮测试缺GameTestPlayers编译失败修后重跑。未用户全包或图形客户端目视，不声称所有版本/额外失活母岩产出。
- build.log完整build/test过；package.json两json新增及一指南变，所有class/其他资源同无测试入包。SHA256 41f24b426036db5f33920a1f39d9cad3ed32d9c258c84c35e4c382d746efd62c。用户run/mods/世界/config未改，独立build测试目录存前置。

## 化学品订单完成播报与监控单位（2026-12-05）

- 用户下单.mp4逐0.5秒抽帧：请求100B红石化学品，完成toast显示.001；截图active5760/pending778240直接底层量。精确CPU用1壳订单维持原生生命周期但notifyJobOwner未用真实账本；ExactStatusTable也直接ExactCount.display绕过key原生格式。
- ExactCpuAdmission提供当前同步提交计划供开始通知取实际量；ExactCpuExecutionMixin包装原notifyJobOwner中Packet构造，保原UUID/玩家/时机，仅覆盖真实账本数量，finishJob作用域保结束前账本供flush清除后通知使用。ExactStatusEntry.format在long内用key.formatAmount，SLOT/FULL分开；超long以精确表达式/单位倍率显示不修改账本。通知仍受AE原生long包限制，超long投影Long.MAX，不声称无限量toast完整精确；未改执行/物料调度。
- order-status/server-verified.log实际Appmek1.6.3+AE19.2.19真实化学品20mB订单通过，抓真实开始包requested20/remaining20、完成包requested20/remaining0，守恒完成与5760/778240原生单位对照通过。首轮测试通过但Gradle缓存存储报错不计完整成功，禁配置缓存重跑实际1required通过并退出0。非完整包、视频100B逐操作或其他可选CPU通知实现全覆盖，未客户端目视toast。
- build.log完整build/test过，package.json仅通知/显示相关4类变化，资源其余class同无测试入包，保前轮指南/LongMax配方及JEI。SHA256 9e6119d2ee4cded9315729e95a58fc77f0b58e73564e214cf287912992ea54f7。用户run/mods/config/世界未改。

## 粒子指南与Long Max原料配方（2026-12-05）

- α正粒子与现有β负粒子item_ids同绑cosmic_eye指南；用户称β正粒子，未擅改物品名。assembly_time_processor原料1时间晶块改1注入时间晶块，原9产物/80刻/10240FE/256000mB不变。新增assembly Long Max时间组件：16时间256M+16AE256K组件+256空间128³组件+64熵→1，1200刻/167772160FE/65536000mB；time_storage指南同步。
- progression-update/build.log完整build过；server-verified.log隔离两项required测试过：真实加载四材料/数量/费用、新原料真实加工/时间不足不扣料/满输出保护/NBT进度等。隔离初配置无测试/辅助类编译错误修后实际2项过；首轮附带旧AssemblyBoards测试i04能耗断言失败（与本次未改配方），本次两测试通过，未掩称全套通过。未图形客户端指南/JEI目视、LongMax完整机器订单专项。package.json仅3资源变1配方增，全部class同无测试入包。SHA256 0d33fdebee0b71d4a08e2177b4d94147bcd011ff701cc28b18c975c12114bc77。用户run/mods/世界/config未改。

## 关联合成 JEI 联动（2026-12-05）

- 安装AE2JEI时右侧原生列表、图内来源/去向配方浏览与单一跟随样板编辑器共存，配方/用途键优先图内；选择样板后合成三类/处理筛选互斥，+沿原会话真实槽写回及自动重算。PlanningPatternEdit补切石按目标产物及锻造真实服务端编码，保旧栈/会话/网络校验。未选择样板允许全类浏览但不能+，超9入3出或转换失败提示拒绝。
- graph-jei/server.log全部10服务端测试过，新增切石/锻造真实产物和原生拒包装材料，原真实编辑/重放/重算九项回归；client-release.log真实JEI19.70 AE2JEI1.2.1列表可见含物品、来源/用途/处理筛选、转换器+填入、菜单保持及正常退出过，uses截图已目视共存。客户端响应夹具未提交真实服务端，不声称全包端到端/全部类别/人工快捷键全测；早期零尺寸与漏绘制事件失败修后重跑。build.log完整build/test过，package.json无测试入包。SHA256 21ca6a26e402563246d96016b89d1b98e7591d4124bd05adef4284acfbcb6b05。详docs/graph-jei-integration-20261205.md。用户run/mods/世界/config未改。

## 关联合成样板打开查询优化（2026-12-05）

- 用户反馈右键修改样板资料出现慢。PlanningPatterns原每次全网顺序扫描且首次发送空view等菜单tick。现按CraftingService真实产物索引优先对应供应器（原PatternProviderLogicHost和直接PatternContainer），其余完整分批扫描保留；请求处理即推进一次2ms/256步预算再发首包。会话内按完整AEItemKey缓存重复样板关系解析，真实修改/抽取仍复核当前槽，未扩大计时预算/权限或做异步世界访问。
- pattern-open-speed/server.log独立9项全过，新增真实请求首次view含可编辑样板断言，原分页/真实编辑/重放拒绝/重算/抽取/普通计划排除回归。非巨型整合包毫秒基准或图形客户端目视；位置缩放/UI未改。build.log完整build/test过，package.json仅PlanningPatternNetwork/PlanningPatterns与Session三class变，其余字节同，无测试入包。SHA256 4381a8c2f6c0c4eed5db4e64bdc7e46269c84cfa06345dd87baec930fef3a37b。用户run/mods/世界/config未改，MEK原反馈仍未复现/未宣称修复。

## 七模组加工时间收集补齐（2026-12-05）

- 用户要求检查 EAE/AAE/水晶科技/闪电科技/数据能源/ECO/附件AE2MM1.1。保EAE RecipeExecutor/扩展压印及AAE反应仓已有路径；CS补磨石/熵变/晶体生长；LT补模拟/装配/工厂/催化及网络继承/特斯拉/电离/矿厂/穹顶；Data补重组及异步继承/集成充能/提取/拟态；ECO补独立及大型付款后分批；MM补21目标类22加工路径，详docs/addon-work-time-audit-20261205.md。每基础刻500mB，比例分段/完成归零不漏算，保CPU/分子装配排除和瞬时服务不虚构时长，不改原配方调度。
- work-audit/server-release.log真实EAE2.2.29/AAE1.6.11/CS1.2.1/LT2.1.4-beta3/Data3.4.4/ECO21.3.0/MM1.1独立服最终7项过：全注册BE和全部MM目标类变换、真实MM酿造400基础刻及无电堵塞闲置、真实CS研磨、Data40刻木棍→钻石20000mB、AAE/ECO实际进度与LT锁定记录分段、原WorkTime四项回归。早期Data完成归零漏500实测修复，夹具配置/字段/重载问题不作通过证据。测试AE19.2.19满足外部最低版本，生产默认19.2.17。外部CS自带旧Data配方解析报错有记录，未改第三方资源。未逐台跑所有工业魔法联动配方/完整整合包/ECO大型真实分批，不声称全版本覆盖。
- work-audit/build-final.log完整build/test过，package.json仅新增37Mixin及辅助类、既有CS采集类/注册变化，其他字节同，无测试入包。SHA256 36295ce5764fe147e4ad7b7a4fc3578778fb27e5142a2f00e5fdf288001fc095。用户run/mods/世界/config/启动器未改。

## AE2CT合成树时间规划空数据崩溃（2026-12-05）

- 用户本机run/crash-reports/crash-2026-12-04_23.49.59-client.txt Rendering screen明确CraftingTreeWidget.draw:63 data=null。ExactPlanSummary生成与自定义编解码绕过AE2CT原生树初始化/尾部序列化。新增可选CraftingTreeCompat桥从实际图数据补RecipeHelper，服务端构建/客户端解码均补，普通摘要安装AE2CT恢复原生write/read尾部。循环/截断/替代材料/超long及溢出计划第三方入口转有界关系图，保菜单和订单，不改CPU/计划求解。
- ae2ct-compat/client-verified.log真实AE2CT1.21.1-1.1.1基础客户端通过精确摘要编解码/表达式2*5=10钻石20铁锭/普通原生摘要树数据编解码/实际第三方树渲染/循环路由与菜单保持，原生截图已目视。测试夹具非用户全整合包真实下单。首次配置错/未实际加载AE2CT不算证据，真实首轮主动关闭菜单测试失败修夹具再过。
- ae2ct-compat/build-final.log完整build过，package.json核相关类/注册变化，无测试入包。SHA256 070eb5f7dfcee3089596a4d75bbd88a95984a580f7dcf9f81ddb7562d01175a2。docs/ae2ct-compat-20261205.md。用户run世界/config/mods未改。视频等待阶段目录扫描性能未改，不声称已解决。

## 原生样板区跟随物品移动缩放（2026-12-04）

- 用户要求样板区左边缘中点与所点物品图标中心同水平并随画布移动缩放。编辑器改以AEKey绑定图节点，每帧用节点坐标/平移/zoom计算位置，原生66高面板中心对图标中心；右侧间隔65世界图单位。不再屏幕坐标固定/边缘夹位，超屏按图画布裁剪，节点换序/重算按key查找，消失时隐藏。渲染、幽灵格/按钮/搜索点击均同变换及逆变换；普通滚轮包括面板上缩放整图，临时物品选择列表内仍翻页。
- pattern-anchor/client.log真实基础客户端通过左中点对齐、拖动20/10同位移、滚轮同比1/1.12缩放及缩小后格子点击，原菜单保持；graph-crafting-editor.png已目视节点图标中心与样板中线。客户端响应夹具，服务端写槽/重算未改，沿用此前9项测试，不声称整合包端到端。
- pattern-anchor/build-final.log完整build通过，package.json仅GraphPatternEditor/CycleGraphScreen两类变化，其余资源类同，无测试入包。SHA256 07e9d1bcc9731497e5a97792ef0ed4eea3c86a9bf3241f30462f2314e3cde10d。用户世界/config/run/mods未改。

## 关联合成改用AE原生浮动样板区（2026-12-04）

- 用户明确删除独立整侧栏，沿用原生AE样板区并放节点右边红框附近。GraphPatternEditor直接引用AE pattern_modes.png原生工作台/加工124×66背景及Icon清空/替代/编码图标，不复制纹理；CycleGraphScreen不再为侧栏收窄画布，按节点右侧定位并约束窗口内。默认只显原生格与按钮，点材料格才展开搜索/数量临时选择，原保存/真实写槽/重算路径保持。
- native-pattern-ui/build.log完整build通过，client.log真实基础客户端通过右键打开/不占侧栏/位置边界/滚轮消费/工作台与加工显示/原菜单保持，graph-crafting-editor.png已目视原生九宫格与按钮在节点右侧。仍用响应夹具验界面，不声称全整合包端到端。本轮服务端逻辑无变，沿用上一轮9项验证。
- native-pattern-ui/package.json成品相对上一包仅GraphPatternEditor、CycleGraphScreen两类变化，无资源变化/测试入包；SHA256 e71cac535633b04513c36ba2855c000b6395ba4b46d37c082bd9122098935e0d。用户世界/config/run/mods未改。

## 关联合成右键紧凑样板编辑（2026-12-04）

- 时间规划图物品右键“修改样板”打开右侧小栏，保留左图；相关生产/使用样板分页，九宫格工作台自动真实产物/替代开关，加工9输入3输出可改数量/物品搜索/幽灵格右键清空，Esc/×关闭。保存修改实际在线提供者原槽，服务端校验原栈/会话/网络/菜单，沿用5刻自动重算原订单与刷新图，未保存不落盘。其他格式/超布局容量明确转终端，不转换。
- graph-pattern-edit/server-final.log真实9测试过，含真实阵列/供应器样板金锭→铁锭改2红石→3铁锭，原10订单自动4批/8红石，图替换材料；工作台裁剪白桦半砖6/忽略伪造输出/无效拒绝，旧请求及抽取回归。client-final.log实际客户端侧栏/右键/图与菜单保持通过并目视布局；客户端响应为夹具，真实修改重算服务端覆盖，非整合包端到端。
- 最终client-crafting.log客户端通过，工作台九宫格/6半砖/替代开关截图已目视，布局响应夹具不作完整端到端证据。
- graph-pattern-edit/build-final.log完整build通过，package.json成品仅相关编辑类变化/新增，无资源变化或测试入包。SHA256 2cfe9c008c2f695bbd6dd67dd2c10e8f71011d189c32f38df7e8c1a03e33b8ab。详见docs/graph-pattern-edit-20261204.md。用户世界/config/run/mods未改。

## 22:39崩溃审计与无线中键空键修复（2026-12-04）

- 用户错误报告zip要求检查整个日志有关则修。全7附件只读检查，crash122338bytes/debug60741行/latest15181行及JSON/PCL/bat/末输出，脚本未执行。致命22:39:18主世界刷怪LegacyRandomSource并发，实际Java21.0.8 BellSoft/NF21.1.268/AE19.2.20/AE2LT2.1.4-beta3；转储只有Server thread无另一线程，不能确认本模组根因。CollapseRules.in同步包装世界tick/ThreadLocal无开线程或random，感染僵尸原Zombie/刷怪表不能凭刷出归因。未扩大Java25保护/压制并发检测，不宣称最终随机崩溃修好。
- 明确本模组异常：WTLib19.5.1中键空槽insert(null,0)进入CollapseEnergyStorage.blocked:14空指针。45请求任务/网络双记共90栈（debug/latest不重计）。NetworkRequestStorageMixin存取边界空键/非正量return0，CollapseEnergyStorage独立blocked空键false，其他有效路径保留。
- crash-20261204-223959/fix.log真实NetworkStorage挂见证库存专项过，null×两Actionable×0/-1/1/64及有效键非正量不达后端/不变余额，正常模拟与存4取3准确；完整build/test/check过。仅项目NF21.1.265 AE19.2.17 Java21，非用户全包复现/AE19.2.20专项或随机崩溃修复。audit.json完整418类ERROR/FATAL分组；其他GeckoBee动画2181/somakeblocks路径390/ModernUI SDF及资源网络错误不在致命异常链，未改其他模组。
- package.json仅CollapseEnergyStorage与NetworkRequestStorageMixin两class变其余成品字节同无测试入包，SHA256 b22fe00f04d14523644bb18e82ac6fe0e294575379b1cc105eb73976d9cc04ec。docs/crash-audit-20261204-223918.md。用户世界/config/run/mods未改。

## 关联合成入口仅时间规划（2026-12-04）

- 用户明确关联合成只有时间规划可用，覆盖此前普通合成也显示的需求。ExactConfirmScreenMixin共用按钮显示/点击条件改为ExactPlanSummary.timePlanning=true，不依赖过期planningState；普通原生与普通精确合成都隐藏且点击原位置不打开，时间规划内普通/循环配方仍可看。底层图数据、细直线、CPU和计算不改。
- time-only-relationships/final.log实际独立客户端验证普通native/exact排除、循环/无环时间计划均打开、拖缩放resize返回同menu通过正常退出；cycle-graph-client/result.txt最终PASS。完整build/test/check过，package.json唯一ExactConfirmScreenMixin.class变化，其他成品字节同无测试入包。用户世界/config/run/mods未改。

## 关联合成细直线与移除配方框（2026-12-04）

- 用户要求线细/笔直、去配方×次数框直接指物品。仅CycleGraphScreen渲染移除配方节点，以每配方输入→输出细直线连接物品卡，箭头放目标端，线旁每次输入量→输出量，重复关系去重/自同物品不画零长边，最多8192边显示截断提示；保物品框/名称/悬停/拖缩放返回、底层图数据和求解不改。原软曲线由本需求取代。
- direct-crafting-lines/final.log实际基础客户端循环及普通图入口/拖缩放resize返回通过正常退出，cycle-graph-client graph/ordinary-graph截图已目视细直线无配方框。随后仅补零长线在创建buffer前退出及8192边提示，build.log完整build/test/check过。package.json唯一CycleGraphScreen.class变化，其余成品逐字节同无测试入包。SHA256 fb7662b0622cc52aa239403e099ca97301d9b5bb4d3d0a3756740ab082ab772f。用户世界/config/run/mods未改。

## 关联合成普通计划与柔和曲线（2026-12-04）

- 用户要求线箭头柔和、关联循环改关联合成且每次合成可看材料产物关系。PlanCycleGraph不再schedule/SCC筛选，只展示实际tasks全部配方，仍保循环标志/数量上限；PlanRelationships给原生summary附只读图，fromJob原类型原数值不变，-2封装原summary+图，精确-1保持/旧原生可读；确认有plan即显示按钮，打开样板面板仍避覆盖。GraphScreen边界截断二次曲线/小箭头切线/透明边缘半透明蓝，拖缩放返回保留，中英title/count/截断/空提示统一合成。无求解/CPU/费用改动。
- crafting-relationships/server-verified.log独立57项全过，新增真实普通fromJob两配方材料产物量及执行次数/原summary和实际packet往返、循环图与原规划回归；初测试null grid失败补接口真实节点后重过。client.log与final.log实际基础客户端循环/普通summary按钮、中文、全屏JEI排除、拖动缩放resize返回同menu通过并正常退出，cycle-graph-client/result.txt最终PASS；graph/ordinary-graph/ordinary-confirm截图已目视柔和线和中文合成计数。客户端普通图夹具构造，真实服务端生成编码由服务器测，非全包逐次下单验收。
- final.log完整build/test/check通过；package.json仅GraphScreen/PlanCycleGraph及Walk调试类/ExactConfirmScreenMixin/ExactPlanSummaryMixin/两语言变、新PlanRelationships，无测试入包，其他条目字节同。SHA256 4e87f0d2aa477c62a0ffb6dbbc073fe842cdaa3625f6c7e63043eaa974bd5777。docs/crafting-relationships-20261204.md。用户世界/config/run/mods未改。

## 时间组件右键嵌入CPU（2026-12-04）

- 用户嵌入.mp4实际演示普通组件右键CPU换存储器而时间组件无反应，要求适配。新TimeCraftingEmbedding按点击AE/MEGA/Omni普通复杂量子系列解析真实CraftingUnitTransformRecipe和时间替代映射，原两WorldMixin仅包装upgrade目标查找；继续原变换/忙碌检查/扣1与既有来源receipt，不新增单组件EAEP多料并行路线。AE5档/MEGA5档/Omni三×10档共40；无对应容量不扣不变，不增LongMaxCPU。指南time_storage补说明。
- time-cpu-embedding/final.log独立真实多模组8综合测试全过：40路实际BlockState.useItemOn/useWithoutItem、逐路对照真实工作台产物、扣1/同档零耗、BE完整读写、时间互换返旧芯/空手还原系列，原版1M/MEGA1K/LongMax三个拒绝边界；原45CPU制作/拆解/嵌套/换普通组件、313合成85升级119便携排除及磁盘来源回归全过。NF21.1.265 AE19.2.17 MEGA4.11.0 Omni1.1.6 EAEP1.6.4及既有依赖Java21。初私有byType编译失败改公开接口后过，server/verified各8过，final追加真实配方独立对照通过。未图形客户端目视/完整整合包或忙碌真实订单专项，不虚报。用户世界/config/run/mods未改。
- final.log完整build/test/check通过；package.json仅两WorldMixin与time_storage指南变、新增TimeCraftingEmbedding.class，其他成品全部字节同，无测试入包，保超算适配/便携删除等。docs/time-cpu-embedding-20261204.md。SHA256 3cb22936ca6dead6fc8fdb5085bc4973c8b3d01466327c4ba2224be6ae92fa7e。

## ECO超算与AE2LT时轮CPU池完整订单适配（2026-12-04）

- 用户视频两种Unsupported exact CPU implementation并要求适配。ExactCpuJob新增ECO新旧包名/时轮池路由，ExactCpuAdmission按壳计划身份仅在原生成功提交后附真实子CPU账本，保原生集群/池分配线程、完整bytes预留/UUID/link及取消保存，不把假CPU当执行器。ExactCpuExecution接ECO生命周期、时轮执行锁内部预算/池共享操作及份数计数、等待键通知/状态/延迟读档；取消与回收保料。ECO专用编号/精确接收及认领接口遵循所有权，机器requester原生链接交付避免重复；空间派发/等价路径共用source/output适配。普通无上下文订单不接管。
- supercomputer-compat/eco-final.log真实ECO21.3.0新包名专项过（两注册一环境跳过），regression-final.log旧ECO21.2.15+AE2LT2.1.3/Thunderbolt2.0.3+AAE1.6.11/LDLib2.2.46.a/Glodium2.2共27项全过（池专项环境跳过）；wheel-verified.log独立AE2LT2.1.3/Thunderbolt2.0.3共27项全过（ECO/缺AAE专项环境跳过）。含双订单真实分配/1024×2预留、缺料回滚、UUID和物料重读、拒收取消退料重读/后续tick恢复、实际provider输入派发/池同刻预算、编号产物、超过long账本保存取消、requester模拟/交付、ECO认领模拟/持有/后续回网，原AE/AAE/单时轮与无限订单回归。超大量测试为构造账本有限种子，不声称实际完成天文量；requester/认领部分状态夹具设置。ECO夹具直接绑真实集群/BE并原生MBCalculator修改保护，无完整外壳或图形客户端/视频逐次操作/全包验收。
- 初ECO21.3.0与AE2LT2.1.3元数据拒共载，未绕过，分别验证新版与旧版共载；夹具接口编译/不完整壳更新拆集群/同刻退料节流断言等修后重过，前失败不作成功证据。NF21.1.265/AE19.2.17/Java21，未改用户世界/config/run/mods。上一段核子32等待卡单未由此证明修复。
- supercomputer-compat/build.log完整build/test/check过；package.json仅ExactCpuJob/ExecutionMixin/EquivalentMatter/SpatialBatchDispatch/mixin注册变、新Admission及ECO输出Mixin3class，无测试入包、其他资源class字节同。docs/supercomputer-exact-orders-20261204.md。SHA256 7a6374b57781cd754dcb612da65eb3c70f888cfb89dbb326315ab4f96095a77b。

## 超时空加速卡无线样板数量修复（2026-12-04）

- 用户反馈超时空加速卡样板材料/数量不对。实际e05有线正确，无线WETMenu走UniversalRecipeTransferHandlerAdapter，NetworkRecipeJeiPlugin图标stack1/真实量仅overlay导致16等读1且产4也可能读1。现核子/维度类别调用CountedPatternTransfer.register显式WETMenu入口，实际GenericStack长量传输；JEI物品输入/输出stack带真实int量，单件renderer避免原overlay重复，非物品包装带实际量。配方/费用/阶段/实际生产不改。
- hyper-card-pattern-before.log有效实际客户端有线e05预览/encode全过无线首16量失败；初配置任务名修后才运行不算前成功。verified轮e05有线/无线普通/无线最大三次七物料32/1/1/16/16/16/16及产4准确，正常保存退出。final.log与hyper-card-pattern-client/hyper-card-pattern-result.txt最终PASSED，e05/f03/d01三配方×有线/无线普通/无线最大9次真实JEI/实际handler全部专用、预览/空白支付编码/解码材料输出全过，正常保存退出。AE19.2.17 NF21.1.265 WTLib19.5.1/API AE2JEI1.2.1 JEI19.70；非全包/实际机器订单完成声明。
- hyper-card-pattern-build.log完整build/test/check过（旧JEI测试API弃用警告），package.json只NetworkRecipeJeiPlugin及Category/新增renderer类，其余成品字节同无测试入包。docs/hyper-card-pattern-counts-20261204.md。SHA256 43555a2af23a88df2b28853db76b8be254f01c8529ddda6d859e8b950b20deed。用户世界/config/run/mods未改，保此前所有功能。

## 合成存储器/并行部件实际组件来源与拆解（2026-12-04）

- 用户要求AE原生/MEGA/Omni合成存储器及MEGA/EAEP并行部件适配，后两次继续确认。CraftingComponentOrigins对四命名空间AbstractCraftingUnitBlock物品真实assemble含时间或带记录下级时存每件实际格输入及完整组件receipt，支持EAEP1024混料/嵌套低级/堆叠。AE/MEGA物品、Omni独立use、EAEP普通BlockItem读取；原普通无标记沿原拆解，MEGA原并行是工程处理器不增时间替代。
- BE DISMANTLE_ITEM import/export和save/load保来源，真实放置/掉落/扳手/重载保持，不经记忆卡复制。原生/Omni世界removeUpgrade保原忙碌/成功条件后退实际追加料、恢复原下级及其receipt；原地换普通组件成功后更新/清来源，未新加直接手持时间组件原地升级路线。旧无记录不能追溯，旧样板可能需重编；便携时间配方仍删除。
- cpu-component-regression-final.log七综合全过：45条AE5/MEGA5/Omni三家族30/EAEP5真实制作/物品NBT/真实place/BE完整存读/实际掉落/手持拆/扳手/世界removeUpgrade；混合普通时间EAEP1024/嵌套256/3件拆准确/原MEGA并行与原AE普通回归；1024世界降回256保下级记录，五存储家族原地换普通组件返旧时间/消耗新料/新记录清空。另313合成85升级119便携排除、20盘4升级回归。初漏EAEP普通BlockItem修识别；换芯测试默认创造不扣料失败明确改生存后七项全过，前失败轮不算通过。独立NF21.1.265 AE19.2.17+既有MEGA/Omni/EAEP真实依赖，无图形客户端/全包声明。
- cpu-component-build.log完整build/test/check过；cpu-component-package.json仅原TimeCellCraftingMixin和注册变、两新辅助及六Mixin，其他成品字节同无测试入包；保普通盘/便携删除/WTLib/Java25。docs/crafting-component-provenance-20261204.md。SHA256 b717d4bd04f616a7c22b31e2143facedc4cb943663d93d7207f908f233f23c29。用户世界/config/run/mods未改。

## 普通磁盘组件来源NBT与独立拆解适配（2026-12-04）

- 用户要求磁盘记NBT判实际组件，并明确便携时间配方保持删除、只普通盘。TimeCellComponents沿原CUSTOM_DATA来源标记扩普通Omni AEUniversalCellItem/Flux ItemFECell/Ender AbstractEnderDiskItem类及继承，无硬可选引用；新增三可选Mixin分别包装Omni/Flux拆解表、Ender use拆解表、Data普通getStorageComponent返还，原外壳/卡/实际拆解检查保留。原AE升级来源更新通路同时覆盖Flux。便携配方不恢复，旧盘无标记仍不能追溯；Ender原无本地空盘检查不声称新增。
- ordinary-disk-refund-final.log真实多模组85普通盘320次合成拆解0失败、340升级0失败，逐配方NBT重读/AE样板编码输出键/真实AECraftingPattern.assemble正确；verified首轮同数字通过不重计。ordinary-disk-refund-data-final.log实际新成品Data3.4.4/AE19.2.19独立环境80次合成拆解0错（AE40+Data40）、80次AE升级0错，样板/NBT也过。去重复AE合计95普通盘360合成拆解340升级全部正确。零失败为必须断言，非仅采集完成。初Class泛型编译修后重跑。未图形客户端/全包/任意互转链与第三方机器全穷举；MEGA缺appbot/appex/arseng/appliedsoul条件盘不声称实测。
- ordinary-disk-refund-build.log完整build/test/check过，package.json仅来源辅助及mixin注册变化、三新拆解Mixin，其余成品字节同，无测试入包，保便携配方删除/WTLib/Java25。docs/ordinary-disk-component-provenance-20261204.md。SHA256 2e9f385291ebff0741d4774e48d063478b88ff4185e4f61055a14254802daac2。仅build独立测试，用户世界/config/run/mods未改。

## WTLib世界中键缺货自动制作冲突（2026-12-04）

- 用户最终截图明确AE2WTLib19.5.1，世界中键而非JEI填配方/EAEP。EaepWirelessPick原HEAD取消拦后续WTLib入口，现通过其CraftingTerminalHandler真实选中合成终端PICK_BLOCK设置，让启用时原方法继续由WTLib发送单包；禁用/未选到仍保EAEP补入口。额外实际恢复后WTLib19.5.1空选槽insert(null,0)抛NPE，新增可选WtlibEmptyPickSlotMixin仅该方法该空插返回0，其他原流程保持。实际原版缺货且有样板+设置开打开AE数量窗口，无样板不打开JEI，未新增该行为。
- wtlib-pick-client-verified.log与wtlib-pick-client/wtlib-pick-result.txt真实客户端11断言/五场景过：真实无线连接、空槽缺货有样板服务端数量菜单及实际客户端屏幕、设置关不弹、WTLib取材128精确减64、禁用WTLib后EAEP回退取材也只减64、无样板不误开，正常保存退出0。首轮暴露上述空槽NPE，非成功证据。NF21.1.265 AE19.2.17+WTLib19.5.1/API EAEP1.6.4 EAE2.2.29/Glodium2.2/Curios9.5.1，未JEI/全包/饰品专项声明。
- wtlib-pick-build.log完整build/test/check过，wtlib-pick-package.json仅EaepWirelessPick及mixin注册变化/新增空插Mixin，其余成品字节同无测试入包。docs/wtlib-world-pick-compat-20261204.md。SHA256 b04a86679ab325e1e35cedc949a0d0bebf1f4bf314959d95860cacaf748f4edf。用户世界/config/run/mods未改，保便携配方删除及Java25等前轮修改。

## 删除便携盘时间组件配方（2026-12-04）

- 用户要求便携盘时间组件配方删除并确认进行。TimeComponentRecipes扩展前按适配命名空间便携产物ID排除（portable_*cell*及*_portable_cell），有序/无序/Data机器输出保原JSON；原生升级input_cell或result_cell便携时不生时间组件别名。只取消直接时间组件替代，原材料制作/升级和普通盘兼容保持，不删物品/存储/拆解逻辑。
- portable-time-component-verified.log真实多模组两综合GameTest过：119便携相关原始配方/原材料可匹配/时间投入拒绝/升级时间别名无，313合成85升级回归过。portable-time-component-data-verified.log实际新成品+Data3.4.4 AE19.2.19前置两综合过，40便携排除（AE30+Data10），74合成20升级16机器回归。基础测试NF21.1.265/AE19.2.17，均独立build世界，无客户端目视/全包声明。
- portable-time-component-build.log完整build/test/check过；portable-time-component-package.json成品仅TimeComponentRecipes.class变化，其余条目字节同，未测试入包，保Java25和返还修复。docs/portable-time-component-removal-20261204.md及原替代指南更新。SHA256 626ff71e83bf0d723147c7f1e80db9e4e45536b47b89d1227900fe2748835a1a。用户世界/config/run/mods未改；旧时间输入便携样板需换原组件重编。普通Omni/Ender/Flux/Data盘的原审计返还问题本轮未修。

## 可拆磁盘返还范围审计（2026-12-04）

- 用户要求“验证”适配范围内可拆磁盘，本轮仅测试/报告，未改生产实现/JAR。新增DiskRefundAuditGameTests与独立build测试配置，枚举真实拆解表+Data硬编码use，普通/时间投入实际assemble、NBT保存重读、主手潜行use，完整背包及新掉落材料对比；逐失败收集不掩盖。两采集GameTest成功仅表示执行完，非返还全部正确。初夹具private byType改公开getAllRecipesFor后运行。
- disk-refund-audit.log/其目录JSON多模组真实NF21.1.265 AE19.2.17，EAE2.2.29/EAEP1.6.4/MEGA4.11.0/Omni1.1.6/Ender1.5.23/Flux2.1.5/Appmek1.6.3/Generators0.3.1/Gravity21.0.0.4-beta及依赖：156拆解表含1不映射核废料盘，155映射盘460次合成拆解170错，524升级273错。disk-refund-data-audit.log实际当前成品+Data3.4.4 AE19.2.19及前置，另20数据/便携数据盘60次合成拆解30时间投入全错，AE对照另跑不重计。
- 汇总175盘35正确140错，520次合成拆解200错（260普通全正确，260时间60过200错）。AE普通物品流体10种/MEGA普通物品流体化学15种/Appmek普通化学5种/Gravity5种正确；AE便携10/MEGA便携15/Appmek便携5/Omni三家族普通便携60/Ender物品流体10/Flux普通便携20/Data普通便携20错误。Data普通继承Basic且已标记却独立use返回普通组件，便携和Omni/Flux/Ender未标记。MEGA额外35条件配方缺appbot/appex/arseng/appliedsoul未实测；EAE/EAEP/Generators未发现可拆同档组件磁盘，不混CPU/发电机。
- docs/disk-refund-coverage-audit-20261204.md和build/disk-refund-audit-summary.json含逐种ID和限制，未穷举所有磁盘互转/机器路线/其他版本或全包。当前JAR SHA256仍c26448f1062ab9a4bece146d7455789cdf2e64dd2d37a238948a3074032b98bf，无用户世界/config/run/mods修改。

## 时间组件制作原生存储盘拆解守恒（2026-12-04）

- 用户确认1K ME物品存储元件（盘）用时间组件制作后拆得普通组件。TimeCellComponents及三Mixin：原生有序/无序制作BasicStorageCell若实际输入时间组件，产物CUSTOM_DATA记ae2ts:time_cell_component；BasicStorageCell实际拆解结果按记录/同档原组件精确返时间组件，保外壳/升级卡/非空拒拆。原AE升级换芯返实际旧组件，新盘记录本次组件，普通新组件清旧标记，保存储/其他配置。旧盘无记录不能反推；便携盘/CPU/其他独立拆解本轮未接管。
- time-cell-refund-before.log真实合成/潜行use拆解修前失败；fixed初1K过。verified两综合过20物品/流体盘五档直接及外壳配方、NBT重读/客户端配方codec/AE编码/实际拆解、四普通时间升级组合保37铁锭/其他自定义数据/返旧组件/排空拆新组件及非空拒拆。final四综合全过，补AE样板assemble成品检查，原41合成/40升级回归过。初扩展夹具List/NBT/样板接口编译错误修后重过，不作前轮证据。基础NF21.1.265 AE19.2.17 Java21独立build世界，未图形客户端/全整合包声明。
- time-cell-refund-build.log完整build/test/check过；time-cell-refund-package.json仅新增辅助/三Mixin及注册，其余所有class资源字节同，无测试入包，保Java25和前轮变更。docs/time-cell-component-refund-20261204.md及原替代文档更新。SHA256 c26448f1062ab9a4bece146d7455789cdf2e64dd2d37a238948a3074032b98bf。用户世界/config/run/mods未改。

## Java25世界/玩家共享随机数兼容（2026-12-04）

- 用户要求Java25适配。针对两份LegacyRandomSource并发崩溃，新增SharedRandomGuard与三Mixin，仅Runtime25标记ServerLevel/ServerPlayer现有随机数；next/setSeed/nextGaussian共用实例同步锁，保原算法/种子/实例和高斯缓存，其他随机源保线程错误检查，Java21不启同步。日志未给另一访问线程，不能断言Java25根因或整个整合包已全面兼容；不使任意世界操作线程安全。
- java25-compat/server-21-verified.log两综合GameTest过：真实世界/玩家未标记、同种子Minecraft原版10000轮五类序列及重设高斯一致。server-25-verified.log微软25.0.1+8且紧凑对象头开启，两综合测试过：真实世界/玩家原实例已标记；未标记原版八线程强制复现同类异常6线程失败，补丁八线程80万取数总和/最终状态等于串行，16万混合重设/高斯/long无异常。非用户原操作复现。
- client-25-verified.log及client-25/java25-client-result.txt实际基础客户端主菜单/独立世界/内置服务端保护和客户端不标记、1万随机调用/120渲染帧/正常保存退出通过，退出0。NF21.1.265/AE19.2.17/Gecko4.9.6，非用户全包/长时多人。初java.util.Random高斯浮点对照失败改Minecraft原版后过；Gradle8.8工具链校验及启动参数导出遗漏修正后独立JVM25启动通过。
- java25-compat-build.log完整build/test/check过；java25-compat-package.json仅四新增class及mixin注册，其余类资源字节同，无测试入包，保前轮所有变更。docs/java25-shared-random-compat-20261204.md。SHA256 ba9d1327e351202d4ea8719635ed89f51c18ae2fec5d7cfe969dc3367ab5f5e4。下载JDK及所有测试存档仅build内，用户世界/config/run/mods/系统Java/启动器未改。

## 多方块调度器支持坍缩立方（2026-12-04）

- 用户要求调度器适用坍缩立方。新增CollapseStructureScheduler共用TimeCollapsePortalStructure真实OFFSETS/expected；先放中心卢克斯水晶块、手持调度器潜行右键补外围42注入时间晶块。保中心/原引力弹弓激活，已正确块不扣，空气/权限/边界/加载预检，沿SchedulerMaterials背包/无线ME/创造与真实预留退款，中途中心变更/障碍停止。两指南及中英补建提示同步。
- collapse-scheduler-verified.log独立服务端两综合GameTest全过：实际ItemStack.useOn缺41/障碍不耗、预放1仅扣41/重复零耗、不潜行/冒险/创造/高度边界；真实在线访问点原生绑定、ME提取42空背包成型，预留后第二格障碍只扣1退41，重试补齐/超范围不扣。初夹具AP供电初始化与冒险useOn返回PASS误期FAIL修测试后重过。未启动客户端目视，用户世界/config/run/mods未改。
- collapse-scheduler-build.log完整build/test/check过，package.json仅StructureSchedulerItem及两指南/两语言新增单键、一个新辅助类，其他全部成品条目字节相同、无测试入包；保前轮动画/无线置顶/弹弓配方。docs/collapse-structure-scheduler-20261204.md。SHA256 3fae37eba2ac0b8bfef7655ba37f9650f9a2acf3fefb8929f34940a937a51437。

## 注入时间晶块中心向四角消隐复原（2026-12-04）

- 用户要求注入时间水晶块从中间向四角逐渐消失再复原。time_injected_crystal_block原64帧亮暗动画改128帧16×16透明度动画，中心透明前沿向边角扩散至全透明，反向恢复，128tick/20TPS6.4秒循环。原首帧及全部RGB不改，仅alpha；原translucent模型/几何/碰撞/配方掉落不变。原版插值仅混RGB，故明确每tick帧、interpolate=false，无粒子/块实体/新渲染器。
- scripts/generate_injected_crystal_fade.py可重复生成，build/injected-crystal-fade含GIF/分帧/verification，核原RGB、四角对称、消失与复原单调、完整帧0/全透明64/循环无alpha跳变。实际客户端真实图集128帧和ticker通过，抓12阶段地形图，已目视32中心透明/角落保留、64全隐、112复原；最终injected-crystal-fade-client-verified.log与result PASSED、正常保存退出。初夹具读错frame字段/退出重入问题修正后重跑，不作前轮正常退出证据。仅基础客户端，未专项光影/Sodium/Iris。
- injected-crystal-fade-build.log完整build/test/check过，package.json仅PNG及mcmeta变化，所有class/其他资源逐字节相同，无测试入包；保留此前无线置顶及弹弓变化。docs/injected-crystal-center-fade-20261204.md。SHA256 18e4b257cd9e3d7100ff81cd6ae0bd40aeb95548035eab3351e9f660c9746615。用户世界/config/run/mods未改。

## EAEP世界中键取材与空间合成置顶（2026-12-04）

- 用户确认世界中对方块中键不能取材、刚合成物品顶部行失灵。实际EAEP1.6.4包含PickFromWirelessC2SPacket但mixin注册漏PickFromWirelessMixin。新增客户端入口沿原EAEP请求及服务端连接/提取/费用路径；已有背包物品走原版，创造旁观空气跳过，支持AE搜索库存及副手，未来原EAEP入口已启用则跳过防重复，原AE选色入口先于补丁。未重写EAEP服务端规则。
- 普通CPU下单通知/置顶本轮正常。八装配空间阵列直接转换绕过CPU，EquivalentMatter.order成功玩家订单补原生同UUID开始/完成通知，沿AE设置置顶且不留pending；失败/机器来源不发。转换用料费用不改。
- terminal-pick-pin-before3.log真实客户端两无线均连接正常却中键不提取，后测试提前向未派发CPU任务注入而失败不作全回归。no-notification对照仅撤通知后真实空间合成准确产9金锭但置顶两断言失败。最终terminal-pick-pin-verified.log/verified-results.txt真实客户端42项全过：原生无线合成/WTLib无线样板×背包副手4组合、每次真实扣64；无终端/未绑/缺电/超范围/已有背包五边界；普通CPU实际派发/产物/完成置顶；完整八装配空间阵列真实确认启动产9金锭扣1金块、置顶/无pending/关闭设置/缺料失败不误置顶。截图已目视金锭顶部行，正常保存退出。组合AE19.2.17/NF21.1.265+EAEP1.6.4/EAE2.2.29/Glodium2.2/WTLib19.5.1/API+Curios9.5.1；非全ATM/所有终端/饰品槽专项声明。
- terminal-pick-pin-build.log完整build/test/check过；package.json仅EquivalentMatter和mixin注册变化、新增客户端辅助/入口两类，其他所有条目字节相同，无测试入包，前轮弹弓配方保留。初测试节点等待/未退出文件占用/旧订单/派发等待夹具修正，未改生产调度。docs/terminal-wireless-pick-pinning-20261204.md。SHA256 b8ac27ce5597b2d1166fbfaf58d315d85ba664c73e167c4542970410840a339a。用户世界/config/run/mods未改。

## 引力弹弓改空间塔并追加弓（2026-12-04）

- 用户要求配料中的核心替换为4空间塔并追加1弓。progression/a08将4递进空间核心替换为4个AE2空间塔（ae2:spatial_pylon），末尾新增1原版弓；其余四种材料、输出1引力弹弓、1280t、energy10485760、time128000mB均不变。
- 完整离线build/test/check通过；build/slingshot-pylon-bow-package.json逐条目核对成品仅a08.json变化，解析确认只有上述替换与追加，其他字段和全部其他条目逐字节不变。初构建受缓存锁权限限制，获准后完整构建成功；纯配方未启动客户端，用户世界/config/run/mods未改。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 c3307b922a9df836687b115d370ffad75b95bca0f299491722ecc8048e0aabf5。

## 接口实际加速时间与卢克斯母岩（2026-12-03）

- 用户确认实际加快晶簇生长，空间除外。WorkTimeCollection新增按level/pos参与者查询和LevelTick Post目标调度；MotherRockAcceleration仅TimeCrystalMotherRockBlock/LuxMotherRockBlock白名单，真实randomTick沿原光照/概率/退化，所选128/256/512/1024档和500/1000/2000/4000mB费用，同目标每世界tick一次、最强在线供应者、采集冲突停止、缺费不运行/短费退回、无强载/离线补偿。片状与向量块接口共用原订阅。原直接产晶路径/空间母岩不改。指南补说明。
- mother-acceleration-verified.log独立服务端一个综合测试过：真实超越片/ME盘存时间，3999mB缺费无生长/4000扣准确/时间簇成熟/同刻重调不扣、空间不扣、卢克斯实际光照>12与成熟。初卢克斯同刻换块光照未刷新失败，延迟8t检查真实光照再过；未覆盖每档/所有母岩等级或客户端目视。mother-acceleration-build.log完整build通过。无用户世界/config/run/mods修改。
- mother-acceleration-package.json成品仅WorkTimeCollection及内部调试类、新MotherRockAcceleration与time_interfaces指南变化，未改掉落配方贴图。SHA256 33546c78fc228942af566ca4e330163be9c7a3a2aa5a079928920854d70b6d37。

## 汤姆猫物品栏正脸（2026-12-03）

- 用户截图物品图标背朝玩家，tom_plush模型gui rotation由[20,35,0]改[0,180,0]，让北向脸朝GUI相机。仅GUI展示角度，放置四向/几何/贴图不改。
- tom-plush-front-build.log完整build通过，tom-plush-front-package.json仅模型JSON变。未启客户端目视。SHA256 afeefa62073a594fcd8fccf93dc3448d838ec15f8364597382f441ca6f8191a6。

## 深色汤姆猫小玩偶写入（2026-12-03）

- 用户批准tom-plush-v2深蓝灰配色并要求可放置小玩偶。新增ae2ts:tom_plush普通装饰块/BlockItem，四向面朝玩家，羊毛声、硬度0.3、无实体碰撞，10×12×10选择框；原确认模型几何缩半，高12/16格，原16像素九色贴图逐字节复用，精准不要求/正常破坏掉本体1。创造栏、中英名称、四向blockstate和item模型/particle齐全，无配方/网络/功能。
- tom-plush-build.log完整build过，静态核对12/16高度/四向/所有纹理引用及原稿bytes，package仅新增两类/资源、Ae2ts注册创造栏与内部类调试行号、中英新增单键，未改旧语言值。未启客户端，不声称游戏内目视。SHA256 1bc37c2037f0c60b6b2cf2a49acfae22398101caf680db264fbbc93f24627112。用户世界/config/run/mods未改。

## 立场维度光线居中（2026-12-03）

- 用户要求立场内传播路线改方块中心避免接缝误判。CollapseLightRenderer起点atLowerCornerOf(ray.origin)改atCenterOf，八束光和透镜终点一起平移半格对齐实际逐BlockPos传播/受光/遮挡格。服务端光路规则不改，外界透镜光束不改。
- collapse-beam-center-build.log完整build通过，collapse-beam-center-package.json仅CollapseLightRenderer.class变化，其余类资源字节同，无测试入包。坐标静态核对，未启客户端目视。SHA256 1962d2cde9eeb2552286c9f441dcb80f83d0a14407c10ad12bc233c52c2f657b。用户世界/config/run/mods未改。

## 卢克斯幼芽掉粉与空间既有规则验证（2026-12-03）

- 用户要求空间/卢克斯同时间幼芽掉粉。空间bud/seedling/plant已有普通各1空间粉、精准本体，保持原表；卢克斯bud/sunlight_collecting_seedling/lustrous_plant三表加alternatives fallback各1卢克斯粉，精准本体/时运不增，成熟原4晶及fortune保持。lux_crystal指南同步。
- lux-spatial-dust-verified.log真实EAE2.2.29/Glodium2.2独立服务器两综合测试过：时间/空间/Lux共9阶段×普通及fortune1..5每次对应粉1、silk本体；普通/智能两面板实际共同采集策略sink晶体only拒粉保留全部9阶段，成熟时间原拒收/允许采集回归。未实际GUI配过滤/完整网络/客户端目视。初脚本UTF8读指南中断后补齐扩展测试再跑，首轮旧测试不作新六阶段证据。
- lux-spatial-dust-build.log完整build通过；lux-spatial-dust-package.json仅3卢克斯掉落表+指南变化，所有class及空间/成熟掉落字节同，无测试入包。SHA256 85a377498e093b5bbc57b7fe32f32a02359e6329fae26633924ef5ed18c6b48b。用户世界/config/run/mods未改。

## 未成熟时间晶簇改掉粉（2026-12-03）

- 用户反馈普通/智能破坏面板无视过滤提前破芽，定位AE ItemPickupStrategy无掉落视可存。用户改方案要求未成熟晶簇掉粉；仅time_crystal_spore/sprout/plant三掉落表加alternatives fallback各1时间水晶粉，精准仍本体，时运固定1，成熟表不变。未加入面板拦截Mixin/黑名单，不强制禁止采幼芽。
- crystal-bud-dust-verified.log独立真实EAE2.2.29/Glodium2.2两综合GameTest通过：三阶段普通与时运1..5粉1/精准本体，成熟原掉落；实际普通与智能面板构造各自真实StackWorldBehaviors策略，晶体only的PickupSink拒粉时三阶段保留，成熟拒收保留/允许则收获。过滤验证在共同真实采集策略的sink接口，非实际GUI配置/完整存储网络或客户端目视。初夹具getSide类型与辅助类编译修复；广泛MiningRules轮旧超时空IO工具标签断言失败，相关专项通过后隔离两测试重过，不声称全旧采掘套件过。
- crystal-bud-dust-build.log完整build通过，crystal-bud-dust-package.json成品仅三掉落JSON变，所有class/其他资源同，无测试入包。SHA256 6e278b7df70ec1cd152a3f47f02205746d03f75bd8554e95155d997f4ee88dad。build独立世界，用户世界/config/run/mods未改。

## 普通合成确认窗口闪烁跳动（2026-12-03）

- 用户弹射.mp4确认普通合成窗口瞬时浅色时间界面再紫灰，并跳位。TimePlanning.state原对普通timePlanning=false的Job也发1/2/3，待机误时间布局、普通结果又关。改仅timePlanning=true发状态，ExactOrderConfirmation同步0清旧状态，不改计划求解/CPU/配方/布局资源。
- confirm-position-before.log主动时间待机→普通结果后仍居中，非修前失败证据；定位在错误分类。confirm-flicker-client.log真实客户端EAEP1.6.4+EAE2.2.29+AE2LT2.1.3/Thunderbolt2.0.3+AE2WTLib19.5.1通过真实Job普通0/时间1、普通pending原宽238、普通Exact结果与CPU名称变更后居中。夹具直接菜单计划，未原整合包完整下单或逐帧像素验收。
- confirm-flicker-build.log完整build通过，confirm-flicker-package.json仅TimePlanning与ExactOrderConfirmationMixin两类，其余资源/类字节同无测试入包。docs/confirm-window-flicker-20261203.md。SHA256 c1231e33c89098c739d2b34443631489029bbf74c98775d3040cf43ceef7b6fc。用户世界/config/run/mods未改。

## EAEP天枢优先上传空间阵列（2026-12-03）

- 用户要求工作台/切石/锻造样板上传优先阵列、无线正常。新增SpatialPatternUpload实际grid活跃单元、同维度权限/成型在线/真实空槽选择；EAEP Provider优先/any及Matrix菜单/直接上传Mixin，天枢合成路由Mixin调用原uploadToProvider保原undo和空白结算，无合适目标回退原流程，加工不拦。只用户触发上传路由，不在所有encode后强抢。
- spatial-upload-client.log首轮四菜单×三类12次实际上传过；spatial-upload-client-verified.log最终真实EAEP1.6.4/EAE2.2.29/Glodium2.2+AE2LT2.1.3/Thunderbolt2.0.3+AE2WTLib19.5.1/API客户端12次过含WET与天枢无线，每次真实满槽/拆壳保源、加工排除、EAEP直接路径，共6次天枢原undo恢复。正常保存退出。测试有效编码产物直接调用真实服务端上传入口，未模拟各模式客户端按键编码/上传网络包，不声称全ATM或跨维度。初夹具类型编译与同刻修复检查冷却失败均修测试后重过，玩法冷却未改。
- spatial-upload-build.log完整build过，spatial-upload-package.json核成品仅新增上传辅助/三Mixin及mixin注册，其他类资源同，无测试入包。docs/spatial-pattern-upload-priority-20261203.md。SHA256 0c07929e7f2571508c119824ed721d500bab5a03aff04328739bf9e7cc7bd8d3。build独立世界/依赖，用户世界/config/run/mods未改。

## 空间阵列保留中心六邻块（2026-12-03）

- 用户明确3×3×3中紧贴中心六面的六方块成型后不隐藏。SpatialMovingStructure隐藏核心集合由26个非中心格改曼哈顿距离>1的20个棱角格；中心和六面邻块保留正常静态渲染。原版/Sodium共用hides快照，外壳与动画逻辑不改，无玩法/蓝图/资源变化。
- spatial-six-neighbors-build.log完整build通过，坐标静态核对6保留/20隐藏/中心保留；未启客户端，不声称实际游戏目视。spatial-six-neighbors-package.json确认仅SpatialMovingStructure.class变化，其余类资源字节同，无测试入包。SHA256 1ba4545cfcdab40ec3f9ff47a310805fd25a98c1a493a1618fc98e77396925ad。用户世界/config/run/mods未动。

## 天眼EAEP无线接入与Jade状态（2026-12-03）

- 用户澄清EAEP收发器已传频道但天眼离线。天眼虽实现IInWorldGridNodeHost却漏注册AECapabilities.IN_WORLD_GRID_NODE_HOST，相邻网络发现不到。CosmicEyeSystems补能力注册，不绕过原isActive或能量条件。Jade注册天眼块/实体，服务端成型与真实在线数据、客户端两行；原菜单/生产逻辑保留，无蓝图配方产量修改。
- cosmic-eye-wireless-before.log真实EAEP1.6.4+EAE2.2.29/Glodium2.2修前能力发现失败。初修已过远端发射器与天眼真实同网/active，因测试缺Jade中断；补测试目录Jade15.10.6后cosmic-eye-wireless-final.log一个综合GameTest全过：完整10573块、主从真实频率连接无手动直连天眼、Jade服务端数据/两行、昼夜精确产量及时间存储/满部分拒收/损坏修复/菜单拆除边界。未启客户端目视悬停，非全整合包声明。build独立世界，用户世界/config/run/mods未改。
- cosmic-eye-wireless-build.log完整build通过，cosmic-eye-wireless-package.json仅CosmicEyeSystems/TimeMachineJadePlugin/Provider三类变，其余类资源字节同，无测试入包。docs/cosmic-eye-wireless-network-20261203.md。SHA256 e61f9ffe3eff2da477db7aff6c659e984980609add6c7066006a55d4d5841b92。

## 无线多方块假合成样板（2026-12-03）

- 用户反馈无线不能编结构假合成。JEI按菜单具体类查找，原仅PatternEncodingTermMenu注册，无线WETMenu落Universal且无实际槽位。CountedPatternTransfer新增可选WETMenu显式注册入口，MultiblockPatternTransfer使用，五结构按真实蓝图材料数量输出控制器1。原菜单TYPE约束/其他机器注册保持，无硬依赖/配方蓝图玩法变化。
- wireless-multiblock-before.log修前五有线通过首次无线选Universal失败；初只清MenuType仍失败，最终显式类注册。wireless-multiblock-client-final.log真实AE2WTLib19.5.1/API+AE2JEI1.2.1+JEI19.70客户端五结构×有线/无线普通/无线最大共15次实际JEI、逐材料预览/空白支付编码解码和输出全通过，正常保存退出。build测试世界，用户世界/config/run/mods未改，非全整合包/所有终端声明。
- wireless-multiblock-build-final.log完整build过，wireless-multiblock-package.json仅CountedPatternTransfer与MultiblockPatternTransfer两类变，其余资源/类字节同，无测试入包。docs/wireless-multiblock-patterns-20261203.md。SHA256 6efdc8397d8acaf63682369df4901c067dbc04f1ad15449883ae2937a14d32db。

## 无线终端注入器样板材料数量（2026-12-03）

- 用户确认i05共轭供应器应2原版供应器却编码1，后定位仅无线终端。配方文件正确，原CountedPatternTransfer限定原生菜单TYPE，有线走专用，无线AE2WTLib WETMenu走AE2JEI通用处理器；BatchJei输入图标stack原count1、真实数仅overlay，导致通用路径读取1。BatchJei保留输入in.count，并委托单件图标renderer避免重复数字，原紧凑overlay保留；注入/镌刻/装配共用类别一并获修，无配方/费用/玩法改动。
- injector-pattern-client.log真实有线五注入配方预览及编码解码正确，未复现有线问题。injector-wireless-pattern-client.log实际AE2WTLib19.5.1/API+AE2JEI1.2.1+JEI19.70.0.468客户端，有线CountedPatternTransfer/无线UniversalRecipeTransferHandlerAdapter实证，五配方×有线普通/无线普通/无线最大共15次真实填入与编码解码通过，i05供应器2/i06活塞64压印器64注入晶块2精确。初通用接口强转失败、无线模拟提示误断言null及夹具API编译修正后通过，不算前轮成功证据。没有修前实际无线完整复现截图或逐像素数字截图，不声称全终端/全ATM验证。
- injector-wireless-pattern-build.log完整build过，ZIP比对仅BatchJeiPlugin/Category及新增匿名renderer类变化，全部资源/其他类字节不变，无测试入包。docs/injector-wireless-pattern-counts-20261203.md。SHA256 2a217b577af8bc50778a4a0dde88b0a1027bb9ebd5a9c42b7defa33d17783f5e。仅build测试目录加入真实无线依赖，用户世界/config/run/mods未改。

## 外观长期标准与宇称左螺旋枢纽写入（2026-12-03）

- 用户明确以后按确认的parity-hub-block-v2标准设计：干净、保留原版AE材质；直接沿用AE2分子装配室外壳像素/白陶瓷面板/深灰边框，少装饰少发光，突出单个核心特征。今后新增外观遵守此偏好，勿回到堆叠蓝紫发光与线路的风格。
- 用户批准写入枢纽，功能后续设定。新增ae2ts:parity_left_helix_hub普通水平朝向方块/BlockItem、创造栏空间核心后、中英名称、镐标签和自身掉落，放置正面朝玩家。三张16×16正/侧/顶贴图逐字节复制确认的v2，顶部底部同图，侧背同图，侧面破坏粒子。无块实体/AE节点/多方块逻辑/GUI/配方/指南。
- parity-hub-build.log完整build通过，ZIP逐条目核对仅新增两类及方块资源、注册/创造栏/中英名称/镐标签变化，原类资源其余字节不变；四朝向资源与三纹理尺寸/原稿字节一致已检查。纯外观注册未启客户端，不声称游戏内目视。SHA256 4052371585c864b2b856b48e8fa5ff28ef1ec11de867ae3017bbaed4cde40187。用户世界/config/run/mods未改。

## 引力弹弓配料改时间约束（2026-12-03）

- 用户截图并澄清改配料，progression/a08引力弹弓配方32空间约束立方替为32时间约束立方，其余四种材料/输出1弹弓/1280t/原能源参数10485760/time128000均不变；不是替换输出，也不改a09剪刀中的弹弓材料。slingshot-ingredient-build.log完整build过，成品ZIP仅a08.json变化，解析逐字段确认仅指定物品ID替换。纯配方未启客户端，用户世界/config/run/mods未改。

## 浮光支架缺料串处理器配方（2026-12-03）

- 用户截图镌刻机支架材料串逻辑处理器。真实e08为64铁栏杆+16时间水晶块+16金块→16支架，原配方参数不改。TierLocalWork此前首个完整候选会用金块执行单材料处理器；新完整候选优先匹配种类多者，同数保原顺序。库存全属某至少2种匹配的未完成组合且匹配数更多时优先等待，单金块仍做处理器、无关排队料不阻塞可执行项，活动任务/网络订单/继承费用不改。
- support-recipe-before.log修前真实复现两料缺晶块被处理器消耗失败；support-recipe-fixed.log四专项过：完整16支架/精确消耗、两料无扣费等待/读档缺1仍等待补齐完成、单金块及无关材料正常、三缺料对全等待且原料可见。support-recipe-regression.log原并行/继承/缓存/费用/订单14项过。support-recipe-build.log完整build过；support-recipe-package.json仅TierLocalWork.class变化，其余全部条目字节相同，无测试入包。docs/shimmering-support-recipe-selection-20261203.md。SHA256 e06503c0b7095bcd4eacc450e4bcbbaf9319ba7d5d9957fd8576e1a24fda6537。独立build世界，用户世界/config/run/mods未改；无视觉改动未启客户端，非全整合包共载验收。

## ECO21.3.0加速卡加载冲突（2026-12-03）

- 用户崩溃输出neoecoae21.3.0在注册块实体时因本模组HyperReactionMixin lambda$tickingRequest$1缺失、require1注入0失败。官方21.3.0源码加工已移advanceStandaloneProcessing，旧21.2.15仍旧lambda；新HyperEcoRecipeMixin独立ECO目标，两个互斥方法名同ordinal0 STORE速度，require1/allow1保证恰一命中。HyperReaction仅保AdvancedAE，不全局降检查，不禁加速兼容；加速仍经原材料/实际计费/阻塞产出路径。
- eco-reaction-before.log独立官方成品真实复现原错误（虽进程BUILD SUCCESSFUL，内部加载实际失败，不算过）。eco-reaction-new.log真实ECO21.3.0+AAE1.6.11/LDLib2.2.46.a/Glodium2.2综合测试过，eco-reaction-old.log旧ECO21.2.15同组合过；两轮各2机器验证无卡慢/装卡一调度完成1件/总2000AE准确/堵塞不扣料能/拆卡恢复/保存加载保卡进度/无电无产出。eco-load-client.log实际客户端ECO21.3.0与AAE变换注册完成进入主菜单、eco-client-result PASSED；初两次首次引导夹具等待和不存在options复制失败后中断，最终修夹具后验收。未模拟全用户整合包/ECOP共载，项目NF21.1.265 AE19.2.17，用户NF21.1.268。
- eco-conflict-build.log完整build过，eco-conflict-package.json仅原HyperReaction目标变化/新增HyperEcoRecipe及mixin注册，其余条目全部字节相同，无测试入包。docs/eco-2130-loading-fix-20261203.md。SHA256 88c61af040f2ecf9c8c48721cfb562f32803d02e01248a59443ea624ee6c6012。源码成品只下载build，用户世界/config/run/mods未改。

## 引力探针指南飞行段删除（2026-12-03）

- 按用户截图删除gravity_probe.md“一级飞行”标题及全部六段正文，保其他指南内容与所有实际功能。gravity-probe-guide-trim-build.log完整build通过，修改前后成品ZIP逐条目核对仅该指南变化，标题/双空格/32格等指定内容均不存在，无Java或其他资源变化。纯文字删除未启动客户端；用户世界/config/run/mods未改。

## 引力探针32格速度与携带摔落免伤（2026-12-03）

- 用户要求飞行32格/s、垂直同步，物品栏/主副手携带免疫摔落。GravityProbeControl归一化三维速度改1.6格/t，20TPS32格/s；新增LivingIncomingDamageEvent仅玩家IS_FALL且实际主副手/背包有任意等级探针取消伤害，移走立即恢复，其他伤害保持。指南同步两项。
- gravity-probe-speed-server.log真实四组通过：旧三组回归+4位置×20等级实际causeFallDamage/直接fall伤害，共160免伤检查及普通伤害基线/携带普通伤害/移除恢复；前两轮模拟玩家出生保护干扰，等待未消退，最终夹具显式清保护并先断言真实伤害管线工作后通过，不将前轮作为证据。gravity-probe-speed-client.log实际客户端14检查通过，水平/上升/下降各1.6格、残余零与空输入停、左右键同步/指南编译；更新截图已目视32格/秒和免伤说明完整。
- gravity-probe-speed-build.log完整build过；gravity-probe-speed-package.json仅GravityProbeControl.class和gravity_probe.md变化，其余条目字节相同。docs/gravity-probe-speed-fall-20261203.md。SHA256 73c8e1d475219d4c6e68029d5cf705529641462e845636fb1df557937236d162。仅build独立世界，用户世界/config/run/mods未改，未全ATM或第三方伤害共载验收。

## 引力探针重力等级与无惯性飞行（2026-12-03）

- 用户指定空气左键+/右键-、1—20默认10、1级携带创造飞行16格/s无惯性、10正常、20下落4倍，并要求镌刻阶段配方及指南引言。GravityProbeItem物品CUSTOM_DATA保存等级/悬停提示，左空事件专包及原生右键，服务器验证手持/存活/非旁观/视线空气。主手>副手>背包前槽确定唯一有效探针。2—9为0.2—0.9倍、11—20每级+0.3倍，Entity.move仅玩家SELF向下位移乘倍率，不累乘速度；游泳攀爬骑乘鞘翅等沿原路径。
- 1级服务端授予mayfly，双空格开关；Player.travel按三维归一化输入固定0.8格/t，20TPS16格/s，松键立即停，保碰撞且清残余速度，无额外无敌/创造建造。持久租约仅撤销自身授予权限，保原有外部/创造旁观权限；同时写能力的第三方装备未共载专项验证。
- 配方progression/gravity_probe：引力透镜1+空间水晶2+时间处理器2+工程处理器1+铁锭4，镌刻160t/原能源参数163840/time0→1探针。指南及目录/物品入口/真实Recipe/无署名引言“当你拨动引力的刻度，大地也会松开挽留你的手。”中英三提示同步，原选贴图不改。
- gravity-probe-function-server.log真实三组通过，含边界/序列化/多位置优先/权限授撤/方块目标拒绝/七档真实玩家位移及移除恢复/实际镌刻消耗五材料产默认10级。gravity-probe-function-client.log实际基础客户端14检查通过：本地travel水平升降0.8/残余零/空输入停，真实左空事件包及右键物品包往返等级权限同步，指南编译绑定/模型与GuideScreen；两截图已目视引言配方和全文完整。首配方测试误用只读外部能源接口改预装电量，首下降测试误改Entity标志而非LocalPlayer.input，均修夹具后通过。未全ATM/全第三方飞行装备/长时键盘/死亡跨维度全流程验收。
- gravity-probe-function-build.log完整build过；gravity-probe-function-package.json仅上述实现类/两mixin/注册/资源变化，其余类配方模型及用户选定贴图字节保持，无测试入包。docs/gravity-probe-function-20261203.md。SHA256 b0a8d5beae4a2b021657ab42c16257bd17ef7b95a1e02ec225f1929bb70a8e13。独立build测试世界，未改用户世界/config/run/mods。

## 引力探针物品外观写入（2026-12-03）

- 用户选第一版16×16环形探头/蓝紫悬浮晶芯/斜握柄并要求写入，功能后续补充。新增普通Item ae2ts:gravity_probe、单件堆叠、创造栏位于分子剪刀后，中文引力探针/英文Gravity Probe；handheld模型，直接复用build/item-previews/gravity_probe_v1.png原始透明贴图，未采用第二版双叉设计。未添加功能/配方/指南。
- gravity-probe-build.log完整build通过；成品ZIP对比只ModItem/Ae2ts及随外类行号变动的内部类、中英名称和新增模型/贴图变化，无删除。PNG逐字节等于用户所选第一版，16×16及模型贴图路径/语言键已检查；未启动客户端，不声称游戏内目视。初编译发现重复注册和创造栏行，去重后通过。SHA256 e903670883cf5759ad5ddcada296b4b21d8457bc4417a13764926cf1a664e75b。用户世界/config/run/mods未改。

## 多方块调度器原生无线访问点取材（2026-12-03）

- 用户要求调度器连接无线访问点直接用网络资源搭建。StructureSchedulerItem注册AE原生GridLinkables，使用无线访问点绑定输入/输出槽，CUSTOM_DATA保存维度位置；已绑定从ME取材，未绑定沿用背包，创造免费。解析已加载绑定点的网格后，使用同网/同维度/在线/原生范围内任意访问点，不强制加载区块。覆盖核子/维度立方/空间固定壳/时间固定主体/天眼；自配模块和时间核心UI独立背包搭建不改。
- 新SchedulerMaterials以玩家+访问点IActionSource模拟检查并实际预留材料；成功放置核对后计费，短额提取回滚，中途障碍未用量退原网/背包/玩家处掉落。天眼保现有材料分批补建，其他完整批次缺料不扣，原权限/障碍/蓝图不变。指南与中英四提示同步。
- wireless-scheduler-server.log两项真实服务端综合测试通过：原生菜单绑定/物品序列化/范围/移除/副手/同网接力/拒收/缺料/短提取回滚/满包准确掉落，五真实蓝图空材料背包通过物品潜行右键完成；真实预留后障碍仅扣一实际方块，其余逐材料准确退回。wireless-scheduler-regression.log三组原核子/立方背包创造与天眼分批/创造/重复/拆除通过。首轮测试误默认创造与KeyCounter零键判断，空间测试过低越底、远访问点节点未初始化均修正夹具后通过；旧天眼完整生产测试修复成型断言失败，不作为通过证据，改聚焦搭建拆除回归，不声称该生产问题已解决。
- wireless-scheduler-client.log实际基础客户端绑定注册/指南编译/物品入口/五链接与GuideScreen通过；首截图长段越界，拆短后顶部和滚动截图已目视完整。wireless-scheduler-build.log完整build/test通过；wireless-scheduler-package.json仅相关实现类/三资源及新增材料事务/绑定类变化，Ae2ts内部类仅行号随外类移动，其他类/模型/贴图/配方/蓝图字节不变，无测试入包。docs/wireless-structure-scheduler-20261203.md。SHA256 3da4a0383de321fe4077427ee3fe518ebe2cdfa7a8edaf45ddf572b7cc3d54ff。独立build测试世界，用户世界/config/run/mods未改，非全ATM或第三方访问点扩展验收。

## PCL 2.14启动器图标限制核实（2026-12-03）

- 用户反馈默认立方体截图实际为PCL本地Mod列表，非NeoForge游戏内模组列表；安装PCL2.14.0.0，用户D:/PCL2成品已有正确ae2ts.png/displayName/logoFile。对公开tag2.14 commit ade6e04c6eab65e945b0fc51faae1ba8e714245c源码核实：MyLocalModItem仅Entry.Project非空时显示在线项目图标，否则固定NoIcon；LocalResourceFile名称仅在线ProjectVersion或文件名。JAR元数据无法修该处，需启动器支持本地图标或在线发布后被哈希识别。此前将此列表判断为可通过包内元数据修复有误，已告知用户。
- docs/mod-logo-pcl-214-20261203.md，源码只读留档build/PCL214-*。未改模组包、启动器、用户缓存/世界/config/run/mods，未发布/伪造在线项目。NeoForge游戏内logo配置保留，未声称游戏内列表实机目视验收。

## 模组列表图标ME超越接口（2026-12-03）

- 用户指定模组图标为ME超越接口并明确不是创造栏。模板配置logoFile=ae2ts.png、logoBlur=false，新增JAR根256×256透明RGBA图标；scripts/generate_mod_logo.py从实际cube_all所用16×16 me_surpass_interface材质按等轴三面/明暗生成，不改物品贴图和创造栏。
- mod-logo-build.log完整build/test过；图标已目视为现有银蓝ME超越接口方块。package解析实际TOML及PNG确认路径/尺寸/透明角与AE2 Time Tech显示名，成品仅元数据+新增PNG，所有类/其他资源字节不变，创造栏不变。未启动客户端模组列表验收。SHA256 82d77949499caff03418d9d1949a20b2636200038e487540b484288bde374ba8。

## 模组显示名AE2 Time Tech（2026-12-03）

- 用户要求Jade及物品悬停来源名由ae2ts改为AE2 Time Tech，gradle.properties mod_name更新；mod_id仍ae2ts。mod-display-name-build.log完整build/test过，package确认仅META-INF/neoforge.mods.toml的displayName替换，所有其他成品条目逐字节不变。未启客户端。SHA256 cd83a3528f64296704a0a53cbe74b10e76ece3965150c45a248d772685a0cd0c。

## 怀表倍率名称与提示删除（2026-12-03）

- 按用户截图删除七倍率按钮悬停说明及其下速率/基础20整行，栏目中英改地球公转转动惯量/Earth's Orbital Moment of Inertia，guide对应小标题同步。倍率及全维度TPS实际逻辑不改。
- parity-watch-label-build.log完整build/test通过，源码及成品显示键核对；package仅Screen/两内部类调试位置/两语言和guide标题变化，javap确认内部类指令不变，无客户端重启目视声明。SHA256 ea48b747bfa838d684df995d682f473c805f8c481b2d6fa76e0d97b5e4f3f25d。

## 宇称怀表改整体游戏速度（2026-12-03）

- 用户以熔炉反馈随机刻倍率不加速，明确选择整体游戏速度。原tickChunk仅改变方块随机更新，熔炉原不受影响；现移除此覆盖，改用原版ServerTickRateManager.setTickRate（同/tick rate）全维度实际调度与原生客户端同步。基础20、七档5/10/20/40/80/160/320 TPS，界面中英/guide改游戏刻速率，快照读取真实调度器float，非仅保存值，payload版本2。原随机刻gamerule保持，避免叠乘。
- SavedData改TickPreset写入并兼容旧RandomPreset，保旧选择；首次用20、ServerStartedEvent应用保存倍率。三暂停开关/配方/贴图不改。旧指南中随机刻语义由此最终需求取代。
- parity-watch-tickrate-server-final.log两真实GameTest过，原三开关/玩家骑乘/全维度/非法请求/codec/实际磁盘重读回归，七档真实TPS、启动恢复/旧档迁移及真实tickChunk仍原3次。parity-watch-tickrate-client-final.log实际客户端59断言（以result条数为准）通过按钮网络七档/原版客户端服务端TPS同步、三开关及重开；全新熔炉100加工刻20TPS 4975ms、目标80TPS 2678ms，实际受负载限制，未宣称达到4倍。首轮复用熔炉进度42ms无效已剔除，改新放熔炉后复测。截图已目视新标签。
- parity-watch-tickrate-build.log完整build/test过；package仅怀表State/Events/Network/Screen、LevelMixin去随机覆盖、两语言及guide变，其他类资源字节一致、无测试入包。docs/parity-watch-game-tick-rate-20261203.md。SHA256 d4d3db01baf7470f9a9f0a97ad088a1a1507b6b01ad94a1e36c46baa666357da。测试仅build独立世界，用户世界/config/run/mods未改，不声称全ATM或任意负载320TPS。

## 尤克特拉希尔巨树配方删除（2026-12-03）

- 按用户要求删除唯一产出巨树树苗的progression/d06维度立方配方，同步移除TimeDiscountGameTests对已删配方的旧费用断言。树苗/巨树物品方块、生长产出、指南与掉落不改。
- yggdrasil-recipe-removal-build.log完整build/test通过；package核对成品仅移除data/ae2ts/recipe/progression/d06.json，其余条目逐字节不变，配方目录无yggdrasil引用。纯配方删除未启客户端，用户世界/config/run/mods未改。SHA256 d9ca195b046e52f27efc1e8fe222928564649ad54096772908b07a242dd4a61c。

## 宇称怀表引言与底部链接删除（2026-12-03）

- 按用户截图删除怀表guide底部超时空装配单元链接，标题后新增AE2TSQuote原句“你现在已经可以熟练的掌握时间了不是吗?”、author=-蓝猫，复用灰色2倍/右署名与下分隔线。其余正文/配方/玩法不变。
- parity-watch-quote-build.log完整build/test通过；package确认仅parity_pocket_watch.md变化，成品内引言及链接删除核对，其余条目逐字节不变。纯正文改动未重新启动客户端。SHA256 2c7656ca8f64ecc06754e473404cd23d5dcd9f7098954ac15701222f9e6fcca7。

## 宇称怀表装配配方与指南、熵追加时钟（2026-12-03）

- 用户授权设计怀表装配配方和guide，并指定熵加64时钟其余不变。新增progression/parity_pocket_watch为batch assembly：64时钟+16熵+16时间处理器+8时间水晶锭+4空间水晶+1个16M时间组件→1怀表，1280t/10485760原能源参数/256000mB，沿分子剪刀档位与原缩减/等级继承。progression/a01仅追加64时钟，原8192奇点→16熵、80t/655360/32000mB及其他字段逐一保持。
- 新parity_pocket_watch指南含真实Recipe六材料及产物、物品绑定/目录、主副手打开/共享保存/三开关/基础20七档，说明玩家骑乘继续及机器独立。无虚构引言署名。首轮截图长段靠右边缘，拆短保存/实体/倍率说明后最终目视全页无截断。
- parity-watch-recipe-guide-client-final.log实际独立客户端21断言通过，真实配方材料/参数/输出/熵原值/高阶继承、七槽原生Recipe、GuideME编译物品入口目录链接；截图parity-watch-guide-top/bottom.png已目视。parity-watch-recipe-guide-build.log完整build/test过；package仅两既有资源/index与熵、两新增资源/配方指南，所有class及其他条目逐字节不变，无测试入包。docs/parity-watch-recipe-guide-20261203.md。SHA256 7e8b965eb55ad7b5613e39f819803aff4b18bb3e173b29c0a4336ff89ea6bbe3。用户世界/config/run/mods未改，未声称全ATM或实际完整制作耗时验收。

## 核子与维度立方右键状态界面（2026-12-03）

- 用户要求两巨构右键UI参考怀表，显示最大并行/成型程度/向下配方列表。MegastructureStatusScreen复用520×326上限/深蓝标题浅灰蓝面板，显示核子2147483647与立方Long.MAX真实逻辑任务数，蓝图实体方块匹配百分比及分子分母，真实成型/在线分开；内部空气阻挡时材料100%仍未成型。普通右键打开、10t刷新、滚轮逐行及上下翻页、悬停材料产物数量、任务接收顺序/进度/待执行次数及暂停输出状态，远离8格/移除/换维度关闭。立方原菜单拆除通过结构管理保留，潜行调度不改。
- TierNetworkWork新增只读分页视图，LinkedHashMap原配方+订单顺序不改；服务端每包32任务、材料产物各最多64，读当前真实订单和TierRecipeCatalog，无玩法/付费/配方/返网修改。按原SpatialAccess/存活距离维度加载校验，不读未加载区块。
- megastructure-status-server.log真实2项GameTest过，完整7³/49³、缺块/内部阻挡、35条真实交接任务分页/顺序/保存重读/codec long及AE材料、读取任务NBT不变、远程拒绝。megastructure-status-client-release.log真实客户端31断言过：实际useWithoutItem入口/网络/两巨构八条真实付费加工任务/滚轮/缺块刷新/旧管理入口/远离关闭。四张status截图已目视；未声称硬件鼠标或全ATM共载。初编译FormattedText绘制API错已修；客户端前两轮测试供电放结构内和未等AE就绪失败，修正夹具后通过，不作成功证据。
- megastructure-status-build.log完整build/test过；package仅入口/两BE只读访问/共享work视图/新网络Screen/中英15键，Ae2ts内部类调试行号同步，其余条目一致、无测试入包。docs/megastructure-status-ui-20261203.md。SHA256 14779b3dc34af0d60c2dcc686dc87b5de4743db79d5a9dea1421ca70e01999e5。用户世界/config/run/mods未改，全部build独立世界。

## 宇称怀表全维度功能（2026-12-03）

- 用户定义昼夜/实体/天气运行暂停、随机刻基础20七档4-/2-/返回箭头/2x/4x/8x/16x对应5/10/20/40/80/160/320；最终将当前维度改为所有维度一起生效。主世界SavedData保存全服务端共享状态，首次用表启用基础20、昼夜天气取既有规则，之后关闭/收起仍生效。保原gamerule、终端配色和左侧四纵排，随机行七档与清晰像素还原箭头。
- ParityWatchLevelMixin控制真实昼夜推进/睡眠跳日、天气计时和雨雷强度/睡眠清天气、随机刻实际tickChunk入参；服务端和客户端跳过非玩家实体，玩家及冻结载具中玩家沿原生tickPassenger继续，方块实体/机器不冻结。参考Tweakerge1.21.1非玩家跳过语义，无依赖。TimeSyncMixin同步原版/NeoForge时间包防客户端天空继续走；全维度广播、登录重生换维度同步，持表/存活/旁观/维度/版本校验防旧界面覆盖。
- parity-watch-controls-server-global-final.log两项真实GameTest过：双玩家主副手/下界共享、掉落物生物载具乘客冻结恢复、骑乘玩家、天气昼夜、七档真实随机刻循环、codec/非法请求、等待IO完成后实际磁盘清缓存重读。首轮天气恢复断言忽略晴天计时、磁盘断言未等异步写入，修正测试后通过；未完成维度独立钟已随用户全维度要求移除，无独立时钟入包。
- parity-watch-controls-client-final.log真实独立客户端50断言过，实际Button.mouseClicked经网络验证三开关/七档、跨多次时间包天空冻结、客户端掉落物、关闭重开与副手入口。parity-watch-ui.png已目视纵排、档位、还原图标；不声称硬件鼠标或全ATM共载。parity-watch-controls-build-final.log完整build/test过，package仅怀表相关类/入口注册（内部类调试行号同步）/mixin和中英键变，贴图配方及其他条目一致，无测试入包。docs/parity-watch-controls-20261203.md。SHA256 d8a214ae7189de8bfce2105095b373f44fb993d88f96a2e4d6c84fc43d620f84。测试只build独立世界，用户世界/config/run/mods未改。

## 宇称怀表终端样式与纵向布局（2026-12-03）

- 用户截图指定怀表UI外观同超时空库存管理终端，四项左对齐自上而下。复用SpacetimeInventoryScreen同色深蓝标题263a4b/浅灰蓝底d6dbe2/扁平becdd8按钮与286b86左对齐文字，同520×326上限窗口、12格左边距；昼夜/实体/天气/随机刻依次纵排，右上×关闭。保此前用户仅界面授权，四按钮禁用，不改世界规则/物品贴图。
- parity-watch-terminal-style-client-final.log实际客户端24断言通过，含原入口/无规则变更/关闭及纵排左边距断言，parity-watch-ui.png目视与参考色系一致、标题和四项顺序清楚。首轮关闭按钮protected常量编译失败修为公开叙述回调后验收。parity-watch-terminal-style-build.log完整build/test过；package仅Screen/WatchButton及新增关闭匿名类，其余字节一致，无测试入包。用户世界/config/run/mods未改。SHA256 aa54ffd260f358c26e29c0b8692d793f31eb488cd9e8a8167362b6a32aae7b05。

## 宇称怀表独立界面（2026-12-03）

- 用户要求右键独立UI含昼夜更替/实体更新/天气更新/随机刻大小倍率，随后明确“先做界面，功能后续说明”。ParityPocketWatchItem客户端use打开独立Screen，银灰紫面板/图标标题，两行四预留禁用按钮、完成和Esc关闭；不暂停世界。保物品ID/外观/堆叠1，无网络操作/状态持久化/世界规则功能。
- parity-watch-ui-client-final.log真实独立客户端20项通过：右键use入口、服务端use无容器无gamerule变化、四中文按钮禁用与位置、完成/Esc和副手入口。parity-watch-ui.png目视标题图标/按钮清晰；初轮背景重复渲染使标题模糊，改renderBackground覆写后重新全项验收。测试仅调用物品use同一入口，未声称硬件鼠标输入或全ATM验收；副手入口测试为直接调用use。parity-watch-ui-build-final.log完整build/test过，parity-watch-ui-package.json仅ModItem注册工厂/新增Item和Screen及内部Button/中英4键，其余类资源字节不变，无测试入包。用户世界/config/run/mods未改。SHA256 0aeec27f6689cf3fd368701bbad2ebd7ef2553c1c8ebddcb963453b3e9894794。

## 时间坍缩立场奇点关闭与JEI结构（2026-12-03）

- 用户要求丢入量子缠绕态奇点关闭传送门、同步guide和JEI组成结构。TimeCollapsePortalBlockEntity在成型/传送前按当前球形半径查询真实ItemEntity，仅AE量子缠绕态奇点有效，成功移除当前锚点消耗1个，余堆叠组件数据保留；成型期间可关闭，未消耗结构保留，已消耗材料不返还，内部维度/建筑保留，原setRemoved注销光路。普通奇点/球体外不触发，不改原激活/费用/内部规则。
- TimeCollapseJeiPlugin新增实际7×7×7结构类别，42注入时间水晶块+1中心卢克斯，材料取真实OFFSETS/expected；材料及弹弓/缠绕奇点可检索，真实材料槽数量/名称悬停，旋转/缩放/重置/相对Y七层，左下中心高度3格。不伪造不存在的入口物品或真实合成；guide补材料/JEI/关闭消耗/成型范围/内部保留，拆短新增段落。
- collapse-close-server-final.log独立真实服务端14项全过：原传送成型/迁移/内部规则及新关闭边界/普通奇点拒绝/一次1个/堆叠NBT/关闭优先传送/成型读档/内部建筑/43蓝图数量。collapse-close-client-layout.log真实JEI+GuideME客户端25断言过，实际JEI页面与guide截图目视新增段无截断、中心/材料/高度清晰。初轮预览缺import与测试JEI API编译错误修正、次轮世界开启回调重入修正、随后guide长段拆短并最终重测；不声称全ATM或全客户端日志零告警。用户世界/config/run/mods未改，仅build独立世界。
- collapse-close-build-final.log完整build/test通过；collapse-close-package.json仅2入口类/新增JEI类/guide/中英7键变化，其余资源类字节一致，无测试入包。docs/time-collapse-close-jei-20261203.md。SHA256 a68a9e9bc7a77b417891e0dd467f921b781b5b30e2ebfdaa4491a51751a909d3。

## 宇称怀表外观物品写入（2026-12-03）

- 用户确认v3并要求写入，功能后续说明。注册ae2ts:parity_pocket_watch为普通Item、最大堆叠1，加入本模组创造栏分子剪刀后；中英名宇称怀表/Parity Pocket Watch，原生item/generated模型，16×16贴图逐字节复制output/design/parity_watch/parity_watch_v3_16.png。银灰紫表壳/吊环、浅表盘、红蓝镜像指针。未增配方/指南/使用行为/计时动画，等待用户功能定义。
- parity-watch-build-final.log完整build/test通过；首轮重复注册编译失败已清理后重建。parity-watch-package.json仅注册/创造栏两主类及调试行号内部类、中英新增键、模型/贴图变化，其余条目字节一致、无测试入包。未启客户端，不声称游戏内渲染验收；用户世界/config/run/mods未改。SHA256 038dab04e19e56f36e7182af0d57872e6c28fc127d45fd87df44ab9e62461783。

## 同档时间组件配方联动与数据能源共载（2026-12-03）

- 用户指定EAEP/末影Ender Drives/应用机械/MEGA/Omni/Applied Generators/Data Energistics/AE2 Gravity Tech及原生AE，并按截图含Applied Flux。TimeComponentRecipes在RecipeManager条件解析前复制并扩展指定命名空间有序/无序配方材料，精确十家族1k至256m对应时间组件，原料与时间组件可混用；Data重组器保count/流体/耗时，输出/条件不改。AE storage_cell_upgrade单Item字段添加独立别名配方，保原生NBT复制和旧组件返还。特殊空间/散件/放射性/无标称量子/long_max不猜档，不改原拆解。
- 最终实际成品time-component-multi-package-final.log逐配方383合成+131升级，来源AE41/GVT9/Omni151/Flux39/Generators30/Appmek10/Ender26/EAE4/EAEP16/MEGA57；time-component-data-final.log真实DE3.4.4+AE19.2.19+GuideME21.1.22额外53合成+16机器，共载成品通过。核实际matches/assemble/原材料和替代/混用/错档/AE编码、网络codec、升级NBT/返还；无JEI截图目视/全ATM声明。基础41+40及初版成品41+40通过。首轮误用ItemStack.equals测试失败已改matches，初版测试插件包名冲突已修，不当成功证据。
- DE真实共载初轮数学库org.ojalgo/ojalgo重复导出启动失败；保本模组55.2.0版本将内嵌包与模块隔离org.ae2ts.internal.ojalgo，JointMaterialPlanner仅引用路径改，不改求解逻辑/整数守恒。1597库条目逐个验证仅命名引用/关联资源改，MIT保留；scripts/relocate_ojalgo.py支持复建，原库仍留。time-component-planner-regression.log时间/联合循环54项通过，time-component-isolated-build.log完整build/test通过。
- time-component-package.json仅两联动类/mixin注册/JointMaterialPlanner库引用/私有库及嵌套元数据变化，其余类资源字节不变，无测试入包。docs/time-component-recipe-substitutes-20261202.md。SHA256 a4ec8d18bca406222473f23568b729d1a42f5b5c831f68760f6d784b11aa446a。全部独立build世界/临时依赖，未改用户世界/config/run/mods，未启客户端。

## 瞬发执行有序循环修复（2026-12-02）

- 用户两视频确认水晶加工和模板自复制仍逐次等待。ExactImmediate移除ordered整单跳过，仅处理持久见证当前步，限真实库存/见证次数/任务次数，有在途先回料；循环中目标产物保留为种子，完整见证后沿completeOrdered交付。ImmediateExecution增加每更新最多512次按序推进，工作台仍实际装配机供能/事件/返还，巨构付费和无限外供事务路径保留。不改配方/资源/阵列权限。
- immediate-cycle-before.log新增两循环实测失败，修后首轮38项过；immediate-cycle-base.log最终基础完整80项、immediate-cycle-mega.log独立巨构16项、immediate-cycle-compat-final.log真实AAE1.6.11+EAE2.2.29+AE2LT2.1.3+Thunderbolt2.0.3循环专项及Euler8项全过。视频水晶库存实际规划见证/真实反应配方及路由/逐材料收支，1100次原版模板真实装配机消耗7700钻石1100下界岩返回1101模板，暂停读档与在途种子覆盖。初轮广泛附属组合旧共轭空指针/无线断言及测试配方污染未通过后停止，隔离新测试材料并分组验收，不声称全附属套件或全ATM通过。未开客户端，用户世界/config/run/mods未改。
- immediate-cycle-build.log完整build/test通过；immediate-cycle-package.json仅三主类与ImmediateExecution四内部类变化，全部资源/其他类字节不变，无测试入包。docs/immediate-ordered-cycles-20261202.md。SHA256 f97fd82781d7185ac9cdcd19072c076e5702d2451d43070918c954b2f20e2c18。

## 镌刻机破坏粒子缺失贴图修复（2026-12-02）

- 用户截图紫黑碎片。time_engraver/time_engraver_active模型继承block/block却缺textures.particle，两文件各追加particle:#side，复用现有engraver_side。不改可见面/UV/几何/贴图/Java玩法/工作特效。
- engraver-particle-client-final.log真实基础客户端确认四向×待机工作8种烘焙图标、ParticleEngine.destroy两状态各64碎片共128sprite全为侧面纹理，总138断言非138独立场景。截图相机未拍到粒子，不作目视证据；首轮私有API测试编译失败后修正反射调用通过。engraver-particle-build.log完整build/test，engraver-particle-package.json仅两JSON各新增粒子键，其余类/资源字节保持，无测试入包。docs/engraver-particle-texture-fix-20261202.md。SHA256 27de8f0792d3e66c0a3ebe5b9715b86eb42c08b6582db4d7aaf4cbb7d9030479。用户世界/config/run/mods未改。

## 光学搭建GuideME互动场景（2026-12-02）

- 用户五截图要求按原生GuideME场景形式：透镜共用页lenses加入双柱上下两镜折射，lux_crystal加入无瑕赛特斯和闪闪发光卢克斯两独立受光场景，time_collapse加入外壳底台/黑洞核子/上下连接光导纤维/水平光束。新增AE2TSOpticalScene编译为原生GuidebookScene/LytGuidebookScene，真实模型/实际光纤部件，独立visual NBT上下连接；固定八束暖白线标注，不跑生产ticker/母岩转换。原生旋转缩放重置/隐藏标注及逐方块悬停名称/轮廓，非截图平面贴入。
- optical-guide-scenes-client-verified.log实际基础客户端39项过：三篇编译/打开、数量/工具栏/八束光、逐点视口拾取支架双镜母岩光纤核子与悬停、实际光纤部件。四场景及透镜页面截图已目视，完整尺寸/斜镜/折射/上下光纤连接正确。首轮误计水晶平面图标场景数，二轮发现光纤无连接，修后第三轮验收；未逐一实际点击所有工具按钮或全ATM验证。此前已有GeckoLib资源诊断非本次动画改造，不声称全客户端日志零告警。
- optical-guide-scenes-build.log完整build/test、optical-guide-scenes-package.json确认仅扩展注册类/新增编译器及三指南标签，既有正文文本一致，其余类资源字节保持，无测试入包。docs/optical-guide-scenes-20261202.md。SHA256 c248d9d76b059b0a0806263f883e6420be0cebf570d6f373c605394c7d92f667。用户世界/config/run/mods未动。

## 透镜拆柱重复掉落修复（2026-12-02）

- 用户报告摧毁数量异常，lens-drop-before.log实际物品实体统计复现中央布局拆柱掉2镜。上次新增updateShape中央分支手动popResource后返回空气，原版Block.updateOrDestroy再destroyBlock按掉落表产一次。移除中央分支手动掉落，旧mounted=true返回支架分支仍需手动掉一次。仅GravitationalLensBlock业务变化，双镜共用；放置间距/光路/贴图/掉落表不改。
- lens-drop-verified-final.log真实独立服务端28项全过：原25项+32种双镜/新旧/XZ轴/直接破坏拆柱连续拆双柱爆炸处理，8种实际生存玩家打碎/潜行取下及4种漏更新ticker兜底，统计地面物品与背包总数；新布局恰好1镜，无复制支架。前轮测试旧爆炸支架预期、远处ticker夹具和重叠位置问题已修，新增测试不重设昼夜后原夜间回归通过。不声称全ATM共载；无视觉变化未启客户端。
- lens-drop-build.log完整build/test通过；lens-drop-package.json仅GravitationalLensBlock.class变，其余类/所有资源字节保持，无测试入包。docs/lens-drop-count-fix-20261202.md。SHA256 bbcde8ebd2657a61543c209c340035fbe4c9983b1b0f177715fa9ebc86bf54b1。用户世界/config/run/mods不动。

## 透镜支架中间空一格与中央光路（2026-12-02）

- 用户要求放置透镜的双支架中间留一格并同步光路。LensItem点击任一内侧面检查两格外支架/中央空格，安装中央mounted=false，消费1镜不动双柱；取下清中央，断柱掉镜，不额外生成支架。旧mounted=true相邻布局保留模型/光路/取下还柱及掉落，无自动迁移。中央模式沿既有LensBeam/Renderer/CollapseLight布局分支取消半格偏移/双列接收，照明、反射、接收/母岩转换跟随中央格；原范围/衰减不改。
- 浮光新增八_gap模型，镜面及转轴移中央、夹臂延伸至双柱、没有中央柱；引力复用原中央模型。模型生成脚本同步，指南只更新安装句。lens-gap-server-final.log25项真实服务端全过含双镜四面安装/相邻与占位拒绝/消费掉落取下、反射衰减遮挡夜晚/NBT、断柱及原相邻布局；lens-gap-client-final.log实际Sodium/Iris客户端29项全过，中央光束/无侧列假接收/材质/反射/遮挡夜晚/拆修/读档/拆源清光。三张近远图已目视中央对齐，不声称全ATM共载。前两处测试分别误要求拆镜后上游照明消失、反射镜下方继续垂直光，修正合理断言后复测。
- lens-gap-build.log完整build/test通过，lens-gap-package.json仅三个类/浮光变体/指南安装句和八模型新增，所有贴图/旧模型/其他类资源字节保持，无测试入包。docs/lens-one-block-gap-20261202.md。SHA256 8fcd46a499cf13e06660382213efbac2f6aef078ee680941e719f1110538cdad。用户世界/config/run/mods未改。

## 巨构左下角离地高度（2026-12-02）

- 用户要求每个巨构按天眼截图在JEI预览左下角显示高度。四控件新增同(8,194)/浅青标签：时间2格沿原参考、空间30格沿最低Y=-30计算、核子0格/维度0格因核心在蓝图最低层，天眼原13格和眼部朝上不改。时间原右上高度两行删除，空间示例说明移上部避免与底部文字重叠。仅显示参考不改成型/接地规则，空间Jade仍两行。
- megastructure-height-client.log独立真实客户端五控件集中预览截图已目视各左下文字及无遮挡；megastructure-height-build.log完整build/test通过。megastructure-height-package.json仅四控件class及中英各新增4键，其余原键/类/资源字节不变，无测试入包。docs/megastructure-height-labels-20261202.md。SHA256 03b8f0e825ae8c1df54ca834f67ea995a1b35692eab9b93928dd10e7a5ab2093。用户世界/config/run/mods未动。

## 多方块样板假合成与截图信息删除（2026-12-02）

- 用户确认假合成为JEI按搭建材料实际数量填加工样板，输出控制器1。五既有结构类别时间/空间阵列、核子、维度、天眼注册MultiblockPatternTransfer，复用CountedPatternTransfer/AE EncodingHelper，材料按真实蓝图合并排序；控制器实际占位计输入，空间固定六面核心追加6，时间核心与自选单元不编固定方案，调度器不计材料。不添加真实配方或自动放置。
- 删除空间JEI高度及悬停、模块搭建规则入口，维度/天眼同名结构说明入口，时间核心面板瞬发整块悬停及建造/容量重复instant_rule。空间Jade只两行二值成型与原生设备在线/离线，未成型/缺数据离线，不再传槽数/并行。实际玩法、配方、指南/蓝图资源不变。
- multiblock-pattern-client-verified.log真实AE终端+JEI+Jade124项通过，五结构逐材料预览/编码解码数量及输出、两行状态组合/缺省、旧按钮无点击区；正常保存退出。截图目视入口删除；未逐个采集真实Jade瞄准/瞬发悬停截图，不声称全ATM共载。初轮预期误计工厂空气、次轮测试退出回调重入，修正后第三轮验收。multiblock-pattern-build.log完整build/test、multiblock-pattern-package.json仅指定显示/JEI类及共享传输访问修饰变化，全部资源/无关类字节不变，无测试入包。docs/multiblock-patterns-and-ui-20261202.md。SHA256 982656ff2f6eac4a555836f7d3c66079e2632ba418b7a9c1ec1fa0e297dfe480。用户世界/config/run/mods未动。

## 维度解离立方静态模型重叠修复（2026-12-02）

- 用户确认部分方块停原位与动画重叠。HollowRenderer隐藏映射原clear/逐项填充存在区块后台线程读取空表/半表窗口，改volatile不可变完整快照发布；缓存旧新范围区段，启停立即及20/60/100tick局部补绘，停用保留恢复范围，区块载入和资源模型更换重置窗口。保原网格/材质/60秒动作/真实方块及玩法；仅既有隐藏与刷新修复，没有新动画或运动改写。
- hollow-visibility-client-final.log基础客户端24项、hollow-visibility-sodium-client.log实际Sodium0.8.13客户端28项全过：全运动块隐藏、真实原版dispatcher零顶点及普通方块正对照、实际Sodium renderModel拦截、破坏修复、资源重载、远离卸载及返回。资源重载截图已目视运动展开，无原位重叠；不宣称全ATM10/光影共载验收。独立build测试世界，用户世界/config/run/mods未动。
- hollow-visibility-build.log完整build/test通过；hollow-visibility-package.json确认仅HollowRenderer及两个仅调试行号变更的内部类变化，其余类/全部资源逐字节保持、无测试入包。docs/hollow-visibility-fix-20261202.md。成品SHA256 4feadbdcec40e5ba7ecd180695e4c16631dd04f19f654b00f6d0c89764099a65。

## 物质聚合器无穷模式（2026-12-02）

- 用户要求适配聚合器并明确指南不变。片状超越接口无穷模式下，紧贴聚合器按当前物质球/奇点模式每10t调用现有replenish，严格>2147483647B门槛、无扣费、无接地要求、实际网络接收/Long.MAX补足；垃圾模式不产出。不满足门槛不回退有限生产。关闭无穷仍150B原分级产量。未修改任何指南资源。
- condenser-infinity-test.log真实FAA环境24项全过，新增严格门槛/高1mB/物质球补满/拒收无欠款无缓存/切换奇点/垃圾模式及不扣费检查，保原有限三档生产测试。condenser-infinity-build.log完整build/test。用户世界/config/run/mods未改。

## 潜影壳装备标签兼容（2026-12-02）

- 用户继续报告潜影壳缺失，截图壳有头部穿戴属性。equipment过滤包含HEAD_ARMOR/ARMOR_ENCHANTABLE等标签，新增原版SHULKER_SHELL材料豁免，保真实盔甲/武器过滤。未改掉落表概率/配方/其他物品分类。
- wearable-shell-verified.log独立测试数据包把潜影壳加入minecraft:head_armor，布尔开关硬断言标签确已生效、壳不被装备过滤/钻石盔仍过滤、真实刷怪笼壳产物存在；附属组合21项全部通过。wearable-shell-build.log完整build/test。数据包仅build测试世界，无用户世界或配置修改；原整包归类来源尚未定位，不声称已全ATM共载验收。

## 刷怪笼十二类产物缓存修复（2026-12-02）

- 用户新录像确认诊断版SHA b01cb312…0967已安装，依然无掉落且刷怪；日志无enumerate异常。找到女巫7原掉落+FAA5产物共12键超过9格返回栏，原整批预留失败不扣费/不建暂停租约。新增片状接口27格持久生产缓存仅供超过9种批次，分次流入原9格返回栏，保持原费用/产量/缓存阻塞规则。保存读档及拆卸打包包含缓存，clearContent清理，pending保持唤醒。原返回UI不改。潜影贝单表基础正常，新增实际女巫生产后切换潜影贝联动覆盖，不宣称已解释整包所有贝壳缺失情形。
- spawner-wide-batch-test.log真实FAA+Valhelsia服务端23项全过，含女巫12产物返回、付费暂停刷怪、读档、切换潜影贝壳返还，旧容量不足不收费等保留。spawner-wide-batch-build.log完整build/test。保留有限WARN诊断，用户世界/config/run/mods未改。

## 刷怪笼潜影贝女巫掉落排查未定因（2026-12-02）

- 用户反馈ATM10中部分刷怪笼只返回FAA附加物质，无潜影贝/女巫原掉落。日志目录D:/PCL2/.minecraft/versions/All the Mods 10/logs已读latest/debug，旧异常被静默捕获，未找到本问题直接堆栈。安装包SHA c4f46478…f60（11月30版），TimeCropProduction与当前class相同，不能归因为版本旧即可修复。
- 新SpawnerLootGameTests验证潜影贝壳、女巫七种掉落、骷髅骨箭。spawner-loot-diagnostic.log基础21项、spawner-loot-compat-diagnostic.log启示录属性/附魔/刷怪笼+Placebo+FAA/Valhelsia21项、spawner-loot-tombstone.log再加用户墓碑9.5.6共21项均通过，未复现全ATM问题。测试副本只build/spawner-loot-gametest/mods，未改用户目录/run/mods。
- TimePartAttachedProduction异常改有限次WARN（每ServerLevel最多32种签名，WeakHashMap），包含位置/维度/SpawnData/堆栈，避免原10t静默和刷屏。spawner-loot-diagnostics-build.log完整build/test；此为诊断版，不宣称修复/已定因，需要用户原整合包复现后的新日志。

## 脑机IO截图文字删除与脑机引言（2026-12-02）

- 按用户五截图删除两指南开头阶段/用途句、脑机绑定步骤4及CPU规格整段、脑机悬停CPU/操作两行、安装后cpu_added屏幕提示。保留连接状态提示、操作功能与配方。脑机guide新增AE2TSQuote“人工脑领域结合”署名-蓝猫，复用灰色2倍/右署名/下分隔线。
- brain-io-guide-trim-build.log完整build/test通过；源码调用与正文静态核对。未启动客户端，本次只文字及提示显示删除，无CPU参数/安装拆卸逻辑修改。

## 脑机与超时空IO镌刻配方及指南（2026-12-02）

- 删除原工作台brain_interface.json，迁progression/brain_interface镌刻配方，保4时间处理器+2逻辑+2计算+1工程→1脑机。新增progression/spacetime_io_port：1 AE IO端口+4时间处理器+4时间水晶锭→1超时空IO；两者160t、原能源参数163840、time_mb0，沿现有能源缩减显示规则。新增brain_interface/spacetime_io_port指南及目录/item入口，配方引用真实Recipe，按源码描述绑定/40t安装/60t拆卸/512MiB/33操作、IO六输入六输出/四过滤/四加速卡/红石/共享每刻预算。
- brain-io-guide-client.log实际独立客户端28页编译、物品绑定、链接通过，两新页截图已目视真实配方与图标；IO长使用段随后拆短段。brain-io-recipes-guide-build.log完整build/test通过，JAR核对旧配方已删、新配方镌刻类型及两指南存在。仅配方资源/指南与测试入口，无玩法Java修改；用户世界/config/run/mods不动。

## 空间阵列基础并行与有序循环（2026-12-02）

- 用户要求基础0.1G，每中天加2G/8，仅8及以上瞬间完成并适配工作台/锻造台/切石机循环。SpatialCapacity改十进制100m+n×250m，8为2.1G、26为6.6G，取消8跳Long.MAX。物理批次容量受限，8中天下一机器更新完成等待。EquivalentMatter直接计划重放遵守ExactSchedule；CPU有序路径新增spatialOrderedTick，仅处理下一见证步骤、真实精确库存/种子/返还，最后沿completeOrdered交付，暂停取消在线检查保留。每更新512步，含无限供给的有序CPU保原真实提取路径。
- spatial-parallel-cycle-final.log58项实际服务端通过，含7/8阈值切换的工作台循环、原生/精确大单21亿上限分批守恒、三类样板/返还/真实规划页开始；首轮5项旧25亿同时投入断言失败已调整后复测。spatial-parallel-cycle-build.log完整build/test通过。指南及中英文JEI说明同步，docs/spatial-parallel-and-cycles.md。未改用户世界/config/run/mods；未开客户端指南目视，未保证任意长循环原子单刻完成。

## 机器电量条参考样式（2026-12-02）

- 用户要求电量条按右侧两个附属参考图调整。MachineEnergyBar共用绘制改深紫分格底槽/中央高光，machine_energy_bar.png改亮紫粉色分格填充，保留6×18尺寸、原位置、从底部比例填充和FE悬停。同步注入器/镌刻机/装配单元，无能源逻辑修改。
- machine-energy-style-build.log完整build/test通过，build/machine-energy-style-preview.png空/半/满三态放大预览已目视；未启动游戏客户端，不声称游戏内截图验收。

## 元件外壳材料统一与约束立方追加锭（2026-12-02）

- 用户指出元件直接配方与外壳不一致。11档直接配方改GTG/TCT/III：G沿用外壳ae2:quartz_vibrant_glass、T时间水晶粉、C对应组件、I时间水晶锭；保留外壳+组件无序路线。e09时间约束追加16 time_ingot，e10空间约束追加16 spatial_ingot，原三项材料/64产量/160t/163840原能源参数/0时间均保留。
- 11档材料一致性与双路线、两约束材料数量及参数静态核对通过；cell-housing-and-constraint-recipes-build.log完整build/test通过。纯配方修改未开客户端。

## 时间与空间水晶锭配方（2026-12-02）

- 按用户图新增两有序配方，中心留空、四角水晶、四边金属锭，每次产4。时间水晶+铁锭→time_ingot；空间水晶+下界合金锭→spatial_ingot。用户确认空间左下角也用空间水晶。复用既有注册，空间锭显示名改空间水晶锭/Spatial Crystal Ingot。
- crystal-ingot-recipes-build.log完整build/test通过，成品JAR核对两配方存在、布局及产量正确。纯配方/语言资源未开客户端。

## 时间外壳与元件同步改时间水晶锭（2026-12-02）

- 用户要求外壳底部锭改时间水晶锭并同步配方，锭的后续设计待用户提供。复用既有ae2ts:time_ingot，中英文显示改时间水晶锭/Time Crystal Ingot，未新增其获取配方。外壳三个铁锭、11档元件有序配方两个铁锭替换该锭，中央铜锭保留；外壳+组件无序配方保留。
- 12配方I键与JSON核对，time-housing-crystal-ingot-build.log完整build/test；纯资源未启动客户端。

## 时间元件双配方（2026-12-02）

- 用户参考AE物品存储元件要求两种配方。保留11档time_cell有序GRG/RCR/IFI，新增对应time_cell_<tier>_from_housing无序：时间存储外壳+同档时间存储组件→1个时间存储元件。外壳与组件自身配方不变。
- 11档输入/输出/类型静态核对，time-cell-dual-recipes-build.log完整build/test；纯配方资源未启动客户端。

## 核子与维度立方瞬发执行（2026-12-02）

- 用户要求瞬发适配两巨构、循环及单反应物。ImmediateOrderContext同步传播真实CPU交接订单UUID，覆盖native/exact/Euler/Thunderbolt交接；TierNetworkWork按配方+订单隔离并保存归属，只在付清时间和能源后压缩等待，继续原返回路径。旧无归属工作保持正常速度。Exact有序循环跳过通用虚拟结算hold，保真实顺序与种子。
- mega-instant-boundaries.log独立完整核子/立方×单反应物/三步循环及费用、缺时间、暂停、读档、普通同配方隔离16项通过；mega-instant-regression.log原瞬发/循环/阵列/工作台125项通过。mega-instant-build.log完整build/test通过。非所有第三方附属共载验证；未动用户世界/config/run/mods。指南补执行边界，docs/megastructure-immediate-execution.md。整条循环仍逐步发配返回，非原子零tick执行。

## 时间元件有序配方与水晶去重（2026-12-02）

- 用户三图要求：删除progression/compress_time_crystal无序9晶配方，保留time_crystal_block有序九格。11档time_cell由外壳+组件无序改GRG/RCR/IFI有序：G石英玻璃ae2:quartz_glass、R红石、C同档组件、I铁锭、F铜锭，产量1。组件自身配方/容量不改，原外壳物品及配方保留。
- time-cell-shaped-recipes-build.log完整build/test通过；11档JSON布局/档位静态核对无误，JAR无已删重复配方，石英玻璃ID核对AE源码。未启动客户端或声称JEI实机验收。

## 卢克斯空间引言（2026-12-02）

- 用户提供两句引言，lux_crystal/spatial_crystal复用AE2TSQuote灰色2倍、右署名蓝猫、单条下分隔线。仅标点整理，正文玩法不变。crystal-quotes-build.log完整build/test；纯资源未开客户端。

## 光导纤维频道提示删除（2026-12-02）

- 按用户截图删除五种光导纤维物品的额外频道上限提示，OpticalFiberItem移除appendHoverText及仅提示用字段，保留构造参数与实际CablePart容量逻辑。optical-tooltip-removal-build.log完整build/test；无实际频道规则修改。

## 分子剪刀布尔标签红字修复（2026-12-01）

- 用户截图optional/compact should be {true}/{false}，分子剪刀19标签由字符串改MDX布尔表达式。此前测试漏检该诊断，已补should be/mdxJsxFlowElement/Unknown item断言。guide-boolean-fix-client.log真实基础客户端全页/入口/链接检查通过，无附属环境验证缺省安全跳过；未声称真实所有附属图标共载验收。guide-boolean-fix-build.log完整build/test。仅指南资源/测试，未改玩法。

## 更改txt四篇引言（2026-12-01）

- 按桌面更改.txt新增时间组件共用页、时间阵列、空间阵列、巨树四引言，复用AE2TSQuote灰色2倍/右署名/下分隔线。前三按用户署名蓝猫；巨树原文无署名，不自行添加。guide-four-quotes-build.log完整build/test，纯资源无玩法修改。

## 时间组件共用元件指南（2026-12-01）

- 用户要求各种时间存储组件进入元件指南，time_storage.md新增1k至256m及long_max共11组件item_ids，共用原页，正文/图标排列不改。time-component-guide-binding-build.log完整build/test通过；仅入口资源修改未开客户端。

## 核子维度立方引言（2026-12-01）

- 用户原文加入核子首段电子等级、维度立方灰色2倍引言与右署名蓝猫及分隔线后夸克等级说明，复用AE2TSQuote。nucleus-dimension-guide-prose-build.log完整build/test；纯文字未开客户端。

## 装配单元用户文案替换（2026-12-01）

- 按第四张txt截图替换processing_machines正文为用户三段与分隔线，保留图标/悬停/入口。删除factory_nucleus与dimension_cube开头两句等级控制器描述。assembly-guide-user-prose-build.log完整build/test；纯文字未开客户端，无玩法修改。

## 指南直接叙述清理（2026-12-01）

- 用户要求删除不要/不能等格式化语句。全指南清理告诫/对比套句，必要规则改肯定条件叙述；保留数字、瞬发合法性、三刻窗口、立场越界伤害、拆除和缓存损失等事实。上述关键词静态零匹配；guide-direct-prose-build.log完整build/test通过。纯正文未启客户端，未改玩法。

## 十图指南删除（2026-12-01）

- 按用户十截图删除对应内容；第三图超时空合成单元整页删除并移除目录/测试入口，其物品及功能不改。其余删除空间两段、库存终端两处、核子下单流程/两短语、网络访问点两处，保留未指定文字。guide-delete-ten-build.log完整构建，JAR无已删除页面。

## 按九图精简指南（2026-12-01）

- 用户指定1/3/6修改其余删除。立场外改用户原句；剪刀装置表改原生装置图标行，GuideItemCompiler新增optional跳过未安装物品、compact2倍名称悬停；天眼搭建段改具体内容与结构在jei显示用途可清楚观察。删除独立桥接否定句、剪刀表后说明、Lux页家族声明、天眼表后全部说明与拆除、调度器前两段和末句。
- guide-trim-client.log实际基础客户端27页与入口/链接通过，未安装附属图标安全跳过；未声称所有第三方模型共载目视。guide-trim-build.log完整构建。仅指南显示Java与资源，不改玩法/用户世界/config/run/mods。

## 指南句内链接重叠修正（2026-12-01）

- 用户截图空间阵列链接覆盖正文。20篇句内Markdown链接统一转正文纯文字+独立段落跳转，保留内容/链接目标；不改全局GuideME渲染或玩法。guide-link-overlap-client.log全页编译入口链接检查、processing_machines截图；guide-link-overlap-build.log完整构建。

## 卢克斯与空间水晶家族指南（2026-12-01）

- 新增lux_crystal/spatial_crystal两页，卢克斯13入口、空间8入口，包含晶体/粉/块、四阶段及实际母岩（卢克斯四档、空间唯一无瑕）。核对当前源码与掉落表：Lux亮度>12生长、最高档1200t检查<8退化、其他成功生长后概率退化、成熟4+时运；空间仅立场自然随机选择、成熟4幼粉1无时运，接口直接产晶独立。
- crystal-family-guide-client.log全部27测试页及入口/链接通过，两新页顶部与图标已目视；长段末链接挤叠已单独分段。crystal-family-guide-build.log完整build/test。仅指南资源/测试，未改玩法/配方/用户世界/config/run/mods。

## 严谨玩法GuideME扩展18页（2026-12-01）

- 用户授权自行设计所列玩法指南并要求逻辑高度严谨。新增18页与目录：巨树/库存终端/逻辑门/访问点/装配机/空间阵列/时间阵列/核子/维度立方/共轭供应器/坍缩立场/弹弓/光纤/剪刀/天眼及调度器/超时空CPU/透镜；未虚构署名引言。空间四模块、时间各核心/三单元、两供应器按要求合并页并绑入口。
- 源码核对容量与执行、六面/20格规则、GiB/倍率/欧拉固定容量及65536每刻额度、四瞬发合法性、访问点缓存2400t删除、进入/提取条件差异、巨构拆除清任务、立场方块立方边界与玩家球形伤害、光能非FE、原生第三方加工条件。不能以旧docs尚无配方覆盖新Tier逻辑。
- expanded-guide-client-release.log实际客户端25页无编译错误/打开、64物品注册与绑定、页内相对链接通过；空间/时间短表截图目视。初次无物品time_collapse_field导航错误改黑洞核子修复，最终无对应错误。未模拟实体长按G或逐页每段截图/重新实测所有玩法。expanded-guide-build.log完整build/test；27指南页无测试类入包。仅资源/测试改，无玩法Java/配方/贴图/蓝图/用户世界/config/run/mods修改。docs/expanded-guides.md。SHA256 de7770063d1460bb4b66f181f92e2ef41e0767bf9d267a7e35a74340a40c4fa8。
## 超越接口与宇宙奇点盘指南（2026-12-01）

- 用户更新guideme.txt，新增surpass_interface/cosmic_singularity_disc两页与目录及块片/磁盘入口。超越普通生产四列表：母岩/刷怪笼/作物1000B每10t批次，各5m；聚合器150B每批1m。加速128/256/512/1024为0.5/1/2/4B每目标每t。图标/引言/署名复用，模式链接旧接口页。
- 按先前用户允许当前功能修正文案：无限门槛严格大于2147483647B不扣；10t尝试，聚合器仍有限收费；安装应用通量后无限FE无需发电机或接地；接地仅片状朝下完整碰撞柱到底。宇宙盘上标容量与条件525.5E/t、20TPS耗时，不宣称固定最大AE速度。
- surpass-guide-client.log七页编译/显示通过，顶部及宇宙盘上标截图目视；表格复用短四列，未单独截图表格滚动区域。surpass-guide-build.log完整build/test通过。仅指南资源/测试更新，未改玩法或用户世界/config/run/mods。

## 指南表格越界修正（2026-12-01）

- 用户截图长名称跨列。生产表改时间/追赶两张四列表，目标短名称，形态与产物描述放表外，格内仅短名称和数值；加速表保留。仅time_interfaces.md正文布局变化，费用/产量不改。验证interface-guide-compact-client.log及interface-guide-compact-build.log。

## 接口指南费用表（2026-12-01）

- 按用户截图补资源与离线桥接说明、生产8行/加速3档分隔表。实际生产10t每批，普通30B/1k、追赶300B/100k；聚合器均150B，10k/100k；加速128/256/512为0.5/1/2B每目标每t。明确每株作物费用、平均值非每t扣费、无限模式例外、实际向量调度而非截图5t。只指南资源更改。客户端interface-guide-table-client-final.log与费用断言通过，截图表格检查；完整build见interface-guide-table-build.log。

## 指南向量图标、横向配方与悬停修正（2026-12-01）

- 按用户图片及视频：向量页左上补向量图标；GuideMachineRecipes真实批量材料三列/格内数量/原生横向箭头/产物，刻印同样横向。GuideItemCompiler方块改原生GuidebookScene、zoom4、关闭交互工具栏，原生拾取轮廓+名称；非方块图标仅名称。仅指南改动，无机器/配方功能修改。
- guide-refinement-hover.log独立客户端五页及向量图标/四页无工具栏/真实方块悬停提示通过；guide-*.png目视格内数量/横向布局/图标/轮廓，截图未捕捉名称框，仅拾取返回验证名称。guide-refinement-build.log完整build/test通过。未动用户世界/config/run/mods。docs/txt-guide-implementation.md。
## 用户txt五篇GuideME指南（2026-12-01）

- 用户授权按Desktop/guideme.txt正文和括号要求实现，横长线为分隔线，用户确认按当前功能修正FE优先/母岩自然生长。新增time_storage/time_injector/time_engraver/vector/time_interfaces五页与目录，存储12档按容量顺序、引言复用2倍灰色右署名、应用通量灰底引用、“块状”灰底行内、指定图标和物品入口。
- GuideMachineRecipes仅展示真实BatchRecipe/TimeEngravingRecipe输入数量与输出，注入器原生Recipe；新增AE2TSItem大图标悬停与AE2TSHighlight行内灰底，仅扩展AE指南。未改机器/配方功能。txt-guide-build-final.log完整build/test过；txt-guide-client-hover.log独立客户端五页无编译错误/显示/绑定过，截图已查存储、镌刻机真实配方、向量灰底、引言与横线。早期测试getPlainText编译错修getTextContent。未模拟实体键盘长按，验证同一ItemIndex。正式包7页无测试入包。docs/txt-guide-implementation.md，用户世界/config/run/mods不变。

## 时间水晶母岩生成概率表（2026-12-01）

- 用户要求三状态表头级别/名称/概率。仅time_crystal.md新增Markdown表Ⅰ损坏50%、Ⅱ开裂40%、Ⅲ有瑕10%，名称ItemLink，注释明确每陨石中心状态概率。核对FallenStarStructure nextInt100一次/结构和FallenStarPiece <50/<90，非晶簇概率。time-crystal-guide-table-build.log完整build/test通过；无Java/配方/世界改，未重启客户端。

## 时间水晶指南引言排版与十入口（2026-12-01）

- 用户要求灰色2倍引言、署名最右、下分隔线，四母岩/四生长阶段/粉共用页。新增客户端GuideQuoteCompiler的AE2TSQuote与GuideQuoteExtensionMixin仅扩展AE指南createGuide；GuideME字体fontScale2/GRAY，正文块解析、署名段落RIGHT，全宽随屏适配。time_crystal.md十item_ids/块级引言/横线，正文保留。
- guide-quote-client-corrected.log实际独立客户端通过十入口索引/编译/GRAY2x/署名RIGHT2x，guide-quote.png已目视无红错误、图标顺序/灰字/右署名/横线正确。早期脚本重复开世界与行内块断言、块级内容误用flow产生红错误均已修，未当最终证据。guide-quote-build-final.log完整build/test；用户世界/config/run/mods未改。GuideME compileOnly21.1.1不新增运行库；现由AE既有GuideME提供。docs/time-crystal-guide.md追加记录。

## 时间水晶GuideME首篇（2026-12-01）

- 用户明确指南为长按G的GuideME，正文由用户自己写。新增assets/ae2ts/ae2guide/index.md及time_crystal.md，原生AE指南目录；顶部时间水晶→熵增无瑕母岩（用户确认“无限母岩”指它），灰色引言“时间似潮水般奔涌 -蓝猫”。用户正文仅分段标点整理，结构ID按注册修正为ae2ts:fallen_star；绑定时间水晶+四种母岩item_ids。
- time-crystal-guide-build.log完整build/test通过，静态核对物品ID/结构资源及成品两页打包，time-crystal-guide-package.json记录SHA。未改Java/配方/用户世界/config/run/mods，未开客户端，未声称实际长按与渲染目视验收。docs/time-crystal-guide.md。后续正文继续由用户提供，不自行扩写章节。

## 用户提供Twinstar-1.20.1源码继续虚拟构建（2026-12-01）

- 输入D:/D/Twinstar-1.20.1/Twinstar-1.20.1，缺完整上级Gradle工程，纯规划35源文件逐字节复制至build/twinstar-latest-tds后Java21 --release17编译62核心class，source-integrity.json全同；不改第三方源目录、不改变AE2TS游戏版本、不整合第三方实现。独立twinstar-user-core.jar仅诊断非游戏模组。
- 对比旧GVT内嵌核心javap指令，61/62类完全相同，常量池归一后仅Amount.ceilDiv的Math.ceilDiv→负floorDiv兼容变化；TheoryLayer/ExactSimplex/PolicyCycles/DemandPass/Rational均同。小对照4预期结果/4收支/3完整前缀通过。
- 原TDS5319样板实跑323785ms约5分24秒，CPU314.6875s仍flush→computeMined→grows→ExactSimplex→BigInteger gcd，未到Planner.order，主动结束；559材料569配方560×1690表与前次相同。未完成整单、未得最终缺料、非无解证明、非引擎Deadline超时；条件63叶子外供未到下单，不能当已测。日志/双采样/对比/复测程序及observation-results.json均build/twinstar-latest-tds，docs/twinstar-latest-source-tds-20261201.md。诊断进程结束；现有成品仍e9a272a4…64a91，用户世界/config/run/mods不变。

## GeckoLib前置与后续动画开发约定（2026-12-01）

- 用户明确要求GeckoLib作为必需前置，最低4.9.2，允许Minecraft 1.21.1 / NeoForge适配的更高版本；不得因此升级Minecraft。元数据geckolib required/BOTH/AFTER，范围[4.9.2,)；开发依赖使用用户提供4.9.6独立JAR，不内嵌进成品。
- 后续新动画及动画改造须使用GeckoLib辅助开发，结合模型/骨骼/关键帧与状态控制；程序生成的几何和特殊效果按实际需要与其配合。此次仅加入前置和开发依赖，不自动重写既有动画。保留现有造型/贴图/机器行为；新的视觉修改按具体任务验收。
- geckolib-required-build.log完整build/test通过；geckolib-required-smoke-final.log实际成品+4.9.6独立服务端12项通过，进程结束。首次测试插件输出目录错误No test functions已修复，未计成功。package-check.json2421条目仅META-INF/neoforge.mods.toml变化，全部class和其他资源逐字节一致，库不内嵌。docs/geckolib-required-dependency.md；成品SHA256 e9a272a48d8f200f472ea7b5073be64daa655a201cda6337be94522ba2d64a91。未改用户世界/config/run/mods，无视觉改动未开客户端；4.9.2仅声明下限，本次实际验证4.9.6。

## AE2 GVT双星CPU虚拟TDS验证（2026-12-01）

- 用户要求用Downloads/ae2_gvt-21.0.0.4-beta.jar双星CPU虚拟构建原plansnapshot_tds.json。外包SHA4a7e3c5b…471566，快照仍16fa2f50…d53852；直接调用内嵌未修改twinstar_core21.0.1.1（SHAb0579281…a4aaa），没有换用AE2TS算法。
- build/gvt-tds-virtual独立适配器5319样板/11704身份/8636行库存合并8625，id/meta/字面NBT保留，rawSlots替代，returns显式操作末副产物，不猜返还映射/无限库存。虚拟外部供应器与充足CPU容量，非旧版工作台/物理机器实测。
- 完整原有限库存进程观察643668ms约10分44秒，CPU635.375s，仍TheoryLayer.flush→computeMined→grows→ExactSimplex有理数pivot/BigInteger gcd，未到Planner.order，主动终止。拓扑诊断559材料569配方源循环、560×1690单纯形表。此预处理不读库存/外供标记且无Deadline；原服务flush后才启软1秒硬2秒。不能称双星成功、不能称引擎下单超时或无解。63类条件外供下单未执行，不能假称已测。
- 有限成功/缺料/明确外供/两配方增产小循环四对照总收支通过，三个完整计划独立非负前缀通过。observation-results.json/thread采样/graph-diagnostic.json/完整性及复测程序，docs/gvt-twinstar-tds-virtual-20261201.md。测试进程已结束；生产Java/Gradle/成品/用户世界/config/run/mods不变，成品仍c4f46478…f60。

## 时间专用共享循环联合求解交付（2026-11-30）

- 用户最新限定大循环/快速计算仅时间规划。Joint入口timePlanning门控；Snapshot普通默认原主产物查询，时间显式重载增量扫描全目录/副产物/输出库存，原键数预算保持；TimePlanning传模式。联合SCC共享需求/完整输出耦合、ojAlgo候选+BigInteger闭包/整数守恒，反馈局部顺序搜索保LinkedHashSet确定次序；真实前缀重算used/emitted/surplus，保现有Schedule/CPU。符号数量不可展开走旧路，不按ID特判，不虚构外供，全部输入计容量。
- 最终tds-time-only-release.log/results三次时间规划完整，纯规划13247/10215/8923ms原15秒，2469配方3292批，独立逐批前缀/次数/余料/新增1书过。用户说有外供但种类未知，因此测试明确63类无生产者叶子canEmit假设，非实际供料确认；生产仅真实canEmit授权。严格有限快照有不可解权值证明，不能宣称原有限库存完成。旧版身份/returns/工作台限制仍在，未整合包物理机器实测。
- joint-time-regression-release.log124项全过；joint-time-compat-final.log真实AAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3+Geckolib54项全过，含真实网络副产物时间快照/普通隔离。joint-time-build.log完整build/test过；joint-packaged-smoke-final.log实际成品JAR无额外数学库12项全过，测试包名冲突首次失败修后验收。所有进程已结束。
- joint-time-package.json2262条目仅Planner家族/TimePlanning/新JointMaterialPlanner及内嵌MIT ojAlgo55.2.0/许可证变，其余class和全部原配方/资源/贴图/蓝图字节保持，无测试入包。库仅改MANIFEST Automatic-Module-Name，其余库条目一致。docs/time-joint-planner-release.md。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 c4f464787541b65ef6e838201bfb9bc90dcdc37973d09da633ce5897d8333f60。只build独立世界，未动用户世界/config/run/mods，无视觉改动未启客户端。

## 持续共享循环联合求解：条件外供离线首次成功，Java接入中（2026-11-30）

- 暂停后用户收窄范围：大循环/快速计算只保证时间规划，原版模式不适配；用户已说继续。工具goal仍paused但禁止用update_goal主动resume，只继续授权工作。已将Joint入口timePlanning门控，Snapshot重载带boolean且普通默认不扫全catalog，TimePlanning传模式；普通保旧路径。
- time-only-first三次complete+integerPrefixReplay passed（elapsed15887/7541/1387含独立审计，现新增planningElapsedMs区分），测试硬断言成功。稳定focus保LinkedHashSet次序。Snapshot时间模式enqueue全输出避免worker副产物库存未快照，catalog按maxKeys限制。容量新路径按全部配方输入而非仅used统计。
- joint-time-compat.log真实AAE/AE2LT/Thunderbolt/Geckolib52全过（新增普通不入Joint测试已编译）。又新增32段Joint环有限种子/明确外供边界测试，当前joint-time-regression-release.log/session23390运行中，未出现失败。接下来串行TDS最终cold3次、compat含新边界、build/package/jarJar运行验收。
- MIT许可已从Maven sources头逐字提取libs/ojalgo-LICENSE.txt及src/main/resources/META-INF/licenses/ojalgo-LICENSE.txt，原GitHub请求失败后Maven成功。无新Jar交付，目标未完成。

- 继续进度：Java独立库加载用neoForge.runs.gameTestServer.additionalRuntimeClasspathConfiguration解决；third/direct/primary-scc/rounding日志诊断完成均未整单成功。已改单配方组件直接整数算术，SCC仅主输出依赖（副产物仍收支/重放）恢复473键482配方。JointMaterialPlanner整数舍入停滞后精确补缺生产者、NumberContext精度实验；最新tds-joint-java-precision.log进程运行中(session52953)，需读JOINT_REPAIR/最终results，未build新正式JAR。仍ae2ts.jointPlannerExperiment隔离。不要与相同源集/世界并发运行；上一rounding已结束。新增tools/tds_verify_schedule独立验证成功、tds_compressed_replay及3项新测试+旧6测试通过；external-supply.json明确条件非已确认源。生产JointMaterialPlanner需继续重构/测试，暂不启默认。
- 最新覆盖上行运行状态：precision15秒两次超时，45秒在JOINT_REPAIR32轮每轮少量进展时主动结束，已改同轮所有整数赤字补差（先前仅一个）。当前运行build/tds-joint-java-all-deficits.log，exec session70194；需接着读结果。完整目标仍active，不能标完成。实验入口仍关闭默认，正式JAR未重打。
- 再更新：all-deficits仍每LP轮缓慢增加，15秒首次未完成；已结束进程，加入solve内4096步精确整数赤字闭包（原局部候选仅数值，闭包逐次按gain补配方并更新整个unit精确收支）。新build/tds-joint-java-exact-closure.log/session64978运行中。仍需实际成功/回归，未默认启用。
- exact-closure现已结束：473组只一次LP后整数闭包继续后续组件，但最终仍return null后旧算法15/15/45秒全部超时（非Java成功）。新增JOINT_COUNTS_READY/JOINT_ORDER日志定位是leaf/排序失败；当前build/tds-joint-java-order-trace.log/session40136运行中。生产最新已编译，不能发布，未默认启用。需要继续复核说法：越过473组不等于整个配比已完成，最后仍fallback。
- order-trace确认JOINT_COUNTS_READY与128顺序均失败后fallback；已结束，改4类顺序（按组件、按组件+内部净增益、两全局shuffle），最新build/tds-joint-java-gain-order.log/session72586运行中。别重新问外供，用户未知，保持明确条件模拟与Source.canEmit。下一步可输出候选给测试端比较与离线成功配比/调度，并加失败约束反馈或组件内安全预留；不能因离线成功就mark goal complete。
- gain-order同样2467活跃配方/128排序失败；已结束。当前tds-joint-java-export.log/session32067运行中；新增private diagnosticCounts/jointDiagnostic及TdsSnapshotGameTests反射导出joint-java-candidate.json（正式不写文件）用于和离线2463成功候选对比。生产默认仍关闭；未发布。
- export已结束；对照发现离线成功使用3071多输出配方供应次产物，而Source主产物索引漏路线。新增Source.allPatterns默认空、Joint完整产物索引、测试Fixture返回全样板且外供只对所有产物均无生产者的叶子。Snapshot正式尚未实现allPatterns（需要可增量安全扫描getCraftables），不能假装正式已支持。secondary编译变量index冲突已修；当前tds-joint-java-secondary-final.log/session3353运行中。仍goal active。
- secondary-final三次到JOINT_UNFUNDED need747650（不是外部leaf，而副产物有生产者但未分配该配方组），未成功。现将同配方所有输出双向耦合至同SCC以共享整向量，输入仍primary依赖；当前tds-joint-java-coupled-output.log/session53697运行。上一已结束。完整输出耦合可能扩大SCC需继续验证，不宣称473规模维持。
- coupled-output已结束仍排序失败；最新Java候选2469活跃/91216355455次，无内部收支赤字。已由tools临时转build/tds-java-offline-order/candidate-plan.json和supply.json，tools/tds_order_search.py独立重放搜索build/tds-java-offline-order-search.log/session79157运行；144候选52阻塞，比旧Java排序更少但未成。Java排序尝试上限改512尚未重编译测试。继续任务应读这一搜索后推进失败反馈/路线联合，正式Snapshot allPatterns仍待实现，后端依赖/JAR/全回归未验收。
- 300顺序已结束，长搜索3000候选build/tds-java-offline-order-search-long.log/session34974仍运行；412候选最佳45阻塞。新tools/tds_order_search.py第四参数指定尝试次数。当前无GameTest运行。可按best阻塞资源反馈seed约束重解，而非无限加随机尝试。严格有限库存不可解证明、63类外供条件离线成功、Java未成功三者需明确区分。
- 重大新证据：把原离线成功rank按patternIndex映射Java候选，独立精确重放Java2469配方/91216355455次成功28轮！build/tds-java-offline-order/success.json与independent-verification.json。依赖同63叶子外供假设。两长随机搜索已结束。证明Java配比可执行，剩正式搜索需自发现顺序，禁止把该rank硬编码生产。当前Java增加2048有界顺序尝试（仍全局预算），优化成功账本重建用IdentityHashMap；build/tds-joint-java-order-expanded.log/session71335运行。仍未自动Java成功/未默认启用/未发布。
- order-expanded15秒未完成，45阶段约592尝试仍失败已结束。新增blockedCount反馈、保留bestOrder在其附近1..17交换且每3轮探索新序，当前build/tds-joint-java-local-order.log/session58684运行。需继续读JOINT_BEST/状态；所有游戏实验仍可能需要精确循环压缩，当前Java512轮无压缩，Python成功28轮无重复。未完成目标。
- local-order已结束：最佳39阻塞，未成功。现追加同阻塞数以剩操作数评优，且交换集中在阻塞配方/其输入生产者；setBlocked记录focus。最新build/tds-joint-java-focus-order.log/session68411运行中。注意focus含未活跃producer，shuffled.indexOf可能-1，若触发需过滤order.contains或仅counts>0。目标active未完，正式JAR仍旧。
- focus-order确有Index-1失败，过滤为diagnosticCounts>0已修；tds-joint-java-focus-filtered.log正式Java三次完整成功！普通2617ms/时间1629ms/1503ms，2469配方，missing0，conservationAudit passed。仍测试Source对所有不可生产叶子canEmit假设，非真实外供确认。后已默认启Joint（disableJointPlanner可禁），Source包装复用recipes查询缓存、符号量toBigInteger失败保原路线；Snapshot新增getCraftables增量catalog、全输出producer索引/allPatterns。build.gradle实现+jarJar本地ojalgo且所有run额外runtime。需要安全审计Snapshot副产物/预算/失败退回、bytes及CPU兼容。
- 第一regression有10失败，多数符号展开和一次重复查询；已修符号捕获与Source缓存。最新build/joint-planner-regression-final.log/session5049运行。前缀TDS测试新增独立逐批整数重放/外供清单，但tds-joint-java-prefix-final.log因并发compile主class暂缺BrainInterfaceItem$LinkHandler启动失败（Gradle仍exit0，绝不能当成功）；必须待regression结束后串行重跑TDS！不要并发任何Gradle编译/启动。未build新正式JAR未发布，goal仍active，后续需compat/build/package/license。
- regression-final已全部122通过（1.441min），默认启新Joint与Snapshot索引后通过。当前串行build/tds-joint-java-prefix-verified.log/session99855运行，需检查三次complete+integerPrefixReplay。接下来compat51、fullbuild、jarJar内库与许可证/包diff核验和文档/AGENTS收尾。正式新JAR尚未生成。
- prefix-verified完成：普通15s超时（Joint replay栈），时间3223ms/1494ms complete且integerPrefixReplay通过。根因可能Set.copyOf(focus)无确定遍历，固定随机种子仍不稳定；改Collections.unmodifiableSet(LinkedHashSet)保顺序。当前tds-joint-java-deterministic.log/session93510运行。需检查跨进程稳定性，尚未最终成功验收或goal complete。

- 用户要求一直优化直到跑通；创建active goal。用户确认有无限源或外供但种类未知。不可把未知资源认定无限；仅离线显式63类叶子外供条件实验，生产只Source.canEmit。有限库存精确证明tds-exact-flow-certificate/results.json：全部5320变体净非正有理权值，原库存2/93125<目标1；不适用于未导出外供。
- tools/tds_global_flow_probe.py全输出生产者闭包3119列4210键、LP整数修补得到2463活跃配方/91203432359操作；顺序搜索确定种子1739，第92候选25轮全部完成。tds-order-search/results.json与independent-verification.json独立逐步按原样板核对输入变体/显式返还/前缀非负/次数/新增1书成功。条件外供63类见tds-global-conditional/results.json，非真实外供确认或最小集合，非正式Java/物理机器成功。
- 新JointMaterialPlanner.java及ExactCraftingPlanner实验入口由ae2ts.jointPlannerExperiment隔离，尚未默认启用；build.gradle加本地MIT ojalgo55.2.0实现/jarJar，libs已下载，需继续核查包装/许可与运行类路径。Source替代候选不支持时跳过该样板保原fallback。Java473键482配方实验未缩放约206ms候选，缩放误拒绝已识别，整图后端超预算。
- TdsSnapshotGameTests新增仅测试ae2ts.tdsExternalLeaves；build/tds-shared-schedule.gradle启实验/外供/额外runtime库，独立build世界。首两次缺ojalgo类后修additionalRuntimeClasspathConfiguration；第三次tds-joint-java-third.log运行中，首普通15s拒绝，仍待时间15/45结果。后续需trace定位耗时、完成Java真正成功与回归/打包后再发布，当前正式JAR仍a1eeb9f…713b，未交付实验Jar。9项离线测试通过。docs/tds-joint-progress.md。

## 参考数据能源与AE2E的共享种子调度回溯（2026-11-30）

- 用户提供DataEnergistics-1.21源码要求优化共享材料规划。只读参考实际嵌套目录Trinity联合循环/整数候选验证/CPU执行准入及AE2E凝聚图/启动验证；未复制第三方源码、未加运行依赖。仅ExactCraftingPlanner生产改动：固定配比下按真实内部库存回溯可执行顺序，最多16类/512状态/128段，最大批与单次候选，调用内剩余次数失败缓存；成功重算全资源前缀种子并严格核对原net，失败保守回退，外部耗材仍真实支付，保持原预算/取消/CPU。
- 新反例2A，A→B三次、A→C一次、B+C→4A一次，旧最大批抢光共享种子；新顺序逐次整数重放无补种完成2A+2B。shared-schedule-regression-final.log122项全过；shared-schedule-compat.log真实AAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3+Geckolib51项全过；shared-schedule-build.log完整build/test通过。
- TDS最终tds-shared-schedule-final.log/results：普通15s15113ms148487访问80550节点，时间15s15015ms95503访问80395节点，时间45s45001ms307163访问80617节点，均时间拒绝未完成。仍3371→181→5043→3800共享环，未实现整SCC联合次数/路线及失败约束反馈，不宣称完整TDS成功或固定提速。45s仅测试临时恢复；初次源集并发冲突缺测试类后改独立tdsSharedTests复测。
- shared-schedule-package.json2254条目仅Planner与内部Walk元数据变化，其他全部class/资源/配方/贴图/蓝图逐字节保持，无测试入包。只build独立世界/第三方副本，未改用户世界/config/run/mods，无视觉改动未启客户端。docs/shared-material-schedule-reference.md。JAR SHA256 a1eeb9f1d522425358841fe4fbb003228881dfe447372bb7119a611a5c2a713b。

## 长循环发现与重复候选优化（2026-11-30）

- 用户要求通用优化大循环。仅ExactCraftingPlanner：非根材料足库存/余料直接原takeStored精确扣；唯一生产者/唯一环内依赖线性发现长环≤原深128，原分支枚举预算不增；当前库存schedule完全相同Cycle调用内去重；首次无新增缺料且有整数见证可行环即接受，不再全旋转成本比较，不保证全局最省。无ID特判/缺料供给/预算放大。
- cycle-long-regression.log121项全过，新增17/32/64段×普通时间逐次重放/无种拒绝、五段A→4B→C→64D→E→A各种种子/两模式及守恒；原模板实际CPU1000/赛特斯/欧拉/空间/9000配方/算术保持。cycle-long-compat.log真实AAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3+Geckolib50全过；cycle-long-build.log完整build/test过。
- TDS最终tds-cycle-long-results.json/log：普通15s15047ms94525访问80395节点，时间15s15011ms90148访问80161节点，时间45s45013ms194576访问80609节点，均时间预算拒绝，未完成整单，不能声称大共享环轻松规划。最后仍3371→181→5043→3800，45秒2914compilehits/83789Source查询，库存状态相关共享循环重。采样/JIT/并发负载非固定性能承诺。45秒仅测试临时finally恢复，旧快照语义限制保持。
- cycle-long-package.json2254条目仅Planner及4内部class变（Cycle javap全文相同仅元数据），其他全部class/配方/贴图/蓝图资源逐字节保持，无测试入包。只build独立世界/第三方副本，无用户世界/config/run/mods改，无视觉改动未启客户端。docs/long-cycle-search-optimization.md。SHA256 88c460f7cd1828e4ec61a050a3d3b355fea23eb9a8d5438bb8893fa2ed360559。
## 当前TDS再次虚拟规划与卡点采样（2026-11-30）

- 用户重给plansnapshot_tds.json，字节/SHA16fa…53852与旧相同。现生产ExactCraftingPlanner只读虚拟旧身份/returns显式/不推断无限原限制保持，build/tds-current-20261130独立世界，生产Java/JAR/配置/用户世界未改。
- 本次普通15s15029ms95081访问70843节点、时间15s15002ms91483访问64478节点、时间45s45002ms122688访问80396节点，全部时间预算拒绝，不是成功计划。45秒仅测试临时覆盖finally恢复。Source7276/7216/14753，时间45s109早退9compilehits。诊断GameTest过只表示记录完成。
- 前段3371→1979/746→3088/5253多普通路线，5218→2540→1422→4318反复。约18s转3371→181→5043→3800，共享trinity/ascended_fluix循环；25.151~41.877s32检查点节点恒79065、访问107153→116367，持续旧子图试算非死锁。42s后再展开awakened_fulcrum，末仍3800/trinity_ingot。栈trySeededCycle外部耗材/重放/scaleDelta，递归栈样本非耗时百分比。
- focused独立原库存新增1：5218完整64ms1任务，3800完整15ms1任务，1459完整12ms2任务；3371缺料3637ms766任务，otherwordly_tears_bottle20/demonic_elixir_bottle100，四次收支审计过。缺料非整单最终/备选无解证明。采样/JIT/并发负载不作性能承诺。
- docs/tds-current-profile-20261130.md及两独立目录results原始证据。JAR SHA仍1b74d2b179ec117d8954e5fcf575df96b07bd13bcb475994be9e6bbc46c6286f。下一步有状态子问题复用/共享SCC联合可执行求解，不能只加预算。
## 三台机器Shift装卡与AE内存卡输出设置（2026-11-30）

- 用户授权注入器/镌刻机/装配单元适配。新增MachineInteraction拦RightClickBlock事件：Shift普通/超时空卡每次1张真实入槽，四槽及一超时空规则原校验，满槽/重复不扣；普通右键仍原菜单。AE内存卡Shift保存/普通应用，两项输出开关+相对六面mask跨三机通用，使用原AE EXPORTED_SETTINGS/SOURCE组件可正常清空，不复制物品/卡/能源/进度，空/无关/非法设置拒绝。权限与事件禁用保持。
- machine-interaction-server.log14项GameTest全过，新增真实事件总线三机装卡/满槽/重复/权限/NBT、真实AE内存卡跨机保存应用/NBT/无复制/清空/无关卡拒绝，原加工订单保持。machine-interaction-build.log完整build/test过。无视觉改动未开客户端。仅build独立世界，无用户世界/config/run/mods改。
- machine-interaction-package.json2254条目新增MachineInteraction+Access，仅中英各1设置名，其余全部原class和资源/配方/贴图/蓝图逐字节保持，无测试入包。docs/machine-card-and-memory-interaction.md。SHA256 1b74d2b179ec117d8954e5fcf575df96b07bd13bcb475994be9e6bbc46c6286f。
## 同面多目标向量连续连接（2026-11-30）

- 用户明确要求同一面多个目标/创建源端口后连续连。VectorConnections删除reserve/connect/load源面唯一限制，保同接口目标面去重/自连/片状拒绝/权限。VectorItem成功后同源面预留下一稳定编号并保持tool选择，Shift空气或其他接口取消只删当前未配对；三档共用，无NBT/协议变更。中英成功/选面提示各2更新。
- vector-multitarget-server-final.log96项GameTest全过：三档真实玩家连续两目标/重复保留pending/独立工具/真实空气取消/权限/NBT-wire，12同面目标设置独立/重载全保/逐条断开；原工作时间/128×与高档/返回/资源预算回归保持。首轮95通过后补12目标。无渲染改动未开客户端。只build独立世界，未改用户世界/config/run/mods。
- vector-multitarget-build.log完整build/test过；package.json2252条目仅VectorConnections/VectorItem+中英各2提示变化，所有其他class/资源/配方/贴图/蓝图逐字节保持，无测试入包。docs/vector-continuous-multiple-targets.md。SHA256 be636baf783592a61069763b09dc9c2a45bd70a0646f69f350fd878a4a9b1385。
## 监测资源名误显示包裹通用堆栈修复（2026-11-30）

- 用户截图熔岩标题显示包裹通用堆栈。仅SpacetimeInventoryScreen标题从marker解AEKey读getDisplayName，无法解析回原物品名，空槽提示保持。流体/时间/FE等通用标记共用，无资源ID特判，不改标记/账本/传输。
- monitor-name-client.log实际独立客户端重试通过：真实熔岩标记解析本地化熔岩且与wrapper名不同，最终unified-fluid-menu.png已目视标题熔岩；原五级JEI/真实单份编码/B同步回归通过。首轮NeoForge初始化窗口FileSystemNotFoundException未进测试保留崩溃报告，重试成功。完整build/test通过monitor-name-build.log。
- monitor-name-package.json2252条目仅SpacetimeInventoryScreen.class变化，其余class和所有资源/配方/贴图/蓝图逐字节保持，无测试入包。仅build独立副本，未改用户世界/config/run/mods。docs/monitor-resource-name-fix.md。成品SHA256 51502f69cd579407fc65d5b4287784054350785fd05723effd7bd0a14d8696f0。
## 终端B面板、JEI统一适用机器、配方能耗与网络FE优先（2026-11-30）

- 用户截图库存提示已B、方块面板仍mB。TerminalFlowDisplay按AEKey将流体/时间库存与净速率除1000并标B；SpacetimeInventoryScreen所选总量/速率/关联库存相同换算，原始网络账本不改，1mB=0.001B，物品/FE不缩放。
- 五级加工JEI只注册本级配方一次，低阶类别左侧适用机器5/4/3/2/1，原单份转移保持。按用户最终截图删除下方机器图标+耗时+最大并行说明，保左侧与FE能耗/时间费用，结构预览不改。
- 用户确认原能耗换算FE后末位0先÷10再÷16，其余÷16。MachineRecipeEnergy在TierRecipeCatalog.Entry统一一次折减，81920FE→512、16M→100k、17→1.0625，不改材料/时间/产量/并行/配方JSON。已有网络任务未付余额及已付不追溯；新任务沿新费用。
- MachineNetworkEnergy可选隔离真实appflux:fe，小机缓冲/网络大机优先扣FE、余缺AE补差，小于1FE用AE保精确，未安装直接AE。unified-machines-server.log16项、真实AppliedFlux2.1.5+Glodium2.2共载flux.log23项全过，含费用/实际512FE订单返网/有限FE优先补差/本地缓冲/原机器NBT订单终端回归。初测试源引用比较错误修完整key相等，未放宽业务。
- unified-machines-client.log/result实际客户端五级JEI左侧/无重复/真实编码/正面同步201.7K B/详细B/s通过，最终两JEI截图目视说明已删除，面板镜头裁数量仅同步断言不作目视通过。完整build/test通过unified-machines-build.log；仅build独立副本，无用户世界/config/run/mods改。
- unified-machines-package.json2252条目指定11class+4新增，其余全部class及资源/配方/贴图/蓝图逐字节一致，Snapshot内部javap相同仅元数据，无测试入包。docs/unified-machine-recipes-energy.md。JAR SHA256 c1e90057f6d388e64adeb549719ddba5ae99ceec29ed64045af0961c7aebddd6。
## 片状接口默认输入与倍率加速自冲突修复（2026-11-29）

- 用户片状时间接口点128×很多机器无效。真实默认BOTH输入+菜单点击复现熔炉只原生1次：输出TIME而输入仍收集，WorkTimeAcceleration拒绝。仅TimeTechInterfacePart.transfersTime在有效时间输出时暂停自身时间输入，保原设置，取消恢复；旧NBT自动生效，物品流体IO/费用/倍率/其他接口冲突/CPU与分子排除不变。
- part-acceleration-before.log新增真实菜单熔炉断言修前失败；宽旧测试另33项含配置门槛/离线频道旧断言失败，未归因或扩修。最终专项排除无关配置门槛/频道能源信号测试，part-acceleration-final.log95项全部过：默认128×真实推进/500mB/取消/NBT，原未知ticker/三高档/跨接口冲突/返回库存收集。完整build/test通过part-acceleration-build.log。只build独立世界，未动用户世界/config/run/mods，无视觉改动未启客户端；非所有第三方机器实测。
- part-acceleration-package.json2248条目仅TimeTechInterfacePart及$1变化，$1 javap指令全文相同仅调试行号；其余全部class/配方/贴图/蓝图逐字节保持，无测试入包。docs/part-interface-acceleration-fix.md。成品SHA256 8292e2f2dbdca4d683a1c10769ae5a3e17ab9face89c61bc431d16b988484689。
## 机器最大并行与缺料收料修复（2026-11-29）

- 用户纠正跨级×16为最大同时加工份数。TierLocalWork按库存完整份数1..上限启动、固定本轮份数并NBT保存；完整配方优先，不被缺料高阶配方覆盖。解决真实59金块+4超时空卡处理器不工作。普通缺料不预收输入，旧staged在空槽恢复；单份大于槽容量仍保分段收料。
- JEI/真实样板转移改单份并另显最大并行；TierNetworkWork本来支持未满批，字节保持，旧放大样板兼容。保先前每轮基础能源、时间按实际份数和跨级÷4耗时。
- CreativeTimeScreenMixin复用库存格子/提示钩子，所有AE库存终端液体显示B，1000mB=1B、1mB=0.001B；FluidBucketDisplay只显示不动存量。
- machine-parallel-server.log14项GameTest全过，含真实处理器/水晶缺料/7旧缓存恢复/1与17份/上限16与余料/NBT及原网络订单能源大数回归。machine-parallel-client.log实际客户端五级JEI及真实编码均单份，变换后屏幕钩子B转换通过。只build独立副本，未改用户世界/config/run/mods。
- machine-parallel-build.log完整build/test通过。machine-parallel-package.json2248条目仅本轮指定9条变化+1新显示class，所有其他class（含欧拉优化）及配方/蓝图/贴图逐字节保持，无测试入包。docs/machine-parallel-and-visible-input-fix.md。成品SHA256 8e076324c515ad1191db3089a92897775a21de3deebe825325f5898658323edf。
## 欧拉核心65536物理发配与大批量交接（2026-11-29）

- 用户CPU对比后要求欧拉访问次数65536/单次材料极高；按上下文落实全池每tick65536物理发配（原256），不是改Exact规划100万访问/15秒预算。子订单公平共享，同tick重复不刷新；外部批量回调期间同池禁止重入发配。
- 新EulerBatchDispatch仅欧拉普通AEProcessingPattern、非自输入输出/容器/有序循环，对明确Receiver或真实可选Thunderbolt IBatchCraftingProvider批量契约一次算术交接；按其返回未接收份数结算，单次份数取任务/已预留有限材料/真实容量/能源/long输入输出界限。未知普通机器保持原push，实时无限源保持原事务路径；工作台/循环/立即/空间语义保留，无第三方硬依赖。
- 原生和Exact交接前预留材料/任务/在途，部分拒收返还；异常归属不确定暂停而非擅自退款，Exact失败标记持久化禁止解除暂停后自动重投。原生HEAD提前返回须当场扣共享额度，首兼容测试发现漏扣后修复。能源double全满足直接保整数copies，修首近long测试反除丢份；NBT数值比较修夹具。
- euler-throughput-regression.log119项全过含原空间批量/阵列工作台/立即/循环/模板/赛特斯/60生成环/9000配方/算术；euler-throughput-compat.log真实Thunderbolt2.0.3+AE2LT2.1.3+Geckolib10项全过，原生/Exact30亿份7铁→2金一次交接210亿铁等待60亿金并实际网返还完成、near-long/partial/存档/歧义暂停/真实可选契约余11份/两子订单实际同tick合计65536次push。供应器模拟返还非完整整合包机器吞吐，未开图形客户端。只build独立世界与第三方副本，未改用户世界/config/run/mods。
- euler-throughput-build.log完整build/test通过；package.json2247条目仅TimeArrayCraftingCpu/ExactCpuJob/TimeArrayCpuSchedulingMixin及新EulerBatchDispatch四class加入，其余所有class/资源/配方/蓝图/贴图逐字节同前，无测试入包。docs/euler-throughput-65536.md。JAR SHA256 1daba0cac8d8b8160ac9b82114efb40ebb1c95f042d5f8516f98be6a4d0add8f。

## 巨树扩展物品/流体/时间/闪电/数据流产出（2026-11-29）

- 用户要求fluid/coals/circuits/nuggets/mushroom/crops/animal_food/两类AE染色球/MEK pellets/普通奇点/时间/闪电/数据流。Products增加对应标签及子标签、蘑菇/动物食物单复数兼容、minecraft:coals、ae2:singularity；全部非空源流体去流动重复。每20t每资源1G基础单位，流体与时间为1G mB=100万B。两档LightningKey按已注册ae2lt:lightning codec解析；DE本机3.4.5源码确认digitalization/resource=data_energistics:data_flow，兼容独立data_flow空codec且严验返回ID，无第三方硬依赖。
- Production遍历共享AEKey目录；TimeNetworkAccess/TimeNetworkStorageMixin仅额外允许成型联网活跃巨树存入时间，提取权限与时间仅入批准盘限制保持；不改配方/世界/结构/贴图/存档格式。未安装第三方不伪造其资源，满库拒收无欠账。
- yggdrasil-expanded-server.log基础42项，yggdrasil-expanded-compat.log真实Mekanism10.7.19.85+AE2LT2.1.3+Thunderbolt2.0.3+Geckolib42项全过，含真实MEK三球/32染色球/普通奇点/所有源流体/闪电两档、宇宙盘1G→2G、有限时间流体盘、long边界/部分拒收/缓存重载/权限与原树及时间盘回归。数据能源没有可运行JAR，仅源码协议夹具与真实存盘验证，非完整DE共载验收。无视觉改动未开图形客户端。
- yggdrasil-expanded-build.log完整build/test；package.json核验2243条目仅Products/Production/TimeNetworkAccess/TimeNetworkStorageMixin四class变化，其他所有class/配方/资源/蓝图/贴图逐字节一致，无测试入包。仅build独立世界/第三方副本，未改用户世界/config/run/mods。docs/yggdrasil-production.md。JAR SHA256 76cb0b9aea486a02ef413286016f719add4c35a9d7d55329abdd628e97c8d86d。

## 样板编码终端与BatchCraft同步编号冲突修复（2026-11-29）

- 用户22222.mp4及Infinity Legacy II私货版日志：在线终端右键无反应，每次PatternEncodingTermMenu构造报same sync id twice:30000。实际BatchCraft1.0.3在子类30000..30008，与本CreativeTimeMenuMixin父MEStorageMenu的30000撞号；无线WETMenu继承同菜单受影响。
- 仅CreativeTimeMenuMixin创造时间显示GuiSync移28760，整合包409 JAR扫描未发现该编号占用，不吞校验/不改第三方/无存档变更。两端应同版本。
- pattern-terminal-batch-reproduced.log实际客户端复现同异常；pattern-terminal-focused.log真实BatchCraft1.0.3+AE2WTLib19.5.1/API+JEI独立客户端11项通过：有线真实打开/同步、无线物品use打开WETMenu并持续渲染、双菜单实际编码、创造时间标记同步及移除清除，wired/wireless截图已目视。工程AE19.2.17，用户19.2.18；非完整409模组验收。全run/mods副本修后尝试在菜单测试前旧世界物品包CompoundTag并发异常断开，未当通过证据，无扩修。
- 完整build/test通过pattern-terminal-build.log；pattern-terminal-package.json2243条目只CreativeTimeMenuMixin.class变化，其余所有class/配方/贴图/蓝图字节相同，无测试入包。仅build独立世界/副本，未改用户世界/config/整合包/run/mods。docs/pattern-terminal-sync-compatibility.md。成品SHA256 2b6dc705e943b8fd1745284329b55424fef8eaef0f7ab5d90e5f53b642d8f3f2。

## 闪电科技共载规划确认界面高度/表格冲突修复（2026-11-29）

- 用户截图闪电报告表格超背景/底部重叠。真实Thunderbolt2.0.3+AE2LT2.1.3只读反编译确认AE2LtCraftConfirmScreen子类自行visibleRows/imageHeight=27+23rows+64，本ExactConfirmScreenMixin在super.init强制206覆盖；TimePlanningTableLayoutMixin还重置所有确认表格5行。修前lightning-layout-before.log实际客户端失败actual206/expected160，before.png保存。
- 仅两Mixin：未进入过时间且当前非时间布局直接父类init保第三方布局；实际退出时间才恢复原style背景尺寸/锚点。表格行数仅调整原AE CraftConfirmTableRenderer准确类实例，不覆盖第三方子类。无第三方类名特判/硬依赖，无算法/配方/执行改动。
- lightning-layout-final.log实际共载Thunderbolt/AE2LT/AAE1.6.11/Geckolib副本客户端，3行160及全高18行505、缩放与缺料，CPU/start/cancel/bookmark坐标宽高和表格行数均过，lightning/large/missing截图目视无重叠。构造真实第三方screen+summary非完整整合包算法执行验收。lightning-layout-fallback-regression.log本时间→原生反复/resize回归全过，完整build/test通过lightning-layout-build.log。
- lightning-layout-package.json2243条目仅上述两class变化，其他class/资源/配方/蓝图/贴图逐字节保持，无测试入包。仅build独立世界/副本，未改用户世界/config/run/mods。docs/lightning-confirm-layout-compatibility.md。成品SHA256 978887f424eae257774117901544de6246506541aefe5dddb1fd1ef3a738877e。

## 规划关联循环按钮与全屏蓝白关系图（2026-11-28）

- 用户要求循环规划底部“关联循环”按钮，独占全屏同蓝白、材料循环关系、左键移动。新增PlanCycleGraph本次tasks二部SCC，环内配方/直接耗材副产物、自循环/多配方/缺料可见，无环不显示；以已有非空循环schedule为门槛，不猜回退原生或无见证环。ExactPlanSummary协议6附只读图，1..5读取兼容，图上限512材料/256配方/2048线，预扫4096任务/16384材料；包超900k则图降容量提示不影响原材料数据。正式数量不截，图长数字250字符截显。
- CycleGraphScreen AESubScreen保同menu订单、全窗口/JEI排除，左键画布拖动/滚轮鼠标缩放/居中/返回Esc，箭头输入→配方→输出/每次用量/整单执行次数。ExactConfirmScreen底部按钮/ChronologyView状态留位，中英各9文本。初截图重叠后节点随缩放/圆环间距修正。
- cycle-graph-client-final.log/result实际独立客户端按钮/全屏/60,35拖动/缩放/resize/返回menu/无环隐藏通过，最终graph/confirm/dragged/returned截图已目视。构造summary非完整用户整合包。cycle-graph-server.log50项GameTest全过含新增SCC/自循环/缺料/codec/非法索引及原模板CPU/赛特斯/9000配方等；最终release.log回归与build。
- cycle-graph-package.json2243条目仅指定确认/UI/两新类与中英文本变化，Planner/CPU与其他class/配方/贴图/蓝图逐字节相同，无测试入包。仅build独立世界，未改用户世界/config/run/mods。docs/planning-cycle-graph.md。成品SHA256 675d47d9164d35eb546e82dd2a06fdee3b8378fe6dfc194995c388ddf36e3a4e。

## 原版锻造模板替换开关重复候选自循环修复（2026-11-28）

- 用户要求修正模板自循环。真实AECraftingPattern启用物品替换时possibleInputs编码材料+Ingredient匹配重复，原按length!=1错拒绝→原生缺499。仅ExactCraftingPlanner新增distinctTemplates按完整GenericStack相等去重保序，Source默认/Snapshot统一，sequential/无限/稳定催化判断沿统一候选。无模板ID规则/配方修改/预算增加；真正不同材料/数量候选不合并，复杂真替代循环仍可能拒绝回退。早期尝试放开真替代被撤回，不声称通用替代循环已完成。
- TemplateCycleGameTests用真实RecipeManager原版模板复制+真实AE编码解码，物品/流体替换四组合×普通时间两模式：新增1/10/1000均仅1种子、7N钻石/N下界岩，逐次整数重放守恒；无种只缺1、少1钻石精确缺1、30亿压缩。真实网Snapshot/worker/TimePlan/确认codec/service submit/原CPU1000次发配，每次1模板7钻石1下界岩，provider模拟返2，500次在途NBT恢复后完成1001模板/耗材清零且fallback断言未触发。不是用户完整整合包分子装配室验收。
- template-cycle-server-final.log48项全过；template-cycle-compat.log实际AAE1.6.11/AE2LT2.1.3/Thunderbolt2.0.3/Geckolib同48项全过，含原60生成环/CPU阵列请求者/9000配方9001资源/算术回归。完整build/test通过template-cycle-build.log。无视觉改动未启客户端，TDS未重跑。
- template-cycle-package.json2237条目仅Planner及内部class变化，其他所有class/配方/资源/蓝图/贴图逐字节相同，无测试入包；上一轮界面补丁保留。只build独立世界和第三方副本，未改用户世界/config/run/mods。docs/template-substitution-cycle-fix.md。成品SHA256 4e13a060881579c6891dc3540c505bff6156cf1e94fed1795570cfda7a5f802a。

## 11.mp4原生规划回退界面重叠修复（2026-11-28）

- 用户录屏1000下界合金模板原生确认CPU/状态重叠及开始越界。日志同刻Reusable substitutes拒绝→原生fallback。根因WidgetContainer.populateScreen仅移动控件，本Mixin时间→原生未还原尺寸且手写坐标覆盖原bottom锚点。
- 仅ExactConfirmScreenMixin首次保存原style副本，每init恢复相关位置全部锚点/宽高/状态文字再按时间模式变换，真实按钮及滚动条尺寸双向同步，原生Start文字恢复。算法/原生fallback/模板求解保持。
- build/fallback-layout-client-final.log/result.txt实际独立客户端过pending→native simulation、ready time→native ready、反复切换/resize/按钮尺寸位置界内/共享style不变；fallback.png已目视无重叠越界。构造summary验证真实渲染非用户整合包订单实测。完整build/test通过fallback-layout-build.log。
- fallback-layout-package.json2237条目仅ExactConfirmScreenMixin.class改，其他所有class/资源/配方/贴图/蓝图逐字节相同，无测试入包。只build副本世界，未改用户世界/config/run/mods。docs/planning-fallback-layout-fix.md。成品SHA256 f5a24fb9038db70d84fe9e468a81fb24f4951ec6c5180999927c50a8fe57097d。模板带替代输入仍回退原生，未声称模板自增殖求解已修。

## 16:37:46录屏赛特斯循环真实库存缺种诊断（2026-11-28）

- 用户录屏下单1粉/普通/充能均缺料。抽帧并只读同时间run日志/世界“新的世界 (2)”样板与Cosmic盘：64库存是charged_certus_quartz_crystal，普通晶/粉均无；磨粉样板1普通晶→1粉。初看图标猜充能磨粉已纠正。三配方同原64普通+1000水→64充能、16充能+16粉+500水→64普通。无普通/粉无法点火，不是据此修改算法。
- TimeCycleEntryGameTests新增两矩阵测试。build/video-cycle-real-stock.log9项GameTest全部过：真实64充能+0种子三目标普通/时间均缺普通晶16（复现截图）；加16普通晶后三目标均完整；15普通晶只粉直接完整，普通/充能仍缺1。含旧实际CPU阵列1000粉回归；边界新矩阵仅规划非用户完整整合包实机。16不是全局最小种子证明。
- docs/certus-video-163746-diagnosis.md。只测试/文档，无生产/JAR/配方/配置/世界/run/mods改；JAR仍0d52dea982726854bb4cbe7cce1567eb3c7c27af311c20396f9f33288cb20149。用户保64充能补16普通晶或16粉可启动该环。

## 参考 AE2E 的 TDS 独立循环联合求解实验（2026-11-28）

- 用户授权参考AE2E循环算法尝试虚拟产线。只新增tools/tds_joint_cycle_probe.py、tds_scc_cycle_probe.py及六项离线单测，独立实现SCC/LP/整数批修复/真实整数重放；参考源码只build/ae2e-reference，不复制GPL实现、不运行AE2E本体。SciPy仅build/ae2e-lp-deps。保持旧身份/字面NBT/returns显式副产物/不推断无限/不重跑旧工作台限制。
- 最终build/tds-scc-cycle-final/results.json/candidate-plan.json。约16.01s含多策略重放和128轮补种诊断，非成功规划耗时。473资源最大组取得394活跃配方/1351252395操作的整数收支候选；全单2467配方/91215561120操作，70类候选缺料。显式补齐后总整数收支成立，但原库存重放失败、补齐70缺料后仍73配方任务阻塞，3998段45轮。7种顺序/预留/渐增策略及额外补种未跑通，不证明原图无解/最优/最小缺料。用户报告AE2E能规划此图，尚未复现其运行语义。
- 仍卡trinity/cuendillar/ascended_fluix/echo_warren/resounding_warren共享种子与顺序。下步需启动失败约束反馈联合求解和路线重选，不能仅加预算/补种/把缺料当真供给。六项单测过，不是GameTest。docs/tds-ae2e-cycle-reference-experiment.md详细限制。
- 未改生产Java/正式配置/配方/资源/用户世界/run/mods；JAR仍0d52dea982726854bb4cbe7cce1567eb3c7c27af311c20396f9f33288cb20149。没有可交付的新成功规划版本。

## 重复链路查询/试探/除数/循环编译优化（2026-11-28）

- 用户授权继续优化多次访问合成链。ExactCraftingPlanner每plan缓存recipe列表/ancestor引用集合/sequential标志；普通acyclic事务遇明确缺料用私有ProbeMissing及时退出，各替代捕获继续尝试，正式缺料方案仍完整；每次plan清缓存不复用库存材料结果。循环候选与目标+序列CycleShape的结构配比/无增益结果缓存（4096编译条目），schedule与seed/扣料每次按State重算。内层循环finally恢复原solvingCycles集合，避免移除外层保护。ExactCount正long除数素因数同步1024LRU缓存，divide1返回this，数值精确/取消检查保持。不增预算、不特判模组。
- repeated-chain-final-server.log44项GameTest全过含60生成环/真实CPU阵列/持久/9000配方9001资源/2986算术，新增缺料probe不挡可行替代、单资源recipe查询每order1次、下一order库存变化不复用计划。repeated-chain-release.log实际AAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3组合13功能+1TDS记录通过，完整build/test过。
- TDS同采样最终普通15s15012ms76279访问52403节点7119 Source查询61probe abort5compileHits；时间15s15001ms93677访问68443节点7269查询85abort9hits；45s45003ms124007访问80400节点15620查询110abort33hits，均时间拒绝非成功计划。原时间15s76623查询→7269约90.5%减少仅指Source访问，非总速度提升；45s原145180→15620。仍3371→181→5043→3800 shared循环状态评估重，未跑通整TDS。第一轮日志repeated-chain-tds.log，最终JSON build/time-cycle-entry-compat/tds-planner-results.json。
- repeated-chain-focused.log同四目标复测5218完整296ms/3800完整64ms/1459完整68ms；3371缺料3657ms对原6135ms约40.4%下降（非固定性能承诺），仍otherwordly_tears_bottle20/demonic_elixir_bottle100，正式缺料记录不丢。原对比JSON build/tds-profile-before-chain-optimization.json及tds-focused-before-chain-optimization.json。
- verify-repeated-chain.py/package.json核验2237条目，仅ExactCraftingPlanner/ExactCount及内部类变化，全部其他class和所有配方/贴图/蓝图资源逐字节保持，无测试入包。docs/repeated-crafting-chain-optimization.md。仅build独立世界/第三方副本，未改用户世界/config/整合包/run/mods，无视觉改变未启客户端。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 0d52dea982726854bb4cbe7cce1567eb3c7c27af311c20396f9f33288cb20149。

## TDS当前版本重跑与具体瓶颈采样（2026-11-28）

- 用户要求再次虚拟构建并指出卡点。只改TdsSnapshotGameTests及build测试入口，测试Source查询计数/0.5s反射路径快照/10ms线程栈；无生产源码/JAR/资源改动。原5319样板SHA16fa…53852保持；身份/返还映射原限制，仅读规划不测发配。
- tds-profile-server.log三次整单普通15s15116ms/72366访问29567节点、时间15s15001ms/85962访问52050节点、时间45s45028ms/134214访问79871节点，均时间BudgetExceeded，不是成功计划。45s仅测试进程临时覆盖finally恢复，不改配置。采样有开销，不拿时间做无采样性能对比；递归栈统计不是耗时百分比。
- 前期3371通用平衡催化剂普通路线试算大量展开（普通25/30、时间19/30检查点acyclicTrial）；7~12s fractallite_halite链5218→2540→1422→4318及1242/2668/各阶分形反复展开。45s测试25s进3371→181→5043→3800 earthly_salvation，关联1459trinity_nugget/3240bar/3945ingot回到5043，及5035/4850/1521/1104共享支路。33~45s24检查点节点始终79871、访问增加，是已有子图重复试算非死锁；库存查询bar555/nugget317/whisper278不是制作次数。
- tds-focused-server.log隔离同完整库存新增1目标：5218完整377ms1任务、3800完整72ms1任务、1459完整69ms2任务，均守恒过；3371返回缺料6135ms766任务，缺otherwordly_tears_bottle20、demonic_elixir_bottle100；只读核对两者无库存亦无任何显式产出。缺料为此子目标所选路线，非整单最终数量/全部备选无解证明。热点小单能成，重在总需求和库存消耗后共享循环搜索。
- docs/tds-planner-profile.md详细路径和原始JSON/log位置；后续优化拓扑/按状态缓存、缺料叶提前传播、共享环联合求解、除数因数缓存，不可只按key缓存计划。本轮未据此改生产。正式JAR仍edd69954656d697813456265ce99d234cab4317550ac997aedf4e735c8de8216，未改用户世界/config/run/mods。

## 通用规划路线选择与库存驱动交替循环调度（2026-11-28）

- 用户明确要求优化通用算法，不能围绕某模组/配方打补丁。仅ExactCraftingPlanner变化：缓存MaterialStep统一输入/输出/剩余物，保输入有效/精确数量；库存直做复用真实替代分配/有限共享账本stockOnly事务，无环依赖完整可行则先用，之后才循环。无模组/物品ID规则，原AAE例子注释替换为共享资源通用描述。
- 共享内部资源闭包保留多个生产者候选，最多64组/16配方；整数配比后按本次真实内部库存交替安排可执行配方，不要求每配方全次数连续，最多4096段后回退原精确顺序；重算前缀种子、核对整轮net完全相同后才重复。候选完整可行优先、再缺料/操作数/抽取种类，不把流体和物品总量混作成本；非全局最优/最小种子证明。普通路线失败回滚、取消/预算仍原规则，非任意Petri网/带替代交织循环完备求解器。
- build/general-planner-verified.log43项GameTest全过，含GeneralCyclePlannerGameTests生成60组普通身份带组件配方（环长2/3/5×比例1/3/11×种子位置×普通/时间），逐次独立前缀/任务次数/守恒核对；共享支路交替、可行生产者优于缺料候选、普通合成优先回收、两个槽共享替代材料6足5缺/不重扣、空循环缺种。原实际CPU/阵列/请求者/存档/9000配方9001资源/算术回归保持。
- general-planner-release.log实际AdvancedAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3组合12项功能过（含60变体）+1TDS诊断记录通过，完整build/test过。最终TDS5319样板普通15001ms/时间15000ms均15秒预算拒绝，仍未跑通，不把诊断通过当合成成功，不宣称大部分真实配方已验收。测试供应器模拟机器返还非完整整合包。中间TDS日志general-planner-tds.log15113/15000ms。
- verify-general-planner.py/package.json核验2234条目，仅ExactCraftingPlanner及内部类变化、新MaterialStep；全部其他class及配方/蓝图/贴图资源逐字节相同、无测试入包。只build独立世界/第三方副本，未改用户世界/config/整合包/run/mods，无视觉改动未启客户端。docs/general-crafting-planner.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 edd69954656d697813456265ce99d234cab4317550ac997aedf4e735c8de8216。

## 录屏1充能水晶有库存却误报循环种子修复（2026-11-28）

- 用户18.77s录屏：9s下单1充能，库存64普通晶却报缺16充能并计划64充能/128晶/64粉；15s下单1000充能报缺32。目标是充能水晶不是粉。ffmpeg已有build/video-reader下抽关键帧，未改录屏。
- 根因request优先trySeededCycle。新增tryStoredRecipe只对循环SCC库存/已产余料足够的直接配方事务预试，聚合重复输入/数量有效/实际isValid，禁替代/返还/自输入输出配方走此路径，根产物库存仍忽略；直接加工成功先用，无足够库存仍原循环。仅ExactCraftingPlanner业务变化，配方/执行/UI保持。
- build/cycle-route-server-final.log38项全过：普通/时间×1/64/1000充能，64晶+水的1/64只1充能任务无缺料、64晶/1000mB精确且原生桥接；1000无粉/充能启动库存仍模拟（候选缺32不是最小种子证明）。新增普通CPU/实际阵列从普通规划/确认codec/服务submit到真实发配+模拟机器返还，1订单实际只1任务产64含63余料；原1000粉四流程/种子持久/大数/9000配方9001资源及算术回归。
- build/cycle-route-compat-build.log实际AdvancedAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3组合7项全过，完整build/test过。测试供应器模拟机器完成非完整整合包实机；无视觉改动未启客户端。仅build世界，未改用户世界/config/整合包/run/mods。64晶无粉/充能不能同时支付整批充能和磨粉启动，但不把候选32充能作为唯一/最小启动材料。未重跑TDS。
- verify-cycle-route.py/package.json核验2233条目，只ExactCraftingPlanner.class及3内部记录类元数据变化，内部javap指令全文一致；全部其余class/配方/蓝图/贴图逐字节相同，无测试入包。docs/cycle-stocked-route.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 7791fb9553884ee750264b3a5e2cfa89cc0b3f9b8bc1ed4c026dbbdb163c0918。

## 1000赛特斯粉循环普通时间入口修复（2026-11-28）

- 用户截图TimePlanning$CapacityExceeded，1000赛特斯粉；根因上一轮循环toAePlan有意拒绝但TimePlanning.submit仍强制转换，包装成容量异常。新增仅TimePlan可用long元数据视图（原toAePlan安全拒绝保留），服务submitJob order800在unwrap900/第三方HEAD前路由ordered exact，普通无环保持。自动选择/指定网归属/模拟/容量/选择模式与优先级保持。
- ExactCpuJob及TimeArrayCraftingCpu.submitExact增加requester沿原生壳双链接传递，全部种子任务完成后交付最终产物、部分拒收回网，种子不提前交付。原空requester兼容入口保留。规划将共用内部资源的充能支路纳入候选循环，并消化正中间余料增大整轮目标产出，避免1粉净增却留大量晶体导致过量耗水。仍有界求解，非任意交织循环通用算法。
- build/time-cycle-entry-server-fourth.log35项全过，新增实际AAE1.6.11 JAR只读配比64晶+1000水→64充能、16充能+16粉+500水→64晶及1晶→1粉；初始256晶/64粉/100000水目标新增1000粉，真实普通TimePlanning入口/阵列服务计算/确认codec/服务submit/真实CPU逐次输入与模拟机器返还/独立守恒：普通CPU自动选择、真实阵列指定、requester全收/只收400全部完成。不是AAE真实反应仓或最小种子证明。早期结构重叠移远、配比余料和共享充能支路缺陷修正后通过。原种子/存档/大数/9000配方与9001网络/2986算术回归过。
- time-cycle-entry-compat.log实际AdvancedAE1.6.11+AE2LT2.1.3+Thunderbolt2.0.3+Geckolib组合四相同测试全过，完整build/test通过。只build独立世界与第三方JAR副本，未改用户存档/config/整合包/run/mods；无视觉改动未启客户端。未重跑TDS，不声称其已跑通。
- verify-time-cycle-entry.py/package.json核验2233文件，仅TimePlanning/TimePlan/ExactPlanBridge/ExactCpuJob/ExactCraftingPlanner/TimeArrayCraftingCpu/TimeArrayCraftingServiceMixin及TimePlan枚举映射class变化，其他class和全部配方/贴图/蓝图资源逐字节相同，无测试入包。docs/time-cycle-order-entry.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 95161586e6dc7ad2a3280fb70b28c8c242a2d86a38c06d76a54e17d80a11f806。

## 有种子自增殖与简单多配方循环支持（2026-11-28）

- 用户重点要求自增殖和多配方循环。ExactCraftingPlanner新增迭代SCC及有界简单环搜索、整数执行比例/前缀种子/整轮净收支，外部耗材整量精确准备后才重复证明可执行的环；支持中间产物启动、可合成种子、库存抵扣。最终目标仍为新增制作数量，根库存仅用于种子并保余料。缺料保持模拟，最终负产物账本显式拒绝。不修改配方。
- 非通用循环求解器：每目标分支256/深16/环32、配比修正256及原全局预算；替代输入、交织多环、负增长内部资源与复杂瞬态仍可能拒绝。TDS真实5319样板快照最终普通15003ms/时间15000ms均15秒超时未完成，不声称已跑通；首尝试访问100万上限、后优化仍时间上限。后续需更强多环/瞬态与候选搜索，不能只放宽预算。
- ExactSchedule压缩持久序列与执行游标；增殖/多配方订单拒绝原生桥接，自动沿ExactCpuJob，按步骤等实际返还，保最终同种种子不提前交付；完成所有任务/返还后统一沿原持久回收返网。游标/在途保存恢复，缺配方原始记录保留暂停，可取消回收。循环订单禁等价物质/立即结算/空间批处理捷径，暂保守串行，非并行吞吐优化。普通返还催化剂保持原执行路径。
- build/seed-cycle-release.log完整build/test通过；31项功能/回归通过+1项TDS诊断记录通过（不是TDS合成通过）。逐次独立重放/守恒、有无种子/缺1燃料/可合成种子/中间启动/库存20抵31/共享催化剂200/3:2比例/三配方/30亿压缩/无增殖环；真实AE CPU8轮16发配在途NBT恢复精确9产物含1种子且完成。原Exact/TimePlanning/确认codec/实际CPU/9000配方及9001资源/2986算术回归。无视觉改动未启客户端。
- build/verify-seed-cycles.py/package.json核验2232文件，仅规划/执行6类与EquivalentMatter和新Schedule/环类变化，其余class及全部配方/贴图/蓝图资源逐字节相同，无测试入包。仅build独立世界，未改用户世界/config/整合包/run/mods。docs/seeded-crafting-cycles.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 84266523a75ada0626643420ccf92b29fbde5b6c2f3e99d42af1103ceb490e11。

## 用户真实TDS旧版虚拟快照规划诊断（2026-11-28）

- 用户提供Downloads/plansnapshot_tds.json，1.12.2虚拟产线，2607424字节/SHA25616fa2f507a673f0e7a31578a13d0408c627af49f7dff20d07922591ba5d53852。5319样板/8636库存行，id+meta+字面NBT合并8625库存键/全11704身份；目标1个带塔迪斯书NBT。完整备选可达图4072键/3022样板、19循环SCC（最大473），不是说所有循环都必须实际执行。95returns/3substitute（可达49/1）。long-max库存不证明创造无限。
- 测试专用TdsSnapshotGameTests按旧身份映射独立AEItemKey、生产ExactCraftingPlanner普通false/时间true直接运行；returns仅总量无槽位，以显式副产物处理，不猜旧版工具剩余槽；原NBT字面不规范化、craftable不重跑旧模组工作台、不推断无限。此限制意味着不能保证与朋友未知harness/1.12原运行语义一致。只测规划不测发配。
- tds-planner-server-final.log/results两路径均明确拒绝Reusable recipe did not reach a stable material cycle：普通3495ms、时间758ms。旧8192不再触发，现为runPattern128过渡步仍无稳定delta；不是成功计划耗时。测试pass仅表示记录诊断，不代表完成合成。首夹具游戏刻比worker墙钟快导致超时，加入仅测试轮询5ms让步后完整记录。未为跑通修改生产算法。
- docs/tds-snapshot-planner-diagnosis.md、build/tds-graph-report.json和tds-planner-server/tds-planner-results.json记录。正式JAR/生产源码/配方/资源本轮全未改，仍aba74efcd9379f96a5ccb42f9956154c79b24dd0cadf778abee2095f753d86d2。仅build独立副本，未改用户世界/config/run/mods。后续如修循环需真实种子/返还/瞬态精确求解，不能仅删128限制。

## Exact规划8192硬预算分离与大型网络优化（2026-11-27）

- 用户朋友测试Exact触8192后问解决。无其原快照/堆栈；本轮解决已确认固定预算与确定分支复制瓶颈，不声称通用循环算法或朋友原图一定成功。新common配置快照65536种资源、访问1000000、保留树节点131072、worker15秒；各可调范围262144/10000000/524288/120，深度128和数量复杂度保持。预算异常分资源/访问/树/深度/时间，立即传播、不当配方失败重试/原AE回退。取消CancellationException。
- 单配方分支普通Exact也避免整State复制，替代路径外层事务隔离保持。普通Exact确认改分帧快照→单worker，沿原普通语义；时间阵列仍timePlanning=true。队列16/每服务端刻64step+2ms软片保持，旧同步prepare兼容入口保留。确认行限65536，原900k字节上限保持，复杂组件仍可能消息超限。15s为worker每次plan检查点时限，不含队列/快照且非硬抢占。
- large-planner-server-complete.log23项GameTest全部过：9000配方完整计划、每配方7次/7875共用叶精确、有限库存/大于8192确认真实codec；实际AE网9001资源分帧读取+普通worker9000任务，快照/访问/树限额及取消；旧Exact/TimePlanning替代/共享余料/工具返回/大数量/真实确认菜单执行/数组与原AE桥接回归，2986算术断言。可选第三方CPU原测试缺模组则跳过。测试夹具支持类遗漏、异步succeedWhen重复final/超时修为后续tick轮询；无业务放宽。构造图两计划+确认约5.7s、实际分帧含排队18s非朋友原数据/性能承诺。
- 完整build/test通过planner-budget-build.log。verify-planner-budget.py/package.json2225文件，仅Config/Planner及内部/PlanSummary/TimePlanning/Exact确认入口与新BudgetExceeded变化，其他全部class/配方/蓝图/贴图逐字节不变，无测试入包。无视觉新UI未启客户端，服务端真实菜单和codec覆盖。仅build独立世界，未改用户世界/配置/run/mods。docs/exact-planner-large-networks.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 aba74efcd9379f96a5ccb42f9956154c79b24dd0cadf778abee2095f753d86d2。

## DE扫描multiblock目录冲突修复：蓝图移至内部资源（2026-11-27）

- 用户朋友日志DE3.4.0加载ae2ts:cosmic_eye要求非空aisles失败，数据包重载失败而世界拒载。只读核对现有DE源码，MdlibJsonMultiBlockDefinitionLoader使用DIRECTORY="multiblock"及FileToIdConverter扫描全部namespace、异常向外传播。本AE2TS四份自有JSON格式冲突，不是据此证明存档损坏。
- 四蓝图从data/ae2ts/multiblock/移到非数据包内部ae2ts/blueprints/；更新RecursiveTimeEntropyBlueprint/SpatialStructure/HollowStructure（两读点）/CosmicEyeStructure及TimePolyhedronGeometryCheck读取路径、相关当前文档。内容逐字节不变；此前本就classpath读取，不支持数据包覆盖。方块/存档ID、结构几何、配方保持，不改DE或吞其错误。
- build/private-blueprint-server.log两组合GameTest全部过：真实ResourceManager与DE同FileToIdConverter.json(multiblock)扫描找不到ae2ts资源；四实际加载器/材料来源/空匣24连杆882动画成员可读；真实10573天眼搭建形成/网络昼夜产出/破坏拆壳回归。验证实际扫描边界，未声称完整DE3.4.0整合包实测。完整build/test通过private-blueprint-build.log，无视觉变化未重启客户端。
- verify-private-blueprints.py/package.json核验2224文件，仅4加载类路径变化与4JSON迁移，四JSON字节相同，所有其他class/配方/贴图/资源逐字节保持。无测试入包，不再有data/*/multiblock JSON。只独立build世界，未改用户/朋友存档/整合包/配置/run/mods。docs/data-energistics-blueprint-path-compatibility.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9b70804da5f7e21f2e65c0e3396185b913e52b578e05b77ba091d58bcd0815d2。

## 篝火粒子tick收到void_air崩溃修复（2026-11-27）

- 用户22222.zip客户端篝火(168,-14,-229)粒子读取void_air的facing崩溃。原版BoundTickingBlockEntity从所属区块取有效campfire并验证；本WorkTimeTickerMixin原抛弃state重查level，在客户端区块缓存不匹配时得到void_air。与脑机摘除无直接路径，不归咎日志列出的其他Mixin；触发区块离开缓存的具体外因未证实。
- 仅WorkTimeTickerMixin修正首原生调用沿传入已验证state，加速独立extraTick复查未移除/世界同BE/当前state类型有效。保CollapseRules与原时间收集/付款/加速，不全局吞异常、不删篝火/世界。
- ticker-state-client.log/results实际独立客户端构造本地chunk有campfire、world返回void_air，旧参数复现相同facing异常；真正转换后的BoundTicker500次均有效state且无崩溃，移除后不再tick。非完整ATM实测。ticker-state-server.log全部12项WorkTime与InterfaceUnlimitedAcceleration回归过，含原生熔炉/镌刻与块片1024/精确扣费/缺1mB/同刻去重。完整build/test通过ticker-state-build.log。
- verify-ticker-state.py/package.json核验2224文件只WorkTimeTickerMixin.class变化，其余所有类含脑机/RS修复、全部配方/贴图/资源逐字节保持，无测试入包。仅build独立世界/客户端副本，未改用户世界/配置/整合包/run/mods。docs/ticker-state-crash-fix.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 3c104d577123868377f143faa9d25ca79cffb0d873d52e599e32bcf41262826f。

## 脑机接口双手空置潜行对空气长按3秒摘除（2026-11-27）

- 用户要求主副手都空、Shift右键空气3秒摘除。移除Item.use与Manager.RightClickItem瞬间摘除；新remove_implant_hold输入消息取代旧unit瞬卸消息，客户端每刻真实keyUse/潜行/两手空/命中MISS发送心跳、释放发停。服务端独立Removal按60真实游戏刻、逐刻复核两手/潜行/空气（含实体射线）/存活/菜单/维度，2刻心跳宽限；包重复不推进、取消或中断清进度，掉线不保留。
- 完成沿原uninstall保存CPU/取消返回原料/断网/返还原连接物品/满包保留，不改2秒安装。中英提示各1键同步。无额外道具、物品或视觉。
- brain-removal-server.log四GameTest全过60刻边界/1刻千次消息不加速/释放重计/副手持物/持接口不瞬卸/失联与潜行中断/只返还1个；原脑机CPU实际合成、重连读档、背包满、物品返还重装均回归。实际brain-removal-client.log/results通过真实按键与消息1.5秒不拆/持续3秒拆/唯一返还。完整build/test通过brain-removal-build.log。
- verify-brain-removal.py/package.json核验2224文件，只摘除相关类/消息与中英各一提示、新Removal及Hold类变化；RuntimeCpu仅行号且javap一致。其他class/配方/贴图逐字节保持，无测试入包。仅build独立世界/客户端副本，未改用户世界/配置/run/mods。docs/brain-interface-removal.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 10bcf2ea63137b436ad766a8bd5145f987fdb91c5313699da1e5615a42443487。

## Universal Grid创造栏重复崩溃根因与能源兼容修复（2026-11-27）

- 用户21312.zip进入世界重复wireless_universal_grid；首答据异常位置排除本模组错误，用户移除对照后定位：CollapseItemCapabilityMixin通用代理破坏RS2.0.9只接受具体EnergyStorageAdapter的类型判断，createAtEnergyCapacity无法充电，Universal Grid0.3.3空满相同而重复。已用真实模组在before.log复现，不应建议用户删除Universal Grid作为此问题最终修复。
- 新NativeItemEnergyGuard保原RS适配器并绑定stack，FE实际/模拟/allowed按原立场检查；新RsItemOwner标记ItemEnergyStorage/ItemBlockEnergyStorage，继承原ListeningEnergyStorage的receive/extract也检查stack，防原生解包绕过。只物品适配器豁免代理，块/其他能源原保护保持；保容量/读数/NBT库存。3Pseudo Mixin及2接口，无强制RS依赖，无创造栏去重掩盖。
- universalgrid-compat-final.log真实UG0.3.3/RS2.0.9/Quartz1.0.8与ID七GameTest全过空满/三原条目唯一/原适配器与RS API、创造栏完整重建、缓存FE与原生储能execute/simulate立场禁用/库存保持/离开恢复，含ID五项回归。初夹具误充5000超过UG默认1000，改500及同cap真实底层读数，无业务放宽。一次前测试世界被旧进程锁，换新build目录全过。
- 实际客户端universalgrid-compat-client.log/results十项通过进入世界/服务端重建原路径/客户端空满/原适配器tooltip/真实创造UI/JEI，图已目视；无RS/UG的absent.log实际启动与四配方组合过。完整build/test通过universalgrid-compat-build.log。非完整ATM验收。
- verify-universalgrid-compat.py/package.json核验2222文件，只配置/物品能力拦截和新Mixin接口变化；CollapseRules/内部ClassValue仅行号与元数据，javap指令一致。其余所有class/配方/贴图逐字节相同，无测试入包。只读原整合包相关JAR复制build测试，未改用户整合包/世界/配置/run/mods。docs/universal-grid-energy-compatibility.md。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 eebfeec7fb3e457df6d3b27086bbf96a8e0d0fed83b6cffcc3a88ba5be018d92。

## 文本四条工作台配方新增（2026-11-27）

- 用户“新增配方”附桌面新建 文本文档 (3).txt。新增原版无序ME合成终端+时间处理器→库存管理终端1；有序2×2时间水晶→磨制时间水晶块4；TDT/DCD/TBT（T时间处理器,D驱动器,C运算,B时间晶块）→现有超时空网络访问点1（文本称请求单元）；LTL/HDH/TCT（L逻辑,T时间处理器,H ME箱子,D驱动器,C运算）→逻辑或与非门1。无新物品/改名或额外机器费用，JEI自动读取。
- 完整build/test通过build/workbench-recipes-build.log；独立服务端added-workbench-recipe-server.log组合测试全过真实RecipeManager查找、无序两排列、有序摆法、四种输出数量/材料无返还/缺料拒绝。无视觉变化未启动客户端。测试环境缺可选模组的旧兼容配方警告不涉新四配方。未改用户世界/配置/run/mods。
- verify-added-workbench-recipes.py/package.json核验2217文件，仅新增4配方JSON，所有原class/配方/贴图/资源逐字节相同，无测试入包。docs/added-workbench-recipes.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 050ad554cf935e895fcb6973fb41f9beff18b275412a2433043ff7ddb56a7715。

## 接收天眼巨构正式写入、AE昼夜产出与JEI（2026-11-27）

- 用户要求写入已确认巨构，以朝上天眼为核心、右键UI、右上蓝白“外壳破坏”、调度器搭建、核心接AE，白天1024α/秒、夜晚1024β/秒且均512B时间/秒，JEI显示结构。正式cosmic_eye.json逐格沿v9的10573坐标，63×63×47、核心(31,13,31)/离地底面13格，七种外壳材料及核心1，原纹理和装配配方保持。
- CosmicEyeBlock改六向BaseEntityBlock，上下blockstate新增、原水平兼容，加载区块为旧静态核心补BE。核心原生AE节点六面接入/生命周期保存销毁，无额外能源能力或电力绕过。每20游戏刻按世界日时0..11999/12000..23999分别直接插1024α/β及512000mB时间到本网络；授权时间盘保持。满网部分接收、无库存/离线债务/补算，同刻重复和加速不增频。
- 结构块/区块变动使缓存立即失效并停产，完整重验最多20刻一次，无强载/逐刻全扫。空气区域允许布线。调度器潜行右键，预查障碍/权限/范围和已加载，生存按实际成功放置扣背包，可分批补货（总量超过背包容量）；创造直接搭建。UI服务器验距离/身份/权限，拆蓝图匹配成员正常掉落，保核心/无关替换/范围外方块。
- JEI独立结构分类和核心/调度器入口，同源完整模型/连纹、旋转缩放/剖视/47层及八材料数量、分页说明。蓝白真实界面状态同步。中文材料名和按钮截图已目视。
- 独立build/cosmic-eye-megastructure-server-complete.log全部3组合GameTest通过：旧配方精确费用/NBT、六向扩展下水平放置掉落创造、完整10573格搭建、障碍/缺料/分批1个精确扣、真实AE/时间盘昼夜数量、同刻重复、满网/37部分接收、远端损坏停产/修复无补发、菜单距离与拆壳全成员/保核/保无关方块。首旧测试与六向上下文朝向不兼容，改显式视角阈值；同刻完整读档导致重验节流的夹具错误去掉，未放宽业务。客户端曾和另一编译同时运行导致匿名内部类临时缺失，顺序重启全过。
- 实际客户端cosmic-eye-megastructure-client-final.log/results通过真实搭建/六方向烘焙与眼部front/右键菜单/成型在线同步/JEI库，world/menu/jei/rules/layer五图已目视；截图后仅文字层数0..48修正0..46及分批说明。完整build/test通过cosmic-eye-megastructure-build.log。
- verify-cosmic-eye-megastructure.py/package.json核验2213文件，仅8指定类/资源与新增巨构类/蓝图变化；Ae2ts$ClientModEvents仅行号且javap指令一致。其他全部class/所有配方/全部贴图逐字节保持，无测试入包。仅build独立世界/副本，未改用户世界/配置/run/mods。docs/hyperspacetime-cosmic-eye.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 5ecf2eb799fba429db9d60b897ef0464fd0a6f363d1f3497cbf92ff2044572ac。

## 接收天眼盘心顶部主控眼部朝上预览（2026-11-27）

- 用户盘心截图要求最顶时间水晶换眼部朝上的天眼。v9_upward_eye仅(31,13,31)由time_crystal_block→hyperspacetime_cosmic_eye，10573坐标/63×63×47及其他材料不变，时间晶271/天眼1。正式front贴图向上投影，顶面像素一致和单格变化断言通过，整体与局部预览已目视。正式CosmicEyeBlock目前水平朝向，朝上仅结构草稿状态，未改正式方块或JAR。

## 接收天眼盆沿改空间水晶（2026-11-27）

- 用户截图要求盆状边缘壳换空间水晶。v8_spatial_rim仅原rim中Y22..26/半径>27的盆口与锚座852格field_shell→spatial_crystal_block，中央接收器/盘底托架保持壳。10573坐标与63×63×47不变；时间晶272/时间约束256/壳1605/空间晶852/空间约束2241/磨制时间5093/卢克斯254。仅盆沿材料变化断言及7连纹夹具通过，预览已目视。仅设计目录未写游戏，JAR保持。

## 接收天眼磨制时间腔壁、去顶盖与外壳托架（2026-11-27）

- 用户纠正内壁磨制时间晶、顶部横盖删除、底下托举换立场壳。v7_time_lining_shell_cradle用正式磨制时间纹理替5093内壁；删Y47最高25块盖，实际高47/Y0..46、水平63保持；盘底放射肋与下缘支撑环原frame1369格换field_shell，四腿/地周梁/卢克斯上梁不变。10573块，时间晶272/时间约束256/壳2457/空间约束2241/磨制时间5093/卢克斯254。断言仅顶盖坐标删除及内壁/托架材料变化，7连纹夹具通过，板已目视。仅设计未改JAR/正式资源。

## 接收天眼腔壁改磨制空间水晶预览（2026-11-27）

- 用户截图要求腔体内部墙壁磨制空间水晶。v6_polished_spatial_lining仅原panel5093格换草稿polished_spatial_crystal_block，全部10598坐标/63×63×48、支架盘沿脚座与连纹保持；剩时间水晶272/时间约束256/空间约束3610/壳1113/卢克斯254。项目无此磨制方块，已告知按现有磨制时间晶图案做灰紫色草稿，仅设计目录未注册/写正式资源。仅panel变化断言、7连接夹具与JAR保持通过，预览已目视。

## 接收天眼两种约束立方连纹预览（2026-11-27）

- 用户要求两个立方连接渲染后再预览。v5_connected_constraints按正式ConstraintCubeConnections六面UV基向/同类共面/高台排除/四内角规则计算mask，读取正式16px connected图集，透视/低角/正俯视均用连纹。七夹具覆盖孤立/两块/拐角/内角/高台/异类/255内部，全部通过；10598逐格坐标材料与v4完全相同，43种实际mask可读，外观板已目视。仅离线结构预览，非实机，水晶首帧；未改正式资源/JAR。

## 接收天眼底脚与上梁材料调整（2026-11-27）

- 用户三图要求底横梁空间约束、四角最底时间水晶、上半横梁卢克斯块。v4_support_materials保留已是空间约束的底周梁，四脚最底Y0共256格时间约束→时间水晶，Y1时间约束保持；上部brace/Y≥25四斜梁254格空间约束→卢克斯块。总计时间水晶5365/时间约束256/空间约束3610/立场外壳1113/卢克斯254。10598坐标与63×63×48/空气不变，正式纹理首帧预览已目视，未模拟连纹。仅设计目录，JAR不变，未写游戏。

## 接收天眼巨构四种材料填充预览（2026-11-27）

- 用户要求用时间水晶块/时间约束/空间约束/立场外壳填满。v3_materials给原10598结构坐标全部分配真实ID，轮廓/63×63×48/四角支撑/中央无颈空气不改。时间水晶5109（盘面/接收面）、时间约束512（四脚座）、空间约束3864（斜腿/桁架/上架/连接带）、立场外壳1113（盘沿/锚座/接收器壳）。天眼主控具体落点未定，当前仅四材料填充。
- 正式纹理首帧生成透视/正俯视/低角预览，未模拟约束动态连纹，已目视。verification核验坐标集合与v2完全一致、全部位置分配且仅四种ID、JAR仍a08d8db6790703be98e15fbc707e5b54fe78b9b653b9b90a7fe1f76aa7a43464。仅设计目录未写游戏成型逻辑/资源。

## 接收天眼水平改63×63、高48保持（2026-11-27）

- 用户要求水平63×63。v2_ground_dish_63将v1双中央行列合并，X/Z0..62、Y0..47，盘心/聚焦器中心31，四角8×8脚座与盘下无颈保持。10598逐格方块全连通、四角落地/中心下空气和包围盒核验通过，透视/正俯视更新并目视。仅设计目录，未写正式资源/JAR，64版保留历史。

## 接收天眼64×64×48地面平铺巨构预览（2026-11-27）

- 用户两参考图要求接收盘下中央颈部去掉、四腿支点四角、巨构平铺地面、水平64×64竖高48。docs/designs/cosmic-eye-megastructure/v1_ground_dish按X/Z0..63、Y0..47生成朝上抛物阶梯盘，盘下中央空气、四角8×8地面脚座和直接斜腿/低周框，保留上部四向聚焦斜撑/最高接收器。银白/灰/少量青紫仅材料分区，未确定主控/材料映射或功能。
- 透视/低角/俯视/正视和合成外观板同11248个逐格坐标投影，已目视。verification通过精确包围盒、仅四角落地、中心无颈、全方块六面连通；首744上架与12零散斜撑断连，补盘沿锚座和斜线六面连接后全通过。structure.json/design.py可重现，仅设计目录未写正式资源/成型规则，JAR仍a08d8db6790703be98e15fbc707e5b54fe78b9b653b9b90a7fe1f76aa7a43464。

## 接收天眼装配配方（2026-11-27）

- 用户指定512时间约束+512空间约束+128个AE2 128空间组件+16个256K时间元件+1个256元件，异步明确末项也是256K，费用选64秒/10485760FE/128B。新增progression/hyperspacetime_cosmic_eye装配配方，四项数量512/512/128/17，使用完整time_storage_cell_256k非component，产1；1280t/10485760FE/128000mB，上位沿现有继承规则。功能未加。
- cosmic-eye-recipe-server.log两场景通过，含原方块放置回归、新配方实际装配材料和费用/1279刻边界/半程NBT/缺1mB拒付/补足128B产1且材料恰清。完整build/test通过。纯数据本轮未重启客户端。
- verify-cosmic-eye-recipe.py/package.json核验2195文件，仅新增1JSON，全部已有class/资源/配方字节一致，无测试入包。仅build独立世界，未改用户世界/配置/run/mods。docs/hyperspacetime-cosmic-eye.md更新。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 a08d8db6790703be98e15fbc707e5b54fe78b9b653b9b90a7fe1f76aa7a43464。

## 超时空宇宙接收天眼正式写入（2026-11-27）

- 用户确认写入、装配单元阶段、功能后续说。新增CosmicEyeBlock/Registration与hyperspacetime_cosmic_eye ID，原生完整正方体、水平朝玩家/旋转镜像、64堆叠、金属声/3硬度6抗爆/铁镐自掉；无BE/ticker/能源网络/UI。创造栏穹顶后核子前唯一一项，登记装配阶段；材料费用未指定，未擅添配方。
- v5粗糙外壳5张16px纹理逐字节复制正式资源，cube模型/四向状态/物品模型/掉落/采集tag/中英名完整。build/cosmic-eye-server.log放置四向/旋转/全碰撞选择/铁镐与掉落/无BE/创造唯一专项通过，完整build/test通过。cosmic-eye-client.log/result通过四向六面sprite/物品/16px/翻译及实际游戏渲染，cosmic-eye-preview.png已目视。
- verify-cosmic-eye.py/package.json核验2194文件，11新增文件、Ae2ts/中英/tag改；ClientModEvents仅行号且javap指令全文一致。全部原配方/其他class/纹理资源保持、无测试入包。仅build独立环境未改用户世界/配置/run/mods。docs/hyperspacetime-cosmic-eye.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 42cc717ac6c0d808da89f573e427d142ee648423f8d1575ce811e868c2a203ec。

## 接收天眼外壳与棱边粗粝化（2026-11-27）

- 用户截图要求外表粗糙尤其棱太精致。v5_rough_shell取消连续白色高光/整齐倒角纹理，改2像素宽深浅打断银灰边、低对比像素斑驳，完整正方体与圆眼保持。正面接收窗、顶双纹、侧背识别区域与v4逐像素相同断言通过，预览已目视；初区域含外壳导致断言失败，改先精确保留原识别区域再核对。仅设计目录，未写正式资源/JAR，旧版保留。

## 接收天眼中央换圆形眼球（2026-11-27）

- 用户截图要求中间换圆形眼球。v4_round_eye仅改正面中央为6×6像素阶梯圆形眼白、青色虹膜、深瞳及一点高光，横向窗/正方体保持。侧/顶/背/底与v3逐字节相同断言通过，静态板已目视，设计稿未写正式资源/JAR。

## 接收天眼改横向接收窗以区别核子（2026-11-27）

- 用户指出第二版像核子。v3_receiver_window保持完整正方体/银白静态16px，正面改宽扁阶梯接收窗与中央竖向青白光瞳、少量灰紫内衬，顶部双条接收纹、侧面简洁面板缝与紫标，取消第二版方形核心识别形态。五纹理/cube草稿/透明单体/外观板生成目视核对。仅设计目录，未写正式资源/注册/功能/JAR，旧版历史保留。

## 接收天眼改简洁完整正方体（2026-11-27）

- 用户纠正不花哨、完整正方体。docs/designs/hyperspacetime-cosmic-eye/v2_simple_cube改原生cube，16×16静态银白外壳、银灰边缘、正面单一青色方形接收核、顶部小接点，侧面留白；取消盘/支架/悬置结构与动态状态。五纹理、cube草稿、透明单体及外观板已生成，目视核对。仅设计目录，未写入正式资源/注册/功能，JAR仍5aa9ad07656e1f78e0c1bad0aedd28ff34a9d8c7badadae8ba040e57a83ebc80。第一版历史保留。

## 超时空宇宙接收天眼外观设计（2026-11-27）

- 用户要求设计方块，docs/designs/hyperspacetime-cosmic-eye/v1_receiver提供单格16×16底座/14高八角阶梯凹面、四支架十字梁悬置青白光瞳与盘底接收核，沿银白/深蓝/灰紫/青色项目配色。三状态idle/receiving/locked，各9张16px纹理、原生cuboid草稿145元素；同模型投影静态板/透明单体和收束GIF，非实机截图。外观板已目视并修整小块UV避免重复花纹。
- verification.json通过全坐标/UV0..16、三状态同几何、纹理尺寸与3个动画不同帧。仅设计目录，未注册或写正式资源/功能/配方/动画，JAR SHA256仍5aa9ad07656e1f78e0c1bad0aedd28ff34a9d8c7badadae8ba040e57a83ebc80。README记录功能待定。

## 删除时间存储组件机器配方、保留工作台（2026-11-27）

- 用户最初称镌刻机时间组件，核对无此路线后明确选择时间存储组件机器加工删除、工作台保留。删除assembly a03_1..5（1M/4M/16M/64M/256M）与factory d04（Long Max）共6JSON，运行时及JEI上位继承随之消失。1K..256M全部10工作台及盘配方保留，时间处理器e02/assembly_time_processor保持。已明确告知Long Max无工作台路线、删除后无制作途径；未增替代配方。
- 完整build/test通过build/time-component-removal-build.log；verify-time-component-removal.py/package.json核验2183文件，仅6JSON删除，所有剩余class/资源/配方逐字节相同、无机器产出时间组件、10工作台保留。纯配方删除未启动客户端或额外GameTest；未改用户世界/配置/run/mods。docs/time-component-machine-recipe-removal.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 5aa9ad07656e1f78e0c1bad0aedd28ff34a9d8c7badadae8ba040e57a83ebc80。

## 跨级加工每批沿用基础配方耗电（2026-11-27）

- 用户纠正耗电不变、仍用基础配方耗电，覆盖下方按实际份数乘能源规则。TierLocalWork/TierNetworkWork每批基础energyAE不乘copies/count；TierRecipeCatalog本地视图与NetworkRecipeJeiPlugin同步。基础16M FE跨级16/256/4096/65536份仍16M FE，未满批也一次基础耗电，不同配方各自支付。时间资源仍按实际份数，材料/速度/容量/配方JSON保持。旧已开工记录保留已付与剩余能源，不追溯退款；新批次用新规则。
- build/tier-energy-server.log全部11场景及完整build/test通过，新增装配256产物精确16M/半程NBT、核子4096/维度65536与两者未满批3份基础耗电、缺电零产/半额支付剩余NBT；原9场景含时间资源按份/大数量/真实订单/CPU继续通过。
- 实际客户端tier-energy-client.log和tier-machine-client/tier-machine-result.txt通过五级JEI基础能耗、处理器16M显示、本级/继承完整性、真实转移预览和编码数量、菜单及正常保存。仅build独立世界与客户端副本，未改用户世界/配置/run/mods。
- verify-tier-energy.py/package.json核验2189文件，仅TierLocalWork/TierNetworkWork/TierRecipeCatalog/NetworkRecipeJeiPlugin四class改，其余全部class/资源/配方/贴图字节相同，无测试入包。docs/tier-machines.md现行规则同步。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 79b551216c1dfaaa02ea8cd5d2d498b8c40d1ededa9d91e9cf0d41b43ef20442。

## 五级加工继承、独立配方任务与大数量缓冲（2026-11-27）

- 用户确认等级1..5、本级并行1、每跨级批量×16/耗时÷4向上取整最低1t；最终堆叠注入1024、镌刻16384、装配1024、核子524288、维度Long.MAX。核子/维度不同配方任务逻辑上限Integer.MAX/Long.MAX，稀疏真实订单、实际份数付时间与能源。MachineTier/TierRecipeCatalog生成运行时规则和JEI继承视图，配方JSON不改；真实小机器槽位与菜单同步。
- TierLocalWork单任务、超槽分次进料和持久待输出分批释放，完整可放材料完成才扣；旧超槽StoredItems迁入缓冲不截断。TierNetworkWork同配方排队、不同配方独立推进/堵塞隔离，保留供应器实际订单和同网归属，无库存自动开工；拆核/结构拆除仍销毁内部内容。新旧有限任务/已付产物迁移，未知旧配方已付产物保留。小机器旧处理器批进度可能重启但材料保留。逻辑上限不代表实测十亿任务，实际受配方/集合/内存/TPS限制，遍历实际任务不遍历上限。
- build/tier-machine-server-verified.log全部9场景通过，含五级精确容量与32秒例子、实际槽位、单任务继承、旧5000产物不丢、分次2048进料/2304出料、独立进度与NBT、真实盘缺1不付/4096份精确付、Long.MAX接单/NBT/溢出拒绝不夺材料、70种独立配方4t同时完成、旧已付/未知配方迁移、核子/维度真实订单不重复/拆除销毁、真实CPU完成。完整build/test通过。首夹具两配方选择顺序与时间库存权限、辅助类漏编和Item包遮蔽已修；日志保留。
- 实际客户端tier-machine-client.log/result全通过五分类完整继承/无旧重复、真实Counted转移/服务端预览/编码1/16/256/4096/65536准确、镌刻16384菜单同步与正常保存退出，截图已目视。随后仅存档dirty标记/已付迁移/材料候选和目录缓存完善由服务端最终验证，未重跑客户端。
- verify-tier-machines.py/package.json核验2189文件，8新class、29改class、4旧内部类移除，指定加工/JEI/菜单/时间授权外条目和全部配方/贴图/资源逐字节保持，无测试入包。仅build独立世界/客户端副本，未改用户世界/配置/run/mods。docs/tier-machines.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e009dc54ba02c73be834d61b4505b5df9888ecded8ac2baaf7951f9d3e9b9387。

## 装配新增时间水晶块直制时间处理器（2026-11-27）

- 用户要求装配新增时间水晶块→时间处理器，4秒/256B。新增progression/assembly_time_processor，输入1时间水晶块→9时间处理器，80t、256000mB、沿同阶段板10240FE。原e02镌刻路线保留以支持装配前置，机器/其他配方不变。
- build/assembly-time-processor-server.log三场景全过，含实际装配80t边界、半程NBT、缺原料不扣、缺1mB不部分扣/不消耗晶块、补足精确256B产9、第二批无钱不产、满输出不付/解堵精确第二批及原板/拓扑/首装配前置回归。前置测试允许同物品有可用的前期路线而非错误拒绝新增后期替代。完整build/test通过。
- verify-assembly-time-processor.py/package.json核验2185文件条目，仅增加1JSON，所有已有文件字节相同，无测试入包。纯数据未启动客户端；只用build独立测试世界未改用户世界/配置/run/mods。docs/assembly-time-processor.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 d9fea6c00a2f30f0a8f0f47aa35f55969a4ab1f0affd7affe503164560f0a175。

## 两电路板与拓扑移装配阶段并解除前置循环（2026-11-27）

- 用户确认空间块1→空间板9、卢克斯块1→光学板9，拓扑保原材料/数量仅移阶段。i04/l02/e01均machine=assembly，ID保持；两板80t/10240FE/零时间、拓扑四材料各16→16且160t/163840FE/零时间保持。原注入镌刻不再加工，JEI沿assembly读取。
- 发现装配单元e21需时空样板单元→拓扑→装配循环，用户明确同意e21样板单元1换AE2 pattern_provider1，其余不变；原a06样板单元配方不改。
- build/assembly-boards-server.log两专项场景全过，含三配方真实装配加工/单块9板/拓扑精确材料/能耗/半程NBT/完成边界/满输出及缺料不扣，还有第一装配单元材料替换及递归批加工前置无assembly依赖。完整build/test通过。
- verify-assembly-boards.py/package.json核验2184文件条目，只改e01/e21/i04/l02四JSON，全部class/其他资源逐字节不变，无测试入包。纯数据调整未启动客户端；只用build独立世界未改用户世界/配置/run/mods。docs/assembly-stage-boards.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 81d4f4192a202cf6f2b4c8f0d83b4720d2ab3e63970604965baeb6368379414a。

## 时间镌刻机六处理器兼容与过载改充能块（2026-11-27）

- 用户确认目标为本项目时间镌刻机。新增六optional TimeEngravingRecipe：简单石英块→4；全能末影锭块/复杂下界合金碎片块/多维奇点块/累积通量钢块/能量充能红石块各→9，均160t、沿原1600万FE/2048块一批。材料ID及比例按本地附属实际电路镌刻配方核对。过载原4产出不变，输入改ae2cs:charged_overload_crystal_block，并同时要求ae2lt+ae2cs，无旧块回退。
- processor-compat-full.log带真实附属与processor-compat-base.log无附属各3场景全过：逐配方加载条件/真实2048批+剩1/159到160边界/NBT/精确能耗/满输出拒付及六槽回归。首轮宽10项8过，另两旧能源测试失败未改，不能宣称全历史能源回归通过。完整Gradle build/test通过。
- 实际客户端processor-compat-client.log/results通过JEI统一唯一分类、全部配方唯一、六新+过载实际转移/服务端预览/编码输入输出准确，含过载真实充能块，正常退出。截图黑帧不可作视觉验收；无新外观改动。
- verify-processor-compat.py/package.json核验2184文件条目，仅新增6配方与过载1JSON改，全部class/其他资源字节不变，无测试入包。只用build世界/副本，未改用户世界/配置/run/mods。docs/processor-compatibility.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 13e7d9383ed3b5fb0d2ab1c799e12d49ebb18f636c08e60dd59de1643b4eec8b。

## 删除抛光镌刻两配方与Long Max盘改无序（2026-11-27）

- 用户三图要求前二删除、第三工作台无序。删除progression/e14时间块64→抛光时间块64与e15卢克斯块64→抛光卢克斯块64；time_cell_long_max保留ID改原版crafting_shapeless，外壳1+Long Max时间组件1→盘1，取消原160t与1310720AE机器费用。切石互转、其他配方/逻辑保持。
- build/recipe-removal-server.log实际加载专项通过，含两旧ID不存在、72种工作台位置匹配、真实RecipeManager选配方、输出1/无容器返还、缺料/错料拒绝、旧核子类型不再收录及切石配方保留。完整build/test通过；纯配方数据改动未启动客户端，JEI沿原类型自动分类。
- verify-recipe-removal.py/package.json核验2178文件条目，仅两个JSON删除一个JSON变化，全部class及其他资源字节保持，无测试入包。只用build独立世界，未改用户存档/配置/run/mods。docs/recipe-removal-and-long-max-crafting.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9763f7552b3c18d72bcdbe44d28a240bb5a5fd61a16a2e0356e2bc4f2971411f。

## 处理器与其他镌刻配方合并JEI分类（2026-11-27）

- 用户截图指出同名时间镌刻机分两类，要求合并。BatchJeiPlugin在注册batch_engraver时，将已加载TimeEngravingRecipe包装成单输入1份的JEI BatchRecipe视图，保留输出数量/ticks、原TASK_ENERGY_FE=16000000和零时间费；旧处理器分类/催化剂不再注册，屏幕extra areas保持，旧类型常量仍可引用。统一原布局、动画、耗时能耗与CountedPatternTransfer。未改机器或服务端配方。
- 实际客户端build/merged-engraving-client.log与merged-engraving-result.txt通过唯一分类、旧分类消失、所有已加载处理器+批配方恰一次、槽位数/催化剂/真实三种基础处理器和多材料e04转移→服务端预览→编码数量精确及正常保存退出。merged-engraving.png已目视，处理器显示8s/16000000FE。首夹具变量名重名、客户端byKey查询不适用与引用已删除time_processor历史配方均修，未改业务来适配测试。完整build/test通过。
- verify-merged-engraving.py/package.json核验2180文件条目：仅两个JEI业务class改、删除旧Category，另2内部类仅调试行号且javap指令一致；所有实际加工class、配方JSON、贴图与其他文件字节不变，无测试入包。仅build客户端副本未改用户存档/配置/run/mods。docs/merged-engraving-jei.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 216271dd94f05aa80e522cda33790c2282befca2df6df6d67ad950f9489173f8。

## 三档接口在时间坍缩立场每刻返时（2026-11-27）

- 用户明确单位B/t，时间/追赶/超越接口分别512/2048/65536 B/t，块片六形态同规则。新增CollapseInterfaceTimeProduction由原tick调用，仅真实仍挂载/加载、立场维度且在线节点向本网络实际库存直接insert；同实例同刻去重，满网只接纳可存量、不进返回缓冲、不存离线债务，不补算。无需配置过滤器/输入输出/无限模式。
- TimeTechInterfaceLogic持有每实例临时生产器；块returnItemsToNetwork与片同方法接入。片ticker立场内保持URGENT避免空配置双拒绝休眠漏刻。原光能/频道限制保持，断光网络不在线即停，不新增扫描/强载。原加速、生产与配方费率不变。
- build/collapse-interface-time-server.log两场景通过：真实日光透镜→外部成型球→导入光导AE网与实际时间盘，六形态逐一验证每刻精确量/重复调用/NBT同刻去重/仅123mB余容精确/满网不积存/断光停重亮恢复/拆除停，以及主世界在线不产。前期失败修测试侧面支架误放下方、片误装致密纤维及测试盘选择，未放宽业务。完整build/test通过；collapse-interface-outside.log原125接口/加速/聚合器/作物回归全部通过。
- verify-collapse-interface-time.py/package.json核验2181文件条目，仅Logic/Block/Part与Part$1变化、新增1返时类；其他全部class/配方/贴图资源字节相同，无测试入包。无视觉改动未启动客户端，仅build独立世界，未改用户世界/配置/run/mods。docs/collapse-interface-time.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 f96c4d48f3f827cf5fe1def23fde5be5a66c18ac5305a71571c6335a493dc460。

## 聚合器费用追加降十倍（2026-11-27）

- 用户追加物质聚合器也降为当前1/10。TimePartAttachedProduction.CONDENSER_COST_MB由1500000降150000，即150 B/10t、300 B/s；三档、物质球/奇点、无限模式均复用，产量/间隔/其他费用不变。
- build/condenser-discount-server.log全部125项通过，完整build/test通过。覆盖三档不足1mB不扣/补足整批、缓冲差1满不扣、物质球奇点切换、无限仍付费、同刻去重、NBT与实际磁盘守恒及原加速/作物回归。首轮124/125，一项未改作物付款失败；未改业务或夹具，在全新独立世界复核125全过，首日志保留。
- verify-condenser-discount.py/package.json核验2180文件条目，仅TimePartAttachedProduction.class变化，所有配方及其余文件字节不变，无测试入包。无视觉变化未重启客户端；未改用户世界/配置/run/mods。docs/time-network-costs.md现行表同步。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 6770503ad693c166f1cf04ce427750c905864637e01f05ac773fb80b59ed2160。

## 加速费用再降十倍与配方时间资源降64倍（2026-11-27）

- 用户明确配方仅降低时间资源消耗，不改材料/能耗/加工时长/产出。全部28条正时间费用配方精确除64，无取整，原零费用保持；直接修改time_mb和输入TimeKey数量，JEI沿原数据读取。既有已付预留不主动退款。
- WorkTimeAcceleration四档现为500/1000/2000/4000mB即0.5/1/2/4 B/t；新增共享费用及十进制显示方法，VectorConnections和块片面板/工具栏统一引用。倍率、网络直扣、最高档不降档、同刻防重/嵌套与退款规则保持。作物/母岩/刷怪笼及聚合器费用不变，聚合器仍3000 B/s。
- build/time-discounts-server.log全部240项通过，含实际配方加载、块片缺1mB不付/补足精确/四档实扣/最高不足不降档/同刻去重、核子维度立方真实订单扣时/保存/堵塞及原生产回归。首轮5失败为2处旧费用断言、3处历史夹具仍依赖自动加工，改真实订单交接后通过，未改加工业务。完整build/test通过。
- 客户端time-discounts-client.log/results通过工具栏真实四档费率、块片面板与缩放；两截图已目视，0.5显示正确。仅build独立世界与副本，未改用户世界/配置/run/mods。
- verify-time-discounts.py/package.json核验2180文件条目，仅5业务class与28配方时间费用变化，其他全部字节保持，无测试入包。docs/time-network-costs.md同步。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 66b8a4fe5921a5a378268db5941ef203d188c071c5d356fa36eae762c17878a6。

## 立场内独立光能驱动光导频道（2026-11-26）

- 用户要求立场不传电/频道但光可进入，纤维受照按强度×50kFE每t产光能；异步明确光能独立、只供相连光导AE设备与频道、不转电外输，细4粗8保持。仅立场内实现，立场外上一版正常AE供电/频道保持。
- 新OpticalLightNetwork以真实透镜/导入光束首个不透明接收端强度生成当刻预算，非环境亮度；15=750k、11=550k FE等值/t，使用AE现换算支付原费用。多独立受光节点相加、遮挡后方不重复；弱引用按来源节点记录同刻实付，SIMULATE不扣/多次共享/分网不重生/不积存或离线补算，不写电池/FE/NBT库存，无新增世界扫描/强载。
- CollapseAeEnergyMixin受限网extractAEPower只付光能，provider直接抽取和所有电注入仍拒绝，沿原电源状态与同网光照变化重寻路。CollapseOpticalConnectionMixin立场内仅光导↔光导或光导↔设备相邻外部连接，普通AE线缆/设备串接拒绝。网内普通线、跨维度或非同位置内部远连混入拒光能。CollapseOpticalNodeMixin无真实受光HEAD拒max/used/channel requirements；AdHoc无光零频道，INFINITE也不绕立场。原能量能力/电池/物品能源禁用保持。
- LensBeam.receiverLightAt与CollapseLight.receiverAt新增不要求目标透明的真实入射判定，不改既有光路传播、强度、母岩转换。全部贴图/配方/细粗上限不变。
- build/optical-light-server-verified.log全部43项通过，含全部五类15/12/9/6/3强度公式、预算多次/模拟/不存时、遮挡阴影、独立双光源精确相加与分网不重生、真实外球激发/Y2导入驱动器/存37取37/暗停/重亮/夜停，普通线/FE/创造电池/手动桥隔离，原频道与光路母岩回归。首RETURN拦截顺序冲突改HEAD；测试磁盘朝向、双光源连接遮挡/路径未加载及旧容量夹具跨块初始化均已修，未放宽业务条件。
- 实际客户端optical-light-client.log/results全部通过真实维度导入11强度/550k等值/t、智能1灯、遮挡归零/重亮恢复，三截图已目视。完整build/test通过optical-light-build.log；verify-optical-light.py/package.json核验2333条目，仅CollapseLight/LensBeam/两Mixin与mixin注册变化、4新增class，其余所有class/配方/贴图/资源逐字节保持，无测试入包。只用build独立世界与客户端副本，未改用户世界/配置/run/mods。docs/optical-light-network.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e7b07943e5b8435105cfb61f3eb16065672d9e3e38fcd78ef79db4c547c4562e。

## 五种光导纤维原生线缆与细4粗8频道（2026-11-26）

- 用户要求参照AE2原线缆、细4粗8。五既有物品ID改ColoredPartItem原生CablePart对应Glass/Covered/Smart/SmartDense/CoveredDense子类；放置/连接/能源与ME网络/碰撞/拆除/NBT/细粗总线安装规则沿原版，黄色固定且染色不会换成AE原物品。普通/包层/智能4，致密/致密包层8；中英提示各1键，原物品材质/配方/创造序保持。
- OpticalFiberChannelsMixin仅光导节点getMaxChannels限定DEFAULT/X2/X3/X4绝对4/8，INFINITE沿原禁频道。AdHocMixin仅重算时按网内最小光导上限拒超额、原无控制器超限全网停/移除恢复，设置原错误提示；无世界扫描/ticker。真实控制器寻路与混接细线瓶颈生效，原AE不变。VisualChannelsMixin细灯每频道1、致密传原显示量×4后由原渲染除4，真实最多4/8，原生状态包与供电保持。
- 世界渲染使用OpticalFiberRenderState独立缓存身份，原AE模型几何仅替UV与sprite，28黄色核心/连接/全频道图集追加atlas；顶点/发光/AO保持，破坏粒子同黄色。智能及致密指示真实更新，不再仅装饰。
- build/optical-channels-server.log初8项全过；补五种磁盘37存11取、拆中段断网/重连余26，最终optical-channels-server-complete.log全部9项全过，含五类4→5/8→9超额与恢复、无控4→5/恢复、四模式/INFINITE、NBT、原AE容量/自动混接/细线瓶颈/实际流同步4灯。补夹具跨区块未加载节点及ChunkPos缺import已修，未改业务。
- 实际客户端optical-channels-client-second/final.log及result通过五类真实放置与同步、直线/分支各8频道状态、独立cache不污染AE、黄色图集/粒子、顶点颜色发光AO原样及资源重载；optical-channels.png已目视。首夹具以服务端cap查客户端宿主失败，改真实BE后全过。只用build独立存档，未改用户世界/配置/run/mods。
- 完整build/test通过optical-channels-build.log。verify-optical-channels.py/package.json核验2329条目，仅ModItem/mixin注册/图集/中英新增提示变化，新增14光导class与28世界贴图及目录，所有其他条目含全部配方、旧贴图、母岩逐字节不变，无测试入包。docs/optical-fiber-channels.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 25d8eaa83cb2ecdfbab50eefd23b52bb8f66bca2a23902404be3c97c2f1cd355。

## 片状接口兼容16种附属母岩与恢复空间产晶（2026-11-26）

- 用户报告附属母岩兼容少，并明确确认空间母岩允许片状接口直接产晶；此项覆盖下方此前禁止片状空间产晶的规则。TimePartAttachedProduction恢复空间母岩→空间水晶。自然生长仍仅时间坍缩立场、禁时运与生长加速，费用/产量/无穷余额门槛/实际容量/NBT保持。
- 按真实生长代码与成熟晶簇掉落核对ExtendedAE2.2.29熵、ExtendedAE Plus1.6.4晶格、NeoECOAE21.2.15充能、AE2LT2.1.3过载四组各4档共16母岩。新增4份optional数据映射，无新增强制依赖；TimeMotherRockProducts支持blocks数组、保留旧block格式、缺可选模组跳过、重载清旧映射、显式产物不按名称猜测。其余模组可用数据包扩展，不宣称全覆盖。
- build/mother-compat-server-clean.log带全部四组真实附属和mother-compat-base.log无附属各57项全过：16母岩与空间实际映射、三档付费缺1mB不产/整批精确/同刻不重、缓冲NBT往返、无穷实际接受123后满网不造物，原自然生长/时运/真实AE加速器拒绝/光路/阶段回归。初轮夹具对在线接口完整读档致后续挂载失效，改为实际缓冲独立往返；未挂载接口尝试构造/保存错误也修夹具。后一次旧测试世界光路遮挡断言失败，保留副本并加放置诊断，全新世界全过；未改光路业务。
- 完整build/test通过build/mother-compat-build.log。verify-mother-compat.py及package.json核验2275条目，仅2业务class变化、4映射JSON及其目录新增，其余全部class/配方/贴图/空间生长掉落资源逐字节保持，无测试入包。仅build独立世界，未改用户存档/配置/run/mods，无视觉改动未启动客户端。docs/mother-rock-compatibility.md记录。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 4fc983f26da989e4e8bc3dfe4ff3e852a670848e8d3db6cd29d9cdd391b00d0b。

## 空间母岩仅立场内自然生长、无时运无加速（2026-11-26）

- 用户最终要求空间母岩生长同赛特斯且仅时间坍缩立场内、禁时运与加速。新增SpatialMotherRockBlock按AE2 19.2.17无瑕赛特斯实际规则1/5随机刻选六面，空气/水源长嫩苗→苗簇→成苗→成熟簇，保方向/含水/阻挡/错向拒绝，无瑕不退化，无光照额外要求。原注册ID与物品保持，仅母岩换randomTicks类。
- SpatialNaturalGrowthMixin只在ServerLevel.tickChunk实际随机选中空间母岩时提供一次限定level/pos上下文，其他直接randomTick调用拒绝，回调重入前清上下文，finally恢复。AE加速tag不加入、无BE ticker；片状接口motherProduct移除空间母岩，有限/无限直接产晶都关闭防绕过。其他母岩保持。原版randomTickSpeed仍有效，不承诺外部mod直接改方块或重放整个世界刻不可改变结果。
- 四阶段掉落同赛特斯基础值但无fortune函数：嫩苗/苗簇/成苗各1空间粉，成熟固定4空间水晶，精准返阶段。母岩本体掉落、全部贴图动画、配方、光照5s转换保持。
- build/spatial-natural-server.log初35项全过；补真实带电AE加速器对照赛特斯实际可长/空间不长、真实创造时间源片状有限无限不产及既有母岩回归后spatial-natural-server-verified.log全部52项通过。含真实ServerLevel.tickChunk路径、六面四阶水源/1/5失败/不退化/异维度拒绝/时运0,1,3,10,255各多次固定掉落/精准。补夹具初Item包名被Item类遮蔽编译失败，修import后通过，未改业务。仅build独立世界，未改用户存档/run/mods。
- 完整build/test通过spatial-natural-build.log；verify-spatial-natural.py/package.json核验2270条目，新增Mother/Selection/Mixin3class，仅Registration/TimePartAttachedProduction、mixin注册与四掉落变化，其余全部class/配方/贴图/资源逐字节不变，无测试入包。无视觉改动本轮未启动客户端；docs/spatial-mother-natural-growth.md及两相关说明同步。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ae5ec1ccddca279a1e68a28c0669b3ad06e88769c8f1dd4d8a655f47f7612b0b。

## 空间水晶三阶段动画正式写入（2026-11-26）

- 用户要求三种设计动画并写入。SpatialCrystalRegistration新增BUD/SEEDLING/PLANT三个原生AmethystClusterBlock及物品，64堆叠，中英空间水晶嫩苗/苗簇/成苗；创造栏母岩后、成熟簇前按序各唯一。5/7/9高与4/3/2内缩、六向/含水/依附原生；铁镐及精准采集返本阶段与原空间簇一致。未加自然生长/阶段升级/产晶机制或配方，现有成熟簇/母岩转换保持。
- v2_animated正式资源保留v1首帧逐像素及透明蒙版，三图16×1024/64帧/80t即4s循环，嫩苗尖端微光、苗簇侧晶/成苗根至尖流动，cross/cutout和generated原生动画，无BE/ticker。design.py可重现，animation.gif/preview保留；v1历史保持。
- build/spatial-growth-server.log全部31项通过，含新注册/创造唯一顺序/六面含水/铁镐/精准掉落及原29光路转换立场回归。实际客户端spatial-growth-client-final.log/results通过64帧原生ticker/六方向模型/中文物品/重载，截图两时刻三阶段均有真实像素变化6967/11579/16733，gallery已目视。首客户端验证调用本版本不存在getPixelRGBA编译失败，改原生createTicker后通过；无业务回退。
- 完整build/test通过spatial-growth-build.log；verify-spatial-growth.py/package.json核验2267条目，仅新增18资源、Registration一业务class、中英各3键及两采集tag各3项变化，其余所有class/配方/原贴图资源逐字节不变，无测试入包。全部build独立世界，未改用户存档/run/mods。docs/spatial-crystal-growth-stages.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 cb3e523ac30bc187f20bd227cd1ddea238bfd5ce8bff1e20fd8baa0f6a8bcacb。

## 空间水晶嫩苗、苗簇、成苗设计预览（2026-11-26）

- 用户要求设计三个空间水晶阶段。docs/designs/spatial-crystal-growth/v1_native_stages按正式时间水晶前三阶段16×16轮廓和逐像素alpha延展，映射正式空间水晶簇首帧9色灰紫/冷白调色板；由5/7/9像素高逐级生长，现有成熟簇原样作第四阶段参考。三PNG静态、block cross/cutout及item generated模型仅草稿，未注册/写正式资源/增加生长或掉落机制。
- preview含同像素尺度四阶段和16/32/48px物品栏，浅深背景检查已目视；design.py/verification核验各蒙版和调色板/源资源及正式JAR不变。非实机截图；未改用户存档/run/mods，正式包仍3695d768fea231de424d961391f21d3a6d998e604367f61c229cd5fbde44a8a4。

## 赛特斯照光5秒转卢克斯、立场内再转空间（2026-11-26）

- 用户最终纠正第一段为赛特斯母岩（覆盖最初时间母岩），其余要求保持。LuxSeedGrowth实际透镜端点照无瑕赛特斯100游戏刻转现有最高档SPARKLING卢克斯；立场维度内该卢克斯受真实透镜/导入光路照100刻转无瑕空间母岩。其他维度/退化卢克斯/时间母岩/普通环境光不转换。5t检查、同刻去重、断光暂停/离线不补、SavedData保存保持；新增Stage区分两段防继承，旧无Stage的60s进度清除，母岩不改。
- 沿用外部成型球体受照激发态。CollapseLight.Ray新增focus，内部水平光路整体Y0→Y2，origin/亮度/阻挡/真实照明统一，客户端原Renderer直接沿origin绘制自动同步；竖直/外部光路不变。导入光路在第一阻挡面执行母岩照射，不扫描世界、不强载。配方/贴图/母岩原生生长退化保持。
- build/crystal-light-server-second.log全部29项通过，含实光100刻边界、95刻NBT往返/重复调用、夜晚/遮挡/离线暂停/异维度禁止、真实水平入射激发/Y2/直接空间转换/旧高度不照/退化不转，以及原六向/照明/透镜/立场回归。首27/29，远处强载夹具不保证实体每刻运行、同回调改日夜未刷新skyDarken，补测试每刻实际Lens ticker和原生updateSkyBrightness后通过，未放宽业务条件。
- 独立实际客户端build/crystal-light-client.log及results通过真实激发状态、内部Y2包/13亮度、5s前卢克斯/后空间、断光同步清除7项；外部/转换前后截图已目视。未带第三方光影专项。完整build/test通过crystal-light-build.log；verify-crystal-light.py/package.json核验2249条目，仅LuxSeedGrowth、CollapseLight及Ray变化，Loaded仅行号且javap指令一致，其余class和全部资源逐字节保持，无测试入包。全build测试世界，未改用户存档/run/mods。
- docs/crystal-light-conversion.md及三历史说明更新。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 3695d768fea231de424d961391f21d3a6d998e604367f61c229cd5fbde44a8a4。

## 时间网络直扣、描述删除与非配方费用调整（2026-11-26）

- 用户要求删除截图两行说明、加速不单独配置、非配方耗时统一十分之一且聚合器3000 B/s。块/片canAccelerate仅按原接口档位权限判断，UI点击/启用同规则；实际WorkTimeAcceleration仍直接从在线网络付整档，5/10/20/40 B/t，同目标同刻/最高档不降档/冲突/不足不部分扣/空闲调用收费保持。删除两面板配置摘要、倍率门槛和点击说明，保留倍率/实际费用，备货原功能保持。
- 作物/刷怪笼/母岩统一30/300/1000 B每目标每10t，原产量保持；FAA额外刷怪批次复用此费率。物质聚合器1500 B每10t即3000 B/s，三档/物质球/奇点/无限模式均沿原生产条件。配方费用和全部配方、无限余额资格门槛、收集产时/容量/传输不变。
- build/time-costs-server-final.log全部125项通过，含块片空配置选择/真实1024倍缺1mB不扣/补足精确40B、四档精确付款/同刻防重复/嵌套/移除停止/最高不足不降档，三档生产/聚合器不足/满缓冲/两模式/真实盘守恒/NBT及原接口向量回归。首119/125，修旧费用断言、同源面重复和超过六面的历史夹具及拆卸导入输出模式预期后全过，未为测试改变业务。
- 独立客户端time-costs-client.log及time-costs-client-reviewed.log/results通过零/有限过滤数量均可1024与缩放，中文块片两面板截图目视无配置摘要、片状5/10/20/40 B/t正确；悬停说明调用与中英各两旧描述键删除。完整build/test通过time-costs-build.log。
- verify-time-costs.py/package.json核验2249条目，仅8业务class与中英各删2键，2内部类仅行号且javap指令一致，其余class及所有配方/贴图/资源逐字节保持，无测试入包。全部build独立世界，未改用户存档/run/mods。docs/time-network-costs.md及三历史说明标注现行规则。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ba5404e9a63053c896760ae112e9fe2b82eb8d77250667caca1251a51c2a8302。

## 维度立方按单加工与两种拆除清空（2026-11-25）

- 同步核子现行规则：维度立方仅接受普通/扩展共轭供应器实际订单，交接材料按整数批数入持久缓冲，不再扫描网络库存自动开工。双入口同网所有权、实际块/片形态、最多64条待办与累计溢出检查保持，网络仅付原时间/能源；配方、结构与动画不变。
- 拆主核心清空订单/输入/预留/待输出，不退款、不掉内部内容，核心普通掉落不携任务NBT；界面拆除也先清任务，再沿原规则拆外壳并保留空核心。普通保存读档保留有效有限订单，旧无版本工作清空；仅损坏外壳仍暂停。未自动删除网络既有产物，旧CPU等待任务需取消重下。
- build/hollow-orders-server-final.log全62项通过，含真实d01充足余料无单不加工/单份停止、两份堵塞及NBT精确完成、拆核重放不续作、界面拆除清空、真实CPU有100份余料仅制作一份，以及核子订单/接口加速/原结构供应器回归。完整build/test通过build/hollow-orders-build.log。
- 成品2249条目，build/hollow-orders-package.json及继续任务时独立逐条SHA256复核一致：仅HollowBlock/BE/Dismantler、供应器Logic和2新增内部类变化，核子及所有其他class/资源逐字节保持，无测试入包。未启动客户端，未修改用户世界/run/mods。docs/hollow-bounded-orders.md记录。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9fbc3821716cda97c00adb87655e17bb59a6e7f1b2f155ec6ea578182325878f。

## 核子按单加工与拆除直接销毁内容（2026-11-25）

- 用户报告单个恒星订单持续大量输出及核心NBT续作，最终明确拆除材料直接消失、不返还。现核子只接受普通/扩展共轭供应器的真实加工订单，核对材料/产物与整数批数，实际输入直接交接到核子持久缓冲；不再扫描网络材料自动开工。网络仅付原时间/能源，接口加速不新增次数。待办最多64条，同网所有权和累计溢出限制；双形态按共同种类计批、保存实际形态。
- 拆核清空订单/预留/输入/待输出产物，不退款、不掉内部物品、不生成带NBT核心；恢复普通核心掉落。重放空闲；普通保存保留有版本的有限订单，旧无版本工作加载清空防续作。未自动删除网络既有过量产物，旧CPU等待任务需取消后重下。外壳破坏仍暂停；维度立方未改。
- build/factory-orders-server-verified.log全61项过：真实恒星有1000份库存无单不加工/单单1输出/两次堵塞和NBT后恰2、拆除无内容掉落和任务NBT/新核不续作；真实CPU有100份余料仅扣产一份且空闲；接口128倍在充足库存下仍只完成一份，进度NBT保持。原无限自动加工及打包掉落测试按新行为替换。此前server/final两轮亦全61过。
- 完整build/test通过factory-orders-build.log；verify-factory-orders.py核验2247条目，仅核子Block/BE、供应器Logic和2新增内部类变化，其余全部资源class逐字节保持，无测试入包。本轮未启动客户端；独立build测试，未改用户世界/run/mods。docs/factory-bounded-orders.md说明。
- 成品SHA256 5c576a45b78a1a4e32e7c4987f36bf90c8346db4b47394f994853d46a5d86737。

## 核子右键去聊天、接口加速与Jade加工进度（2026-11-25）

- 用户要求删截图右键状态聊天、接口指向核子加速、Jade长条显示已加工秒/总秒。核子useWithoutItem去displayClientMessage，Shift原行为保持；FactoryBlockEntity.tick接既有WorkTimeAcceleration（与外层原生ticker嵌套防重入），实际事务/时间电力费用不变。原接口档位/供时/同tick付款规则保持。
- 新任务记录FactoryTotalTicks，NBT保存；旧进行中缺总tick按保留产物匹配配方恢复，找不到保守剩余作总时长。ticksDone真实减剩余；空闲无条、堵塞产物仍显示完成。新可选FactoryJadePlugin服务端传真实进度和翻译键，客户端180×14深底青色填充白字居中如32 s / 64 s，精度0.05s；未改其他机器。
- 独立build/factory-progress-server-final.log全部62项通过：实际接口连核子128倍/50B精确付款、同tick不重复、NBT/旧迁移、结构暂停、完成不重复，原退款CPU/巨构保持。首夹具非时间盘被原限制拒绝，第二创造能源无法耗尽，修夹具后全过；失败遗留fixture影响退款夹具，最终清理全过未改退款。
- 实际客户端factory-progress-client-bar.log/result通过真实服务端数据、Jade条/秒数与0.05s，factory-jade-progress.png目视通过。原生主题条不明显改独立Element，测试预览初坐标错误修正，最终条清晰；仅Jade渲染变化未重跑服务端。完整build/test通过factory-progress-build.log；verify-factory-progress.py核验2245条目仅核子Block/BE与3新增Jade类变化，其他class及全部资源逐字节保持，无测试入包。未改用户世界/run/mods。
- docs/factory-interface-progress.md记录。成品SHA256 e5f7a1b40f6d2bce4aa54d832a0e1cf5cea8f2afeb27c30f6cb15e6bfea151ab。

## 成型供应器可制作、JEI样板数量及保存风险修复（2026-11-25）

- 用户截图宇宙奇点盘已装样板而终端不可制作、JEI写材料均1，并报告保存世界卡住。成型逻辑原getAvailablePatterns返回空/isBusy永true，现保留发布，CPU加工输入所有权转原recovered持久缓冲→原返回通道→同网控制器；真实配方/时间能源保持，忙碌/模式锁/非加工拒绝与远程路由暂停保持。普通扩展共享；原样板终端供应器隐藏规则未改。旧错误样板需重写，不静默修改用户样板。
- Batch三类/Network两类新增专用CountedPatternTransfer，直接按配方数量调用AE2 EncodingHelper，替代从1数量展示图标读取；两形态/精确输出保持。时间能源仍机器独立费用，不入样板。模拟不发送。显示格与箭头保持。
- StructureProviders.loadedEntity用getChunkNow/CHECK查询，Factory/Hollow邻控制器及provider不等待FULL块；服务器停止时跳过结构状态/缓存刷新。用户现场日志停Saving worlds、线程读取被系统拒绝，后进程退出，未证明唯一根因；修已确认的退出潜在阻塞路径。未改用户存档/配置/run/mods。
- build/pattern-fix-server-verified.log全部61项通过，含真实CPU提交→成型供应器→控制器→精确产物完成/无重复、原事务/普通扩展/四向回归。首补CPU夹具预放材料被自动加工导致缺料，改提交前放入后全过。首次60项也全过pattern-fix-server.log。
- 实际客户端pattern-fix-client-second.log和pattern-fix-client/counted-pattern-result.txt全过真实JEI专用处理器选择/包传输/预览/编码后解码：宇宙盘1/4/64与卡输出4、穹顶/向量/瞬发完整数量，成型带电核子保存断开正常，Saving worlds到All dimensions saved约1s。首复制历史测试世界掉落物过多，线程停碰撞遍历，仅备份移走测试副本entities后通过，未清用户实体。最后停止期间早退保护由服务端最终退出测试通过。
- 完整build/test通过pattern-fix-build.log；verify-pattern-fix.py核验2242条目，仅新增transfer及指定provider/结构/JEI类变化，全部配方/贴图/其他资源逐字节保持，无测试入包。docs/pattern-provider-crafting-fix.md记录。成品SHA256 49aaad1eb6dff7de25bd70062399b338ede0231d095f926854eb01916457e971。

## 超时空加速卡迁至核子加工（2026-11-25）

- 用户要求卡改核子阶段，异步确认前置配方中的卡换AE2加速卡。e05保留ID改FactoryRecipe，每份4张：AE2卡32、1M时间组件1、时间稳定核心1、熵16、时间/卢克斯/空间水晶块各16；640t、5242880AE、131072B。a04/a05/a07/a10/a11/e17/e18仅替换输入卡ID，数量/阶段/其他费用保持；核子及更高原卡用料保持。功能/材质未改。
- build/audit-hyper-card-nucleus.py适配现行双形态Ingredient核算60条加工，全阶段上限通过、无处理循环、核子前置不依赖核子产物，卡材料可在装配及以前取得。卡单批最高特殊奇点8192、普通红石7299；逆转红石741948、巨树197900464。未修改其余配方来重新平衡。
- 独立build/hyper-card-nucleus-server.log全部113测试通过，新增实际注册卡配方、7前置替换、缺1不扣、真实时间/物料预留、NBT、堵塞保留4张/只返还一次；原加工阵列回归保持。完整build/test通过hyper-card-nucleus-build.log。客户端本轮未启动；JEI沿既有核子类型自动读取。隔离测试资源里未安装可选模组的配方加载警告不涉及成品e05，成品加载和实际加工测试通过。
- verify-hyper-card-nucleus-package.py核验2241条目，仅上述8个配方JSON变化，所有class/贴图和其余资源逐字节保持，无测试入包。未改用户世界/run/mods。docs/hyper-card-nucleus-recipe.md记录。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 f56ef7d140bf7290277e75fb0941473a01023b489beedb202016134aa5e0bdde。

## 成型共轭供应器约束材质外壳正式写入（2026-11-25）

- 用户确认预览写入。普通/扩展新增constraint_shell方块状态0原样/1时间/2空间，现有refreshFactoryMode沿真实结构归属更新，仅变化时setBlock，原BE/库存/配置/朝向保持，无新增ticker或逐帧结构扫描。结构失效恢复原外观。旧世界状态缺属性默认0，现有成型检查恢复对应外壳。
- ProviderShellClient在模型烘焙时包装两类世界模型，原中央10×10像素不拉伸，外围3px切为原约束连接图集四片，与中心一片共面不重叠，按类型/面/连接图集缓存；物品与未成型保持原图。ConstraintCubeConnections双向识别同类成型供应器，异类不连且高台边界保持。两JEI共享预览同步成型外壳。未添加或修改PNG/模型JSON/配方/蓝图。
- build/provider-formed-server-final.log全59项通过，四向单双普通扩展/时间空间状态、六面双向接缝/未成型和异类隔离、原控件与原供应器/加工事务/NBT回归保持。客户端provider-formed-client-reviewed.log/result通过真实普通扩展成型与破坏状态、五片六面模型、两图集与中央原材质，放大四组合截图已目视；未重测第三方光影。首次编译ModelResourceLocation接口名错误已修。
- 完整build/test通过build/provider-formed-build.log，verify-provider-formed.py核验2241条目仅指定显示/成型状态相关类及内部类变化，全部资源及其他类逐字节保持，无测试入包。仅build独立世界，未改用户存档/run/mods。docs/provider-formed-shell.md说明，预览历史保留。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 d2a98b821e733876dabedcbf0e26f45b610648a58c4843d376610b70a6f352ae。

## 成型共轭供应器边缘融入约束材质预览（2026-11-25）

- 用户要求先设计。docs/designs/conjugate-provider/formed-edge-preview/provider-formed-edges.html保留正式中央10×10像素，外围3px改对应约束连接面，内部接缝消失、整体外轮廓保留时间淡青/空间灰紫。普通扩展使用各自中央图案，立体条带和正面对比，可切换约束/类型/成型。
- check.json通过8组合和320/360/500/736无溢出，无脚本错误；preview.png已目视。仅设计示意，未改src/main/正式贴图/JAR/存档/run/mods。正式成品仍e9e209bfd74cb8fd05686aad899321f8b555f107d0e76067711bb5b933debffa。

## 核子JEI默认完整与巨构供应器隐藏自有控件（2026-11-25）

- 用户指出顶层和前玻璃消失，要求参与多方块的供应器隐藏模式按钮/标记槽。FactoryStructureWidget默认cutaway=false，原手动剖视保持。ConjugatePatternProviderMenu新增GuiSync202结构身份，普通/扩展共享同步；成型时标记槽inactive、屏幕移到画外且不画扩展面板，模式按钮visible/active=false，toolbar自动收拢；服务器拒模式切换及标记修改，保留配置库存，结构失效恢复。
- build/provider-structure-controls-server.log全58项通过，增加四向九组合实际打开菜单的结构身份/标记禁用/模式拒绝检查，原供应器与事务回归保持。实际客户端provider-structure-controls-client-complete.log与build/hollow-unified-client/provider-controls-result.txt通过普通/扩展成型隐藏、真实破坏后双控件恢复、默认完整JEI；四菜单及完整顶部/正玻璃截图已目视。前客户端夹具方向坐标错误及替换方块未等同步致开菜单断线，修测试坐标/等待后通过，未改业务菜单定位。
- 完整build/test通过build/provider-structure-controls-build.log；verify-provider-structure-controls.py核验2239条目仅FactoryStructureWidget和供应器共享Menu/Screen及内部类5条变化，其余所有业务/配方/蓝图/贴图逐字节保持，无测试入包。仅build独立世界未改用户世界/run/mods。成品SHA256 e9e209bfd74cb8fd05686aad899321f8b555f107d0e76067711bb5b933debffa。

## 核子JEI修正与巨构左右普通扩展共轭入口（2026-11-25）

- 用户要求核子JEI修正、界匣改名、左右普通/扩展供应器都成型且最多2个、右键供应器独立打开。核子FactoryStructure两侧入口统一接受普通/扩展及混合，至少1个；未使用侧补时间约束。HollowStructure同步扩展兼容，未用侧空间约束；原4080蓝图/单主核/中心水晶保持，第三供应器不能替其他格。调度器保留已有类型/库存。普通openMenu移除控制器跳转，扩展原界面保留；实际block useWithoutItem检查两类正确menu。
- 两类供应器成型时原服务暂停、结构损坏恢复；扩展终端可见性/返回能力同步。核子两入口事务增加WorkSide持久化，原存档回退右侧，退款/产物不跨网络；TimeNetworkAccess扩展入口时间费用白名单及HollowMenu调用返回类型同步，新增成型允许/损坏拒绝专项通过。配方/加工费用/材质保持。
- 核子JEI应用ConstraintCube连接数据，正面默认yaw145、scale16并上移8px，避免原背面/底文重叠；既有scissor屏幕坐标保持（客户端尝试局部坐标导致裁切，已还原）。扩展供应器加入两JEI用途。中英标题/规则/状态同步，“空心界匣”可见文本改几何解构维度立方，不改注册ID。
- build/megastructure-inlets-server-verified.log全部58项通过，含四向九组合/单双混搭/第三拒绝/真实右键菜单/原调度器/回收/退款/NBT。首55/57，原回收夹具用可加工输入自行产2个，换无配方bedrock哨兵隔离后全过，未改回收业务。编译初脚本边界重复方法已修复。客户端megastructure-jei-client-reviewed.log/result通过正式widget中文/非零偏移绘制，截图目视正面及两个完整面板；未声称全整合包光影验收。
- 完整build/test通过build/megastructure-inlets-build-final.log；verify-megastructure-inlets.py核验2239条目仅指定结构/供应器/JEI/接口调用方及语言变化，全部配方/蓝图/贴图和其他条目逐字节保持，无测试入包。全build独立世界未改用户存档/run/mods。docs/megastructure-inlets-and-jei.md说明。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 f808c8427f909ff97d7d0363336d69ac11adaa5481c9e14d78e6a3721859adfc。

## 超时空加速卡删除效果描述（2026-11-25）

- 用户截图要求删除青色效果描述。仅移除appendHoverText添加该行，保留原适用机器列表与紫色（1）、升级提示和加速机制。客户端现有检查同步为描述不得出现，本轮未重启客户端。
- 完整build/test通过build/hyper-card-description-build.log；verify-hyper-card-description.py核验2237条目仅HyperspacetimeCard.class变化，其余类/资源逐字节保持。未改用户世界/run/mods。成品SHA256 1188e5b92614a5e5fca9ec807a78e1b102ea42dadd3b11d71160bab49898eacd。

## 超时空加速卡适用列表补单卡数量（2026-11-25）

- 用户截图指出原版列表有紫色数量而新卡没有。AE2默认仅maxCount>1才显示数量；仅本卡appendHoverText在原适用列表各行追加原Tooltips同款灰括号和紫色1，十九种机器均显示（1），注册/安装上限/加工保持。
- build/hyper-card-count-client.log/result通过十九行（1）及原十九机双向注册，中文截图目视通过。完整build/test通过hyper-card-count-build.log；verify-hyper-card-count.py核验2237条目仅HyperspacetimeCard.class变化，其余所有资源及业务类逐字节保持。未改用户世界/run/mods。
- 成品SHA256 ab9e80c46ffafc53b0ed703a9a3b76dab2b136f320271a878ef2aedf7f47f9dd。

## 超时空加速卡一刻加工与十九种机器兼容（2026-11-25）

- 用户要求每机器最多1张、任务压缩1t、升级栏和卡片双向悬停提示。物品改继承AE2 UpgradeCardItem，按已安装机器注册max1；本地三机四槽跨槽拒第二张、Shift放入及原加速卡兼容。卡片显示效果与已安装机器列表，本地空升级槽显示普通加速卡4/本卡1；原材质/配方未改。
- 兼容AE2压印器；EAE水晶装配/电路切片/扩展压印；EAEP超级装配/切片；AAE反应仓；闪电模拟/装配/过载；AE2CS蚀刻/催生/聚合/粉碎/熵变；ECO集成工作站；本模组三台。原配方校验、材料/能源/闪电/时间费用及并行保持，满足费用和输出条件单次推进完成；压合原生收尾跳过等待并防中途装卡重复产出。AE TickTracker仅装卡机逐tick调度，不扫描世界或循环模拟任务。
- 高耗能水晶配方本地不足从连接网络支付；闪电机装卡扩缓存至至少Integer.MAX_VALUE，满足现版最高128M FE，拔卡保留余能且不能超过原容量继续充电，存读档保留。自定义单份>int FE仍受原取能接口限制，不承诺。催生调用原种子成熟逻辑保数量及原能源检查。
- build/hyper-card-server-complete.log全部8测试通过，覆盖19机第一张/第二张限制及实际配方、128M整份FE/闪电、320k AE超80k缓存、堵塞不吃材料/无能源不产出、真实网络逐tick/拔卡恢复/压合阶段不重复/NBT。首可选机器测试相邻小模板重叠，改独立batch后解决；水晶种子原生成品为自有纯净晶，按原getGrowTo核验。high-energy首多目标Shadow remap错误修正，过载容量取原配置后最终通过。
- 无附加模组独立build/hyper-card-base-final.log全部3项通过；hyper-card-client-verified.log/result通过全部19双向提示和真实中文绘制，hyper-card-tooltip.png已目视。完整build/test通过hyper-card-build.log。verify-hyper-card-package.py核验2237条目，全部配方/贴图及时间规划UI等其余条目逐字节保持，无测试类配方入包。只用build独立世界，未改用户世界/run/mods。
- docs/hyperspacetime-acceleration-card.md说明。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 89a163adf65259ef78de8032d4d0d79c565924e51da3f717c08240d4d4f7aad2。

## 时间规划删除材料明细标题与蓝色选中框（2026-11-25）

- 用户截图要求“材料明细删除，材料旁边蓝框删除”。仅ChronologyView删除材料明细标题绘制、主材料格传selected=false，保留普通格线/缺料色/数量图标/下方明细/点击关联样板，其余界面保持。
- 完整build/test通过build/time-planning-no-highlight-build.log；verify-time-planning-no-highlight.py核验2223条目仅ChronologyView.class变化，所有其他条目逐字节不变。本轮未再次启动客户端，未改用户存档/run/mods。成品SHA256 c901ead5b596064366851dc0d6feb5c637098a58f971a607aa86dddf9a7dc795。

## 时间规划按用户两张预览截图重新还原（2026-11-25）

- 用户否定首版实机变丑，要求直接按两张截图写入。ChronologyLayout恢复正常窗口六行大格和接近截图宽高比；新chronology_dial.png替掉目标旧指针怀表，名称/数量同排、名称下状态、右侧字节；材料数量右对齐图标左侧/接近正常字号/完整数值/四边选中框/下方选中明细，底部短CPU选择、执行核心与需求字节、左取消右深色开始执行。窄屏减少可见行仍可滚动，非时间规划保持。
- 关联样板改居中独立窗口，恢复标题/副标题、当前资源选择、网络说明、两分区说明与张数、各4×2大格和右侧分页；资源框点击切换当前计划资源。窗口开启拦截底下点击滚动和回车，Esc关闭面板，Shift左键真实取出/权限流程保持。顶部更正文案继续保留。
- 首实机运行与build并行重写class导致NoClassDefFoundError，改顺序执行后time-planning-reference-client-second/final.log均成功，最终实际客户端result通过材料点击/三列hover/缺料置前/无CPU禁用/真实Shift取出/其他点击不取/共享料保留/小窗/JEI/关闭；两张最终截图已目视，修了数量过早截断和原按钮构造宽高覆盖。完整build/test通过time-planning-reference-build-final.log；本轮无服务端业务修改，沿用上一轮7项服务端回归。
- verify-time-planning-reference.py核验2223条目仅相关UI类/新增翻译与圆盘贴图变化，其他条目（含配方/全部服务端加工与目标同步）字节不变，无测试入包。docs/time-planning-chronology.md修订；独立build世界，未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 6a2623107f90d2f5768b1c3d6760115f537e2392c644a7c7a1bda50d1e3694a6。

## 时间规划与关联样板时序汇流正式写入（2026-11-25）

- 用户确认写入，随后更正文案为“递归时间阵列已随时为您待命”。正式时间规划采用柔和浅灰蓝/淡线矩形三列网格，缺失淡灰紫且稳定置前、数量左图标右；目标圆盘/名称/表达式/字节和原CPU/开始取消保留。标题中部显示更正文案，窄屏移到标题下居中；无阶段线或分支侧栏。ChronologyLayout统一网格绘制/点击/hover/滚动；ChronologyView按摘要身份缓存排序副本，不改变权威条目。
- 关联样板同款浅灰蓝格，合成/被合成各8格独立页，普通左键显示供应器来源，Shift左键仍真实取到背包，原服务端校验保持。扩大面板后按可用宽度调整主窗，窄屏覆盖/缩放沿同一坐标；覆盖处抑制底下材料tooltip。仅时间规划启用，其他计划原行为保留。
- ExactPlanSummary可选目标同步版本5，兼容读取1～4，真实目标来自ExactCraftingPlan.output；过滤删除样板后保留目标。没有修改配方、材料扣取、费用和CPU调度。
- build/time-planning-chronology-server.log全部7项通过，新增目标往返/过滤保留且真实供应器取出/重算/权限回归保持。客户端首测试缺Component import编译失败修正；最终time-planning-chronology-client-verified.log及result通过实际菜单/三列hover/缺失置前/无CPU禁用/真实Shift取出/原三种普通点击不取/共享资源保留/小窗口/JEI范围/其他计划隔离。首截图直接resize使用错误画布比例，改真实guiScale后最终主窗/样板截图已目视完整显示，文案正确。完整build/test通过time-planning-chronology-build.log。
- verify-time-planning-chronology.py核验2222包条目仅相关显示/目标同步类及新增翻译变化，所有配方/贴图/其余条目逐字节保持，无测试入包。独立build测试世界，未改用户存档/run/mods。docs/time-planning-chronology.md说明。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 0d25f837003521ca8dcfe5ca0d03b05e023cc688a1c4ab48b28c770de0287c8b。

## 关联样板统一时序汇流样式预览（2026-11-25）

- 用户要求关联样板也更新。新docs/designs/time-planning/linked-patterns-preview/linked-patterns.html沿用柔和网格浅灰蓝/淡线/标题/矩形格，保留合成与被合成两区各8格独立分页；普通点击显示来源、Shift左键模拟取出到背包，切资源展示真实合成关系，无虚构末影珍珠产出。
- check.json通过16格/资源关系/来源选择/普通点击不删除/Shift模拟取出/关闭重开和736/530/360/320px无溢出，无脚本错误；preview目视。仅预览，未改游戏源码资源/JAR/run/mods/世界。

## 时间规划网格基底融入周围配色预览（2026-11-25）

- 用户指出网格基底突兀。新docs/designs/time-planning/chronology-soft-grid-preview/time-planning-soft-grid.html仅调整网格配色：基底按窗口背景70%与面板混合、格线复用窗口分隔色、角标降饱和、缺失淡灰紫；明暗主题均贴合周围。原矩形布局/排序/数量/交互保持，仅预览，未改游戏或JAR。

## 时间规划截图矩形网格与缺失置前预览（2026-11-25）

- 用户要求格子按截图显示且缺少置前。新docs/designs/time-planning/chronology-grid-preview/time-planning-grid.html改同一连续3列6行矩形网格、蓝底线/缺失淡紫、数量左图标右，缺失稳定排前；去原上下分组，顶部底部保持。示例已有材料准确标提取数量，缺失标缺失数量，齐料可切换。
- check.json通过18格/单网格/缺失排序/数量/选择/CPU/缺料禁用齐料启用、736/530/360/320px无溢出且文字图标无重叠；preview截图目视。仅预览，未改游戏源码资源/JAR/run/mods/世界，旧候选保留。

## 时间规划时序汇流去侧栏与原版方格预览（2026-11-25）

- 用户选回时序汇流，要求去右栏、四阶段横线并采用原版一格一格物品排列。新docs/designs/time-planning/chronology-slots-preview/time-planning-slots.html保留原目标圆盘/标题/数量/字节/CPU/操作，删除分支侧栏和阶段轴；材料改紧接凹槽方格，缺失与已有上下分组，格内数量、下方单行选中详情。
- check.json通过删除区域、方格比例、缺料禁用/齐料重分组启用、物品选择/CPU/取消/状态恢复、图片及736/530/360/320px无溢出，无脚本错误；preview/ready截图检查。仅预览，旧候选保留，未改游戏源码资源/JAR/run/mods/世界。

## 时间规划保留原材质并突出缺失/已有预览（2026-11-25）

- 用户否定上轮脱离原材质且排版乱，要求第一眼查看缺失/已有。新docs/designs/time-planning/native-material-preview/time-planning-native.html保留正式蓝白边框/时钟盘/按钮/底部线路，左缺失右已有两大区、图标左/数量大字，去英文副标题/阶段轴/分支侧栏，顶部目标和字节、底部CPU/状态/开始取消。原图取外壳清旧中央网格，静态时钟指针预览；原版物品图标嵌入。
- check.json验证缺料禁用、齐料重新分区/启用、物品选中/CPU及530/360/320px无溢出和无脚本错误；preview截图目视，之后去重复线路和补静态时钟指针。仅预览，未改游戏源码资源/JAR，保留旧候选历史。README说明。

## 时间规划独立特点设计预览（2026-11-25）

- 用户要求重新设计时间规划有自身特点，随后明确先设计预览。仅docs/designs/time-planning/chronology-preview下新增可交互候选：时序汇流（目标时钟盘/四阶段轴/原料与分支）和因果清单（目标侧锚/依赖清单），轮播切方案；缺料/齐料、原料选中、CPU、模拟开始取消均本地演示，示例末影眼100/316B，不写游戏。
- 原版物品纹理从本机MC客户端嵌入，界面自绘，主题随宿主；check.json验证两方案缺料禁用、齐料启用、分支CPU及320/360px无溢出，无脚本错误，preview/alternative截图目视。未修改src/main、模组包、run/mods或世界；现有JAR保持3f92ce6d4ca7a56b2a315e2f15e42ab2054c4b0a7c26bf44b946433acee51645。README记录预览边界。

## 库存终端恢复顶部总吞吐（2026-11-25）

- 用户箭头要求上方右侧显示总吞吐。仅SpacetimeInventoryScreen在focused输入输出模式顶部右栏Y48绘制“总吞吐 ±数/s”，复用原signedNet输入速率减输出速率/正绿负红及FE单位，悬停BigInteger精确差与原净吞吐说明。左侧提示限宽避免重叠；纯存储不显示流量。数据/布局其余保持。
- 完整build/test通过inventory-throughput-build.log；verify-inventory-throughput.py核验2081条目仅Screen.class变化，其余全部字节不变，本轮未再次启动客户端。成品SHA256 3f92ce6d4ca7a56b2a315e2f15e42ab2054c4b0a7c26bf44b946433acee51645。

## 库存终端设备并入上方输入输出区（2026-11-25）

- 用户要求去掉下方输入/输出关联设备区，上方输入输出左边直接显示对应方块设备。仅SpacetimeInventoryScreen修改：删除重复关联区标题和独立布局，focused模式方向区直接列设备图标/名称（左）、累计第二行、速率及定位（右），设备分页移到方向标题右侧。总览不再重复显示选中来源；纯存储保持。设备行按可用高度自适应22~30px，点击/滚轮/tooltip位置同步，原菜单/数据/实际定位逻辑保持。
- build/inventory-inline-devices-client.log/results真实客户端通过无背包/双击单物品/纯存储/返回与独立总览页，monitor截图目视无重复标题、设备在方向区；最终仅行高自适应计算及Y+2微调经编译构建。完整build/test通过inventory-inline-devices-build.log；verify-inventory-inline-devices.py核验2081条目仅SpacetimeInventoryScreen.class变化，其余class/配方/资源逐字节一致。独立build世界，未改用户存档/run/mods。成品SHA256 8e1ced9060e2676c2d46051d490007e80951561ffa1d0174b527f46cf79ee066。

## 库存终端单物品与纯存储显示模式（2026-11-25）

- 用户要求双击后仅该物品输入输出、点关联存储只显示存储。新增菜单同步focused及全部物品返回action：可见token双击进入单物品模式/关闭storageView；手动换marker也进入，回总览保持marker和历史；存储返回原I/O模式。Screen按三模式隔离BG/FG/点击/滚轮/tooltip，单物品上部显示当前累计速率，下部仅该物品来源；存储模式无流量总览/统计/来源列表，仅实际盘容器，左下全部物品可退回。新增中英2键，原值不变，流量记录/存储逻辑保持。
- build/inventory-view-modes-client.log/results全部通过实际双击focused、只存储、返回单物品、全部物品不清监控、独立页和无背包；monitor/storage截图已目视无其他物品/无流量信息。完整build/test通过inventory-view-modes-build.log；verify-inventory-view-modes.py核验2081条目仅菜单/Screen类及新翻译变化，配方及其余资源class字节一致。独立build世界，未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 2f46698139815c2932cb1e88f19ba675770eea722b2088b40636b2793b57b6aa。

## 库存管理终端独立双列监控窗口（2026-11-25）

- 用户要求独立类窗口UI、无玩家物品栏、左上监控、左入网右出网、显示数量波动物品、按模组名排列、双击单独监控及输入输出关联存储。SpacetimeInventoryScreen重做自适应窗口，菜单仅1虚拟槽、无36玩家槽，双列各4项独立页/滚轮、下方左右各3来源，底部切实际关联盘容器6项独立页。源设备与真实存储不混淆，原安全定位/互转/FE手动标记/世界面及NBT保持。双击300ms通过当前可见token选精确AEKey并复制此前近期ledger，重复选同物品不重置，物品不消耗/无携带栈。
- TerminalFlowTracker在线无标记也接入观察；网络共享WeakHashMap近期物品缓存，成功MODULATE才计、每网络只记一次，60游戏秒无活动移除、最多1024种/每种64明确来源+其他汇总、20t限频过期；只同步可见最多8物品和详情，不扫描世界或提取库存。总览仅物品、会话内历史，不补离线/未装前；原选中持久历史保持。新中英10键，原翻译值不变。
- build/inventory-window-server.log全部16项通过：原真实物品/存档/世界面、实际盘/外接容器/子网/权限/分页和新无标记流量/模拟不记/可见token选择/不改库存。客户端首提前开菜单导致测试方块未同步；second固定AE2首位断言不符实际ae2ts排序，改实际模组名顺序后inventory-window-client-final.log/results全部通过真实双击/无背包/两方向/独立页/实际磁盘/缩放截图，monitor/storage/compact目视。未装第三方光影/JEI专项运行；原手动FakeSlot机制保留。
- 完整build/test通过inventory-window-build.log；verify-inventory-window.py核验2081条目，仅终端显示/记录/菜单类、样式及新增中英键变化，全部配方与其他class资源字节保持，无测试入包。docs/inventory-monitor-window.md说明，独立build测试世界，未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 00933345be28e24a7c0c7a5f65896eb71d600d131c8eaf971b8af585d1d92ee8。

## 跨接口共用目标面渲染合并（2026-11-25）

- 用户截图一青一白连线共用目标面却整面发白；根因旧VectorConnectionRenderer仅同一接口内部合并方向，跨接口覆盖面同位重叠。新客户端VectorTargetFaceRenderer收集实际可见BER贡献，AFTER_ENTITIES清空/AFTER_BLOCK_ENTITIES按目标坐标+方向合并并绘一次：混合I/O蓝白双框、同向蓝或白面仅一份。独立透明深度测试COLOR_WRITE层避免覆盖面深度互压，阴影轮跳过；原缓存几何复用，无世界扫描/服务端改变。连线箭头编号/hover/传输保持。
- build/vector-shared-face-client.log及shared-face-results.txt通过两真实接口共用同一石头面，混合方向3→双输入1→双输出2，每帧一标记，实时模式同步；三张实际截图目视蓝白框与单向面正确。未启动第三方光影。完整build/test通过vector-shared-face-build-final.log；verify-vector-shared-face.py核验2079条目新增4渲染class及仅VectorConnectionRenderer变化，其余全部class/配方/资源字节不变，无测试入包。仅build独立世界，未改用户存档/run/mods。
- docs/vector-shared-target-faces.md及vector-face-pairing.md说明。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9ddd9a23aecc428e8a724d47f177a1e6adaf6fdf97f66df348fe5aaa6477ef71。

## 接口默认块状产出与两形态材料兼容（2026-11-25）

- 用户截图要求默认合成块状、片状也可合成，参考扩展样板供应器。三档时间/追赶/超越接口默认加工产物改块状，Batch后续材料用Ingredient双选（块在前）；核子/维度原料默认块状，InterfaceRecipeForms仅对三档无自定义数据接口展开块/片，两形态可混合凑数、重叠需求先合并，模拟不花料，实际预留/失败退款沿原事务存实际取走的AEKey。带组件接口严格匹配保持。原六个互转配方未改；8配方仅形态变，数量/阶段/费用保持。网络JEI输入双形态轮播、输出保持默认块状。
- 独立build/interface-recipe-forms-server.log全部112项过，新增块状默认/Batch两形态/网络混合/缺1/重复需求不双花/自定义物品拒绝，原工厂维度真实预留退款/NBT及阵列空间回归保持。客户端interface-recipe-forms-client.log/results全部通过默认块状、Batch双形态同步、网络JEI双形态及原材料/费用/动画；时间及追赶块状产物截图目视通过。完整build/test通过interface-recipe-forms-build.log；verify-interface-recipe-forms.py核验2075条目，仅8配方形态/3业务类及新增helper，其余所有资源class逐字节保持、无测试入包。仅build独立世界，未改用户存档/run/mods。
- docs/interface-recipe-forms.md记录；成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e13e466c750a32e8a874a822215111a96f1ea6d4caeb7792b74396d275923871。

## 截图配方补齐与访问端口替换（2026-11-25）

- 用户要求补齐前两截图空位，第三截图材料访问端口改4个128立方存储组件，其余不动。仅time_storage_component_64m与256m工作台配方底部R R→RCR（补同配方前级时间组件1个，工作台现3前级）；a08引力弹弓/a04追赶接口第二材料空间几何访问端口2→ae2:spatial_cell_component_128×4。其余配方含装配存储加工的2前级、费用/产出保持用户明确范围。v8文档和核算为历史，不再代表这4处现值，未为重新平衡改其他配方。
- 完整build/test通过build/recipe-slots-ports-build.log；verify-recipe-slots-ports.py验证JSON准确限定修改并核验2074包条目仅这4配方变化，其余所有资源/class逐字节一致。未启动客户端或改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 26627533146d78151c14e6f2e0928c1e9d19a565859f6951f2fec0c99851564f。

## 配方v8通过前置嵌套形成约200M成本（2026-11-25）

- 用户纠正成本设计本意：配方页投入适量组件，通过层层嵌套达到几十M/约200M，参考闪电科技。核对本机ae2lt2.1.3实际过载→量子→稳定主核心8倍递进及多分支，重做30条JSON，不新增物品/运行依赖。高级核子/维度每种直接材料≤128；镌刻单元进入装配，256K→1M/4M/16M各3前级，64M/256M各2前级，每次1产出，修原14前级产16的倒挂；后两档工作台配方与加工一致防旁路。原阶段/时间电力、向量低耗、透镜、弹弓第三阶段、每根光纤4空间晶、中天4穹顶及删除计算单元配方保持，αβ仍不产出。
- 巨树7类直接投入：欧拉1/超越1/瞬发1/核子4/装配8/橡树苗1/恒星128。普通前置保守展开红石198169632、时间晶138044952，长期摊余料红石198134084；欧拉约124.92M、瞬发50.62M、超越22.38M。特殊奇点/αβ/恒星等仍沿用户既定自身计量，以上不含进一步制造恒星的成本，不是各原料合并总数。60加工全部阶段预算通过audit-v8.py（阶段最高788/9247/66384/801706/198169632）；整数批次/稳态双账、无未知普通项、处理图无循环含恒星、核子无维度依赖通过。空间晶玩法仍待用户。
- 独立build/recipes-v8-server.log全111项通过，真实嵌套材料扣取、缺费不扣/NBT/满网一次返还及原阵列/瞬发/工厂/空间回归。客户端首检查脚本多括号编译失败已修，recipes-v8-client-final.log/results全过，树苗7类小量输入/恒星6材料/镌刻光束其余箭头；树苗/向量截图目视。完整build/test通过recipes-v8-build.log；verify-recipes-v8-package.py核验2074条目仅30配方变化，所有class/贴图及其余资源字节保持，无测试入包。仅build独立世界，未改用户存档/run/mods。
- docs/配方_v8_嵌套版.txt及recipes-v8-nested-progression.md记录；原版配方保存在build/recipes-v8-original/progression。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e787d558503b55e617e805268f6530e017ff3ec7a2cbdb1812ab16fefcf8319c。

## JEI仅镌刻机使用光束、其他使用箭头（2026-11-25）

- 用户纠正上一轮范围：仅镌刻机保留右图光束，其余使用箭头动画。Batch仅engraver使用RecipeWorkIndicator，其余恢复createAnimatedRecipeArrow(80)及原箭头位置；Network核子/维度恢复同款箭头；旧单料注入、时间转换页亦使用80t渐进箭头。旧单料镌刻及机器操作界面保持。
- 完整build/test通过build/recipe-engraver-only-build.log；包核验recipe-engraver-only-package.json通过2074条目，仅4配方Category变化，所有配方/贴图及其余类逐字节保持，无测试入包。客户端检查断言已改为区分镌刻光束与其余箭头，本轮未再次启动客户端。docs/recipe-work-indicator.md更新现行规则；未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 b85c563b082ef550252cb13960690d22f9d210f07fce37fe0a91e2440bcca1bc。

## JEI加工指示统一为镌刻光束（2026-11-25）

- 用户两图要求统一成右图样式，确认右图为原MachineWorkAnimation.probe的灰紫底座、白色下缘与青白竖直光束。新RecipeWorkIndicator复用同一绘制函数、80t循环；Batch三类及Network两类替换原生粗箭头，位置调整保留输入输出间居中。旧时间转换页同步替换静态箭头，旧单料注入页时钟改同款probe且保留原配方时长节奏，旧镌刻保持。机器操作界面未改。
- 独立build/recipe-probe-client首轮因低帧率40帧等待导致stage7超时，beamReview仅测试等待缩为8帧后build/recipe-probe-client-final.log/results全通过，实际三批量/两巨构同款注册、原材料格/原时间费用/同步均过；装配/维度/恒星连续截图已目视，光束位移及渐亮正常。仅build独立世界，未改用户存档/run/mods。
- 完整build/test通过recipe-probe-build.log；verify-recipe-probe-package.py核验2074条目，仅新增显示类及4个配方Category变化，所有配方和贴图资源逐字节一致，其余类保持，无测试入包。docs/recipe-work-indicator.md记录。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 653ac79c0c8bbaa989af59a0ab7133c570d01e76a500f700fb7a61bef1abecb0。

## JEI时间移出材料格并独立费用行（2026-11-25）

- 用户要求配方中时间删除、像闪电科技配方闪电一样展示。核对本机ae2lt-2.1.3 LightningAssemblyCategory javap确认其lightningCost/tier绘于配方下方居中文字，不占输入格。核子/维度显示View保留原inputs，materialInputs过滤TimeKey并紧凑重排，timeCost精确汇总；底部独立居中“时间: N B”，装配批量页同步居中，零费用不画；毫B用BigDecimal精确显示不截断。实际时间扣费/JSON/事务保持。
- 独立build/recipe-time-cost-client.log/results通过恒星实际原262144000mB保留、六真实材料格+一输出、零时间视图、原页面/渐进箭头；恒星截图目视时间格消失且下方262144B行。参照现有闪电科技，不新增运行依赖。完整build/test通过recipe-time-cost-build.log；verify-recipe-time-cost-package.py核验2073条目，仅显示类与行号变化，Network外类javap -c -p一致，所有配方及加工class逐字节保持，无测试入包。独立build世界未改用户存档/run/mods。
- docs/recipe-time-cost-display.md说明。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9c489a17cf99e67386e847ed2427f9e6c27f3029fe0ceb13cfba90380903995e。

## JEI数量文字穿透提示框修复（2026-11-25）

- 用户截图显示数量穿到悬停提示上。CompactRecipeLayout.Count删除额外Z+200，依赖JEI自身slot overlay已提供的Z+200，防止叠加为400越过提示框背景。格内数量/字号/布局/渐进箭头及配方不变。
- 实际JEI独立build/recipe-tooltip-client.log/results通过原页面/精确32768提示；用真实RecipeLayout与RecipeSlot.drawTooltip覆盖输入区截图recipes-tooltip-covered.png已目视，白色数量不再穿透，提示原生半透明背景保持。完整build/test通过recipe-tooltip-build.log；verify-recipe-tooltip-package.py核验2073条目仅Count业务变化及外类行号，外类javap -c -p字节码相同，其余条目逐字节保持，无测试入包。未改用户世界/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 871ffc83a2a5f514fd131f3cec9b65a8cc39eea4ed8494efb5d1dd1b6315f9dc。

## JEI配方格紧凑拼接与渐进箭头（2026-11-25）

- 用户截图要求材料格拼在一起、中间渐进箭头。BatchJeiPlugin三机器输入原38/32间距改18px紧接；NetworkRecipeJeiPlugin两巨构原43/35间距改18px紧接。输入按3/4列纵向居中，输出位置相对对齐；页面压缩为170/190×110。数量改格内有界缩写覆盖，悬停保留精确数，网络时间格用B数量；不改实际材料/加工。
- 共享CompactRecipeLayout生成一次数量标记，最大16px宽、0.75字号比例，避免大数量覆盖邻格。两类页面均采用JEI原生createAnimatedRecipeArrow(80)循环左向右填充，展示用4秒循环、实际加工时长文字保持。
- 独立实际客户端build/recipe-layout-client.log/results通过原配方/100k同步及真实IDrawableAnimated注册，向量/穹顶/恒星紧凑图已目视，两恒星截图填充相位明显不同。完整build/test通过recipe-layout-build.log；verify-recipe-layout-package.py核验2073条目仅新增布局及Count两类、修改两Category和NetworkPlugin，全部配方和其他资源逐字节保持，无测试入包。未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 65e77f221677ab33952369451a8f7342e5195e6c34391c87925733c349ed8d6d。

## 删除超时空计算单元配方与恒星脉动核子配方（2026-11-24）

- 用户截图对应assembly_crafting_unit（合成单元1/时间处理器156/拓扑156/时间晶1562/熵156），删除此超时空计算单元配方，保留物品及时间计算核心。用户异步明确“核心脉动”即恒星脉动，挑选后续高级配方加入。
- 新增stellar_pulsation核子64秒产1：时间晶32768/卢克斯16384/空间16384/熵1024/拓扑4096/超时空卡64，时间262144B、电10485760AE；自身不依赖逆转/LongMax/维度或自身，无循环。后续额外恒星：逆转4、LongMax组件4、维度主核8、超越16、中天16、瞬发32、欧拉64、树苗128；宇宙盘原有1保持。αβ仍无产出配方。特殊脉动按自身单位核算，其配方本身最高奇点524288<核子1M，全部60条预算通过recipes-v7-cost-audit.json。
- build/recipes-v7-server.log全111项通过，新增真实核子恒星精确物料/时间、缺1不扣、满网暂存/NBT/一次返还，原110回归保持。实际JEI客户端recipes-v7-client.log/results通过核子恒星唯一配方及截图配方消失、原同步与加工页；截图目视。完整build/test通过recipes-v7-build.log，verify-recipes-v7-package.py核验2071条目，仅新增恒星/删指定配方/8配方加材料，其余所有class资源逐字节不变，无测试入包。独立build世界未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 65ab00a2649ce103e0c9500a8d158a0ad43d4a66df77d30481e465d3d7e2673e。docs/recipes-v7-stellar-pulsation.md及配方_v7_变更.txt记录。

## 配方v6按展开原料上限重平衡（2026-11-24）

- 用户澄清阶段上限需计普通材料递归原料，1000铁块=9000铁锭不能视作1000；异步明确“奇点等特殊产物单独计量，只展开普通合成材料”。覆盖v5直接投料口径：每份配方每种原料累计≤1000/10k/100k/1m/200M，同种跨输入合计，不将不同原料混为总数。普通组件/机器/粉块全展开，特殊奇点/纠缠奇点/αβ/恒星脉动/球闪按自身单位；熵展开奇点，奇点不展开聚合废料。时间/电力/可复用模板不计。
- 离线recipes-v6-costing.py读取实际Minecraft1.21.1/AE2 19.2.17/本模组配方，明确标签代表及基础可采集物，按整份整数批次进位、余料不抵扣，不靠多产出摊薄。多途径优先本模组批量再选固定无环普通路线，是可用保守账单，整合包改配方需另核。60条全部通过validate-v6-cost-audit.py且无未展开普通中间项；26配方仅数量降低，机器阶段/材料种类/产出/时间电力/4穹顶/向量低耗/光纤4晶保持。为后续组合，维度中间核心留余量；树苗最高铁168414706。注入制镌刻机最高圆石788/铁527。
- build/recipes-v6-server.log全部110项通过，真实扣料/缺料不扣/NBT/网络时间/满网返还及原阵列工厂空间回归。实际客户端recipes-v6-client.log/results通过调整后JEI穹顶用量、向量、五维度/光纤及原100k存储同步，截图目视通过。完整build/test通过recipes-v6-build.log；verify-recipes-v6-package.py核验2071条目只26配方数量变，其余全部class与资源逐字节保持。全build测试副本，未改用户世界/run/mods。
- docs/配方_v6.txt附各配方最高三种展开量，docs/recipes-v6-raw-costs.md说明边界，v5保留历史。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 265938d0c7f790382ba1964012e8fca19d8de2afa03a0b61c9324f4394d1f1c0。

## 配方v5阶段迁移与千/万/十万/百万/两亿梯度（2026-11-24）

- 用户最后数量要求覆盖此前中断版本：注入器1000、镌刻10k、装配100k、核子1m、维度约200M，按每份每种直接物料上限，不含时间费，不把所有辅料拉满。26新改配方（24旧修改+2新增）、删除f01粒子产出；向量镌刻低耗为1K时间组件1+2³空间组件1+时间处理器8。所有空间盘输入换同档组件。
- 镌刻：两访问端口/记忆/并行/递进/样板/稳定；迁入递进/样板用处理器代熵，空间端口用256K组件解除装配前置。装配：超时空计算单元（新增）及计算核心/穹顶/熵；核子：逆转/宇宙奇点盘（新增）/Long Max组件及装盘，Long Max前置超越换追赶防跨阶段；维度：瞬发/欧拉/中天，中天含4穹顶。宇宙盘使用恒星脉动1和αβ各100k；粒子/恒星脉动无产出配方，来源未定义，空间水晶玩法仍待用户，不能声称完整生存主线。
- 注入输入256→1000，装配输入65536→100000，菜单/自动化/NBT一致，输出及普通堆叠手取保持。Batch输入CODEC提高100k但非装配构造仍限65536。JEI数值独立行+k缩写/悬停精确数，解决100k旧格重叠；贴图/世界结构及游戏机制保持。
- validate-v5-recipes.py核验19项阶段/上限/组件/特殊材料不产出/光纤4晶/机器引导前置。服务端首109/110通过（注入旧容量截断），扩容后109/110（透镜夹具已有5t累计），清该测试端点last/work后build/recipes-v5-server-verified.log全110过，含100k装配实际扣料/NBT/缺1/满容量、200M真实维度时间预留/返还及原阵列空间瞬发工厂。未改透镜业务。
- 实际客户端build/recipes-v5-client-final.log/results通过100k菜单同步、JEI五维度/穹顶装配100k/低耗向量及原光纤，修数量布局后截图目视通过。完整build/test通过recipes-v5-build-final.log；verify-recipes-v5-package.py核验2071条目，新增2配方删1，仅指定配方和容量/JEI类变化，其余2033逐字节保持，无测试入包。全为build测试世界，未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 82ef0a78be7a54af2c789087da9e10716699ea07dac0c5ab1ff00b500787cadc。docs/配方_v5.txt及recipes-v5-implementation.md记录。

## 向量仅待连接时显示虚拟选取（2026-11-24）

- 用户截图要求空闲向量不显示蓝白虚拟框，仅等待连接时显示。仅VectorSelectionHighlight增加主/副手工具待连接身份与端口检查，复用物品CUSTOM_DATA同步；空闲/取消/成功后恢复原生框。按不可变组件身份缓存，组件改变才读取NBT，不逐帧复制；原已连接目标框、线路及服务端交互保持。
- 独立客户端build/vector-pending-hover-client-final.log/result通过真实源面选择、主手及副手等待、空闲/取消/成功后原框、三档连接/源面锁/目标共用/同步重载。首轮旧测试固定两条连线使新增第三条后等待超时，修测试计数后最终全过；空闲/等待截图已目视。仅build独立副本，未改用户存档/run/mods。
- 完整build/test通过build/vector-pending-hover-build.log；verify-vector-pending-hover-package.py核验2070条目，仅VectorSelectionHighlight.class变化，其余逐字节一致（含巨树动画），无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ed01e7ab6181afee87884d3df76a7cef5f3f40df6c8ecd21edb2e3e91cd23aa1。docs/vector-hover-frames.md现行规则已更新。

## 巨树万象起源动画正式写入与减负（2026-11-24）

- 用户确认v16写入并要求减少卡顿。新增YggdrasilOriginRenderer/Material和3着色器资源：10条三维磁线（8近干回返、2外侧穿冠）、树腰三轨各一星体、24秒满圈后2秒不停转渐变，太阳/水/金→地/火/木→土/天王/海王；根脉、流光、柔光、光种及扩散波保留，已去冠/底/心核小环不恢复。星体用球面光照和辨识纹理的面片，真实地形深度测试；不改变树体贴图或蓝图。
- 复用原formed同步控制成型开/修复关/再成型重启；重复网络状态包不重启。仅状态包附VisualBlueprint支持26版大树三倍定位，动画时钟客户端内存保存，无新增服务端ticker、粒子实体、产出或费用。全树每帧一次绘制，运动交GPU、两共享静态网格13300/6524顶点，112格外LOD、包围盒192格距离/视锥剔除，树内心核跳过隐藏区段但保留全树视锥检查；资源重载释放再建，无逐帧树扫描/曲线重建。
- build/yggdrasil-origin-server.log全部33项通过（原生长/接线/生产及新状态时钟/旧包/旧蓝图）。客户端首镜头进入低档导致近景断言失败，调整后second/final通过；实际GPU编译、全树显示、连续帧零重上传、远景降细分、真实修复/恢复包、资源重载、夜景/第三组土星环截图已目视，独立build副本，未改用户存档/run/mods。未做第三方光影或通用FPS承诺。
- 完整build/test通过build/yggdrasil-origin-build.log；verify-yggdrasil-origin-package.py/package.json核验2070条目，新增5条，仅2业务class和4内部类变化，其他2059逐字节一致，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ae103223f35723873f699540a77d1a937675c0cbc9d76abac0d36ad9b75716ff。说明docs/yggdrasil-origin-animation.md，v16 README记录正式采用，历史预览保留。

## 巨树磁线立体绕干候选（2026-11-24）

- 用户要求磁线稍多、立体包裹树干。独立docs/designs/yggdrasil/origin-animation-v16-spatial-trunk-field保留历史，6线增10线；8条近干回返线按45度方位环绕轴心，交替半径60/78，4前4后并用高度投影与树体分层表现深度；另2条外侧开放线保留v15穿冠高度Y60/外弯100。上行流光沿空间投影曲线运动，星体和其他动画保持，仅预览。
- browser-check通过10线/8回返2开放/4前6后、八方位椭圆投影与半径、原穿冠曲线及星体交接/循环/窄屏，无脚本错误；preview/surface已目视，README说明为轴心前后分层示意。正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树外侧磁线穿冠候选（2026-11-24）

- 用户要求外侧线冲出树冠且弯曲更大。独立docs/designs/yggdrasil/origin-animation-v15-crown-reaching-lines保留历史，仅两条开放外线从Y750→390延长为Y750→60，端部外弯12增为100并采用平滑二次曲线；腰距60/78/100、四条内侧回返、六线总数、上行流光及星体动画保持，仅预览。
- browser-check通过外线端点/曲率、6线4闭2开、流光位移及星体满圈不停转渐变/循环/窄屏，无脚本错误；preview目视外线穿出冠顶，README/verification记录。正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树贴干少线候选（2026-11-24）

- 用户要求线少一点、挨着树干即可。独立docs/designs/yggdrasil/origin-animation-v14-close-trunk保留历史，两侧各9减各3共6条，腰距60/78/100；近干各2回返、各1开放（共4闭2开），开放线收短为树干/根基附近、端部外弯12，删除远处束线，其他动画不变，仅预览。
- browser-check通过6线/4闭2开/贴干三层距离、上行流光及原星体/交接/循环/窄屏，无脚本错误；preview已目视，README/verification保存。正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改正式资源/世界/run/mods。

## 巨树双侧磁线加密候选（2026-11-24）

- 用户要求再密、主要分布树干两侧。独立docs/designs/yggdrasil/origin-animation-v13-dense-flanks保留历史，两侧各9线共18（v12共10），腰距65/76/88/105/116/128/142/158/177，外缘略收拢、间距压缩，近干各3回返/外侧各6开放，总6闭12开；不加中央横穿树干线。其他去环/上行流光/星体不停转渐变保持，仅预览。
- browser-check通过18线/6闭12开/九层收拢距离/流光及原星体与周期/窄屏，无脚本错误；preview目视两侧密束，README/verification保存。正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树磁线收拢树干候选（2026-11-24）

- 用户要求磁感线主要以树干为基准聚集附近。独立docs/designs/yggdrasil/origin-animation-v12-trunk-field保留旧版，腰部五层横距从140/195/255/325/390收拢65/90/120/150/190，近干密亮、外侧渐淡；开放线纵向收短为根系上段至冠层，端部外弯68降35。4闭6开/上行流光/无冠环/星体三轨满圈不停转渐变保持，仅预览未安装。
- browser-check验证收拢距离、内闭外开/流光及原变星/周期/窄屏通过，无脚本错误，preview已目视。README/verification记录，正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改正式资源/世界/run/mods。

## 巨树磁线内闭外开候选（2026-11-24）

- 用户手绘侧面明确仅近树干磁感线闭合。独立docs/designs/yggdrasil/origin-animation-v11-open-field-lines保留历史，近干左右各2条回返线（闭合内部由树干遮挡），外侧左右各3条竖向开放曲线，腰部较直、上下外舒，不返回树干或形成外罩；共4闭6开，上行箭形流光。冠环不恢复，三轨星体/不停转渐变保持，仅预览。
- check/browser-check验证4闭6开/无冠环/流光及原满圈变星/运动连续/循环/窄屏，通过无脚本错误，preview目视开放线贯通上下。README/verification记录，正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改正式资源/世界/run/mods。

## 巨树两翼展开磁场候选（2026-11-24）

- 用户指出v9差异大且像球包裹。独立docs/designs/yggdrasil/origin-animation-v10-open-dipole保留历史；移除八方位球壳经线，改左右两翼各5条嵌套外弯磁线，汇聚点位于树腰下部/冠层下部，不包冠顶或根尖；所有线束置于树体背后，不画正面纵向罩线，淡青蓝上行流光保持。星体/三轨/不停转渐变不变，仅预览。
- browser-check通过10磁线/无冠环/流光位移及原星体与循环/窄屏，preview目视左右展开且上下敞开。README/verification保存；正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/存档/run/mods。

## 巨树整体磁场与去冠环候选（2026-11-24）

- 用户两图要求去树冠蓝环，整体加类似地球偶极磁场。独立docs/designs/yggdrasil/origin-animation-v9-magnetic-field保留旧版，删除四层树冠蓝环前后半圈/沿环星点及旧三天穹弧；新增八方位×三外展层级24条根部到冠顶外弯磁力线，包围地下/树干/树冠，前后分层淡青蓝、缓慢上行箭形流光。为参考磁场的艺术外观非物理模拟，树腰三轨与放大星体/满圈不停转渐变保持。仅设计未安装。
- check/browser-check验证24线/冠环0/流光位移及原星体满圈渐变、运动连续/周期/窄屏，通过无脚本错误。preview目视整体磁场与冠环删除，README/verification保存；正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树切换不停转候选（2026-11-24）

- 用户要求切换时不能静止。独立docs/designs/yggdrasil/origin-animation-v8-moving-handoff保留旧版；轨道角度始终时间/24秒匀速推进，完整一圈后2秒边环绕边平滑变星，不再24s锁位。外观78s轮换，位置/外观312s共同闭合，三轨各一位置、大小/其他特效保持，仅预览未安装。
- browser-check覆盖0/26/52/78/286s各转换：满圈才混合、中点0.5且显著位移、位置/尺寸衔接、312s自动循环与窄屏，通过无脚本错误，preview目视。README/verification保存；正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 巨树满圈后平滑变星候选（2026-11-24）

- 用户强调不同星体不能突然出现，绕完一圈才变其他星体。独立docs/designs/yggdrasil/origin-animation-v7-smooth-handoff保留旧版，每轨24秒完整一圈后在出发点停2秒，颜色/纹理/半径渐变下一颗，太阳光晕/土星环同步淡变，再启下一整圈；不提前混色，不异地生成。三组周期78秒，末组也平滑回首组，成型即显现/三轨各一颗/放大慢速与去环保持。仍仅预览未安装。
- browser-check通过三交接点完整圈后才混合、转换中点权重0.5、原位不跳/尺寸连续、周期播放与窄屏，无脚本错误；preview目视转换中点。README/verification记录，正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 巨树放大慢速三轨常驻循环候选（2026-11-24）

- 用户要求星体更大更慢、每轨一颗、类似循环、巨树成型即显现。独立docs/designs/yggdrasil/origin-animation-v6-living-cycle保留v1～v5，仅预览未安装。三轨各一颗同时出现，太阳尺寸32原16，小星体至少11，其余约2.2倍；24秒一圈替3.1秒，三组太阳/水/金→地/火/木→土/天王/海王，每圈同点交接，72秒持续循环不结束。根脉/心核/天穹/光种从0秒直接启用，原底黄环和小环不恢复。
- 成型即显现/失效关闭记录为未来游戏实现要求，本轮没有改成型事件或正式渲染。check.cjs/browser-check.json通过0秒三轨各一颗、三组九体、放大尺寸、半圈位移/72s复位、自动跨周期播放及窄屏无溢出，无脚本错误；preview目视。README/verification保存，正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树三环与星体单圈候选（2026-11-24）

- 用户要求太阳只出现绕一圈、两斜环中间一环、各星体出现一次环绕后消失。独立docs/designs/yggdrasil/origin-animation-v5-three-orbits保留v1～v4。树腰Y24半径39三轨：中环水平，两侧倾斜约±33度；太阳19–23s先沿中环一圈消失，随后八行星每4s一颗交替三轨，0.45s凝聚/3.1s恰一圈/0.45s淡出，海王星55s结束，轨道56s淡出；不累计或重复。原底黄环/心核小环保持删除，其他起源动效保持，仅预览未安装。
- check.cjs/browser-check.json九星体名称顺序与每颗0→1圈、太阳结束消失、最终清空、播放/视图/开关/328px无溢出通过，无脚本错误；首检查因0.1秒滑杆舍入0.45s采样失败，改滑杆0.01精度后通过，实际一圈逻辑不变。preview目视两斜环和中平环。README/verification已保存；正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树太阳环绕与去心核小环候选（2026-11-24）

- 用户要求太阳也沿行星轨道环绕，并删除截图三重黄色心核小环。独立docs/designs/yggdrasil/origin-animation-v4-orbiting-sun保留旧版；太阳从树腰中心移到Y24平面半径30的环绕轨迹，12秒一圈，前后半轨分层，原凝聚/隐去时间保持。删除心核三层同心椭圆描边，柔光与其他起源动画保持，底部黄环不恢复；八行星仍逐颗出场绕行消失，仅设计未安装。
- browser-check验证太阳四时点位移、整圈复位与半周前后切换，原八颗顺序/单颗/隐去、播放与窄屏通过；preview目视心核小环删除与太阳移至轨道。正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479，未改游戏资源/世界/run/mods。

## 巨树去底环与星球逐颗出场候选（2026-11-24）

- 用户截图要求删除底部黄色虚环、星球依次出场。独立docs/designs/yggdrasil/origin-animation-v3-procession删除Y4半径40常驻黄色环，v1/v2保留。太阳仍19–22s凝聚、57–60s隐去；八行星23s起每4s一颗，前0.6s凝聚、约3.1s一圈、末0.65s消散，再换下一颗，不累计八星同屏；当前行星显示其自身轨道。其他起源特效保持，仅预览未入游戏。
- check.cjs/browser-check.json验证八颗名称顺序、各阶段数量、23–56s逐0.1s最大同屏1颗、消失/播放/视角/特效/窄屏布局，无脚本错误。preview/surface目视底环删除且当前一颗行星。README与verification记录；正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 巨树树腰太阳系动画候选（2026-11-24）

- 用户要求保留前版，在树腰依次出现太阳与其他行星，围绕转动随后消失。独立docs/designs/yggdrasil/origin-animation-v2-solar保留v1全部原文件，v1预览SHA256仍050d3c286e55332e1962d1d80b48ec436169ea7208679b0032c858860b218e06。
- 60秒原四段保持，Y24太阳19–22s凝聚，水/金/地/火/木/土/天王/海王23s起间隔2s依次显现，内快外慢环绕树腰轴心，前后半轨分层；52s起依次淡出，太阳57–60s最后隐去。艺术压缩大小/距离/周期，地球陆地极冠、木星条纹、土星环辅助辨识，非天文比例。仅预览，未写入游戏或更换心核方块。
- prepare/check可重现；browser-check.json通过18/22/25/29/39/50/60s出现数量及太阳状态、播放/时间轴/视图/特效切换/窄屏无溢出，preview/surface目视。README记录时序与限制。未改src/main/游戏世界/run/mods，正式JAR仍63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 巨树万象起源动画预览（2026-11-24）

- 用户要求巨构动画有孕育天下万物起源的宏大巍峨感，先设计预览；异步明确对象为巨树。docs/designs/yggdrasil/origin-animation-v1制作60秒四段：灵根归源→原初心搏→天穹舒展→万象初生。树体不运动，稀疏青色根脉/金色上行脉冲/慢速冠层光环与天穹弧/分离下落光种及宽阔起源波。仅预览未安装。
- prepare.py从v33_solid_base/structure.json的52680实体格生成同形投影，首帧正式贴图平均色，不是游戏实机或完整纹理/遮挡模拟；地下剖视、内部心核发光为示意。origin-tree.html为自包含可交互动态预览，含暂停/重播/时间轴/地表和地下视图/特效开关，减少动态偏好默认暂停，60秒结束停帧。check.cjs用本机Edge无界面验证播放/拖动/切换/328px无溢出，browser-check.json通过且无脚本错误，preview.png/surface.png已目视。
- README.md/verification.json保存设计、限制及来源哈希，未改src/main、游戏资源、用户世界/run/mods，正式JAR仍SHA256 63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 接口无覆盖面与源面一对一连接（2026-11-24）

- 用户截图要求接口输入无青蓝覆盖、每接口面连接一个目标面（非整个接口只一条）、目标同面允许多个接口共同连接。VectorFaceGeometry仅生成目标标记，Renderer额外跳过源面；目标蓝/白/双框、线箭头标签与向量hover保持。reserve已占用面返回0并提示，connect再次检查源面所有权防多工具争用；成功清除工具选择，不再同面自动预留下个端口。其他空闲面可继续选，最多六条；同接口目标去重规则保留，目标不设跨接口锁。
- 旧档同源面多条已连接按原顺序保留首条，其余转未连接保留编号，空目标面归UP保证后续NBT往返一致。原UUID/权限/维度/无强载/编号/格式/库存与传输保持。未主动改用户存档/run/mods；旧重复连线需玩家另选空面重连。
- 首49项通过build/vector-face-pair-server-first.log，扩展多工具争用/六面全占/断开释放/旧重复源面迁移后51项全过build/vector-face-pair-server-final.log，末次含空目标面规范化复验通过。既有历史多同源面/超过六条夹具改为六物理面，真实输入/十刻输出/守恒/菜单/存档同步回归通过。
- 独立客户端build/vector-face-pair-client.log及build/vector-flat-faces-client/vector-master-slave-result.txt通过三档真实Shift右键/占用拒绝/第二源面/三接口共用木桶同一面/同步重载/四方向模式/hover与空手原框；input/output近景截图目视确认接口原材质与目标框保持。均build独立测试副本。
- 完整build/test通过build/vector-face-pair-build.log；verify-vector-face-pair-package.py/package.json核验2065条目，仅4业务class和中英各4提示变化，其余类/资源逐字节保持，无测试入包。docs/vector-face-pairing.md及四历史文档现行规则同步。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 63eed43afbbd77e65c58d57a51da217ba9532d7c175a3195033a14b40a900479。

## 巨树新增粉末与宝石产出（2026-11-24）

- 用户要求巨树产出dust/gem。YggdrasilProducts类别增加c:dusts、c:gems及其子标签，现七类；每20t每物品各1G、去重/缓存/重载失效与全部生产条件保持。包含已附标签的三种水晶及水晶粉。
- 扩展既有真实AE产出测试覆盖原五类、红石/钻石、三水晶/三粉、仅子标签的棒/燧石，以及铁锭四类别重复只输出一次；部分拒收/无补账/溢出/生命周期/断电/满盘及原生长接网回归共28项全过build/yggdrasil-gems-dusts-server.log，完整build/test通过build/yggdrasil-gems-dusts-build.log。仅build独立世界，未改用户存档/run/mods。
- verify-yggdrasil-gems-dusts-package.py/package.json核验2065条目，仅YggdrasilProducts.class变化，其余类资源逐字节一致，无测试入包；docs/yggdrasil-production.md同步七类。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e6bf9f813dffe301fc81a7c2e17b834a764da92524df32ac62ef0c30e4678bbb。

## 三种水晶粉附加通用粉末标签（2026-11-24）

- 用户要求水晶粉附加粉末标签；新增data/c/tags/item/dusts.json，replace=false，加入ae2ts:time_crystal_dust、ae2ts:lux_crystal_dust、ae2ts:spatial_crystal_dust。
- 完整build/test通过build/crystal-dusts-build.log；build/crystal-dusts-package.json核验2065条目，仅新增该标签，其余已有包条目逐字节一致，原c:gems保留。未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 3fb2e13b520e55a1685827bb1aaaf8e9b054ba1fe6a18b040783281da6d46b22。

## 三种水晶附加通用宝石标签（2026-11-24）

- 用户要求三种水晶附加c:gems；新增data/c/tags/item/gems.json，replace=false，加入ae2ts:time_crystal、ae2ts:lux_crystal、ae2ts:spatial_crystal，仅物品标签。
- 完整build/test通过build/crystal-gems-build.log；build/crystal-gems-package.json核验2064条目，仅新增该标签，其余已有包条目逐字节一致。未改用户存档/run/mods。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 132941fa66d314773a10ec879fcb5f91d1ddd42ec862ce99e4b7178d7a3261c7。

## 五阶段配方v4与多材料加工写入（2026-11-24）

- 用户确认v4写入：注入器→镌刻机→装配单元→缔造核子→维度立方，透镜在镌刻机、卢克斯透镜后、引力弹弓第三阶段、空间水晶在弹弓后；五光纤每根4空间水晶（256→64），终局单方块1G主材。98配方文件含工作台/组件/盘/结构/四输入注入/六输入镌刻/九输入装配/4缔造与6维度/粉末MEK可选/磨制石切，删除3旧单料配方替新共同扣料；不改既有贴图/模型/蓝图。BatchRecipe/Work每份准确材料/电力，完成时付时间费，输出堵/缺能暂停、缺料重置；小机器槽位身份不变，注入器新增6..8三输入，旧NBT兼容，大库存正常堆叠手取/自动输出。共同配方两种已投材料可抑制旧单料抢吃；原其他处理器保持，旧瞬发扩展识别零时间费Batch和多输入，不允许跳过付时间费装配。
- Factory/Hollow事务实现字节保持，TimeKey作为long输入附时间费（B×1000），真实网络预留/部分失败退款/满网暂存/NBT原有逻辑。TimeNetworkAccess新增限定在线装配与已成型工厂/维度供应器访问，原玩家/任意机器禁止、时间仅批准盘保持。Batch短支付余额NBT保存，正常机器掉落携余额不额外掉机器。光纤及超时空卡功能不新增。
- L01新增实际透镜光路末端无瑕赛特斯母岩累计1200t变卢克斯母岩，5t现有光路顺带检查，SavedData存累计/最后刻，光路中断暂停/离线不补，无强载/世界扫描，原母岩亮度生长保持。S01未实现：用户异步明确选“我来补充具体获取方式”，不能擅造弹弓转母岩机制；成品为可测试配方版，不能声称完整生存主线已打通。可选切片机具体适配仍未确认，不新增臆定配方；MEK粉末沿实际10.7.19.85 JSON结构核对，未启动带MEK专用运行。
- 初轮测试目录生成尚未完成且时间白名单不支持新消费者，首20项18过；修注册名/批量状态/真实时间盘限定来源后20全过。恢复装配实现时发现脚本变量覆盖，已重建并精简，不留错误类。补十亿级夹具最初漏供应器/empty尺寸不足，换既有hollow_empty及真实供应器后23全过。109回归首108过，光照夹具被其他结构遮挡，改独立高空及5t准备后最终build/recipes-v4-regression-final.log全109过；实际500M铁+500M赛特斯及全部辅料/时间、缺1mB不扣、满网产品一次返还/NBT、四/六输入及65536守恒、透镜真实端点/日光不转换/离线暂停、原阵列瞬发欧拉空间工厂回归均过。仅build世界。
- 实际JEI客户端首测试旧世界位置BE包未同步引起菜单类型转换，改新独立位置+安全菜单查询；second/final全过build/recipes-v4-client-final.log/results，四输入真实菜单及256晶同步/JEI五阶段页，注入/镌刻/装配/光纤/十亿截图目视，长时间数字收为M/G并hover确数。未改用户存档/run/mods。
- 完整build/test通过build/recipes-v4-build.log，verify-recipes-v4-package.py/package.json核验2063条目/98配方文件，删3旧配方，新业务支持类、指定现有类变化，13内部类仅行号经javap一致，其余类资源字节保持；无测试入包。build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 65814e8a94555fae2efd9b9182aa11a250c8becb4393a4d8f05a729876db0007。正式说明docs/recipes-v4-implementation.md；原草案v1-v4保留。

## 等价物质与手性单元移除、瞬发栏位替换（2026-11-23）

- 用户要求删除等价物质/手性异构单元，原手性位置换瞬发执行；明确沿用瞬发原规则，仅时间逆转/欧拉核心、最多4个，其余20格用记忆/并行。移除两ID注册/创造栏/16资源/工具标签，原手性UI列及创造位置换既有瞬发且只出现一次，材质保持。服务端插入新增结果10拦截低级核心/第五个，不扣料；取回不被降级限制。Entry泛型放宽兼容既有AeUnitBlock，units列表缓存。稳定核心JEI参考填记忆/并行。
- 空间结构白名单删除等价单元，六面仅递进核心/中天，其余20格仅样板/中天；六单元转换入口关闭。保留SpatialCapacity旧字段兼容但equivalent恒false，8中天规划页Start立即完成与EquivalentMatter精确事务实现字节不变。未自动替换旧世界方块/物品，旧位置需玩家补合法模块。
- 首独立84项83过，旧四导体测试仍按四个访问且样板索引过期，修为三现存导体及对应索引；最终build/unit-removal-server-final.log共84项全过，含真实菜单四核心/上限/降级取回/守恒、注册/创造位置唯一、原瞬发/工作台/欧拉/空间/八装配Start回归。独立客户端build/unit-removal-client.log及unit-controls-result通过实际三列/加减包/数量同步/权限回滚/物品溢出/动画/物品栏，time-port-unit-controls.png目视确认中间瞬发。仅build测试副本，未改用户存档/run/mods。
- 完整build/test通过build/unit-removal-build.log；verify-unit-removal-package.py/package.json核验1956条目，删16资源，仅10指定业务class/4资源变化，ClientModEvents仅行号经javap一致；其余类/资源逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 3935e768fb25e02b0182e7643de3046d7d7d605a23babf43451f84b998f35581。docs/unit-removal.md及空间/扩展数量说明同步。

## 维度立方唯一主核心与中心空间水晶（2026-11-23）

- 用户要求内部中心换空间水晶块、维度立方只存在一个主核心。正式4080格蓝图仅(0,24,24)由geometric_deconstruction_dimension_cube换spatial_crystal_block，正面底部(0,0,0)唯一主核；其余坐标/材质/24 links/动画保持。JEI材料现八类，主核1/空间水晶1，8行间距20避免挤出。中英center/materials各两键更新；拆卸中心水晶正常返还且底核保留（原逻辑无需改，仅注释更新）。旧中心核需玩家先取下再补水晶，不主动覆盖潜在库存/改用户世界。
- 独立56项全过build/hollow-single-core-server.log，含中心无BE/旧双核不成型/额外核心阻碍/调度器不覆盖旧核心不扣料/移除后精确一水晶补建/拆卸只返还一水晶及原55回归。实际JEI独立客户端build/hollow-single-core-client.log/results通过唯一主核/中心晶无BE/完整动画/菜单/JEI，八类表截图目视。仅build测试副本，未改用户存档/run/mods。
- 完整build/test通过build/hollow-single-core-build.log；verify-hollow-single-core-package.py/package.json核验1972条目，仅主蓝图单格/JEIWidget行距/中英各2键变化，其他类资源逐字节一致，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 675662517d6be38810f29ff99de756da6f799e83153c3d365460f56aa2522e00。docs/hollow-unified-structure.md同步。

## 维度立方两层合并为唯一完整结构（2026-11-23）

- 用户最终纠正为采用原第二层完成后的总体形状、材料也加入；覆盖此前仅删第二层的澄清。hollow_dimension蓝图合并原3198+882=4080格及24 links，原坐标/材质逐项保持，删除tier_two独立蓝图/TierBuilder/TierButton。唯一结构材料空间1326/时间2463/穹顶202/卢克斯48/石英38/维度核2/普通供应器1，双入口空间1325/供应器2。cells/allCells/调度器/材料表统一4080，缺笼或杆不可成型，原完整第二层无需改世界；旧第一层需同调度器补680空间+202穹顶。无主动世界修改。
- 去掉Second状态与旧升级按钮处理（id1拒绝）、控制界面层级按钮/标签、JEI切换；完整环/笼/24杆沿原60s动画。原事务NBT/存量材料/权限/扣料/拆卸保持。菜单数据槽6保留兼容但旧槽5恒0。JEI合计七类材料与说明同步。
- 独立55项全过build/hollow-unified-server-first.log，包括四向/合并坐标材料/旧第一层不成型/缺料受阻不扣/精确882补建/创造全搭/笼杆破坏修复/真实事务退款满网暂停与存档/精确拆卸/原供应器工厂。实际JEI独立客户端build/hollow-unified-client-first.log/results通过真实调度器全搭/立即完整动画/实际控制界面只拆卸/旧JEI入口不可点/合计材料；world/menu/jei截图目视。JEI为正式widget展示屏，未重测多光影；均build副本未改用户存档/run/mods。
- 完整build/test通过build/hollow-unified-build.log；verify-hollow-unified-package.py/package.json核验1972条目删3，仅指定8业务class/主蓝图/中英各3改7删，4内部类仅行号经javap一致（Menu$1为实际同步逻辑变化明确计业务），其余类/资源字节保持，合并蓝图逐坐标等于旧两图之和。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 37cb3639e26a146981e77d4fb7741dc02a5505b86c86ec752d9ee85823258a81。docs/hollow-unified-structure.md及历史实施文档现行说明同步。

## 超时空加速卡写入（2026-11-23）

- 用户确认写入，功能稍后定义。新增hyperspacetime_acceleration_card普通Item，64堆叠、创造栏、中英“超时空加速卡/Hyperspacetime Acceleration Card”，generated模型/16×16静态PNG逐字采用v1_temporal_warp。未注册AE升级卡、倍率/机器适配/能耗/配方/动画/ticker未加。
- 首新增注册/创造栏/中英条目重复，去重各唯一后完整build/test通过build/hyperspacetime-card-build.log，首失败first.log保留。verify-hyperspacetime-card-package.py/package.json核验1975条目新增2资源，仅ModItem/Ae2ts注册创造栏和中英新增一键业务变化，ClientModEvents仅行号经javap一致，其余类资源逐字节相同，贴图/尺寸/透明一致。未启动图形客户端，未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 9d1179023a14ea8016215a0cfc82e63a6653923fe44ae7c8d87064f529d58dc6。docs/hyperspacetime-acceleration-card.md说明。

## 超时空加速卡外观候选（2026-11-23）

- 用户要求设计物品超时空加速卡。docs/designs/hyperspacetime-acceleration-card/v1_temporal_warp以本机AE2 19.2.17实际card_speed.png为底稿，保留16×16逐像素透明轮廓/侧触点/底引脚，银蓝卡体、中央双重雾蓝冷白加速箭纹、灰紫空间轨迹，点缀色取正式time_crystal/spatial_crystal首帧。preview含实际原卡/双水晶及16/32/48px已目视，design.py/verification核验蒙版与引用文件/正式包保持。仅静态候选未写游戏，功能倍率/配方未定义，未改用户存档/run/mods。正式包仍f41b15a5a9032f0904578d7127b4de152b7b22b671d16a11e73eaf00ab3de65f。

## 五种黄色光导纤维物品写入（2026-11-23）

- 用户要求写入且功能后续定义，补充材质黄色为主。v2_yellow按原五档AE模型/UV/alpha改金黄导体/浅金包层/深金棕扣环/淡黄静态指示。ModItem新增optical_fiber/covered_optical_fiber/dense_optical_fiber/dense_covered_optical_fiber/smart_optical_fiber五普通Item，64堆叠/创造栏/中英齐全，5原生元素模型和8引用材质逐字复制。暂不注册Part/Block，无放置/连网/传输/频道/配方/动画/ticker，核心预留纹理不入包。
- 独立实际客户端build/optical-fibers-client.log/results通过五物品真实注册/64/中译/烘焙quad及独立黄色纹理/无染色或missing/资源重载，optical-fibers-installed.png已目视。仅build存档副本，未改用户存档/run/mods。
- 完整build/test通过build/optical-fibers-build.log；verify-optical-fibers-package.py/package.json核验1973条目新增13资源，仅ModItem/Ae2ts注册创造栏/中英各5键业务变化，ClientModEvents仅行号经javap一致，其余类资源全部字节相同，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 f41b15a5a9032f0904578d7127b4de152b7b22b671d16a11e73eaf00ab3de65f。docs/optical-fibers.md及v2记录同步，v1青蓝为历史。

## 五种光导纤维原生AE外观候选（2026-11-23）

- 用户要求以福鲁伊克斯/包层/致密/致密包层/智能五线缆设计对应五种光导纤维。docs/designs/optical-fibers/v1_native_ae从本机AE2 19.2.17实际JAR读取glass/covered/dense_smart/dense_covered/smart模型图集，保留全部元素/UV/4、6、8像素粗细及图集逐像素alpha。紫导体换青白/青蓝、包层银白、扣环蓝灰、智能原生指示层青白；致密对应原smart_dense，未加第六款。11纹理/5模型/源参考/独立渲染及texture-review已保存，preview原版对比和小图目视。离线模型UV投影非客户端截图，未定义频道或功能，未注册/写正式资源/JAR。design.py/verification核验源/几何/alpha及正式包不变；初预览源纹理映射被core键覆盖已修，最终检查通过。未改用户存档/run/mods，正式包仍2fe0649d0b3cf52af230898a03a94cee594bfcc7de40af4c3a1c86102aafcbf0。

## 时间存储外壳写入（2026-11-23）

- 用户确认v6仅中间青蓝并要求写入。ModItem新增time_storage_housing普通材料，默认64堆叠，创造栏时间组件前，中英“时间存储外壳/Time Storage Housing”，generated模型及16×16静态PNG原样采用v6，最外层原色边壳/青白金属/中间青蓝保持。无新增配方/存储功能/动画/ticker。
- 首构建发现注册与创造栏新增重复，去重为各唯一后完整build/test通过build/time-storage-housing-build.log，首失败保留first.log。verify-time-storage-housing-package.py/package.json核验1960条目，新模型/PNG两资源，仅ModItem/Ae2ts注册创造栏与中英新增一键；ClientModEvents仅调试行号经javap一致，其余类/资源逐字节保持。确认图尺寸/透明/字节一致，无测试入包。未启动图形客户端，未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 2fe0649d0b3cf52af230898a03a94cee594bfcc7de40af4c3a1c86102aafcbf0。docs/time-storage-housing.md说明，v6 README同步已正式采用。

## 时间存储外壳仅中间青蓝候选（2026-11-23）

- 用户纠正最外层边壳不变，只改中间。v6_inner_cyan_only恢复v4最外层边壳，仅中央明确像素掩码内35个两档深色映射青蓝；外壳边缘/青白金属/原接点/透明及其余像素逐字匹配v4。preview已目视，design.py/verification核验源文件和正式JAR不变。当前v6，v5全深色改色仅历史，仍设计预览未写游戏。

## 时间存储外壳黑色改青蓝候选（2026-11-23）

- 用户要求黑色部分换青蓝色。v5_cyan_recess仅v4两档最深灰紫不透明像素共71个映射两档青蓝，保留边框/凹槽明暗；青白外壳/原接点/其余灰紫及透明蒙版逐像素不变。preview同尺度前后及小图已目视，design.py/verification核验源和正式JAR不变。当前候选v5，历史保留，仍仅设计未写游戏。

## 时间存储外壳青白候选（2026-11-23）

- 用户要求换成青白色。v4_cyan_white_shell仅v3同37个外壳像素由青蓝换浅青白三档，原接点/灰紫暗部/透明蒙版及其余像素保持。preview前后同尺度/小图已目视，design.py/verification核验源文件和正式JAR不变。当前候选v4，v1～v3历史，仍仅外观预览未写游戏。

## 时间存储外壳青蓝候选（2026-11-23）

- 用户要求白色部分变青蓝色。v3_cyan_shell仅将v2同37个原白色金属像素按三档明暗映射青蓝，其他原蓝接点/冷蓝白点缀/暗部/透明蒙版逐字保持。前后同尺度preview及物品栏尺寸已目视，design.py/verification核验源文件和正式JAR不变。当前候选v3，v1/v2历史，仍仅设计未写入游戏。

## 时间存储外壳白色提亮候选（2026-11-23）

- 用户最新要求白色部分变亮其余不变，覆盖此前中断的蓝色提亮要求。v2_brighter_white仅v1三档中性白色金属共37像素提亮，蓝色/冷蓝白接点/灰紫暗部/透明蒙版及其他像素逐字保持。preview同尺寸前后对比与16/32/48px已目视，design.py/verification核验源文件与正式JAR不变。当前候选v2，v1历史；仅预览未写游戏/配方，未改用户存档/run/mods。

## 时间存储外壳外观候选（2026-11-23）

- 用户要求设计物品时间存储外壳。docs/designs/time-storage-housing/v1_temporal_socket以本机AE2 19.2.17实际item_cell_housing.png为底稿，保持16×16逐像素透明蒙版/中空槽/金属主体，仅19个边缘与接口像素改当前时间盘/时间水晶首帧雾蓝冷白色。preview含原AE外壳、时间盘、时间元件对照和16/32/48px小图，已目视。design.py可重现，verification.json核验原蒙版/配色来源及引用资源和正式JAR不变。仅静态设计候选，未注册/写资源/加配方或功能，未改用户存档/run/mods。当前正式JAR仍44bb7b13b5843f8546ffe544b5a0f6d3ce97921bf3470d1b75227ef0682453c0。

## 双向目标蓝白框与向量悬停选取（2026-11-23）

- 用户要求目标同时输入输出显示截图蓝外白内双框，并鼠标移到方块上虚拟选取。VectorFaceGeometry缓存两空心框，目标双向含可见共面聚合改框；单向满面、源本体无白面/双向蓝半面、原连线箭头保持。新增客户端VectorSelectionHighlight接原RenderHighlightEvent.Block，主/副手向量、实际准星已加载非空气面显示同款框替原黑框，无需Shift；不建连接/不写世界/不发包，缓存最后面网格，无强载扫描。几何色框无需PNG，不声称复刻外部闪电源码。
- 独立49项全过build/vector-hover-frames-server.log，六朝向空心框及原几何/连接/模式/传输回归。独立客户端build/vector-hover-frames-client.log通过三档真实交互/同步/重载/实际准星UP面预览与空手原框，目标双框和hover截图目视通过；仅build测试副本，未改用户存档/run/mods。
- 完整build通过build/vector-hover-frames-build.log；verify-vector-hover-frames-package.py/package.json核验1958条目仅新增Highlight，Renderer/Geometry/Mark三class变化，其余类资源字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 44bb7b13b5843f8546ffe544b5a0f6d3ce97921bf3470d1b75227ef0682453c0。docs/vector-hover-frames.md记录。

## 去掉接口本体白色覆盖面（2026-11-23）

- 用户局部截图要求接口白面去掉。仅VectorConnectionRenderer按mark位置等于host识别源本体，输出白色满面/半面不再绘制；源输入蓝面或蓝半面、目标白面、输出白线/箭头/标签及所有传输保持。无新类/资源/包/NBT。
- 独立客户端build/vector-no-source-white-client.log通过三档真实交互/同步/重载/模式检查；vector-flat-white-output.png目视源已恢复原材质且白线保持，双向近景蓝半面/无白半面确认。仅build测试存档，未改用户存档/run/mods。纯渲染改动未重跑服务端49项。
- 完整build通过build/vector-no-source-white-build.log；verify-vector-no-source-white-package.py/package.json核验1957条目仅VectorConnectionRenderer.class变化，其余所有类资源字节相同。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 73e2dd59184615d09c5552195ef4609f75b898a98693d6f791e5b69da2fb3c88。三份连接文档同步当前规则。

## 向量接口无框蓝白输入输出面（2026-11-23）

- 用户截图要求接口无框、输入蓝面/输出白面。VectorFaceGeometry删除双层框带，缓存完整填充quad和两个半面；Renderer按已有各端口同步设置实时取方向，仅输入青蓝、仅输出白、双向或共面混合各半，双向关闭隐藏，过滤不可见目标并共面聚合。源选面/目标指定面同规则，原160格/遮挡/线箭头/标签保持，无新包、NBT或传输变化。
- 独立49项全过build/vector-flat-faces-server.log，六面面积/共面/四状态/不可见过滤及原连接/传输回归。首客户端历史夹具只切全局设置导致独立端口双向断言失败，改逐端口真实设置后second通过，三档实际交互/同步/重载/四状态截图目视通过；blue input、white output、双向半面、关闭无面。仅build独立测试副本，未改用户存档/run/mods。
- 完整build通过build/vector-flat-faces-build.log；verify-vector-flat-faces-package.py/package.json核验1957条目仅VectorConnectionRenderer/VectorFaceGeometry/Mark三class变化，其余类资源全部字节相同，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 8c7f3d96841ef4d50b0288a3683394de32b60fec8ece801f2e1de0bebf54bb12。docs/vector-flat-faces.md与原两连接说明同步。

## 巨树分钟检测保留接线与持续增产修复（2026-11-23）

- 用户报告每20t各1G到7G停产并要求继续中断任务。独立原码测试复现分钟扫描把树腔AE设备当空气阻碍清掉；另诊断19103个原版正常叶距变化触发REPAIR。YggdrasilGrowth维护比较在明确空气格保留实际IN_WORLD_GRID_NODE_HOST能力设备（无电/未接也保留），只忽略同种树叶distance派生值，persistent/waterlogged仍严格匹配。初次生长、所有实体结构格、非AE空气阻碍仍按蓝图覆盖；新32/旧26共用，原20t各1G生产/修复暂停/恢复、预算节奏不改。旧版已清设备需重放，不修改用户世界恢复。
- 首专项before原码失败；仅接线修复后检出叶距差异，补容差后真实累计135G，后续嵌套测试回调触发GameTest内部遍历异常，改单一分阶段回调，fixed-third最终4过。完整32项全过build/yggdrasil-wiring-server-final.log，真实整树53068格生成/修复、旧树、原网络与生产回归通过；原生AE线缆/创造能量/驱动器/宇宙盘自然推进2601世界刻跨两轮分钟检测，铁锭135000000000；随后损坏灵根/堵腔/浸水叶真实修复、接线保留并恢复增产。GameTest快于墙钟，修复主动推进层间等待，分钟边界自然推进。均build独立世界，未启动图形客户端，未改用户存档/run/mods。
- 完整build通过build/yggdrasil-wiring-build.log；verify-yggdrasil-wiring-package.py/package.json核验1957条目仅YggdrasilGrowth.class变化，其余类/全部资源/蓝图逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 8edc27cfa7db10b1da4e09fff2ba93a0edbcafaa1190b68679743ec1e577e6e6。docs/yggdrasil-wiring-maintenance.md及growth/production说明同步。

## 向量连续配对与青白连接面（2026-11-23）

- 用户要求Shift右键源接口创建端口后可连续目标连接/编号递增，Shift右键空气或其他接口取消，连接面青蓝白色。VectorItem成功后保留源UUID/原面并reserve下一未配对端口；重复/失败不增号，取消仅移当前未配对端口/工具选择，已有连线保持。其他三档块/所选片状/原AE接口点击取消，不同时选新源；自身仍拒绝保留选择。原权限/维度/不强载/防替换保持。既有线传输模式不变。
- 新VectorFaceGeometry缓存源选面/目标面青蓝外框白内框，按面聚合多个编号，拒绝IO仍显示，按实际目标加载/存在和原160格/深度裁剪；不改目标模型/贴图。旧未配对端口NBT TargetFace缺省DOWN与reserve默认UP不一致，修为UP，已连目标面保持。无新包或库存。
- 首服务端48过1失败发现未配对面默认，修后49项全过build/vector-continuous-server-final.log，含三档连续/去重/空气与接口取消/多工具/权限/编号/存档与原模式传输/六面标记几何。首客户端与后续编译同时使用共享输出导致缺类，停止后顺序单独重跑通过vector-continuous-client.log及result，真实方块交互/空气取消/接口取消/同步/重载/青白标记近景均验证目视；独立build副本未改用户存档/run/mods。可用Thunderbolt2.0.3未含过载接口交互类，按用户明确规则实现，未声称复刻其源码。
- 完整build通过vector-continuous-build.log，verify-vector-continuous-package.py/package.json核验1957条目，仅新增3面几何class，3业务class和中英各3提示变化，Settings仅调试行号javap一致，其余旧类/资源字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 287c7f3dd3280780ab355484fc33a1e0db63dcd54e1440edf8a2bf9dfd523030。docs/vector-connections.md及vector-continuous-linking.md同步。

## 成型巨树每20t五类各1G输出（2026-11-23）

- 用户以最新20t覆盖原每t，并明确五类中每种物品各10亿。YggdrasilProduction作为心核AE IGridTickable固定20t，实际世界巨树记录已初生完成且非REPAIR、心核真实联网/AE active时，每种默认物品一次批量insert 1_000_000_000，非补至1G；手放核/初生/修复/断网/无电/卸载停止，正常SCAN继续沿用每分钟结构检测。失败不生成/缓冲/欠账/掉落，实际容量/过滤保持；实时计数负数跳过、近long上限饱和。NextOutput保存防同刻/重连重复，不离线补算，无BE ticker或新强载。
- YggdrasilProducts共享缓存物品目录，按c:ores/ingots/logs/leaves/foods及其子标签、minecraft:logs/leaves与FOOD组件识别，实际注册默认物品去重/稳定排序，TagsUpdatedEvent及停服失效。含各模组正确标签内容，不按名称猜测。心核增加IActionHost真实机器来源；未加时间费/频道/待机费。输出随标签物种/真实库存规模有成本，不承诺无限规模零卡顿。
- 首编译缺IActionHost修后通过，首独立26项全过server-first，补原版1k有限盘/无电后最终28项全过build/yggdrasil-production-server-final.log，含真实AE20t调度/19t无输出/同刻去重/每种1G/部分拒收无补账/long饱和/生命状态/断线/时间保存、子标签模组项和多类去重及旧20项全树53068格生成修复。测试标签只src/yggProductionTest资源，未入包。未启动图形客户端，无视觉改动，未改用户存档/run/mods。
- 完整build通过yggdrasil-production-build.log；verify-yggdrasil-production-package.py/package.json核验1954条目，仅新增Production/Products两class及Heartcore业务变化，监听内部类仅调试行号经javap一致，其余旧类/全部资源字节保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 b6a5f4dd9ceca9114604e6c4bd7812d723a44c17f55129021a417c857da5de02。docs/yggdrasil-production.md及network说明同步。

## 巨树心核AE接网与Jade双状态（2026-11-23）

- 用户要求心核可接AE，Jade显示“巨树未接入网络/巨树根植于网络”。Heartcore实现IInWorldGridNodeHost/实际能力注册，六面COVERED连线，AE首刻回调建节点，无BE ticker/频道要求/待机费/新增库存。实际节点至少一个连接算根植，与供电/成型独立；孤立单节点不算。节点NBT、移除/卸载销毁与同实例恢复；小状态包NetworkConnected仅同步不持久化旧真值。Jade保留原黄绿生长行，新增灰色未接/绿色根植行，服务器数据优先客户端后备，连接变化事件同步。
- 独立20项全过build/yggdrasil-network-server.log，六方向真实线缆同网/无电连接/拔线、能力、包、存档和同实例卸载恢复，以及新树全部53068格生成修复/旧树/原五材质。首夹具用IPartHost不存在方法及错误能力side参数编译失败，按实际API修正后通过，未放宽业务。真实Jade独立客户端yggdrasil-network-client.log/results通过Provider两行/两状态/灰绿/服务端优先/包及原亮度/心搏/重载；共享展示图已目视，非准星浮窗实体验收。均build独立世界，未改用户存档/run/mods。
- 完整build通过yggdrasil-network-build.log；verify-yggdrasil-network-package.py/package.json核验1952条目，仅新增节点监听内部类、4指定业务class和中英各2键变化，其余类/资源/蓝图全字节保持，无测试/Jade库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 7af9ccd6ddbb07c97914a93941c2db21988ef46e8dbda81a1aed77c98549eb8e。说明docs/yggdrasil-network.md。

## 无限时间备货与1024倍配置门槛修复（2026-11-23）

- 用户报告超越接口Shift左键时间无限备货仍被原填写量拦截1024倍。块状VectorConnections与片状configuredTime统一调用TimeTechInterfaceLogic.configuredTime，配置键为TimeKey且该槽无限时返回Long.MAX_VALUE作为配置资格；有限槽原饱和累加保持。Menu新增configuredTimeLabel供两面板显示∞，现有GuiSync仍同步long，无新包/NBT/逐刻扫描。普通时间接口不支持无限，追赶最高512/超越1024限制保持；非时间无限不解锁，关闭/换键/清空恢复有限判定；侧栏无穷生产独立不改。WorkTimeAcceleration真实支付字节保持，1024仍400 B/世界刻。
- 独立专项原代码8项中6项复现失败before.log，修复后8项全过fixed.log；随后含原接口/向量/返回/存储等134项全过build/interface-unlimited-regression.log，验证真实菜单同步/NBT、六形态/不支持档位、非时间/重复槽/关闭清空/换键、真实熔炉1024进度准确付400 B与缺1mB原生单刻/不扣费。测试仅build独立世界。
- 独立客户端使用build测试副本与预置服务端已验证摘要，首入口坐标误开Guide页由截图目视检出，改准确面板入口后重验成功interface-unlimited-client.log/results；两个实际面板∞/1024可用截图目视确认，片状真实allowed无限真/有限假及缩放标签通过，非实体Shift键盘往返验收。未改用户存档/run/mods。
- 完整build通过interface-unlimited-build.log；verify-interface-unlimited-package.py/package.json核验1951条目，仅6指定业务class变化，Part$1仅调试行号经javap一致，其余旧类/全部资源字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 11f55900363aa30362e12aedbd8fbe5bbef44f057bcd7091b0bb93247a2f08c3。说明docs/interface-unlimited-acceleration.md及原输出加速说明同步。

## 光学电路板、空间电路板与拓扑处理器写入（2026-11-22）

- 用户要求两板一处理器写入。ModItem新增optical_circuit_board/spatial_circuit_board/topological_processor普通材料，默认64堆叠、创造栏、中英名称/generated模型齐全。三张16×16静态PNG逐字节采用光学v3_optical_lux、空间v1_spatial_crystal、拓扑v3_spatial_surface最后确认图，无新增配方/功能/动画/ticker。docs/circuit-family.md记录正式行为，历史候选保留。
- 首构建缓存锁拒绝后按权限重试；首编译发现新注册/创造栏/语言重复，去重后三项各唯一，完整build/test通过build/circuit-family-build.log（首失败日志保留build/circuit-family-build-first.log）。verify-circuit-family-package.py及package.json核验1951条目，仅新增6个模型/贴图、ModItem/Ae2ts注册创造栏与中英新增3键变化；ClientModEvents仅调试行号经javap逐字一致，其余旧类/资源全部字节相同，确认PNG/透明/尺寸一致，无测试夹具入包。未启动图形客户端，未改用户存档/run/mods。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 a53764ac6a8c4a2fffca8920c777df6fdb5601123d23f0b0d964822947bd4bf4。

## 拓扑处理器空间色表面候选（2026-11-22）

- 用户截图要求表面黑色换成空间电路板颜色。v3_spatial_surface仅将v2的54个原深色芯片像素按明暗映射为空间板实际灰紫/蓝灰色阶，含外沿；交织线路/遮挡/两个时间晶点/双色基板引脚及透明蒙版逐像素保持。preview含修改前/空间板配色/物品栏尺寸，已目视；design.py/verification核验指定区域改色、其余像素/源文件/正式包不变。仅静态候选未写入，当前以v3为准，v1/v2历史。

## 拓扑处理器双回路区别化候选（2026-11-22）

- 用户指出v1与时间处理器太像。v2_interwoven实际读取正式time_processor首帧对照，取消中央大雾蓝晶体，改浅金光学/灰紫空间两闭合斜回路交织，交叉点上下交替，时间水晶仅两个雾蓝连接点。底部双色基板/引脚、AE原版16×16逐像素透明轮廓/深色外沿保持。preview并列现有时间处理器/新方案及小图，已目视；design.py/verification核验蒙版/实际来源配色/全部引用文件及JAR未改。仅静态预览未写入，v1历史，当前候选以v2为准。

## 拓扑处理器三材料融合候选（2026-11-22）

- 用户要求拓扑处理器融合光学/空间两板与时间水晶特点。docs/designs/topological-processor/v1_three_crystals以实际AE2运算处理器16×16为底稿，逐像素透明蒙版/深色芯片轮廓/引脚保持；左下暖白浅金来自光学板，右下银白灰紫来自空间板，两侧线路连接中央雾蓝冷白时间晶核，原红接点改时间水晶色。全部像素色来自实际原版处理器/两板/时间水晶首帧。preview含三材料/原版/物品栏尺寸，已目视；design.py及verification核验尺寸/蒙版/颜色来源/两板与时间水晶及正式JAR均未改。仅静态外观候选，无功能配方动画或正式写入，旧拓扑候选保留历史。正式JAR仍584b3b4ec9b8e9ccfc977546306e97e73ceef268479888e8bbdd6ca9e513692e。

## 空间电路板空间水晶材质候选（2026-11-22）

- 用户要求设计空间电路板并有空间水晶特点。docs/designs/spatial-circuit-board/v1_spatial_crystal以实际AE2印刷运算电路为16×16底稿，逐像素透明蒙版/轮廓/引脚保持；全部不透明颜色取正式spatial_crystal.png首帧，银白晶脊、灰紫晶面/深蓝灰边缘，板内错层菱形晶纹与折面衔接引脚。preview含实际原版板/空间水晶参考及物品栏尺寸，已目视；design.py和verification核验蒙版/尺寸/空间水晶取色/正式包未改。仅静态候选未写入，未改光学板/其他物品/用户存档/run/mods。正式JAR仍584b3b4ec9b8e9ccfc977546306e97e73ceef268479888e8bbdd6ca9e513692e。

## 光学电路板卢克斯水晶候选（2026-11-22）

- 用户先停止三件联合设计，要求单独设计光学电路板且具有卢克斯水晶特点。v3_optical_lux以实际AE2印刷运算电路为16×16底稿，逐像素透明蒙版保持，全部不透明色直接取现有lux_crystal.png，乳白/暖白晶面、浅金折光/暗金包边；中央嵌入晶体切面/白晶脊衔接原引脚。preview含原版板与卢克斯实际参考及物品栏尺寸，已目视。design.py及verification核验蒙版/尺寸/全色来自卢克斯/正式包未改。仅光学板外观候选，无动画或写入，几何板和处理器未改；旧候选保留。正式JAR仍584b3b4ec9b8e9ccfc977546306e97e73ceef268479888e8bbdd6ca9e513692e。

## 光学几何电路板与拓扑处理器原版材质候选（2026-11-22）

- 用户补充必须以原版电路板和处理器为材质。v2_native_ae直接使用本机AE2 19.2.17实际印刷运算电路、印刷逻辑电路和运算处理器PNG作底稿，保留16×16及逐像素透明蒙版、斜置轮廓/引脚。光学板冰蓝青白与少量分叉导光；几何板灰紫基材/淡金菱形线路；拓扑处理器保留原黑晶片/红接点，融合两板色阶及芯片面双色线路。preview.png含原图对照/放大/物品栏尺寸，已目视；design.py/verification.json核验尺寸、透明蒙版、正式包哈希不变。仅设计预览未写入，v1仅历史，当前候选以v2为准。正式JAR仍584b3b4ec9b8e9ccfc977546306e97e73ceef268479888e8bbdd6ca9e513692e。

## 光学几何电路板与拓扑处理器设计候选（2026-11-22）

- 用户要求设计光学电路板、几何电路板和二者结合的拓扑处理器。docs/designs/optical-geometric-topology/v1_circuit_family保存三件原创32×32透明静态像素，统一斜置基板/银边/底部接点，参考原AE电路材料。光学板冰蓝透光基板/分叉光路/耦合点；几何板深靛基板/浅金银多边形布线；拓扑处理器双层基板/银色八角晶片/蓝白与浅金线路上下交织。预览含48px小图已目视，尺寸/透明四角核验，仅设计候选，未注册功能配方或写正式资源/JAR。

## 时间注入器界面合成箭头（2026-11-22）

- 用户确认“合成改箭头”指界面中间进度图案，非工作台配方。TimeInjectorScreen删除32格时钟调用，复用现有spacetime_assembly_progress 31×10细右箭头，位置(72,41)，灰蓝底/浅白真实progress÷duration左到右裁切，停机保持实际进度。槽位/配方/合成/世界特效与JEI原时钟保持。
- 独立客户端build/injector-arrow-client.log及injector-arrow-results通过实际Screen预置菜单空/半/满三截图，injector-arrow-1.png已目视；未改用户存档/run/mods。完整build通过build/injector-arrow-build.log，verify-injector-arrow-package.py和package.json核验1945条目仅TimeInjectorScreen.class变化，全部其他类资源逐字节保持，测试未入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 584b3b4ec9b8e9ccfc977546306e97e73ceef268479888e8bbdd6ca9e513692e。

## 时间镌刻机新材质与光栅动画写入（2026-11-22）

- 用户要求新材质与动画写入。正式v16封闭cube模型和22确认贴图/别名，删除旧切口几何；仅确认顶面嵌板/正面显示板局部蓝白，其余深框与蓝灰回纹保持。新增TimeEngraverAnimation/Renderer，顶部三道刻写、正面双横条锁定与3点确认，60组五卡档像素颜色逐值匹配预览。旧四mcmeta移除，实际烘焙两状态同静态皮肤，BER按真实配方进度驱动防待机全局扫描。原0～4卡1/2/4/8/16倍、160t等时长/能量/六输入/容量/配方保持。摘要每4t或状态/卡/批次变化同步，不带库存，客户端最多外推4t，32帧缓存/48格裁剪，既有机壳贴图alpha保持。
- 独立服务端8项全过build/engraver-animation-server-second.log，含原加工、处理器比例、六输入/NBT/掉落/自动化、4朝向通道及实际五卡、缺能/满输出冻结、批次/实际包。首次测试配置复制后compile任务名未改导致配置失败，修后通过。实际独立客户端build/engraver-animation-client.log通过注册/解码/限定像素区、封闭几何、原模型/Jade，machine-preview-65已目视，installed-client.png保存。展示页调用正式renderer，非用户存档实景，未改用户存档/run/mods。
- 完整build通过build/engraver-animation-build.log；verify-engraver-animation-package.py和package.json核验1945条目，仅新5渲染几何class、主BE、2模型/22PNG和删4旧mcmeta；内部2/3/4行号差经javap -p -c -constants逐字一致，其余全部类资源逐字节不变，注入器动画/材质保持，测试未入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 cdf7a4ef9a3ba71186019c34a9a0b86cf83d1f2b183d02d26510e4b6e16daadf。docs/time-engraver-animation.md。

## 时间镌刻机光栅刻写工作动画候选（2026-11-22）

- 用户要求设计工作动画，基于当前v16封闭机壳，docs/designs/time-engraver-animation/v1_raster_etch保存6秒光栅刻写：顶面局部逐行寻址、三道窄蓝白扫描往返留短刻痕、正面双横条顺序锁定、三个指示点确认后复位。仅顶面中央/正面显示板与3指示点动，其余逐像素保持；不恢复旧切口，无外扩特效。0～4卡1/2/4/8/16倍可选，待机冻结、切档相位保持，正式接入须真实进度驱动。浏览器验证5档/16倍推进/区域外纹理保持/闭环/单格边界/暂停/320～736适配通过，无错误，预览已目视，GIF备份。仅候选未改正式资源源码JAR，成品仍7eb0b19f2410b40d2d245b479ff59dd8ab61e2ac507192eff09ff6218abd3e51。

## 时间镌刻机回退全局改色并仅改截图局部（2026-11-22）

- 用户纠正仅截图部分改蓝白，要求回退整体改色。v16_local_blue_white恢复v14全部外壳/侧背底像素，仅顶面中央嵌板x5～10/y4～10、正面显示板x4～11/y3～9内紫黑改蓝白。956像素变化，验证区域外全部逐像素匹配v14，封闭几何保持，预览已目视。v15全局改色作废，仅历史；后续以v16为准。正式资源/JAR未改。

## 时间镌刻机统一蓝白配色候选（2026-11-22）

- 用户截图要求紫色和黑色统一蓝白。v15_all_blue_white将所有面的紫色纹路、黑/炭灰面板及深色嵌框改浅蓝/蓝灰/冰白，保留金属银灰与既有蓝白灯带。3326像素变化，核验仅紫色及深色像素变化、alpha/尺寸与封闭几何保持，正背预览已目视。仅候选未改正式资源/源码/JAR，后续以v15为准。

## 时间镌刻机参考蓝灰回纹候选（2026-11-22）

- 用户新截图要求改为较深蓝色回纹。v14_reference_blue在相同背部回纹区域采用蓝灰中间色、青蓝高光与深蓝阴影，替代v13偏白淡蓝；深色凹框及其他面保持。正背预览已目视，仍仅候选未改正式资源/JAR，后续以v14为准。

## 时间镌刻机背部淡蓝回纹候选（2026-11-22）

- 用户局部截图要求背部紫色回纹改淡蓝。v13_pale_blue_socket仅背部96个紫色像素改四档淡蓝色，深色凹框/其他面逐像素保持v12，封闭模型/alpha/尺寸/动画节奏保持。已核验仅背部紫色变化、目视正背预览。仅候选，正式资源/JAR不变，后续以v13为准。

## 时间镌刻机封闭机壳蓝白灯带候选（2026-11-22）

- 用户要求绿色改蓝白色。v12_blue_white_closed以v11封闭立方体为准，仅878个绿/黄绿像素改为分层蓝白色，灰紫金属/紫色水晶接口保持；模型/alpha/尺寸/扫描节奏保持，已核验仅绿色变化并目视正背预览。仅候选，正式资源/源码/JAR不变，后续以v12为准。

## 时间镌刻机删除旧切口候选（2026-11-22）

- 用户截图明确要求删除旧切口风格。v11_closed_panel改完整封闭单格cube几何，彻底删除原7元素加工口/横梁/悬挂刻写头，正面换平整嵌入显示板；继续EAE分层金属/绿灯带/紫色接口与ECO U形框融合。已生成新模型、22纹理及正背离线预览，目视确认无开口，仅本目录候选，正式模型/材质/功能/JAR未改。后续以v11为准，禁止恢复v9/v10旧凹口。

## 时间镌刻机EAE与ECO融合贴图候选（2026-11-22）

- 用户要求融合EAE水晶装配机与ECO集成工作站贴图。v10_eae_eco_fusion读取本机ExtendedAE2.2.29晶体装配机top/generic side/back和NeoECOAE21.2.15单格集成工作站top/front/screen_off原纹理：EAE分层银灰金属、绿色灯带/紫色水晶接口，结合ECO U形工作区和暗色刻写床，适配镌刻机7元素UV。22张候选贴图及别名，尺寸/alpha保持，8帧扫描节奏保持，正背模型预览已目视。原覆盖层透明像素先合成金属基底，避免黑洞。design.py只写候选目录，正式源码/资源/包/第三方模组不改；成品仍7eb0b19f2410b40d2d245b479ff59dd8ab61e2ac507192eff09ff6218abd3e51。

## 时间镌刻机双轨贴图重设计候选（2026-11-22）

- 用户要求重新设计时间镌刻机贴图。独立v9_engraver_rails生成22张候选纹理及兼容别名：AE浅色外沿/灰紫内框，顶面双纵轨与三层刻写头，侧面嵌入校准导轨，正面分离上下夹板与暗刻口，背面改对称阶梯石英插座，少量淡紫定位。沿现有模型7元素/UV离线逐像素材质渲染正背预览，另8帧工作扫描GIF，已目视。尺寸/透明蒙版保持，外壳静态，原8帧左到右扫描节奏保持。本轮仅候选，design.py只写本目录；正式资源/注入器/功能/JAR不变，成品仍7eb0b19f2410b40d2d245b479ff59dd8ab61e2ac507192eff09ff6218abd3e51。

## 时间注入器材质与时间切片动画写入（2026-11-22）

- 用户要求材质和动画写入。v8材质保持逐字节不变，正式新增TimeInjectorAnimation/Renderer，45组五卡档Java几何顶点/颜色/透明度与v2预览逐值匹配。单配方真实进度映射完整6秒设计动作，不改原600/1200等真实时长，0～4卡沿原1/2/4/8/16倍，缺能/堵输出冻结、恢复继续、批次变化重置。服务端沿用原tick同步每4t或状态/卡/批次变化的紧凑摘要，不带库存，不新增ticker；客户端最多外推4t防断包空转，32帧有界缓存、48格渲染裁剪、固定特效数，无外围粒子。原配方/费用/库存/材质模型不变。
- 独立服务端8项全部通过build/injector-animation-server-verified.log，包括原注入器/电路与实际五卡、缺能/堵输出暂停、完成/批次、实际包无库存。首两次测试夹具能量使用只读FE接口及Item包名被类遮蔽导致编译失败，改NBT测试注能及明确ModItem导入，正式能量规则未改。客户端首次夹具无level调用原生包构造失败，实际包移服务端验证；client-final注册解码通过但截图无透明效果，改绘制顺序和entityTranslucent后client-visible通过且machine-preview-65已目视实际效果（installed-client.png）。展示页调用正式渲染器，非用户世界加工实景。未改用户存档/run/mods。
- 完整build通过build/injector-animation-build.log；verify-injector-animation-package.py和package.json核验1944条目，仅新增6渲染/几何class、主BE变化，原内部2/3/4仅行号变化经javap -p -c -constants逐字一致。其余全部类和全部资源逐字节保持，测试未入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 7eb0b19f2410b40d2d245b479ff59dd8ab61e2ac507192eff09ff6218abd3e51。docs/time-injector-animation.md。

## 时间注入器动画加速卡适配预览（2026-11-22）

- 用户要求动画适配加速卡。v2_acceleration_cards按机器现有speedMultiplier=1<<cards映射0～4张卡为1/2/4/8/16倍，动作演示周期6/3/1.5/0.75/0.375秒，切档保持相位，高速弱亮基线减少反复闪灭，特效数量保持，待机停止推进。check.cjs已验证五档、实际16倍相位推进、切档相位保持、待机冻结、单格边界、暂停与320/440/736无溢出；cards-4.png已目视。正式接入须按真实加工进度增量驱动，缺能/堵输出/停机不空转，6秒仅动作演示参考。仍仅预览，未改正式源码/资源/JAR，成品仍ab44f29b5304b7f7891ae12bcb912e09f6b88ae7475c6b53bfbc99299cebf8d4。

## 时间注入器动画候选预览（2026-11-22）

- 用户要求为注入器设计动画且先预览。docs/designs/time-injector-animation/v1_temporal_layers保存6秒“时间切片”候选，读取v8真实模型8元素/UV与静态图集；上下各三层方环反向微转、交错汇聚、压缩下沉至床面，短光片沿腔内下行，余波消退复位。外壳不动，待机静止，效果均在单格内，无外围粒子或泛光。交互可切立体/正/背、工作/待机与暂停，GIF48帧备份。check.cjs验证6秒闭环、待机静止、单格边界/alpha、暂停控件及320/440/736无溢出，浏览器无错误；preview/front已目视。仅预览，正式源码/资源/包未修改，成品仍ab44f29b5304b7f7891ae12bcb912e09f6b88ae7475c6b53bfbc99299cebf8d4。

## 时间注入器与镌刻机AE辨识度贴图优化（2026-11-22）

- 用户要求两机器混在科技模组中能直接辨认为AE。正式v8_native_ae恢复AE浅色外沿、灰紫凹框、蓝石英嵌件；注入器读取本机AE2 19.2.17原inscriber图集，紫色回纹改石英蓝并保持既有顶/左右/背回纹；镌刻机同家族机壳，保留独立刻写口和分层侧板。25张贴图及别名同步，全部尺寸/透明蒙版保持，正面/内床工作扫描像素区和mcmeta逐字节保持，几何UV/功能/费用/GUI无变。install.py重现，旧V6/V7仅历史不得覆盖本版。
- 实际独立客户端build/machine-ae-client.log通过两机器待机/工作/四朝向真实烘焙模型、物品、Jade发现与中译；machine-preview-30/65已目视，副本保存在v8，使用实际模型绘制展示页，非世界摆放或全光影测试。未改用户存档/run/mods。
- 完整build通过build/machine-ae-build.log；verify-machine-ae-package.py和machine-ae-package.json核验1938条目，仅25指定PNG变化，其余全部类/模型/资源逐字节保持，无新增测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ab44f29b5304b7f7891ae12bcb912e09f6b88ae7475c6b53bfbc99299cebf8d4。说明docs/designs/time-machines/v8_native_ae/README.md。

## 尤克特拉希尔底部实心与Jade状态（2026-11-22）

- 用户截图要求底部直连无腔，未成型黄字“巨树生长中”，成型Jade绿字“巨树不再生长”。v33_solid_base沿用Blueprint32，底部Y0～17填补946格原木/灵根（含树苗完成后补回灵根），53068目标格/388空气。上方心核树腔、北出口及地下根系逐格保持，已有小树下一轮缺失检测修复补齐；旧26大树保留旧蓝图。新增独立可选YggdrasilJadePlugin，心核未成型/生长/修复黄字，成型绿字，手放未成型核也黄字；有Jade抑制中央重复提示，无Jade原生长提示保持，未扩大到附近玩家或全部树块。
- 独立服务端首12项中1项检出底部中心Y1残缝，扩大中央实心填补后最终12项全部通过build/yggdrasil-base-server-final.log，全53068格真实生成、修复、实心中心/锚点、旧树兼容与原方块回归通过。真实Jade独立客户端build/yggdrasil-base-client.log及results通过实际Provider四状态文字/黄绿颜色、状态包、原13亮度/树皮/动画/重载；yggdrasil-items.png目视核对共享展示，未声称实际瞄准Jade浮窗截图验证。仅build独立世界，未改用户存档/run/mods。
- 完整build通过build/yggdrasil-base-build.log；verify-yggdrasil-base-package.py和base-package.json核验1938条目，新2个Jade类，仅3指定业务class、蓝图和中英新增1键变化，其余全部类资源/旧蓝图逐字节保持，无测试/Jade库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 0286eae2055c9b8659fd90446854761841a32fc98186b9fdeb21ca78bde79b7c。

## 尤克特拉希尔三分之一结构写入（2026-11-22）

- 用户截图确认v32_one_third写入。新树72×74×122格，相对Y=-46..75，按(0,0,-1)平移对齐水平中心，心核(-2,32,0)，28格腔体和约1×1北向通道。tree_v32.bin.gz为28,746字节，52,123目标格（389空气），除树苗锚点完成后明确空气，其余实体逐格匹配确认设计。新种植按v32，存档新增Blueprint；旧无版本按26，旧蓝图保留并延迟加载，已有大树原坐标/游标/修复不变，不主动缩小世界结构。生长修复改按版本边界，不改原节奏/预算/防火/亮度/动画。
- 独立11项首轮全过，补真实旧树Y225顶层修复后最终12项全过build/yggdrasil-third-server-final.log；缩小新树实际生成全部52123格逐格一致、±1层、水/基岩/64钻石箱覆盖、10s/高度暂停、心核状态/修复/版本NBT及原方块均过。测试主动推进层间空等，定时边界单验。缓存锁拒绝后按权限重试。仅build独立世界，未启动图形客户端、未改用户存档/run/mods。
- 完整build通过build/yggdrasil-third-build.log；verify-yggdrasil-third-package.py及third-package.json核验1936条目，仅新增蓝图和Legacy类、3个指定业务class变化，其余类/资源/旧蓝图全部逐字节一致，测试未入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 b3c4302fbc761445a5fa402256b0b76011167f1064efda6bab6717bf3bb9deca。selection、v32 README和growth说明同步。新树主世界适种Y=-18～244。

## 尤克特拉希尔三分之一尺寸候选（2026-11-22）

- 用户要求巨构长宽高等比例缩为原1/3。v32_one_third以恢复原始外形的v26生成实际缩小方块蓝图，尺寸216×220×365→72×74×122格（宽×深×高，整数取整），51735格。树腔取整28格高、单格心核、灵根按面连通、北向通道约1×1格；十二束连接在缩小格点可合并。移除地下不连通碎块。保存structure/preview/comparison/verification，已目视核对同尺度对比。仅设计候选，selection新增candidate，正式v26蓝图、包、用户存档不变。

## 尤克特拉希尔恢复原始外形（2026-11-22）

- 用户按截图恢复最初的地表展开根部、原树干和地下根系外形，覆盖v27～v30隐藏根系与收窄底部候选。继续选用正式v26_north_exit，80格腔体、单心核、十二束灵根与北向3×3出口保持。selection.json已记录，v31_restored_original保存恢复预览与核验；正式蓝图本就为v26，无需更改包或用户存档。六面树皮和13亮度保持。

## 尤克特拉希尔原木六面树皮与13级亮度（2026-11-22）

- 用户截图要求端面改四周树皮且每个方块13亮度。原木cube_column的end改指向现有log_side，三个轴向所有六面统一树皮；无改贴图字节。五种方块（树苗/原木/树叶/灵根/心核）属性lightLevel固定13，覆盖所有状态，无新增ticker。生长/修复/碰撞/防火保持。
- 完整build通过build/yggdrasil-light-build.log，独立客户端build/yggdrasil-light-client-verified.log及results通过五类所有状态13发光、实际烘焙三个轴向六面皆side纹理、心搏/状态包/资源重载；yggdrasil-items.png已目视确认无年轮。首客户端在资源最终修改前processResources已执行，检出旧end，最终重新处理资源后通过。未改用户存档/run/mods，无新增测试类或重跑巨树生成。
- verify-yggdrasil-light-package.py与light-package.json核验1934条目，仅YggdrasilRegistration.class与原木模型变化，其余旧类/资源/动画/蓝图逐字节保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 8adf6706603b7da20dc3716cea591a93f851d6eb62a66437b044951bc0701076。文档blocks/growth同步。

## 尤克特拉希尔巨树定时生长与自动修复（2026-11-22）

- 用户定义种后10秒，水平地面中心按秒向±Y补全，完成树苗消失/心核成型，每分钟缺失检测后从上往下修复；补充不可燃/土壤同橡树苗/目标阻碍含流体直接覆盖。确认高度不足暂停，黄色“巨树生长中”仅看心核显示。最终采用v26北向3×3出口、80格腔/单心核/12束灵根/原根系与完整叶枝。压缩蓝图tree_v26.bin.gz约1.96MB、1188168目标格（含7058明确空气），水平平移(-6,0,+1)将偶数边界中心对齐树苗；主世界Y75～94可完整容纳。
- 世界YggdrasilGrowth SavedData持久化stage/radius/side/index/busy/next，200t后地面层、20t每组±Y到+225/-139，完整后移苗，1200t启动扫描；首次未完无扫描。修复从225到-139，层间20t，心核缺失也由世界记录恢复。仅精确蓝图格覆盖含容器/基岩/流体、无拆除掉落，明确空气清腔/出口，不清包围盒其余留空。全维度共享8192检查/2048写/2加载请求预算多树轮转，异步加载+100t临时票据，非永久强载。目标完整树实际生成约118万格仍有成本，不承诺无卡顿。五材质防火及岩浆点燃false，生成叶persistent。心核变化同步Growing/Formed，无BE ticker；内置HUD黄色仅准星命中心核/未隐藏HUD，不发附近消息、不依赖Jade，原心搏保持。
- 最终10项全过build/yggdrasil-growth-server-final.log，YGG_COMPLETE verified=1188168逐格核验，真实首±1层、水/基岩/装64钻石箱覆盖、10秒/高度不足、取消重种、NBT游标、初生不扫描/完成1200t、上/下/心核损坏修复和黄字状态、防火及旧五项。完整压力测试主动推进层间空等/修复等待，计时边界断言单独覆盖，非实等全分钟。首/次超时为异步加载未保持及5000t夹具上限，临时票据后8过；扩展发现修回心核未立即状态同步，补refresh后10过，最终票据每区块每刻去重复后再10过。客户端growth-client-packet.log及results通过实际心核包onDataPacket真/假/清除、指向/隐藏条件、黄字中文及旧心搏重载；实体键盘/物理瞄准未自动验收，展示截图已目视。客户端首包测试缺level导致NPE，补夹具level后通过。独立build世界，未改用户存档/run/mods。
- 完整build通过build/yggdrasil-growth-build.log，verify-yggdrasil-growth-package.py与growth-package.json核验1934条目，新增8项，旧仅4个yggdrasil类/中英新增1键变化；全部其他旧类/贴图/动画逐字节相同，压缩蓝图逐坐标匹配v26加明确空气，测试未入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 f5c02a10bafb984c6b0c917bfa484dbe004e723d497038b68238a74040dfec5a。说明docs/yggdrasil-growth.md及blocks同步。

## 尤克特拉希尔树苗与四种方块写入（2026-11-22）

- 用户要求树苗/方块写入，并选择先外观与放置、生长后续定义。新增yggdrasil_sapling/log/leaves/spirit_root/heartcore五种BlockItem，64堆叠、中英名称/创造栏/模型/标签/自身单个掉落。树苗BushBlock土壤生存无碰撞，无骨粉/随机生长；原木和完整木质灵根轴向放置；树叶原生持久/水浸/距离，玩家放置不凋落，无群系染色；无配方、去皮或巨构生成。
- 树苗v1、原木树叶灵根v2_root_block贴图逐字节复制，心核v3_heartbeat两套16×640及mcmeta逐字节复制，40帧每帧1tick/2秒强弱双拍。无状态心核BE+专用物品/方块渲染接轻微挤压膨胀/回弹/短促微颤，实际碰撞完整一格不动，无BE ticker/NBT时钟/库存/逐刻网络/世界扫描/外围粒子。客户端共享时钟和原生纹理动画，64格渲染距离，微扩包围盒。
- 独立服务端5项全过build/yggdrasil-server-verified.log，真实方块/掉落/NBT、土壤无生长、六方向原木灵根放置、标签、树叶水浸持久、心核存档碰撞无ticker及节奏界限。首次属性ofFullCopy(OAK_LOG)携轴向光照函数导致非柱心核注册失败，改明确木质属性；第二轮测试helper对无BE方块强断言存在BE失败，改原level可空读取，不改业务规则。独立客户端build/yggdrasil-client-verified.log及gallery.log与yggdrasil-client-results.txt全过实际5模型8贴图/40帧/中文/无染色/心搏矩阵/双渲染注册/资源重载；yggdrasil-items.png完整目视。首客户端测试过早解析DeferredItem失败改加载后；次发现原leaves模型tintIndex0，改cube_all保留cutout，无生物群系叠色。展示页调用真实渲染，世界放置NBT由服务端测，非全部光影验收。仅build独立存档，未改用户存档/run/mods。
- 完整build通过build/yggdrasil-build.log；build/verify-yggdrasil-package.py与yggdrasil-package.json核验1926条目，新49，旧仅Ae2ts注册创造栏/中英5键，Ae2ts$ClientModEvents仅行号经javap可执行内容逐字一致，其他旧类资源全部逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 8531dad483390b5a6434b65f7b19c412ccc6c85ec4d08b2fa447524112da5f5e。说明docs/yggdrasil-blocks.md，设计README同步。

## 宇宙奇点盘说明文字调整（2026-11-22）

- 用户截图要求删除容量行与Shift提示行，在种类上方添加“内部空间足以容纳宇宙大爆炸”。CosmicCellItem改三行：青蓝描述／种类／总量，描述按客户端单调时间3.2秒正弦明暗循环，0x209bcd至0x68f0ff，只悬停计算；Shift精确量功能保持。中英删除原两键新增description；存储、容量、资源与动画不变。
- 完整build通过build/cosmic-tooltip-build.log；独立客户端build/cosmic-tooltip-client.log与cosmic-client-results.txt通过三行顺序、颜色端点/周期、原64帧、Q/Shift/小窗口，中文cosmic-normal.png已目视核对；非实体键盘验收。未改用户存档/run/mods，无新增测试类或全量存储回归。
- build/verify-cosmic-tooltip-package.py与cosmic-tooltip-package.json核验1877条目，仅CosmicCellItem.class及中英文本变化，其他旧类与全部其他资源逐字节保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 862d62eda3d0884a9cbae1d3a8b70f8d013bdb8e1f44d86b37448dda3af77157。

## 宇宙奇点盘存储与确认动画（2026-11-22）

- 新增 cosmic_singularity_disc，原生 ME 驱动器 StorageCell、全已注册 AEKey，精确 BigInteger 余额，总容量符号 2^2147483647−1 不展开。v8_subtle_infinity 青白帧带及 mcmeta 逐字节写入，64 帧各 2tick／6.4 秒；单堆叠、创造栏、中英名称、generated 模型，无新增配方。悬停种类/总量 K 至 Q，超过999.9Q科学计数（单位Q），Shift无单位精确十进制，摘要缓存与延迟完整数字。
- 每盘独立主世界 SavedData ae2ts_cosmic_UUID.dat，盘仅UUID与摘要；必须备份整个世界，跨世界只拷物品不带库存。缺失账本/损坏或未知格式拒收不重置；未知资源原始键及量保留，序列化往返核验，不接受有内容存储盘嵌套。同UUID共享真实账本，网络含子网去重/正数溢出饱和，finally清范围，普通计数保持。TimeNetworkAccess仅加本盘合法时间存储，原来源权限不变。Thunderbolt存在才加载BigMEStorage实现，单次大数无long循环；对方2.0.3自身16384bit调用限制保持。
- 最终真实兼容28项全过build/cosmic-cell-compat-final-verified.log，核废料/乏燃核废料/钚/钋经实际MEK废料桶接口与盘往返，氢、FE、应用气动空气、魔源、工业先锋灵魂、高压/极高压闪电各实际键保存重载取回。10001位整数余额、真实Thunderbolt DriveWatcher4001位单次存取、1500种物品完整保存取回、随机10000交易、真实通电网络、缺库/异常/复制/子网等。无可选库+原时间盘/时空盘29项全过build/cosmic-cell-absent-verified.log。初扩展测试普通MEK罐拒核废料与Thunderbolt超原API位数失败，改真实废料桶/符合API的调用，另保留10001位核心验证；缺库1500测试暴露missing_content真实物品误判，改原始key往返判别并补缺失物品保留断言，未删失败条目。
- 客户端build/cosmic-cell-client-verified.log及cosmic-client-results.txt验证实际烘焙64帧、Q/Shift/小窗口截图，已目视；使用预置摘要及共享Shift分支，非实体键盘和所有终端验收。常用交易不扫描全库，保存/列举随类型数增长，不承诺任意数据量零卡顿或异常断电绝不丢失。全部独立测试世界，未改用户存档/run/mods。
- 完整build通过build/cosmic-cell-build.log；build/verify-cosmic-cell-package.py与cosmic-cell-package.json严格核验1877正式条目，新17项；旧仅Ae2ts、TimeNetworkAccess、mixin配置及中英5新增键变化，Ae2ts$ClientModEvents仅行号经javap可执行内容逐字一致，其余旧类/资源全部逐字节保持，无测试/兼容库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 990837360812d0e3ce6e2df5ce0f229a99b47e24f82478e6fc77493fa06c4fef。说明docs/cosmic-singularity-disc.md。

## 删除规划页瞬间合成提示（2026-11-21）

- 用户截图要求删除“点击开始立即合成”：ExactConfirmScreenMixin 对 instantCompletion 的 cpu_status 改 Component.empty，开始按钮及合成逻辑保持。完整build通过build/spatial-start-description-build.log；与前包逐条比较仅此class变化，其他类／资源全部逐字节相同，无新增测试或客户端启动。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 5abfc2aad10edbf678e1209784bfa1706b3d7a35b1de36c982b360b01c348ffe。

## 八装配单元瞬间完成改为规划页开始（2026-11-21）

- 用户要求八个及以上装配单元原下一页瞬间完成改为规划页底部开始。EquivalentMatter.amount在该网络先打开真实CraftConfirmMenu做精确规划，关闭autoStart；Next不扣料，Start重新核验当前菜单／active节点／原权限来源、样板／实际结构及材料后走原瞬间转换，无CPU或额外加工能量。原六等价物质无八装配单元仍Next转换；混合订单原CPU不变。
- ExactPlanSummary v4增加instantCompletion（兼容读v1–v3），仅匹配纯空间三类配方的可完成计划同步标志，客户端无CPU时允许Start、禁CPU选择并显示提示；PlanningPatterns过滤保留标志，dirty重规划防护保持。旧Start或关闭菜单提交由当前菜单身份挡住，失败留规划提示重算。
- 独立最终85项全过build/spatial-start-regression.log，包括真实Next/Start、无CPU、自动开始抑制、100亿/1e40、整依赖树、材料/结构变更、重复/关闭、原六matter和批量/普通CPU/样板编辑。前两轮68项仅无CPU夹具失败，挂载存储后拆CPU触发网格重建丢测试库存；改建网起不装CPU第三轮68全过，未放宽正式规则。两可选CPU测试缺库安全跳过。扩充回归首次漏辅助类编译失败，补齐后过。
- 独立客户端实际CraftConfirmScreen四项通过build/spatial-start-client-verified.log及spatial-start-client-results.txt，无CPUStart/小窗口/普通CPU限制/缺料限制；spatial-start-no-cpu.png已目视核对提示和按钮。客户端使用预置摘要检查控件，真实菜单与包往返由服务端测试覆盖。仅独立存档副本，未改用户存档/run/mods。
- 完整build通过build/spatial-start-build.log，build/verify-spatial-start-package.py及spatial-start-package.json核验1860条目，仅6业务类与中英提示/JEI变；Entry/Stats/EquivalentMatter$1调试行号差经javap可执行代码逐字一致，其余类/贴图/动画资源全部保持，前轮关联存储修复保留。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ab148424c3cb6472b6ad3fe0446cded49c830813089355057a94e0ff7f3d1a91。说明docs/spatial-start-confirmation.md，旧八单元文档已同步现规则。

## 空间阵列产物关联子网存储修复（2026-11-21）

- 用户截图木板9.2E但关联存储为空，确认无限来源、原版ME驱动器。只读NBT后在最近“新的世界 (2)”独立副本复现：终端[16,-59,-17]原生StorageService／NetworkStorage实时、缓存和模拟提取均Long.MAX_VALUE但ROWS[]。真实路径为存储总线→接口子网，木板在[17,-60,3]原版ME驱动器的ExtendedAE Plus大整数无限盘。旧TerminalAssociatedStorage明确跳过NetworkStorage子网导致漏项，非本次复现产物丢失。原世界和run/mods未改。
- TerminalAssociatedStorage新增Hop路径，沿实际相邻接口所暴露同一NetworkStorage进入子网，显示真实驱动器／槽位／磁盘；逐跳核验父网、节点在线、挂载身份、总线实例、相邻接口能力、过滤后实际数量及目标实体。最多8跳／32不同网络／64子网探测，网络去重防环，不强载／不世界扫描／不写库存／不重新挂载。空间阵列、回网业务及全部资源保持。
- 原生首65过；新增source-only测试误留外部桶合法接收1600导致失败，修夹具移桶。最初Copy from files闭包NO-SOURCE使兼容库未安装；确认库安装后新real2目录NeoECOAE21.2.15／Thunderbolt2.0.3真实67过，EAE+大整数盘7过。失败测试停机保存卡住pid23000经启动参数确认后结束，独立目录锁失败日志保留；未把Gradle虚假BUILD SUCCESSFUL当验证成功。存档副本服务端移开仅客户端Sodium后成功，原库不变。修复后专项9过、最终真实NeoECOAE／Thunderbolt／EAE／EAE+合并70项全过build/spatial-storage-link-final.log。副本build/spatial-storage-save-check-fixed.log及storage-save-results.txt实际关联恢复到上述驱动器／无限盘、可定位；无图形客户端验收。
- 完整build通过build/spatial-storage-link-build.log；build/verify-spatial-storage-link-package.py及spatial-storage-link-package.json核验1860正式条目，新Hop，旧仅TerminalAssociatedStorage／Candidate逻辑变化；Result仅调试行号经javap -p -c -constants逐字节一致明确记录，其余类／全部资源保持，无测试库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 049257d776663630170ed0cacc09d1431a733dc708899c211c2282e20c4212f6。说明docs/spatial-array-associated-subnet-storage.md、原关联文档同步。

## α正粒子与β负粒子动画写入（2026-11-21）

- 用户截图确认v3_animated并要求两物品动画写入。现有alpha_positive_particle／beta_negative_particle仅替换确认帧带并添加原生mcmeta，逐字节复制；两图16×384、各24帧，α每帧3tick／72tick循环（金色核心呼吸、双弧流光），β每帧1tick／24tick循环（冰蓝扫光、紫色斜轨反向追光），无插值、无额外ticker。注册／中英名称／64堆叠／创造栏／generated模型保持。宇称守恒仍仅预览。
- 每帧透明蒙版与原静态确认版完全一致，无新增外围散点。docs/charged-particles.md及v3 README更新，原静态approved及历史设计保留。未启动图形客户端，未改用户存档。
- 首次构建因缓存锁访问被拒，实际权限重试后完整build通过build/charged-particles-animation-build.log。build/verify-charged-particles-animation-package.py及charged-particles-animation-package.json核验1860条目，仅两PNG变化／新增两mcmeta，全部类和其他旧资源逐字节保持；两套各24帧均不同，正式与确认资源、尺寸／透明／时长核验通过。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 be45551b894ced6fb224f32762edb0cc8fa8784724119133d3875df56471eb58。

## 恒星脉动裂核动画物品写入（2026-11-21）

- 用户确认重新设计的v2_fractured_core并要求带特效写入。ModItem新增stellar_pulsation普通材料物品，默认64堆叠，Ae2ts创造栏加入，中英名称“恒星脉动／Stellar Pulsation”，generated模型。确认帧带16×384及mcmeta逐字节复制，24帧、每帧2tick、48tick循环，无插值；偏心冷白裂隙、暗红边缘强弱双拍由原生纹理动画播放，无额外ticker或世界粒子。功能与配方待定义。
- docs/stellar-pulsation.md记录正式行为，v1及v2设计预览保留。本轮未启动图形客户端，未改用户存档。
- 完整build通过build/stellar-pulsation-build.log；首次缓存锁访问被拒后按实际权限重试，首编译发现注册／创造栏／语言新增项重复，去重后构建通过。build/verify-stellar-pulsation-package.py及stellar-pulsation-package.json核验1858条目，仅新增3资源，旧仅ModItem／Ae2ts注册与创造栏、中英新增一键变化；Ae2ts$ClientModEvents仅调试行号变化，经javap -p -c -constants逐字节一致明确记录。24帧全部不同、透明／尺寸／元数据／正式与确认资源一致、αβ及球状闪电与全部其余旧类资源保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 18b0cef5c10a44dff52934f04844dd2700d46d405ffeb111fb652ae6c7252fa5。

## 球状闪电动画物品写入（2026-11-21）

- 用户确认v2_animated动画并要求写入。ModItem新增ball_lightning普通材料物品，默认64堆叠，Ae2ts创造栏加入，中英名称“球状闪电／Ball Lightning”，generated模型。确认帧带16×256和mcmeta逐字节原样复制，16帧、每帧2tick、32tick循环，无插值，由原生纹理动画播放；无额外ticker。功能与配方待定义。
- 文档docs/ball-lightning.md，历史静态及动画方案保留。本轮未启动图形客户端，未改用户存档。
- 完整build通过build/ball-lightning-build.log。build/verify-ball-lightning-package.py及ball-lightning-package.json核验1855条目，新3资源，旧仅ModItem／Ae2ts与中英新增一键变化；Ae2ts$ClientModEvents仅调试行号变化，经javap -p -c -constants逐字节一致明确记录。确认16帧均不同、尺寸／元数据／正式与预览资源一致、此前αβ贴图模型及其余旧类资源全部保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 ef7b7f84a011bf0390ba183b996b496ea40295577d2dea8069b384abefbc5b74。

## α正粒子与β负粒子写入（2026-11-21）

- 用户确认去除外围独立单像素的v2外观并要求写入，β负电子更名β负粒子。ModItem新增alpha_positive_particle／beta_negative_particle普通物品，默认64堆叠，Ae2ts创造栏加入，中英名称及generated模型／16×16透明贴图齐全；功能与配方待定义。
- docs/designs/charged-particles/approved保存正式设计与更名预览，贴图与v2_clean逐像素一致，历史方案保留。说明docs/charged-particles.md。本轮未启动图形客户端、未改用户存档。
- 完整build通过build/charged-particles-build.log；build/verify-charged-particles-package.py及charged-particles-package.json核验1852条目，仅ModItem／Ae2ts注册与创造栏、中英新增两键、新增四资源变化。Ae2ts$ClientModEvents仅调试行号变化，经javap -p -c -constants逐字节一致明确记录，其余类／资源保持。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 eced09eaa7fa4ec60a5ab725fdfb7d53d5aa77309e009da6857250e1e965e0ae。

## 分子剪刀根源魔法林地合成台与篝火（2026-11-21）

- 用户截图Roots并明确两种装置都适配物品合成。RootsTimeAdapter／六个伪mixin接原grove_crafter和pyre共享TimeMagic供应器，36／72槽、普通右键直开、分页／AE节点／终端／Jade和中英名称；pyre实体覆盖普通／灵魂／强化／强化灵魂四变体，装饰篝火不接管。原单主干世界树设计选定v8_uniform_4_8x仅预览，与本轮业务无关。
- CurseForge246183文件8788962官方roots-4.0.0.31-alpha.jar下载build/roots-api，SHA256 81f634f2a038bdb71457499c1c9157908319454a07fae2323dc71a73b7a0e7ca，只compileOnly未入包／未改run/mods。官方GitHub1.21.1分支已有未发布API差异，实际对发布jar javap／vineflower源码核对，按真实Grove160t、Pyre currentRitual/lifetime API写入，不按分支新IRitualInstance实现。
- Grove实际范围空闲基座分料，精确池assign且原ResolvedRecipes选择顺序核验，实际激活林地石／原生配方条件，原use消耗并assemble后原160t动画；Pyre原5槽、原light启动仅CRAFTING仪式，浸水／占用／非物品或非合成仪式拒绝，原duration/interval。原native outputAdjacent仅受控任务和同步STARTING范围捕获真实产物／概率副产物／容器余物，非任务原输出保持。任务期间原tryRefill停用防额外抽源，原网络／布局／实际物料快照、NBT／离线／满返回暂停保持。供应器UUID对应真实在线玩家或同UUID FakePlayer，未伪造解锁／库存。局部原生范围已加载核验，无世界扫描强载。
- 首11项Pyre8过、Grove3因测试三段林地石上下反了失败，正确BOTTOM/MIDDLE/TOP且flag2夹具后second11全过，未改正式条件。新增真实CPU／原生条件中断／在途拆除产品守恒／手工未接管等，extra-first因漏装Nature测试库启动失败，补独立测试mods；extra-second31中2手工输出用实体范围捕捉因掉落下坠失败，夹具改相邻真实桶输出，随后Roots19+Nature12+三魔法22共53全过roots-scissors-regression.log。补独立原生recipe JSON夹具奶桶余物和100%概率副产物各两装置及非合成仪式拒绝，最终56项全部通过build/roots-scissors-verified.log。原native槽外存储产品在Grove拆除时捕获并清实际storedItems，再原通用drops，仅一次；Pyre保留原生拆除输出。保存任务last_recipe防离线再次保存丢原holder引用。
- 无Roots及其他可选库3项全过build/roots-scissors-absent.log。实际Roots+JEI+AE2JEI+Jade独立客户端四种装置/容量组合42检查全过build/roots-scissors-client-second.log和build/roots-scissors-client/roots-results.txt：真实剪刀／供应器／普通右键、原native包状态、36/72槽和2/2最后样板、中译、Jade闲置无红字；roots-0-extended.png和roots-1-extended.png均目视核对。client-first仅生成测试脚本未改compile任务名导致配置失败，改正确compileRootsClientJava后通过。全部独立世界未改用户存档。
- 完整build通过build/roots-scissors-build.log。build/verify-roots-scissors-package.py及build/roots-scissors-package.json核验1847正式条目，新8类，旧仅TimeMagicNative／Registration／Jade注册类及mixin配置、中英11新增键；Jade$Provider仅调试行号经build/roots-scissors-compare javap -p -c -constants逐字节一致明确例外，所有其他旧类／资源逐字节保持，无测试夹具／Roots库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 69a2094a8f01491c3fd0383daec62a1b1be9957636030f0532f35a718d4299f5。说明docs/molecular-scissors-roots.md及旧魔法文档链接同步。

## 分子剪刀自然灵气自然祭坛适配（2026-11-20）

- 用户要求适配自然灵气祭坛。新增NatureTimeAdapter及两个可选伪mixin，将原naturesaura:nature_altar接入TimeMagicHost／State共享样板供应器；分子剪刀潜行右键侵蚀、装普通／扩展共轭供应器36／72槽，普通右键直开样板UI。新增中英时间祭坛／侵蚀名称、灵气不足状态及Jade可选注册；原方块模型／JEI／手工反应保持。
- 原实际Multiblocks.ALTAR结构、四角催化剂实时检查、单原料和精确原生输出匹配；自动输入进原单槽，原tick负责收集灵气／ceil(aura/time)扣费／timer／产物，不1t、不FE替代。任务离线／改料／缺结构或催化剂暂停；实际产物从原槽回返回槽，满槽保留。只已加载局部4格结构检查，无世界扫描强载。TILE／SYNC接原final getUpdateTag；原loadStatic无level不绑定recipe导致离线再保存漏timer，新增任务期保存native recipe/timer并上线按真实匹配重绑定，进度不重置。
- Modrinth官方NaturesAura41.10下载build/natures-aura-api，SHA512匹配官方29710652…3bc80f0e15；build.gradle仅compileOnly，测试目录装真实NA／Patchouli，未改run/mods或用户存档。首轮10项9过唯一离线timer检查失败发现上述原生保存边界，修复后second10全过；扩充12项与原三魔法22项共34全过build/natures-altar-regression-first.log，含80t逐刻／真实灵气不足恢复／准确单刻付款、催化剂原位不消耗、结构损坏恢复、连续两次离线NBT、满返回、外部改料、错误产物／多余输入原子拒绝、真实CPU结单／UI分页／掉落和手工不接管。缺可选库3项全过build/natures-altar-absent.log。
- 实际JEI／AE2JEI／Jade独立客户端21项全过build/natures-altar-client-verified.log与build/natures-altar-client/nature-altar-results.txt；原生packet／普通右键／36及72槽／最后样板／分页／中译／Jade闲置无红字通过，nature-altar-0-patterns.png和nature-altar-extended.png已目视核对2/2页实际样板。首客户端同位置替换供应器触发旧36槽client logic处理72槽包越界，TimeMagicState仅packet tier变化销毁旧logic按新tier重建，第二轮通过；最终补绘制后一帧截图，正式逻辑未再改。
- 完整build通过build/natures-altar-build.log；build/verify-natures-altar-package.py与build/natures-altar-package.json核验1839正式条目，新增3类，旧指定4业务类及mixin／中英新增3键变化；TimeMagicState$Logic和Jade$Provider仅调试行号经build/natures-altar-compare javap -p -c -constants逐字节一致明确记录，首严格核验因这两类拒绝，比较后加精确例外通过。其余全部资源／类保持、无测试或可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 943599c3b26ecc49a8175b1e0cf6de6744ea02f7c9f5c9de31ca09da0f96179e。说明docs/molecular-scissors-natures-altar.md及旧魔法文档同步链接。

## 福鲁伊克斯刷怪蛋叠加染色修复（2026-11-20）

- 用户截图指出刷怪蛋变暗／紫晶发灰。根因为DeferredSpawnEggItem在HIGHEST注册getColor染色，generated模型layer0实际仍有tintIndex0，预上色贴图再次乘0x61755A。FluixZombieRenderer在LOWEST仅对该蛋覆盖白色ARGB，保持贴图原RGB；原纹理／模型／实体／生成／掉落不变。上轮资源路径检查漏掉实际颜色，现补烘焙quad真实ItemColors白色断言。
- 实际独立客户端build/fluix-egg-color-client.log通过真实蛋生成／同步及染色断言，build/vector-client/fluix-zombie-client.png已目视核对恢复v1腐绿淡紫。verify-fluix-egg-color-package.py增加截图蛋区四组RGB核验；首精确RGB因原生GUI光照约1–3色阶差失败，改明确<=3色阶容差后通过，旧叠绿远超该范围。未改用户存档。
- 完整build通过build/fluix-egg-color-build.log；build/fluix-egg-color-package.json核验1836正式条目，仅FluixZombieRenderer.class变化，其余全部旧类／资源逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 e56f90359d0a58a5be27ac36bbdd5d8e3a740ac3a2ceee979d64c42130b0dabd。此前074ff包为带染色问题历史版。

## 福鲁伊克斯侵蚀僵尸与刷怪蛋（2026-11-20）

- 用户确认最初无头顶尖锥外观，要求普通僵尸AI／生成规则、腐肉0/1/2/3和AE2福鲁伊克斯水晶1/2/3/4各按35/30/20/15独立掉落。新增FluixInfectedZombie直接继承Zombie，原AI／属性／装备／幼年／阳光／转化／声音保持；FluixZombieSpawns在AFTER_EVERYTHING复制当地普通僵尸实际权重／群体／生成成本，放置与条件委托原Zombie。未替换原普通僵尸。独立原生掉落表不额外叠加普通僵尸基础表／抢夺增量，原装备掉落保持。
- 实体ae2ts:fluix_infected_zombie、刷怪蛋fluix_infected_zombie_spawn_egg放入创造栏；原生ZombieRenderer仅替换贴图，正式64x64皮肤／16x16刷怪蛋与v1逐字节相同，无v2尖锥。自定义群系modifier与zombies／风弹标签、中英名称同步，说明docs/fluix-infected-zombie.md。
- 独立服务端七项全过build/fluix-zombie-verified.log：原生AI类／优先级／属性／尺寸、全群系条目、相同随机种子生成条件、两万次掉落数量／概率及独立性、真实死亡、真实蛋生成与NBT、实际生存玩家目标与伤害。首轮注册重复导致加载失败（Gradle误报BUILD SUCCESSFUL无测试）已修正；次轮玩家原生登录保护导致一项失败，夹具等待65t后通过，未改正式AI。
- 实际JEI／AE2JEI独立客户端build/fluix-zombie-client-verified.log及build/vector-client/fluix-zombie-result.txt通过真实蛋生成／网络同步／渲染与纹理／蛋模型／名称；fluix-zombie-client.png正背面及蛋已目视核对。初测试和平难度导致实体消失、之后阳光燃烧遮挡及持久化测试实体残留，分别仅修正独立测试难度／夜间清火／生成前清旧测试实体，最终通过。未写用户存档。
- 完整build通过build/fluix-zombie-build.log。build/verify-fluix-zombie-package.py与build/fluix-zombie-package.json核验1836正式条目，新增4类7资源，旧仅Ae2ts注册／创造栏及中英名称变化；Ae2ts$ClientModEvents仅调试行号经build/fluix-zombie-compare javap -p -c -constants逐字节一致明确记录，其余全部旧类／资源保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 074ff8ae203ace5fdc12a4b512be37d2fbb09c7d48fff76bcc11f3dcff40c854。

## 接口输出物品与倍率加速独立开关（2026-11-20）

- 用户截图要求输出栏仅输出物品／输出拒绝，下方倍率点击自动开时间、再次点同档取消。菜单调用新增VectorConnections cyclePortItems／togglePortAcceleration及全局cycleOutputItems、Part相同toggle；内部沿用旧TIME／ITEMS／BOTH／REJECT表达独立两开关，NBT／wire无迁移且旧开启时间保留。输入旧四模式保持，倍率原门槛／档位／实际费用保持，已选倍率即使配置不足仍可关闭。多目标默认／全局关闭原资源输出规则保持，各目标时间不随物品开关改变。菜单原权限增加当前菜单身份检查。
- VectorConnectionsPanel输出只显示items/reject，倍率仅实际TIME/BOTH启用时下划线；PartAccelerationPanel与toolbar同语义、关闭tooltip。中英只新增toggle/off两个键，无改资源图。非时间桥FE／红石光／频道／PNC空气／Create应力仅输出资源位ITEMS/BOTH启用，TIME独立选倍率不误开离线桥。片状无新增离线桥。
- 独立126项全过build/interface-output-toggle-verified.log，三档独立点击／取消／换档／不够配置关闭／单目标隔离／NBT-wire，片状三档真实菜单相同规则、原物品流体／返回／无限／加速／权限、实际炉1024次原生tick付400B、取消后一tick不扣时间。首轮125项唯一TimeOutput旧方向测试按time->items取消时间断言失败，改检查物品开关保持时间、再点倍率取消，final125过，补付费启停最终126过。真实Create6.0.10+PNC8.2.24原生桥61项全过build/interface-output-toggle-native.log，旧测试helper用TIME作为桥输出改显式items位，无正式规则放宽。
- 实际独立客户端JEI/AE2JEI三档全过build/interface-output-toggle-client.log及build/vector-client/output-toggle-result.txt：真实panel点击最高档自动时间、items切换不取消、再点最高档取消、其他目标保持、正常及320x230缩放点击。output-toggle-time-2.png及items-2.png已查看，第一行1024下划线／取消后无下划线和输出物品清楚，tooltip覆盖第二行不宣称该行视觉验收。只独立VectorSmoke测试世界，未改用户存档。
- 完整build通过build/interface-output-toggle-build.log。build/verify-output-toggle-package.py与build/interface-output-toggle-package.json核验1825正式文件，12指定业务类＋中英新增两键，Part$1仅调试行号经build/interface-output-toggle-compare javap -p -c -constants逐字节一致明确记录，其余类／资源逐字节保持无测试入包。首次核验PNC内部名预计Native实际Loaded且Part$1行号变化拒绝，按真实类型精确核验后通过。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 bc1e4467dbeffc70c6d2aba3722e0860566cb99577bfde7b3960925fa9257b6b。说明docs/interface-output-and-acceleration.md与向量文档链接。

## 分子剪刀六类原生装置恢复配方时长（2026-11-20）

- 用户要求神秘农业两个祭坛、龙研充能后合成、新生魔艺附魔装置、神秘学与灵灾合成恢复原时长。移除TimeAltarNative每刻progress99、ArsTimeAdapter209、OccultTimeAdapter currentTime=duration、MalumTimeAdapter 300/speed跳进度及MalumTimeAltarMixin同刻有界consume循环。恢复原生100t双祭坛、210t附魔装置、仪式duration/碗等级/倍率、灵灾原生预热和加速器/分阶段吃料。TimeFusionNative移除CRAFTING计数及1t动画覆盖、mixin去afterRecipe，原DEConfig.fusionCraftTime各最低注入器级决定合成时长；原网络充能1t／OP:FE1:1及付款恢复保持。
- TimeMagicNative成功原生ticker末尾对未完成任务更新实际基座物料快照，防神秘学／灵灾正常分阶段消耗后次刻误判materials停机；原HEAD实体身份／实际库存／布局／在线检查保持，非世界扫描。原样板、供应器、UI／原材料投料／返回／CPU／NBT／掉落保持，既有原生进度不重置。
- 真实魔法三模组22项首轮全过native-duration-magic-first，补210t精确完成／Malum40刻progress40且未吃基座／Occult40刻currentTime2逐刻断言后22项全过build/native-duration-magic-final.log；双祭坛14项含100t前后／NBT离线／满返回／CPU全过build/native-duration-altar-first.log。龙研首21项唯一旧产物缓冲测试30t预期失败，改原生等待后第二次使用basic300t且原timeout400导致超时，按真实混沌注入器60t+40及1000t夹具上限修正，最终21项全过build/native-duration-fusion-verified.log；含第一刻充满第二刻仍CRAFTING、NBT付费、满返回、真实CPU、NBT注入器匹配回归，正式逻辑未放宽。未装可选库3项全过build/native-duration-absent-final.log（初脚本漏compatTest只2项，补sourceDir后三项齐）。独立服务端，未改用户存档，无图形客户端验收。
- 完整build通过build/native-duration-build.log。build/verify-native-duration-package.py与build/native-duration-package.json核验1825正式文件，8指定业务类变化、TimeFusionNative Assignment／Flux两个record仅调试行号变化经build/native-duration-compare逐字节javap可执行代码相同后明确特例，其余全部类和全部资源逐字节不变，无测试或可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 d95a389321c469317700800f89059336e3e843598cf42c71880ef8cc99690b0e。docs/molecular-scissors-native-durations.md及三个适配文档同步，旧1t测试记录仅作历史。

## 空间阵列八装配单元下一页立即完成（2026-11-20）

- 用户要求八个及以上装配单元后，点击数量界面下一页立即完成空间阵列的工作台／切石机／锻造台任务，纯三类配方依赖整笔直接完成；明确只扣配方材料不额外耗能。SpatialCraftingEngine新增instantReady，共用实际结构刷新，online且assemblers>=8或原matter>=6；equivalentReady仍只认原matter，避免改变普通pushCopies及已付款工作。EquivalentMatter route／available／提交前强核验改用instantReady，复用原Next菜单入口、精确规划、真实有限材料提取退款、无限来源实时确认、容器及精确产物缓冲、混合CPU原UUID／暂停取消。七及以下无matter仍原普通加工，非空间样板不可借用。
- 新SpatialInstantGameTests八项覆盖真实Next不预约CPU无耗能／旧菜单包不可重放、原木→木板→木棍整树、切石锻造及蛋糕空桶、1e40无限满网原端口NBT、7/8阈值及缺料／同刻拆壳、混合Exact缺中间物等待暂停同UUID、真实时间阵列终端100亿木板Next及live无限1e40无子任务全产物保留。EquivalentMatterGameTests旧夹具默认从8改7，以单独验证原6matter功能和5matter拒绝；SpatialArrayBatchGameTests直接调保留的batch API隔离本轮八单元自动转换、原断料退款守恒九项均过。原SpatialEntropy及ArrayWorkbench回归保持。
- 首轮55项全过build/spatial-instant-first.log；补时间阵列及batch九项后最终66项全过build/spatial-instant-final.log。完整build通过build/spatial-instant-build.log。独立服务端，未修改用户存档、未重开图形客户端。JEI中英仅parallel／power／direct三键同步。说明docs/spatial-eight-unit-instant.md及旧批量说明链接。
- build/verify-spatial-instant-package.py与build/spatial-instant-package.json核验1825正式条目一致，业务仅EquivalentMatter／SpatialCraftingEngine和中英三键变化；SpatialCraftingEngine$Prepared调试行号改变导致首核验拒绝，build/spatial-instant-compare逐字节比较javap -p -c -constants一致后明确特例，其他全部类／资源逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 c24ce251618d4f37a3f4167658a13b98c3db88bb96ae06e4f6c1aaee8466066f。

## 空间阵列无限材料与时间阵列 CPU 批量派单（2026-11-20）

- 用户视频2026-11-20 12-33-17.mp4：样板在空间阵列、8装配单元、CPU时间阵列，100亿木板订单持续正在合成1024。用户确认原木来自无限存储／无限供料。只读检查会话存档订单已结束，未改用户存档。独立真实两巨构复现：有限普通／Exact均一次25亿份通过，无限Exact仅256工作项即1024木板，build/spatial-array-before.log。
- SpatialBatchDispatch.exactPush原只看job.inventory，漏job.infinite；现模拟无限标记键真实可取量与已持有量合并、先按能源／材料／机器room／long产物上限规划，再用原CPU source实际取缺额，已持有优先。只对实际接受份数记材料／任务／waiting；少取、能源下降／拒绝未接受部分退真实源，拒退余料保留CPU ledger并标脏，沿用原NBT／取消恢复。来源消失仍可用持有量或当前真实有限可取量。无逐份巨量循环，普通装配室／其他provider／时间阵列预算／空间原10t保持。
- 新SpatialArrayBatchGameTests真实8单元空间＋Euler时间阵列独立九项全过build/spatial-array-final.log，普通有限／Exact有限／无限各100亿木板真实结单准确25亿原木；暂停断料恢复、实际少取退款、拒退17原木NBT保持后无源只完成68木板、能量限制只抽5份、二次模拟下降仅接受2退3、无能量／派单前失电全退。fixed首三项过；verified首八项两失败仅ExactCount无equals值实现、测试误用对象equals，改compareTo并保留诊断，无正式规则放宽。新九项＋原SpatialEntropy／ArrayWorkbench共46项全过build/spatial-array-regression.log，原装配室真实投料／瞬发／工具余物／空间NBT和背压保持。均独立服务端，无图形客户端／整合包全量验收。
- 完整build通过build/spatial-array-build.log；build/verify-spatial-array-package.py及build/spatial-array-package.json核验1825正式条目一致，仅SpatialBatchDispatch.class变化，其他类／资源全部逐字节保持，无测试入包。核验首次在回归运行中读取未完成日志断言失败，完成后原严格脚本全过。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 633b1cfc037c5a8ac5fd0f903538b885d10761d705fd69f988c9f84ec9375835。说明docs/spatial-array-live-batch.md，原physical文档链接同步。

## 精妙存储大容量桶批量输入适配（2026-11-20）

- 用户截图金合欢木下界合金桶单槽1_366_528原木慢，检查本机SophisticatedCore1.5.35.2473／Storage1.6.18.2229的InventoryHandler.extractItemInternal仅按getMaxStackSize单次64截断（build/sophisticated-inventory-rate-javap.txt），用户要求补适配。新增可选伪SophisticatedVectorExtractionMixin，仅VectorBulkExtraction同步ThreadLocal范围内把该表达式上限变int max；VectorTransfer.pullItems模拟／实际提取均从原选定面原能力调用，原外部输出过滤／槽blocked／分区／回调／NBT照常执行，不直接set库存，不海量循环。finally清范围含异常，外部管道／手动原单组保持，无新增正式可选依赖。
- 真实SC／SS独立服务端105项通过build/sophisticated-bulk-verified.log，含原97与新增8：普通／限量下界合金桶时间1_366_528首刻1_048_576次刻317_952、追赶20m分两刻各10m、超越一刻真实int max、同刻预算／空桶无复制、实际world ticker断线、原生过滤升级拒钻石／允许原木与禁止槽位、满返回槽不扣料、原桶完整NBT替换恢复、异常范围清理。测试百万库存用原生实际桶库存和slot容量夹具，不声称用户配置容量实测；最终抽取走真实外部能力。无SC／SS独立97项全过build/sophisticated-bulk-absent.log。
- 测试first依赖classpath未纳入本地jar导致编译失败；second同名Direction冲突，明确导入修复。third恢复夹具在非空测试桶替换时触发原生几十万掉落实体，线程快照build/sophisticated-bulk-third-threads.txt确认ItemEntity.merge热点，明确停止独立测试pid30876后夹具先保存再clearContent再替换、清剩余测试桶避免测试清场掉落。fourth唯一恢复断言使用scan1跳到另一批64空槽，改scan0读取已保存slot0，正式轮询不变，最终全过，first~fourth保留。未改用户存档、未重开图形客户端、不宣称全部附属／特殊分区／链接库存覆盖。
- build/sophisticated-bulk-test.gradle仅测试classpath额外本地SC／SS库，run/mods未改。完整build通过build/sophisticated-bulk-build.log；build/verify-sophisticated-bulk-package.py及build/sophisticated-bulk-package.json核验1825正式条目一致，旧仅VectorTransfer.class和mixin配置改变，新增2类，其他全部类／资源保持，无测试／可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 bf142c028813051610824914bbaf738c334772252e26a251dcda521e462bdb3e。docs/sophisticated-storage-bulk-input.md及输入速率文档同步。

## 三档接口非时间资源每刻输入限额（2026-11-20）

- 用户指定时间接口1048576/t、追赶10m/t、超越9.2E/t。VectorKeyTransfer新增每主机真实world tick共享inputRemaining，tier按2048／4096／8192映射1_048_576／10_000_000／Long.MAX_VALUE。块状全部输入连接及在线片状安装面非时间资源共用；实际receive成功量扣除，预留防回调嵌套超额、未收部分返额度，同刻不重置，下一真实刻恢复。限额不积攒、不另存资源，空源／满槽不扣料。
- VectorTransfer物品／流体／generic及VectorKeyTransfer补充AEKey适配统一接入额度，int能力请求截int，generic／化学品使用真实long数量，经九格返回槽有界拆分可超过单次int。时间专用收集／加速、空气／能源等离线桥保持。原返回槽每格int、9格总19_327_352_823及在线回网int/t、输出10t／源权限／每次64扫描／8连接轮询保持；不声称普通箱子凭空供百万或超越持续实测9.2E。
- 首轮96项中新增5失败，测试BARREL已有原生ItemHandler覆盖测试源且GenericStackInv原生物品容量64；改无原生能力STONE与实际大容量fixture override，非正式逻辑放宽，second96项全过build/interface-input-rate-second.log。加混合资源后PNC真实108项通过build/interface-input-rate-native.log：两档多端点重复调用精确上限及下一刻复位、超越generic单刻9格共19_327_352_823真实源守恒、源少取／满槽不扣额度、真实world ticker、物品800000+水248576共享／时间不扣非时间额度，并回归全部返回／片状／创造掉落／燃料／空气爆炸。first失败记录保留。
- MEK／AppMek／Flux／BC真实105项通过build/interface-input-rate-compat.log，新增真实ultimate化学品tank2000000与物品1000000共享，首刻化学品仅48576、下一真实刻1048576精确；原全部资源／无限／FE／片状保持。独立服务端世界、未改用户存档，未重开图形客户端。
- 完整build通过build/interface-input-rate-build.log。build/verify-interface-input-rate-package.py及build/interface-input-rate-package.json核验1823条目逐字节一致，正式仅VectorTransfer.class及VectorKeyTransfer.class变化，全部资源及其余类保持，无测试／可选依赖入包。校验初预计内部record会变，实际完全不变，收紧为仅两类后通过。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 bbe37dcc1dfe08ce7629c2dc543fe880d46ac40a978550b300fcf3fa89f89bcd。docs/interface-input-rates.md及向量／AEKey文档同步。

## 创造接口掉落／默认堆叠与液体压缩机燃料保护（2026-11-19）

- 用户截图液体压缩机空16B，反馈创造打掉接口有掉落／背包接口不堆叠，以及离线接口取空气顺带抽熔岩。TimeTechInterfaceBlock.playerWillDestroy仅创造玩家实际破坏前clearContent，阻止AEBaseEntityBlock.onRemove发出打包接口／库存，生存／爆炸／扳手规则保持。BE默认false无限开关不导出CUSTOM_DATA；Part仅导出非默认开关／方向／倍率，真实打包／特殊设置保持。
- InterfaceItemDefaults服务端每20tick清理玩家背包／副手／鼠标物品中已知旧默认字段，空CUSTOM_DATA移除，可与新接口手动合堆；实际库存／未知数据／启用设置不删。无对不同实际内容强制合堆。仅接口block/part类型匹配，无全世界扫描。
- 原生LiquidCompressorBlockEntity.getFluidHandler直接给可双向drain的燃料tank（javap记录build/liquid-compressor-javap.txt），本轮VectorTransfer只对离线块状输入保护普通／高级液体压缩机燃料，原生流体及通用库存AEFluidKey路径均跳过该机燃料；VectorAirBridge可选内部类型检查，不改气动原生能力、供料或自然烧料／气压安全。在线／片状／普通储罐保持。
- 独立真实玩家90项首轮全过build/interface-fixes-first.log；补旧物品normalize后带PNC8.2.24真实102项通过build/interface-fixes-native-first.log：三档实际创造destroyBlock无实体掉落，真实生存挖掘唯一打包接口16000熔岩完整恢复，空块实际loot／片组件与新物品相等，旧默认数据清理／未知与启用保持，普通／高级液体压缩机两离线接口重复抽取不夺燃料且真实空气传递；原返回槽／流体／片状模式／掉落／气压爆炸回归。无PNC首轮验证可选缺失加载；最终PNC内部类型隔离与原规则不变。未重开图形客户端，未改用户存档。
- 真实MEK／AppMek／Flux／BC等104项回归全过build/interface-fixes-compat.log。完整build通过build/interface-fixes-build.log；build/verify-interface-fixes-package.py及build/interface-fixes-package.json核验1823正式条目一致，6指定旧类逻辑＋新增InterfaceItemDefaults，全部旧资源和其他业务可执行代码保持，无测试／可选库入包。包首查发现VectorAirBridge三个内部record调试行号变化，build/interface-fixes-compare的javap -p -c -constants逐字一致后明确记录，非无条件放宽检查。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 faae74b0d607314f070f9dd709e0d7253fbc063b2998f5b30abbd48321170ef2。docs/interface-creative-drops-and-compressor-fuel.md及空气／返回槽文档同步。旧空接口更新后背包等约1秒再手动合堆，实际有库存或特殊设置的物品保持独立。

## 离线接口返回槽全部实际资源调度（2026-11-19）

- 用户发现离线不能输出返回槽流体，确认旧OfflineVectorInventory只读取配置AEItemKey且按标记数量限额，要求接口调度返回槽任意资源。本轮该私有视图改为直接读取实际九格返回槽，无配置标记／有限或无限标记数量限制，真实提取及拒收回源保持；物品、流体、MEK化学品和其他有AE目标适配的注册键均可。时间保留原加速规则，不普通倾倒；在线备货输出／返回回网／片状／外部提取权限保持。
- VectorTransfer.pushGeneric及VectorKeyTransfer.push移除离线FE输出过滤，让已存返回槽FE可经真实目标适配输出；pull仍过滤新抽取FE，原直接能源桥源→目标不入接口规则保持。无新扫描／强载／时间修改／UI资源变化。
- build/offline-return-verified.log独立服务端66项全过，含更新旧离线标记筛选预期、三档空配置流体末槽／满罐暂停恢复／不重复／断线、同键多槽／真实少收退款／完整BE NBT、接口间混合物品流体真实回槽，原离线菜单／物品／回网／库存／向量回归。首轮四个新增ticker用例误用能源helper输出TIME，诊断tank=0 returns=2000，显式设ITEMS修正夹具后全过；first／diagnostic日志保留，未放宽正式模式规则。
- build/offline-return-compat.log真实MEK／AppMek／AppliedFlux／Flux／BC等104项全过，新三档空配置化学品23实际容量／面禁用／完整NBT恢复，以及已有返回FE321→目标234+返回87准确守恒；原能源源不入返回／无限／在线资源／片状保持。频道／红石光／能源30项全过build/offline-return-channel-regression.log。全部独立服务端世界，未修改用户存档，未重开图形客户端。
- 完整离线build通过build/offline-return-build.log；build/verify-offline-return-package.py及build/offline-return-package.json核验1822正式条目一致，仅OfflineVectorInventory／VectorTransfer／VectorKeyTransfer三个class变化，全部其他类／资源逐字节保持，无测试或可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 2b183dbf337371f3954b7d1aa9182f4583e3abb5d31f34fe8817e388c8778b63。docs/offline-vector-interfaces-2026-11-16.md、interface-aekey-transfer.md、interface-return-buffer.md及vector-connections.md同步当前规则。

## 三档块状接口离线频道桥与控制器接管／冲突（2026-11-19）

- 用户明确离线控制器输入、设备／任意方块输出；石头旁设备接网、单目标后连B接管A，不相接控制器连接的目标并排及已有其他频道设备触发冲突。新增VectorChannels，源真实ControllerBlockEntity指定暴露面，设备真实GridHelper连接；普通方块用非in-world零耗能致密中继节点接六面真实暴露端及相邻明确目标。接口自身节点不入桥，防供能后自开关。仅三档块状!isActive，方向非REJECT，原资源／片状保持，无世界扫描／强载／隐藏方块。
- 按目标位置唯一胜出、跨面共用；先拆旧连接再建新源，覆盖自身不混网。单接口多控制器输入选最新输入，防同目标多个频道来源；赢家失效后恢复仍有效旧连接。原生网格承担供电／存储／安全／频道上限／冲突／寻路，原物理连接不删。相邻明确目标及目标旁既有其他网真实合网，非相接ControllerValidator原生冲突；合法相邻控制器结构保持。
- VectorConnections保存端口ChannelOrder，VectorChannelOrder的SavedData按世界单调序号保存；连接／模式更新递增，load观察最大值，旧缺顺序稳定identity/端口决胜。在线／拒绝／拆卸／加载端点替换／卸载撤销；原生AE节点销毁后用实际双方连接清单判断失效，普通方块替换重建中继。无全游戏进程重启实测，不宣称第三方所有AE设备覆盖。
- 真实AE无可选库30项通过build/vector-channel-verified.log（其中17频道+5能源+8红石光）：三档直连／准确1频道、石头旁／非目标石头不延伸、跨接口B覆盖／恢复、接管NBT保持、相邻石头／设备冲突及恢复、目标旁既有其他网、合法控制器结构、在线停用／离线恢复／拆接口、源拒绝／替换、原生8频道上限、真实玻璃线缆与终端、完整BE替换逆序恢复及世界序号保存、单接口双控制器、目标面限制／设备换石头。首轮26项全过；补测试漏闭合括号编译失败，修正后30项全过，保留vector-channel-extra-compile-first.log，正式逻辑未因测试放宽。
- MEK／AppMek／Flux／BC等原功能100项通过build/vector-channel-keys-regression.log；Create6.0.10+PneumaticCraft8.2.24共存59项通过build/vector-channel-native-regression.log，包含30项与空气9／应力10／动力合成器10。独立服务端世界、未修改用户存档，未重开图形客户端。完整离线build通过build/vector-channel-build.log。
- build/verify-vector-channel-package.py及build/vector-channel-package.json核验1822正式条目一致，旧仅VectorConnections.class／VectorSignals.class变化、新增7频道类；所有旧资源及其他类逐字节保持，无测试／可选库入包。build/libs/ae2ts-1.0-SNAPSHOT.jar SHA256 2b4cf9fe74699896c590992de6dbb5778b3e02506376b8fbc1cb3f9191393e97。说明docs/vector-offline-channels.md及向量文档同步。魔源／灵魂规则仍待用户继续说明。

## 三档块状接口离线气动工艺空气桥（2026-11-19）

- 用户要求气动工艺空气沿用离线桥规则。新增VectorAirBridge三档块状接口共用，每真实世界刻源→目标、同刻去重／多端轮换，非REJECT方向启用，!isActive离线。接口无气量／容积／气压／ME中转，原片状及其他资源保持。读取PNCCapabilities.AIR_HANDLER_MACHINE原生指定面，64端点LRU缓存，已加载同维度连接，无世界扫描／强载。
- 按真实air/volume压差与两端容积计算均压量，整数64位乘除防溢出、原32位气量范围／-volume真空下限、余量留源，不复制压力或免费压缩，输出压力高不反抽；两端原生IAirListener流量限制和分散通知保持。实际扣源加目标、少收退源，标记实际BE保存。未把9.2E FE/t混作空气单位。
- 真实机器最初有原生hasNoConnectedAirHandlers触发空口漏气，新增可选PneumaticVectorConnectionMixin仅有效远程气路令连接判定为非空，保留安全泄压／超压爆炸；静态位置索引只弱引用接口，每次核验真实连接／方向／在线／两端能力，断线立即无效，主机在线／拆卸／世界卸载清理。无气动工艺不加载API。
- 本地无依赖，Modrinth下载正式PneumaticCraft Repressurized8.2.24+mc1.21.1到build/vector-air-api，SHA512匹配官方元数据；仅compileOnly不打包／未改run/mods。真实服务端最终14项通过build/vector-air-verified.log：三档均压6000mL守恒／用气补给／断线、指定面及在线停用离线恢复／替换、反向拒绝／负压／极限int、双输出与原生空气NBT+向量NBT恢复、真实压缩机到充气站守恒+断线恢复漏气、真实管道关闭面／能力失效刷新、真实超压爆炸，以及五项原FE桥回归。未重开图形客户端，未改用户存档，不宣称所有气动模块／附属实测。
- first夹具错误重连已连接端口导致face失败；次轮修正后真实机器原生空口漏气导致20000→18628，读原生代码确认加远程连接判定后真实守恒通过。超压初值20bar未超过二阶临界，改100bar，且同刻直接验证避免在原生爆炸后读取已消失BE。first／second／third日志保留。原生超压／漏气不禁用、不截压。
- 原Create应力25项通过build/vector-air-stress-regression.log；能量／MEK／AEKey／红石光100项通过build/vector-air-energy-regression.log；无全部可选库84项通过build/vector-air-absent.log。完整build通过build/vector-air-build.log。build/verify-vector-air-package.py与build/vector-air-package.json核验1815正式文件一致，旧仅BE／VectorSignals／mixin配置变化、新增6类，全部旧资源和无关类逐字节保持，无测试／气动库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 49c9d579a34455aa77c8454b28e121f566476249eb12c495547fa28bf6a2ca2b。说明docs/vector-offline-air.md及向量文档链接。

## 三档块状接口离线原生应力桥（2026-11-19）

- 用户明确应力源／接收点含轴、齿轮、包裹轴齿轮、内部带轴机器（机械手／动力合成器），保持源RPM绝对值，西／北／上观察面保持顺逆时针；负载计入实际源网络，超载原生处理。新增VectorKinetics可选入口与VectorKineticNetwork，每真实LevelTick.Post及主机移除刷新已连接加载端点，offline共用!isActive。远程连接接入RotationPropagator邻居／倍率／传速，不伪造转速／容量，setSource／setNetwork原生传播，全部消费者进入原生KineticNetwork成员，原生超载／恢复。向量方向配对，动力图本身与原轴一样双向，接收端其他动力源参加原生源选择／冲突；非单向离合器。
- IRotate实际轴向，X↔Z同号、X/Z↔Y反号，同轴同号；无需点击面暴露轴孔，周围普通传动仍保持原生轴孔规则。连接图仅同维度已加载目标，不扫描／强载；实体身份及轴向改变触发重建；旧图先原生清依赖，再建新图，在线／拒绝／拆源／拆接口／端点替换停用。CreateVectorSourceMixin在原生NBT标记远程来源，加载后实际图初始化时核验清除失效source。原向量NBT保存连接，未改片状／能源桥／物品流体化学品／加速和原业务。
- 真实Create6.0.10服务端最终25项全过build/vector-stress-verified.log：三档轴连接、九轴组合观察面断言、原生反转64RPM、真实包裹轴／齿轮、机械手负载／替换动力合成器、两输出负载准确一次和容量仅一个真实发电机、真实native overload及恢复、在线停用离线恢复／断线／拆接口／拆源、向量NBT恢复及完整原生BE NBT失效source清理，含原TimeCrafter十项及能源五项回归。原能源／MEK／红石光／无限模式100项全过build/vector-stress-energy-regression.log；无Create及所有可选库84项全过build/vector-stress-absent.log。均独立测试世界，未改用户存档，未重开图形客户端／未实测整游戏进程重启。
- first20项过；second新增包裹齿轮夹具轴孔关闭导致源未接电机一项失败，按原生属性打开后third24项过，非正式规则放宽。编译初缺Create内嵌Ponder，补自动Copy任务及compileOnly三个内嵌依赖；既有依赖路径映射与Sync顺序导致数轮缺VirtualBlockEntity，工作区内嵌API保持绝对路径修复。运行缓存一次缺MinecraftServer，刷新运行依赖／关闭旧配置缓存后最终成功。compile／embedded-api-first~fourth／classpath／runtime-staging-first诊断日志保留。
- 完整build通过build/vector-stress-build.log。build/verify-vector-stress-package.py与build/vector-stress-package.json核验1809正式文件，旧仅VectorSignals.class及mixin配置变化、新增4类，其余资源／贴图／模型／业务类逐字节保持，无测试或Create／Ponder库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 fd410a9656b1c0833efcc0fe39f23c94a3735e7cbe3508c979134d9bea745d1c。说明docs/vector-offline-stress.md及向量文档链接。

## 三档块状接口离线直接能量桥（2026-11-19）

- 用户要求离线向量输入源机器、输出目标，每真实刻源直接传目标，接口不存电／不经ME网，上限9.2E/t。新增VectorEnergyBridge，三档块状接口共用，每接口全连接共享Long.MAX_VALUE FE/t，真实LevelTick.Post一次／同刻去重、输入输出轮换；方向非REJECT启用，所选端点面能力限制保持。无片状新增、无世界扫描／强载／时间修改。
- 端点能力缓存每接口最多64，优先FluxNetworks长整型、Brandon'sCore OP长整型、MEK原生焦耳、标准FE整数；OP1:1FE，MEK读取实际配置约分成整数能量组，LCM及乘除防溢出，不用double算实际付款；不足完整组留原机器。标准FE每对仅一次有界收发，不海量循环。两端模拟后按真实源提取传输，少收直接退源，无接口能量缓存／NBT。能力实现须遵守模拟／实际契约，违反且拒退会显式报错，未承诺可任意第三方恶意能力原子回滚。
- 同位置多面不自传，接口不作能源端点；在线停止，离线恢复，断线／替换／卸载停用。原AEKey路径离线块状排除AppliedFlux FE，含普通generic入口，防止提前抽入返回库存；原时间／物品／流体／MEK化学品及在线配置与片状保持。
- 无可选库84项通过build/vector-energy-base-first.log，最终源码84项通过build/vector-energy-absent.log。带MEK10.7.19.85／Generators／AppMek1.6.3／FluxNetworks8.0.0／AppliedFlux2.1.5／BC3.2.1.309／CCL4.6.1.529独立服务端100项通过build/vector-energy-verified.log。真实风力发电机→实际通量访问点网络，逐次J／FE准确守恒；真实OPStorage精确Long.MAX，真实访问点网络Long.MAX、共享上限／同刻去重、三档FE容量、方向刷新／替换、在线停用离线恢复、实际少收退款、generic FE不进返回且铁仍搬运，原全部资源／红石光回归。未重开图形客户端、未改用户存档。
- 首轮兼容6失败：AppliedFlux注册FE的旧AEKey提取抢入接口，诊断确认后跳过FE；共享测试在相同世界刻已调度后清空再测，改独立bridge实例验证双调用去重。wind实际已传120FE但返回库存因旧路径非空同步修复。fixed99项全过，补generic入口后首次夹具误用canExtract=false的返回库存，改真实GenericStackInv最终100项过。first／diagnostic／fixed／generic-fixture失败或中间记录保留。
- 完整离线build通过build/vector-energy-build.log；build/verify-vector-energy-package.py及build/vector-energy-package.json核验1805正式文件一致，仅BE／VectorSignals／VectorKeyTransfer／VectorTransfer四旧class变化、新增11能量桥类，全部贴图模型／其他类保持，无测试或可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 9514b08af050ff94f6eca891364c57ed4283bde7ebe3851152bbf60ef9e25a4f。说明docs/vector-offline-energy.md；其他新增类型规则仍待补充。

## 三档块状接口离线红石与光中继（2026-11-19）

- 用户分步要求三档块状接口新增离线气体／频道／应力／魔源／光／红石／灵魂／能量；本轮仅明确红石与光两线输入输出规则并要求写入，其他新增种类规则仍待补充。原时间／物品／流体／MEK化学品保持。本轮无片状新增功能。
- VectorSignals按已加载块状接口登记，每真实LevelTick.Post读取已启用输入行的原生信号／源发光，各0～15取最大，再发布到全部已启用输出行；方向REJECT拒绝，其他原模式只控制原资源分类。接口节点isActive时停止新增中继，离线恢复。无强载／世界扫描／改方块／隐藏光源，原连接NBT保持。输入读源自身而非本功能输出，避免直接中继回路自锁；未承诺任意原生红石电路零延迟／无反馈。
- VectorSignalGetterMixin补原生SignalGetter弱／强信号查询及目标自身hasNeighborSignal，直接灯及石头旁灯真实亮起。既有CollapseLightEngineMixin读取VectorSignals瞬态光源、原光照引擎checkBlock传播与撤销，保留坍缩维度原生限制。每世界不可变输出快照支持光照线程查询，多接口贡献取最大。源变化／拒绝／断线／在线／拆除卸载清理，其他接口贡献保持。
- 首轮带MEK／AppMek87项全过build/vector-signals-first.log；补模拟强度／多输入／完整NBT恢复／多接口／光强变化后90项全过build/vector-signals-verified.log。无可选库79项全过build/vector-signals-absent.log。含三档离线直接灯／石头旁灯、15与7等级、真实光照传播／撤销、源停恢复、断线、拆接口、在线停止离线恢复及原全部资源／无限模式回归。未重开图形客户端，未改用户存档；未宣称图形客户端光照视觉验收。
- 完整离线build通过build/vector-signals-build.log；build/verify-vector-signals-package.py与build/vector-signals-package.json核验1794正式文件一致，只指定块状BE／原光照mixin／mixin配置变化，新增4正式类，全部旧贴图模型及无关类逐字节保持，无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 d15150ddab29db99623019812da3d74349b26c8adccc0d63e842f8643bc3caee。说明docs/vector-offline-signals.md及向量文档链接。

## 追赶／超越无限模式数量报告与向量容量修复（2026-11-19）

- 用户报告超越配置无限后识别和传输仍是原有限数量。新增InterfaceUnlimitedVisibilityGameTests真实有限7／网络9000复现：追赶／超越块及片四项均对外ME列表仍7，build/interface-unlimited-before.log。TimeInterfaceStockInventory.getAvailableStacks在真实本地量外对每个无限键模拟真实有能量网络提取、每键只投影一次；原AE NetworkStorage嵌套列表／提取保护确保同网挂载不重复整网计数。有限槽、实际所有权／NBT／掉落不变。
- 补查向量发现send把源getMaxAmount有限插入容量当作无限提取上限，新增58000输出四项全部复现失败build/interface-unlimited-vector-before.log。移除此有限容量截断、保留int单次预算／真实源数量／目标容量。实际拒收通过TimeTechInterfaceLogic.restoreTransferRemainder把余料存为真实本地库存，允许临时溢出并完整NBT保持，不清空／截断资源。
- 最终带MEK／AppMek82项通过build/interface-unlimited-final.log；无可选库71项通过build/interface-unlimited-absent.log。新增四项块片有限→无限即时ME报告／按报告量真实提取／物品流体大批向量／同键去重／同网回接，以及化学品20000000实际只收123余料完整NBT离线取回，全量守恒。原化学品／接口／向量回归保持。本轮未重开图形客户端，未改用户存档。首次列表修复81项通过fixed，随后输出补充用例先复现再修复，verified81及final82日志保留。
- 完整离线build通过build/interface-unlimited-build.log；build/verify-interface-unlimited-package.py与build/interface-unlimited-package.json核验1790正式文件，仅TimeInterfaceStockInventory／TimeTechInterfaceLogic／VectorTransfer三个class变化，全部资源及其他类逐字节保持、无测试入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 2f34dac1accce0124d5cc52346b8615acbadbcdde7611d7d6423aacb58fd2916。说明docs/interface-stock-modes.md更新。

## 三大接口通用AEKey资源与MEK化学品传递（2026-11-19）

- 用户要求接口传递AEKey。原配置／备货／返回槽已支持注册AE类型，新增VectorKeyTransfer复用AE注册ExternalStorageStrategy及StackExportStrategy，把非物品／流体／时间的资源接入三档方块向量和三档片状安装面。AppliedMekanistics化学品可直连原生MEK储罐／机器，不增加正式可选依赖；其他类型须提供AEKey及对应AE外部库存／输出适配，不能宣称仅注册键即可传任意机器。
- 每接口最多64组位置／面能力缓存，原生能力失效刷新。目标通用库存已支持该类型时跳过补充路径，物品／流体／时间原规则保持；先模拟容量再实际提取，实际拒收恢复源、少取只记实际量，满返回不扣源。原每刻输入／10刻输出、离线范围、有限／无限真实备货保持，无世界扫描／强载。
- Mekanism10.7.19.85+AppliedMekanistics1.6.3独立服务端77项通过build/interface-aekey-tests-verified.log，含新10项三档块／片化学品真实收发、有限网络补货、无限网络真实ticker供料回网、模式／满返回／完整NBT、原生面切换／缓存刷新／替换／部分容量、实际拒收和少取守恒，其余67项原接口／向量回归。无MEK／AppMek同67项通过build/interface-aekey-absent.log。未重开图形客户端、未改用户存档。
- 首轮测试误用MEK注册对象getBlock导致编译失败，改get；次轮夹具直接改ConfigInfo未通知MEK原生sideChanged，面输出断言失败，补真实原生面刷新后三轮75项全过；再补有限备货／实际拒收2项最终77项全过。first/second/third记录保留。正式逻辑无绕过面限制。
- 完整离线build通过build/interface-aekey-build.log；build/verify-interface-aekey-package.py与build/interface-aekey-package.json核验1790正式文件一致，仅指定接口及传输类改变、新增3桥接类，所有既有资源／无关类保持，无测试／可选库入包。TimeTechInterfacePart$1仅行号变化，javap可执行代码相同，build/interface-aekey-compare。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 50173fb3510ee21c26dbfa222e6ca853972e4fe6811defd6dc7ffcf3aa608a65。说明docs/interface-aekey-transfer.md。

## 分子剪刀与灵灾／神秘学／新生魔艺无UI装置（2026-11-19）

- 用户要求灵灾（其他装置稍后补充）、神秘学仪式、新生魔艺附魔装置适配，全部自动反应1t；无原生UI装置嵌入共轭供应器后普通右键直接打开样板界面，持物同样生效。新增可选compat/magic及五个mixin，原生实体／布局／材料保持；36／72槽、隐藏页保护、AE设置导入／阻挡／锁定／优先级／终端可见性、六面节点／一个频道／1 AE闲置功耗、实际供应器与样板拆除返还。
- ArsTimeAdapter使用原生配方匹配／assemble，保留奥术核心方向、基座、准确魔源扣费，含附魔／反应附魔组件。仅已接受自动任务将counter置完成前门槛，下一真实ticker原生消耗完成。MalumTimeAdapter使用真实灵魂祭坛、碎片与原生基座、实时配方排名，同ticker有界执行原生consume再由原生craft真实消耗／运行加速器／产出；只捕获本任务实际生成的ItemEntity到持久化缓冲，不扫描掉落物。
- OccultTimeAdapter保留原生法阵／辅助碗／启动条件／献祭与物品使用要求，同真实ticker原生consumeAdditionalIngredients／finish，捕获本任务dropResult实际物品。支持制造、带名称制造、矿工灵魂制造、升级、修复物品仪式；召唤实体／命令／无物品产出不作为加工订单，未伪造JEI展示产物。灵火下辅助碗投料会即时变物品，该布局拒绝自动投料。灵灾其他装置待用户补充。本轮不宣称所有脚本／附属配方覆盖。
- 共用原子材料分配／完整容量检查，缺料占用不扣AE材料；任务布局和实际输入快照、原生进度、供应器／AE设置保存在原生NBT。断网／输入变化暂停，满返回槽保留原生中心产物或持久化真实输出缓冲，恢复后实际回网并CPU结单。手工仍原生时长；不修改世界时间／通用加速／无新增全世界扫描或强载。
- Ars5.13.5、Occultism1.226.0、Malum/Lodestone1.8.2及原生依赖独立服务端22项全部通过build/magic-scissors-tests-verified.log：三类各1t无重复、完整NBT／离线、满返回、持物直接菜单／72槽／隐藏页／拆除、真实AE CPU订单、缺料占用拒绝、手工非1t，以及实际附魔结果组件和魔源精确扣费。无三个可选模组独立加载1项通过build/magic-scissors-absent.log。
- 相同依赖加JEI／AE2JEI／Jade实际客户端32项通过build/magic-scissors-client-verified.log和build/magic-scissors-client/magic-results.txt；界面／标题／供应器同步／末槽／分页／Jade空闲隐藏已验证。已看magic-1-extended.png和magic-2-extended.png，教程通知遮部分页码，不声称遮挡文字视觉验收。仅独立世界与测试世界副本，未修改用户存档。
- 首次编译调用protected恢复方法失败，改原生invoker。首轮客户端等待未定位，线程无死锁；补状态截图后二轮发现AEBaseMenu对原生SingleItemTile调用恒false的stillValid，界面立即关闭；专用菜单改实际实体／距离／安装／AE菜单有效状态检查，三轮客户端32项全过，并补服务端有效断言22项复验。first/second和线程快照保留。Malum包自带修复粉笔validItems缺失／缺FoodDelight物品日志属原生可选数据，未改这些配方，详见文档。
- 完整离线build通过build/magic-scissors-build.log；build/verify-magic-scissors-package.py及build/magic-scissors-package.json核验1787正式文件一致，所有旧贴图模型／无关类保持，无测试或可选库入包。Ae2ts$ClientModEvents仅调试行号变化，javap可执行代码逐字一致，build/magic-scissors-compare。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 94565c9684698b31c04dc721ec27e71c9522bba18ca79cf1611689063833759c。说明docs/molecular-scissors-magic-devices.md；1t为满足条件后的反应过程，AE派单／回网遵循调度。

## 集成动力电池创造栏与JEI兼容修复（2026-11-19）

- 用户错误报告-2026-11-19_12.43.23.zip确认IntegratedDynamics1.33.4创造栏BlockEnergyBatteryConfig.dynamicCreativeTabEntries:103将FE能力转IEnergyStorageCapacity失败，JEI启动时首次报错、打开创造背包再次崩溃。根因本模组CollapseRules只代理基础能量接口、丢失原生扩展接口，非集成动力整体不支持。报告审计保存在build/integrated-dynamics-crash，未执行附件脚本或修改用户整合包／存档。
- CollapseRules按实际类层级收集公开可代理接口并ClassValue缓存，保留继承／并列接口及真实类加载器。实际客户端发现电池tooltip还转具体EnergyStorageItemBlockEnergyContainer读Long余额，动态代理不能保留类；新增可选CollapseIntegratedBatteryMixin与NativeEnergyGuard，保留原生电池对象，在receive/extract/canReceive/canExtract真实方法执行既有动态物品禁能规则，仅带已注入标记的对象跳过代理。真实组件、容量与数据保持；缓存能力进入坍缩维度仍阻止实际／模拟传输，离开恢复。
- 使用报告相同ID1.33.4／CyclopsCore1.29.2／CommonCapabilities2.11.5原jar独立验证。before-reproduced旧输出新增5项全部失败含同一创造栏异常，修复最终13项全过build/integrated-dynamics-fixed.log（新5+旧坍缩8）。无ID等可选库9项全过build/integrated-dynamics-absent.log。首轮集成动力自带可选RS测试缺API，独立夹具加RS2.0.9后可跑，未加正式依赖。
- 相同JEI19.57.0.449实际客户端最终28项通过build/integrated-dynamics-client.log与build/integrated-dynamics-client/integrated-dynamics-results.txt，12个多容量空满电池及逐个tooltip、实际创造背包打开，最终日志无ClassCastException。已查看创造背包／JEI截图，电池条目依实际数据断言，未声称截图直接展示电池页。测试NeoForge21.1.265而非原包21.1.251，不声称整包所有功能验收。接口首版服务端通过但tooltip失败日志interface-only/client-tooltip-failure保留；客户端夹具首次漏加载检查类已停止修正，fixture日志保留。
- 完整离线build通过build/integrated-dynamics-build.log；build/verify-integrated-dynamics-package.py及build/integrated-dynamics-package.json核验1765正式文件，变化仅CollapseRules／mixin配置及3新增类，其余全部正式类／贴图／资源逐字节保持，无测试或可选库入包。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 5319775e2e18c85b05fa8c099c3b893d20b96785705f15b3d752a703ee3170ce。说明docs/integrated-dynamics-energy-compatibility.md。

## 分子剪刀与神秘农业双祭坛1刻反应（2026-11-18）

- 用户要求注魔祭坛／觉醒祭坛分子剪刀适配，右键直接打开样板界面，两者反应均1t。新增可选compat/mystical及四个伪mixin，原生祭坛实体／布局／库存保持。潜行剪刀侵蚀、普通／扩展共轭供应器嵌入；持物普通右键也直接打开AE样板界面，36／72槽分页，阻挡／锁定／优先级／终端可见性保持。六面节点、一个频道、1 AE/t空闲功耗，拆除返实际供应器／样板／返回库存。
- TimeAltarNative访问原生八个位置，不扫描／强载。注魔八基座、觉醒四基座四容器，按实时原生配方精确匹配中心／基座／精华数量和产物组件，完整容量模拟后投料；失败不扣输入。自动任务下一真实世界ticker设置完成前进度，由原生反应真实消耗材料、产生实际产物／容器余物。两类均1t，普通手工仍100t。断网／材料变化暂停，完整原生NBT保存任务；返回满保留原产物，回网后实际CPU结单。Jade改造名称／在线、空闲无任务红字。
- 神秘农业8.0.29+Cucumber8.0.16真实服务端14项全部通过build/mystical-altar-tests-verified.log，两类各覆盖1t／准确精华／无重复、缺失占用缺料拒绝、满返回槽、完整原生NBT重载和离线恢复、直接打开／分页／掉落、真实AE CPU、普通100t。无神秘农业／Cucumber独立加载1项通过build/mystical-altar-absent.log。
- 加JEI／AE2JEI／Jade实际客户端21项通过build/mystical-altar-client-first.log及build/mystical-altar-client/altar-results.txt：真实剪刀和嵌入、持物右键打开、两类标题／同步、普通36与扩展72末槽、分页及Jade空闲隐藏。已查看awakening-patterns-extended.png；通知遮住部分页码，不声称被遮挡文字视觉验收。仅独立世界及已有测试世界副本，未改用户存档。
- 首轮测试Item包被类名遮蔽导致编译失败；随后多目标mixin的Shadow需显式remap=false；第三轮注魔测试误用不存在配方ID，改从实时注魔注册表按铁种子产物选择。各失败日志first/second/third保留，觉醒真实用例第三轮已全过。最终14项全过，无替代测试配方。
- 完整离线build通过build/mystical-altar-build.log；build/verify-mystical-altar-package.py与build/mystical-altar-package.json核验1762正式文件一致、全部旧贴图模型与无关业务类保持、无测试或可选库入包。Ae2ts$ClientModEvents仅调试行号变化，javap可执行代码逐字一致，build/mystical-altar-compare。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 5d2552b07f30bcb6c8a59f5d1a51cc8e856a7bd2ef2cffcd760634dae55e2dc3。说明docs/molecular-scissors-mystical-altars.md；1t为反应过程，AE派单与回网仍遵循网络调度。

## 龙研聚合注入器合成忽略NBT（2026-11-18）

- 用户截图带Contents Saved的飞龙注入器1000订单缺999，要求注入器忽略NBT。新增InjectorPatternMatching精确限定draconicevolution四个原生注入器ID，同等级AE合成等价，等级互不替代。保留AEItemKey相等/哈希/序列化及实际物品组件，磁盘/库存仍分别保存和取回各数据版本；不全局清NBT或修改其他物品。
- AEProcessingPattern解码时仅规范化注入器产物，不改原样板definition/物品；输入isValid对同种注入器接受不同组件，对外按sparse顺序传送实际收到的key，不伪造保存数据。CraftAmountMenu目标/原生CraftingCalculation/CraftingTreeNode规范化注入器请求，CraftingService查询普通产物；普通CPU等待/最终产物匹配接受同种注入器实际组件并沿原extract通知路径扣等待量。新增伪mixin同签名覆盖可选CPU，独立可选CPU本轮未装不声称实测。
- ExactCraftingPlanner仅遇注入器材料才取一次网络库存快照，枚举真实同种组件候选、逐项保留实际存取键，剩余依赖规范化；Source.templates默认保持原行为，递归时间快速路径遇多数据候选回退原事务算法。ExactCpuJob按同种等待项确认实际输出、实际库存键保持，精确数量/费用不改。两套补齐数量入口汇总同种已存注入器，旧样板无需重做。TimeFusionNative输出组件核验仅对同种注入器放宽，其他结果仍严格。
- DE/BC/CCL/AppliedFlux真实服务端21项全通过build/fusion-injector-nbt-verified.log，包含原12项各1t时长/供能/等级/满槽/重载回归和新9项：旧样板1000订单真实AE计划、原生/精确CPU三次真实投料结单准确96000FE、四阶隔离/其他物品严格、真实磁盘持久化/取回、对外原组件推送、真实下单菜单目标、旧带数据最终订单接受不同数据产物且物品保持、递归时间计划混合库存。无DE/Flux及普通/精确/递归计划器21项通过build/fusion-injector-nbt-regression-fixed.log；可选附属用例按原夹具条件跳过。本轮未重开图形客户端，未改用户存档。
- 首轮构造器HEAD ModifyVariable非静态导致加载失败，改静态；夹具BLOCK_ENTITY_DATA遗漏id导致序列化错误，补原生ID。计划器扩展脚本漏两个测试辅助类补齐。first/second/final/verified及regression日志保留。最终CPU等待提取保留原生通知，复跑全过。
- 完整离线build通过build/fusion-injector-nbt-build.log；build/verify-fusion-injector-nbt-package.py及build/fusion-injector-nbt-package.json核验1746正式文件一致，只指定逻辑/mixin配置及9新增类变化，全部贴图/模型/GUI主题/锻炉/Create/通用加速保持，无测试或可选依赖入包。ExactCraftingPlanner$State仅源码行调试信息变化，javap可执行代码完全一致，核对build/fusion-injector-nbt-compare。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 20753dc9288a0046b82846ab5e17ea874a0cd9d3de85a63fa81a506053c74fd1。说明docs/molecular-scissors-draconic-fusion.md同步。更新重进，取消未启动旧计划重新下单即可。

## 时间聚合装置充电与合成各一刻（2026-11-18）

- 用户要求充电及充满后的合成各在1t完成。TimeFusionNative对供应器拥有的任务将原生START准备并入首个充电ticker，一次请求配方剩余全部真实FE，按1 OP=1 FE准确记账；不够整批暂停，实际提取临时少付只记录已提取量并等待补足。保留注入器等级/真实材料/输出组件校验和原生完成分支，下一ticker将计数推进至原生完成门槛，真实消耗并产出；合成动画同步长度1。普通手工聚合保留原速度/时间，不改通用加速/世界时间。
- 独立DE/BC/CCL/AppliedFlux服务端12项全通过build/fusion-one-tick-tests-first.log。普通供应器+飞龙注入器1000000FE、扩展供应器+混沌注入器64000000FE严格真实世界逐刻检查：第一刻全额扣费、进入CRAFTING且无产物；第二刻真实完成/回槽、不重复收费。另验证手工聚合仍原时长、缺能整批暂停恢复、实际部分接受100000FE后的完整原生NBT重载准确补付、断网/满返回槽/真实AE CPU结单及原等级/分页/拆除回归。全部首次通过，未修改用户存档；本轮未重开图形客户端，原管理样板UI/主题资源保持。
- 完整离线build通过build/fusion-one-tick-build.log。build/verify-fusion-one-tick-package.py和build/fusion-one-tick-package.json核验1737正式文件一致，相对按钮版仅TimeFusionNative.class及DraconicTimeFusionMixin.class变化，全部资源/其他类逐字节保持，无测试/可选依赖入包。首次包校验将Gradle自动MANIFEST误计为缺少编译源，确认仅该元数据后修正检查，正式包未改。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 350472f591aa56f1649a495b3521964ec22608f28d9d3f638af0126ceee055cd。条件齐全、无额外加速时两阶段两次真实ticker；AE回网及CPU结单另遵循网络调度/返回空间。说明docs/molecular-scissors-draconic-fusion.md同步。

## 时间聚合装置管理样板按钮位置与双主题（2026-11-18）

- 用户截图要求按钮迁至面板内红箭头位置、改名“管理样板”、适配聚合器亮暗主题。DraconicTimeFusionGuiMixin改用原生GuiToolkit.createFlat3DButton，与原合成按钮同一动态主题色板，52×14置于root右边内缩7、顶端110（合成区右下/背包上方）。原服务器打开包及样板配置逻辑保持。
- 中文指定键改“管理样板”；JEI删除旧面板外按钮的额外排除矩形，现按钮完全位于原生GUI范围，列表正常。未更改任何业务类/贴图/合成供能/锻炉/Create逻辑。
- 独立DE+JEI实际客户端15项通过build/fusion-button-client.log及build/fusion-client/fusion-results.txt：新位置/精确中文键、原生主题按钮真实切换暗→亮→暗、实际命中点击/72槽分页回归。已查看fusion-manage-dark.png与fusion-manage-light.png确认背景、位置和列表无覆盖。客户端使用英文，中文名称以实际中文资源精确断言验收。首轮夹具移除旧跳转时留下不可达语句编译失败已修正，无正式逻辑失败；未修改用户存档。
- 完整离线build通过build/fusion-button-build.log；1737正式条目一致，仅指定GUI mixin、JEI原排除匿名类、中文名称键三项改变，其余逐字节保持，无测试入包。build/fusion-button-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 d4704787b2ec06ec25db4382a06559e1be97b233da0e35b9ec6616889c9b19c2。说明docs/molecular-scissors-draconic-fusion.md同步。

## 分子剪刀与龙之研究时间聚合装置（2026-11-18）

- 用户要求潜行剪刀侵蚀原生聚合装置、嵌入共轭供应器成为时间聚合装置，右侧样板入口，自动投原生注入器并校验等级，网络按1 OP=1 FE供能、缺能暂停。新增可选compat/draconic主机/供应器/菜单/Screen，原TileFusionCraftingCore与原生GUI/配方/动画保留；普通36/扩展72分页、原AE阻挡/锁定/优先级/可见性、六面节点/1 AE闲置功耗与真实样板导入保持。拆除额外返正确供应器、真实样板/返回库存。
- TimeFusionNative仅在真实核心调用时加载DE API，实时RecipeManager唯一原生启动/实际输出组件核验，先完整匹配中心及全部材料再写入，原生拒绝启动原子回退；调用原生布局发现，仅使用达到配方阶级且空闲的真实注入器，保留朝向/遮挡/原生槽容量。原生完成消耗材料/产生实际产物，真实返回槽由AE ticker回网并结CPU，满槽保留原产物，不复制/不丢地。
- 自动任务原生CHARGING阶段读取注入器实际chargeRate（最小1处理零整除），从同网络AppliedFlux FE键真实提取，最终请求截断至配方总能量，精确1:1且不多收原生取整余数。记录paid及各注入器已付charge，外部OP不替代网络付款；不足当前整批请求或离线暂停真实recipe tick，保存材料/进度，恢复后继续，全额充能后的原生CRAFTING阶段不重复收费。完整原生NBT重载保留账本/阶段/供应器配置。不改普通手工聚合、世界时间或通用加速。
- 原生GUI右侧Patterns按钮经原生容器包打开独立AE样板页，服务器核验当前菜单/安装/距离/权限。JEI可选插件仅为新增按钮避让，实际客户端查看原界面无覆盖。Jade注册原核心/方块，显示两阶段中文名/在线，只有实际task显示红字诊断；空闲隐藏。
- DE3.1.4.633+BC3.2.1.309+CCL4.6.1.529+AppliedFlux2.1.5真实服务端9项全通过build/fusion-tests-verified.log，含觉醒核心1000000FE/混沌级反应堆核心64000000FE准确扣费、缺能/恢复、混合注入器阶级/低阶拒绝/占用原子性、满槽/真实CPU结单、完整native NBT重载准确剩余付款/断网恢复、分页/拆除。无DE/Flux独立加载1项通过build/fusion-absent.log。
- 相同DE依赖及JEI/AE2JEI实际客户端11项通过build/fusion-client-verified.log及build/fusion-client/fusion-results.txt：真实剪刀/嵌入交互、原生GUI/客户端嵌入同步、右侧位置/实际命中点击、独立72槽及末槽分页/隐藏页/服务器分页，已查看fusion-native.png及fusion-patterns-extended.png。早期测试模板过小导致原生核心争用注入器，改专用32x16x32模板；测试存储提前收回产品/旧重载能源源/客户端未更新界面树鼠标命中夹具均修正，失败日志保留。仅独立测试世界及已有测试世界副本，未打开写入用户原存档。
- 完整离线build通过build/fusion-build.log，1737正式条目核验一致，仅适配注册/Jade/新增菜单/可选JEI/指定mixin和新增中英语言变化，旧全部纹理/模型/锻炉/Create/加速类逐字节保持，无测试或DE/BC/CCL/Flux库入包。build/verify-fusion-package.py及build/fusion-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 c670e530be9d805c8b75ea4780ed7b932c1b8d85f8952295ab33a56d0377798a。说明docs/molecular-scissors-draconic-fusion.md。不宣称全部第三方配方/CPU适配或全游戏进程重启恢复已验收。

## 锻炉1024倍加速周期掉刻诊断与维护去重（2026-11-18）

- 用户报告开锻炉/样板、拆装重新下单升级并开超越接口1024倍加速，随后动力合成器做粉碎轮期间持续0.5～1秒交互延迟。只读新的世界(2)确认(-24,-59,-25)锻炉由(-17,-60,-30)接口Tier3时间输出。原用户日志无持续keep-up警告；复制世界/配置/脚本和相同服务端模组到build/tick-lag-profile/before，嵌入测试玩家在原位置，独立server复现。未启动/写入用户原存档。
- 根因实际线程快照build/tick-lag-profile/startup-threads.txt：WorkTimeAcceleration额外ticker→FAA serverTick→updateState→UpwardsBlockPattern.find。FAA每80世界刻整祭坛模式搜索、每20刻附近生物采样使用相同世界时间，额外1023次原生调用在周期边界重复执行，空闲也周期卡顿。before JFR与sample-summary保留。不是凭猜测降低倍率或删除空闲收费。
- ForbiddenTimeForgeMixin仅在本模组已付费额外调用中将serverTick两处getGameTime周期表达式返回-1以不命中维护分支，自然刻仍真实20/80刻检查。未修改世界时间，输入/仪式真实tick/原地升级/128至1024总调用/50至400 B扣时/冲突/去重/替换停止均保留。正式仅此Mixin改变，其他业务类和资源保持。
- FAA JS服务端31项通过build/tick-lag-forge-tests.log，新增80刻边界自然先验证，首额外调用移除中心祭坛，1023次额外调用不重复结构检查且精确扣400 B，后续自然80刻识别失效；原四倍率计数/材料产物/自然收集/真实CPU升级链/取消重载全保留。动力合成器及包装结果见本轮build/tick-lag-package.json。
- 同原始存档两份独立副本，服务端相同配置/模组/脚本/玩家位置，140秒测量排除前100刻。before 2242刻平均47.50ms/中位5.51/p95 17.55/最大3555.27ms，每80刻周期约3秒；after 2675刻平均7.56ms/中位5.43/p95 17.85/最大331.99ms（加载初期），之后分段约5～6ms，周期长刻不再出现。after仍有一次进档加载跟不上，未声称加载零停顿或客户端人工交互全流程验收。after/lag-fixed.jfr稳定125秒采样不再以祭坛搜索为主要热点，全部原始记录保留。
- 初次独立server包含Iris/Sodium客户端库导致缺LWJGL，移至副本旁client-only目录后启动；原run/mods不变。未改通用加速或锻炉/动力合成器业务，不新增世界扫描/强载/异步世界操作。说明docs/forge-acceleration-tick-lag.md，包校验build/verify-tick-lag-package.py。
- 动力合成器独立Create真实粉碎轮/自动最高转速/回槽/满槽/CPU结单等10项全部通过build/tick-lag-crafter-tests.log。完整离线build通过build/tick-lag-build.log；1719正式条目与编译资源核验一致，发行差异严格只有ForbiddenTimeForgeMixin.class，全部其他类/资源逐字节保持、无诊断测试入包。build/tick-lag-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 71ec820c67d0be207f6add60272ae8703febfc9efaad7bd3357b507feb43b898。

## 时间锻炉等级提示与逐级升级订单（2026-11-18）

- 用户要求等级不符时显示“目标配方未达到锻炉等级”，一级锻炉安装二三四五级样板后下单五级应逐级原地升级，其他起止等级同理。TimeForgeAccess将tier条件与增强器校验分开，中文提示精确匹配，增强器不足单独显示；空闲Jade隐藏、终端等级名称/JEI、上一轮图标和动画保持。
- ForgeUpgradeChain仅从本嵌入供应器已安装的完整中间样板生成标准AE加工计划，累计真实物品/四物质，固定输入顺序保证重载定义稳定。TimeForgeState逐步执行原生仪式，完成一阶再投下一阶；相同BE/供应器/设置/样板保留，无跳阶或锻炉物品复制。实际发配调用作用域保存原生CPU任务UUID，完成只回报该CPU；原生和超时空CPU已验证，未声称独立第三方CPU适配。
- 保存目标/归属/剩余材料/待执行步骤，loadStatic尚无Level时直接解码标准加工样板，修复AE公共解码器返回null丢失后续步骤。离线暂停后续步骤，取消后当前原生仪式继续、未投材料从返回槽入网，满槽保留，拆除掉落持有材料；返回网络按钮在链处理中拒绝提取。无新世界扫描/强载/时间修改。
- FAA JS/KubeJS/Rhino服务端30项通过build/forge-chain-server.log；原生FAA同30项通过build/forge-chain-native.log；无FAA同30项完成build/forge-chain-absent.log，依赖用例条件跳过，实际可选加载/普通加工/键序列化执行。新增真实AE规划器1→5/2→4及超时空CPU3→5，观察每个原生等级、准确累计费用/结单、缺中间不扣料、完整原生BE NBT材料和步骤读取、真实断电重连/CPU取消材料守恒。未进行整个游戏进程重启恢复任务实测。
- FAA JS+PackagedFAA+EAE+EAEP+JEI+AE2JEI+Jade实际客户端69项通过build/forge-chain-client.log及build/time-forge-client/time-forge-results.txt，新增精确中文资源检查，原JEI真实悬停/打开配方、升级/界面/五阶空闲Jade回归。已查看time-forge-jade-tier-5.png。全部独立世界，未修改用户存档。
- 首轮规划夹具使用空MachineSource，修正真实来源；保存夹具误按NBT列表顺序比较材料，改逐项计数后暴露无Level步骤解码并修复；断网后测试存储挂载随旧网消失，重连重新挂载测试存储后通过，未改正式网络规则。对应first/second/nbt/material-order/null-level/disconnected-storage等失败诊断日志保留。
- 完整离线build通过build/forge-chain-build.log；1719正式条目逐字节核验，仅指定锻炉逻辑/发配归属与两条语言键改变，全部其他资源保持，无测试或可选库入包，build/verify-forge-chain-package.py及build/forge-chain-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 c7ebdbb3975c7df92624af55fb15b65972a306758359de6d6c8e93f0920f6612。说明docs/time-forge-upgrade-chain.md及主锻炉文档链接同步。

## 时间锻炉空闲Jade、终端等级/JEI、巨构顿挫与样板图标（2026-11-18）

- 用户四项截图反馈已处理。TimeForgeState移除空闲遍历所有样板诊断；workIssue仅最近真实发配失败且同网络原生CPU仍有本供应器样板的待执行工作时返回，取消/完成/离线立即隐藏，旧NBT不产生空闲红字。真实阶级/增强器/基座/物质校验未放宽。
- ForgeUpgradeKey显示对应2～5阶时间锻炉名称，保留单例键及原地升级回执逻辑。JEI全局悬停将该键映射真实对应原生锻炉物品，实际终端可打开原生升级页；不额外制造方块。入口重绘原创透明16×16折角卡片/沙漏刻纹，docs/generate-time-forge-tab.py无外部图片依赖，原页签框/位置和样板配置不变。
- TimeCubeAnimationRenderer上下环按六面方向缓存GPU网格，资源重载释放，逐帧仅矩阵/原方向光照；专用time_array_rings图集材质避免实体重复暗化，SpatialShaderCompatMixin沿用影子阶段检查（本轮未装光影验证）。完整巨构边界裁剪避免控制器区段不可见导致整座隐藏。TimeArrayVisualClock单调视觉时钟缓慢校时不倒退，暂停与重新成型保持。曲面共用三角计算提前，72秒变形/96秒反向结构环及30Hz缓存保持。性能中位1.38→0.70ms、p95约1.82→0.98ms，仅CPU曲面采样实测，不承诺整包帧率。
- FAA JS/KubeJS/Rhino服务端25项通过build/forge-polish-server.log，包含空闲坏样板不报错/真实CPU受阻报告/取消立即隐藏及原24项。FAA JS+PackagedFAA+EAE+EAEP+JEI+AE2JEI+Jade实际客户端68项通过build/forge-polish-client-forge.log与build/time-forge-client/time-forge-results.txt，真实终端JEI悬停/打开升级页、五阶空闲Jade、原编码/升级/回收/界面回归。巨构实际客户端通过build/forge-polish-animation-client.log与同目录cube-animation-result.txt，343格成型/破坏恢复/2016环格隐藏/真实方块保持，已看base、升级JEI、五阶Jade及polyhedron截图。
- 首轮新夹具与已有25编号重叠导致节点被替换，改31；客户端类型转换及悬停帧遗漏修正。旧巨构夹具遗漏刷新容量且欧拉断言过期，改现行规则、未改正式容量逻辑。首轮GPU环实体材质重复暗化，查看截图后专用材质修正再验，失败/中间日志保留。全部独立世界，未修改用户存档。
- 完整离线build通过build/forge-polish-build.log；1717正式文件逐字节核验，除指定图标及新增两shader外所有旧资源保持、无测试入包，build/verify-forge-polish-package.py及build/forge-polish-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 d41805604de4a0c33f4b4523fbe1ba7f289bdec0ab4e2118782166a456d4a977。说明docs/forge-display-and-array-animation.md及锻炉文档同步。

## 时间输出通用原生ticker加速（2026-11-18）

- 用户明确要求参考加速火把/时间洪流怀表，写入通用加速。WorkTimeAcceleration删除加速前必须有工作报告/Observer快照及每次额外调用后必须确认进度的门槛；额外执行直接调用真实ticker，不做进度采样。保留原本128/256/512/1024总调用数、50/100/200/400 B每目标世界刻费用、各接口倍率/配置门槛、最高档不降档、在线/冲突、同目标单次付款和原AE CPU/分子装配等明确排除。片状/向量与实际AE网格ticker共用，无新增世界扫描/强载/世界时间修改。
- 收费按原生额外执行，不按能否识别工作：开始任意一次额外调用收整档，空闲/缺料/堵塞也执行并扣时；零额外调用退费。目标替换/移除和供应源离线停止后续执行。clock.last在真实付款后才记录，缺时/无来源不占已付批次。自然刻保留准确观察和优先工作报告，付费额外执行不采样、主动报告也不产时；通用收集与准确基础预算保持。无ticker普通方块、随机刻作物、实体不新增加速；依赖世界/现实时间硬限速的特殊机器不承诺同倍率，无凭空配方/资源。
- 新检查覆盖无观察器四倍率/精确扣费/嵌套调用/同刻去重、加速主动报告不产时、未知机器仅收集不猜测，真实原版漏斗世界ticker两刻搬运≥16且守恒64物品、目标替换停止，实际片状未知目标128次并拆除即停。旧空闲免费/无进度退费预期按新规则更新；创造时间测试由同刻手动二次调用改真实后续世界ticker，验证余额固定。锻炉保留全部真实配方/升级测试，仅移除旧“先空闲不扣费再同刻加速”假设。
- 五组服务端142项全部通过：基础73 build/universal-acceleration-tests.log，片状19 build/universal-acceleration-part.log，真实MEK/水晶科技/ExtendedAE及通用收集21 build/universal-acceleration-compat.log，FAA JS锻炉24 build/universal-acceleration-forge.log，Ars/Occultism仪式5 build/universal-acceleration-magic.log。首轮clock标记发生在付款前导致同刻资金/来源到位无法加速，移至真实付款后解决；创造源本就已付空闲批次，夹具改后续真实world ticker。两次失败日志first/second保留。神秘学旧夹具先连接空气80刻后才摆祭坛，被既有removeMissingTargets正确清除；诊断确认online但无subscription，改为放祭坛后重新建立真实连接，未改正式连线清理规则，magic-first/diagnostic日志保留。
- 完整离线build通过build/universal-acceleration-build.log，1713正式文件核验一致，较上版只有WorkTimeAcceleration.class字节变化，全部贴图/模型/其他资源保持、无测试入包，build/verify-universal-acceleration-package.py及build/universal-acceleration-package.json。本轮无界面资源变更，未重启图形客户端，独立服务端世界验证、未修改用户存档。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 2547e76090bcae5cd56baaf9552e23b43f52076f74db46b1e2135e854d2dcc65。说明docs/time-output-acceleration.md及收集/向量/锻炉文档同步。

## 时间锻炉入口透明图标与原生仪式时间加速（2026-11-18）

- 用户反馈图标材质崩坏及锻炉不支持加速。原AE图集图标自带不透明槽位底色/顶边，改为保留同一原版灰蓝轮廓像素、去背景及边缘的透明16×16本模组图，Screen入口引用该图；docs/generate-time-forge-tab.py从本机AE依赖重现。原生页签框/位置/内部样板设置保持，已查看实际time-forge-base.png无方形底色/顶部杂线。
- WorkProgressObservers新增FAA可选类名观察器，读取真实ritualManager.activeRitualData及counter变化，保留活动对象以捕获完成前最后递增。原生/时间渗透/嵌入供应器锻炉共用既有真实ticker时间加速，128/256/512/1024倍与50/100/200/400 B每世界刻扣时保持；空闲不扣、少时原速、同刻去重、材料物质/升级/产物原生执行。支持片状贴取及向量输出时间，不跳改计数或世界时间。自然工作收集每次真实递增500mB，额外加速不产时，无FAA不加载可选类。
- FAA JS+KubeJS+Rhino服务端24项全部通过build/time-forge-speed-verified.log；无JS原生FAA同24项通过build/time-forge-speed-native.log。新增四倍率精确counter/扣费/闲置/去重、缺时、真实world ticker五刻内升级保留配置、自然501递增精确250500mB、实际片状贴锻炉完成仅一份产物，原20项回归保持。首轮片状测试替换供能导致离线，补真实侧面供能后通过，失败build/time-forge-speed-part-first.log保留，正式供能规则未改。
- FAA JS及此前相同附属实际客户端57项通过build/time-forge-speed-client.log及build/time-forge-client/time-forge-results.txt，真实图标/JEI编码/投料/升级/样板/Jade回归；加速依据实际服务端进度与世界ticker，未声称客户端加速外观验收。均独立测试世界，未修改用户存档。
- 完整离线build通过build/time-forge-speed-build.log；1713正式文件一致，仅观察器相关类/Screen匿名按钮/指定图标变化，其余旧资源逐字节保持、无测试或可选库入包，build/verify-time-forge-speed-package.py及build/time-forge-speed-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 f68aaa2c0fcd1b205e96a93e58b80e9c6ff145f377a8df1b1579d528a9284199。说明docs/molecular-scissors-forbidden-forge.md。

## 时间锻炉整个祭坛识别基座与原版入口图标（2026-11-18）

- 用户要求基座在祭坛上即可识别，截图紧邻锻炉八格；覆盖旧固定八偏移规则。TimeForgeAccess.pedestals改为原生9×9底座轮廓内、与锻炉同高度的任意基座，排除原生轮廓空白角/边界外/其他高度，只查已加载区块不强载。自动投料、缺失与占用保护、返回网络统一共用，保留单基座单仪式材料及前轮FAA JS/静默事务。
- 入口按最右参考图直接引用AE2原版BACKGROUND_STORAGE_CELL（states.png的240,0区域），灰蓝轮廓图。页签边框/按钮位置/样板内部UI及设置保持；历史生成器与旧纹理保留但不再引用，无新增第三方资源复制。
- FAA JS+KubeJS+Rhino真实服务端20项全部通过build/time-forge-altar-tests.log：新增边缘任意位置真实合成/原生完成清理/回槽，全祭坛回收与角/外/高度隔离，紧凑布局缺失/占用不扣料；超时空CPU真实升级订单改紧邻八基座，原17项合成/音效/升级/回收回归保留。相同此前附属实际客户端57项通过build/time-forge-altar-client.log及build/time-forge-client/time-forge-results.txt，紧邻8基座材料真实同步、JEI编码、原地升级/样板保留/UI/Jade均通过。已查看本轮time-forge-base.png及time-forge-upgrade-delivered.png，参考图标及紧凑材料/仪式可见，未修改用户存档。
- 完整离线build通过build/time-forge-altar-build.log；1711正式文件一致，仅Access/其Plan和Screen匿名按钮类变化，所有旧资源逐字节不变、无测试入包，build/verify-time-forge-altar-package.py及build/time-forge-altar-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 008e6637da2ba4c85fa8d528600119e85b0f435320c7925aec893830e3a9e4f5。说明docs/molecular-scissors-forbidden-forge.md。

## 时间锻炉FAA JS投料与重复音效修复（2026-11-18）

- 用户视频11111.mp4中升级下单基座空白及声音抽搐。只读新的世界(2)锻炉(-24,-59,-25)确认升级样板准确，原存档未修改，审计build/user-video-11111/forge-save.json。FAA JS2101.1.3替换原生仪式来源为RecipeManager，旧适配用动态注册表另一份对象，身份核验失败导致反复投料回退。独立FAA JS+KubeJS+Rhino旧实现六项真实合成回归失败build/time-forge-dispatch-before.log。
- TimeForgeAccess.rituals有FAA JS时查询实时forbidden_arcanus:ritual配方类型，与原生管理器一致，编码/预览/匹配共用；无JS保持原注册表，不回退被脚本移除配方、不强行指定有效仪式。自动基座投料通过可选TimeForgePedestal接口/伪mixin静默暂存并更新对应锻炉原生缓存，原生启动成功再提交基座同步；失败静默回退全部材料/物质，不触发玩家交互效果/游戏事件/音效，手动操作及原生仪式保持。
- FAA JS真实服务端17项通过build/time-forge-dispatch-verified.log，含普通仪式、四档实际升级、原版/超时空CPU真实订单、20次拒绝零音效/全量回退/后续启动、手动交互声音保留及原回收/缺基座/掉落/配置回归；无JS同17项通过build/time-forge-dispatch-native.log，无FAA同17项完成build/time-forge-dispatch-absent.log（FAA依赖项条件跳过）。新增声音测试初次ID错误，改为原生block.pedestal.interact后通过，失败日志build/time-forge-dispatch-fixed.log保留。
- FAA JS+PackagedFAA+EAE+EAEP+JEI+AE2JEI+Jade实际客户端57项通过build/time-forge-dispatch-client.log及build/time-forge-client/time-forge-results.txt，真实JEI编码/普通4基座与升级8基座同步/原地完成/样板保留及原UI/Jade保持。已查看time-forge-upgrade-delivered.png，材料与仪式可见；声音依据真实服务端声音事件计数，非人工听音。所有测试独立世界，不声称整包所有附属验收。
- 完整离线build通过build/time-forge-dispatch-build.log；1711正式文件一致、所有既有资源逐字节不变、无测试或可选库入包，build/verify-time-forge-dispatch-package.py及build/time-forge-dispatch-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 471b89cde1de114f9dc78e8d1361757ff188bbc95b445a1400d6a9704d1e91ec。说明docs/molecular-scissors-forbidden-forge.md。

## 时间锻炉编码预览、原地升级与等级名称（2026-11-18）

- 用户确认升级原地升阶保留配置，修复入口图标/升级配方/编码前四物质显示/Jade五阶名称。入口改透明暗灰叠层线纹，生成器docs/generate-time-forge-tab.py；原面板/设置保持。PatternEncodingTermMenu等待JEI整份槽位稳定两刻后补入真实非零物质，编码前可见；最终编码再核验。零用量不添加。
- 四档原生UpgradeTierResult匹配，移除JEI展示低阶锻炉输入，输出ForgeUpgradeKey升级操作（名称升至N阶时间锻炉），原生真实仪式完成后同BE升阶，保留共轭/扩展供应器/样板/配置，无额外方块产物。目标NBT持久化，离线完成保留至在线；只向一个等待同操作的CPU确认，原生锁定回调保持。操作回执不存磁盘。旧终端一次开启升级类型，后续主动隐藏可保存。Jade按实际原生等级1～5命名。
- 真实服务端14项全部通过build/time-forge-upgrade-tests-verify.log：四档真实仪式/72末槽/无锻炉复制/实际CPU结单/错误阶级拒绝/操作NBT及稳定主键，加原12项。FAA+PackagedFAA+EAE+EAEP+JEI+AE2JEI+Jade实际客户端52项通过build/time-forge-upgrade-client-final.log及build/time-forge-client/time-forge-results.txt；已查看预览准确6000血/10灵魂/500耀金且无低阶锻炉，编码结果/入口/一阶五阶Jade截图，五阶瞄准同步均正确。
- 初版新建主键实例造成AE引用匹配失败，改固定id实例；测试库存零计数需removeZeros。JEI夹具最初同帧断言未等待数据包，修正后显示准确；旧测试残留任务、运行中重编译导致类加载、一次原生窗口文件系统异常及一次Jade视角超时日志保留。最终全过，未修改用户存档，不宣称所有附属CPU/独立终端适配。
- 完整离线build通过build/time-forge-upgrade-build.log；1709正式文件一致，无测试/可选库入包，除入口图标外旧纹理/模型逐字节保持；build/verify-time-forge-upgrade-package.py及build/time-forge-upgrade-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 57559091220eb9fd6341c0bf8ab9287835bf1bd134e42a2a28f4b9161f0123f0。说明docs/molecular-scissors-forbidden-forge.md。

## 时间锻炉融合样板图标与返回网络（2026-11-18）

- 用户要求样板图融入背景，将返回锻炉改成返回网络，回收祭坛基座/中心/四物质，遗物排除。入口换原创透明16×16灰暗嵌入纹样time_forge_pattern_tab.png，取FAA原边框灰系；原面板材质、按钮位置/衔接和原设置不变。原返回按钮改真实AE客户端action，回收后留在当前界面并同步简短状态，英文文本已收短无越界。
- TimeForgeAccess.returnToNetwork仅服务端/已嵌入/在线且原仪式不活动时执行。只查8个已加载指定基座和中心槽4，原生注册增强器/遗物按EnhancerHelper排除、4遗物槽完全不访问。血/灵魂/经验/耀金真实缓冲逐项移动至原PatternProviderReturnInventory，由原AE ticker入网。每项只减实际接收数量，满返回槽余量原位保存，满磁盘余量返回槽保留；再次点击可续传，不取消仪式或退回已消耗物质，不持续自动抽取。未改TimeForgeState或原发配/仪式逻辑。
- 12项服务端通过build/time-forge-reclaim-tests-fixed.log，新增真实4K物品盘接收普通中心/基座和四物质、原遗物槽/基座遗物保留、重复点击、部分满槽/NBT/断电、活动仪式保护，加原9项。首轮测试直接destroy节点模拟离线导致夹具后续tick重复初始化报错，改真实移除能源；旧世界掉落残留影响原掉落断言，独立新世界复测全过。失败日志reclaim-tests/clean保留，正式生命周期未改。
- FAA+PackagedFAA+EAE+EAEP+JEI+AE2JEI实际客户端41项通过build/time-forge-reclaim-client-final.log及build/time-forge-client/time-forge-results.txt，真实点击回收两钻石与四物质11/12/13/14/原槽清空，保留原阻挡设置/分页/仪式/JEI。已查看base及return-network最终截图，图标融背景、提示不越界、五返回栈清楚。未修改用户存档，仅独立测试世界。
- 完整离线build通过build/time-forge-reclaim-build.log；1706正式文件一致，所有旧纹理模型保持、TimeForgeState字节不变，无测试或可选库入包；build/verify-time-forge-reclaim-package.py及build/time-forge-reclaim-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 e43f4dd7bdb8191716a444588d9e0c7ef9db0f70978c71e056b4e95d6a111ae6。说明docs/molecular-scissors-forbidden-forge.md。

## 时间锻炉独立样板按钮与原生供应器界面（2026-11-18）

- 用户要求截图左侧新增独立按钮与上方衔接，点击进入样板界面，贴图/阻挡模式等保持。移除常驻手绘侧面板及原生锻炉附加81槽；原HephaestusForgeMenu仍45原槽，仅同步嵌入等级。新按钮位于left−26/top+67，复用FAA原增强器页签材质并覆盖底边接缝，样板图标；仅嵌入后显示，原生按钮包验证安装/菜单有效性再打开。
- 新TimeForgePatternMenu/Screen继承AE原PatternProviderMenu/Screen，采用现有conjugate_pattern_provider.png原贴图及样板槽背景，保留阻挡模式/合成锁定/优先级/终端可见性、36/72槽与九格返回。扩展版两页，服务端拒绝隐藏页操作；可点击返回原生锻炉，配置真实同步持久化。未加被禁用的共轭桥接/普通发配模式，合成业务类字节不变。原生锻炉JEI避让恢复227×166，独立AE界面自行避让。
- 9项真实服务端回归全通过build/time-forge-button-tests.log，含五阶交互/新菜单切换/真实样板Shift存取/阻挡配置保留和原合成回归；首次夹具把AE槽0误作背包9，改真实槽9后通过，失败日志build/time-forge-button-tests-first.log保留。FAA+PackagedFAA+EAE+EAEP+JEI+AE2JEI实际客户端34项通过build/time-forge-button-client-final.log及build/time-forge-client/time-forge-results.txt；真实点击样板与返回按钮/原生阻挡设置包/36和72分页/原仪式/JEI编码均通过。已查看base与patterns及extended-patterns截图确认接缝、贴图和控件。只用独立世界，未修改用户存档。
- 完整离线build通过build/time-forge-button-build.log；1705正式文件一致，全部旧贴图/模型及TimeForgeState/Access字节保持、无测试类或可选库入包，build/verify-time-forge-button-package.py及build/time-forge-button-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 56aa7b08d1c97f9d1c98df66ba1fc315be548af26acc424d1bcb9c4c7cdb301a。说明docs/molecular-scissors-forbidden-forge.md。

## 分子剪刀与禁忌奥秘时间锻炉（2026-11-18）

- 用户确认使用现有加工样板按原生仪式物品、产物和四物质匹配，耀金柱指原生被动供给小多方块。可选TimeForgeHost/State/Access及Pseudo mixin保留FAA原生1～5阶方块实体、POI、仪式/增强器/动画/升级。潜行剪刀只改点击锻炉为融入时间状态，持普通/扩展共轭供应器嵌入变时间锻炉，占一个AE频道/空闲1 AE/t，六面接网，不使用共轭桥接/普通相邻发配。原生正确工具掉落不变，拆除额外返还正确供应器/真实样板/返回库存。
- 原生HephaestusForgeMenu/Screen同时附加银灰样板与九格返回区，36/72槽两页、原锻炉区域不替换；服务端/客户端固定同槽位并验证隐藏页点击、Shift真实库存变动。JEI对完整416×166区域避让。Jade显示两阶段名称、在线及基座缺失等状态。五阶原生升级保留同一实体及改造/样板/任务，未新增替换方块或贴图。
- PatternEncodingTermMenu加工编码出口按原生动态仪式注册表唯一匹配物品和产物，补入原需血/灵魂/经验/耀金数量、零量不加、已有准确量不重复；真实JEI转入编码通过。自动投料仅八个已加载原祭坛位置，每基座一材料，原中心槽主材料；先验阶级/增强器/结构/占用/物质/数量，缺基座显示基座缺失且不扣料，启动失败回滚。可缺省某物质由原生缓冲供给，耀金柱POI路径保持；普通JEI完整样板仍需网络实际提供已编码量。当前单次原生仪式/单物品产物；原生升级仪式手动保留，不宣称倍增编码/独立第三方终端覆写支持。
- 原生500刻仪式完成后真实产物进嵌入供应器返回槽，由原生AE回网才结单；满槽保留原中心产物/任务并重试，手工仪式不改。服务器磁盘NBT保留活动仪式；实际客户端发现原生完整更新包会对客户端半载入库存重验仪式并断线，改造锻炉仅更新包移除服务器专用active_ritual，保留原生显式渲染字段。最终实际客户端任务及界面切换通过。
- 最终9项服务端GameTest全通过build/time-forge-final-tests.log，含真实AE CPU订单/准确物质/实际基座/满槽恢复/NBT/五阶交互/升级/样板Shift/正确工具掉落/耀金柱。无FAA加载及普通样板回归通过build/time-forge-absent-tests.log，7项FAA依赖用例条件跳过。FAA+PackagedFAA+EAE+EAEP+JEI+AE2JEI实际客户端23项通过build/time-forge-client.log及build/time-forge-client/time-forge-results.txt，真实JEI→加工样板→准确物质用量；已查看base、extended和jei-pattern截图。先前KeyCounter身份比较、无激活柱、残留物/基座材料、采掘工具及测试类型转换问题已修正，失败日志保留。独立世界，未修改用户存档。
- 完整离线build通过build/time-forge-build.log，1702正式条目逐字节核验、旧全部纹理模型不变、无测试类/FAA库入包，build/verify-time-forge-package.py及build/time-forge-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 ec2459158b7bc5a3d170027ae49f7907c6473eec2bf9c4a93cfcfe11957fbfb7。详情docs/molecular-scissors-forbidden-forge.md。

## 旧终端隐藏四物质与EAEP磁盘现场核验（2026-11-17）

- 用户实测仅碎片可见，指定EAEP吞噬万籁的寂静。只读新的世界(2)发现(17,-60,3)磁盘UUID[1196517648,-596686420,-1790951626,1924323215]四物质各37050、碎片2470已真实保存，终端enabledKeyTypes旧列表缺ae2ts:forbidden_essence，属于显示过滤而非未入网。审计build/forbidden-eaep-player-audit.json及inspect-forbidden-eaep-save.py，未改用户存档。未给EAEP磁盘添加无依据的存取拦截。
- ForbiddenEssenceTerminalMigrationMixin仅针对AbstractTerminalPart读取旧NBT后启用新增物质显示，写入Ae2tsEssenceTypeKnown一次标记，原版及本模组派生终端共用。其他类型/搜索/分区保留，标记后玩家主动隐藏物质可正常保存；旧无标记的主动隐藏与缺项无法区分，第一次统一开启一次。存储/生产/贴图和上轮悬停精简保持。
- 同款EAEP1.6.4+EAE2.2.29/Glodium/FAA独立服务端三档实际磁盘生产与原回归25项通过build/forbidden-eaep-before.log；新旧终端两用例修复前失败build/forbidden-terminal-before.log；修复后27项全通过build/forbidden-terminal-fixed.log。FAA+Packaged+EAEP+JEI实际客户端77项通过build/forbidden-terminal-client.log及build/forbidden-essence-client/forbidden-essence-result.txt，真实旧类型NBT恢复、保留关闭流体、三档同款EAEP磁盘接收/终端数量均准确；已查看forbidden-spawner-terminal.png四物质2000和碎片100显示。独立世界测试，无原存档写入。
- 完整离线build通过build/forbidden-terminal-build.log；1686正式文件一致，仅新增迁移类及mixin配置，全部旧业务类/贴图逐字节不变、无测试类，build/verify-forbidden-terminal-package.py及build/forbidden-terminal-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 379f878c6730d37360d816443b7ee4559f5adc76cf8dc01d998ef3dd03cd87c7。说明docs/forbidden-essence-old-terminal.md。更新后重进世界自动迁移，无需拆接口/磁盘或重新产出。

## 时间与四物质悬停中间说明删除（2026-11-17）

- 用户截图要求移除时间及四种抽象物质的中间说明。TimeJeiPlugin.Renderer与ForbiddenEssenceJeiPlugin.Renderer.getTooltip仅返回名称，删除显示的AE2 Time Tech和禁忌与奥秘×AE2时间科技说明；JEI自动附加的底部模组标识保持，所有资源/生产/存储/收藏逻辑不变。
- 完整离线build通过build/substance-tooltip-build.log；build/verify-substance-tooltip-package.py及build/substance-tooltip-package.json确认1685正式文件一致，仅上述两个Renderer类改变，其余发行条目逐字节一致且无测试类。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 12a297e7e70cfc027b8364d13057310cbf1c2db8af57957da391bd9a82fa743e。本轮未启动客户端或修改用户存档。

## 片状三接口刷怪笼禁忌与奥秘产物（2026-11-17）

- 用户要求装FAA时片状时间/追赶/超越接口贴刷怪笼，按原每10刻300/3000/10000 B分别返回血/灵魂/经验/耀金各10/150/2000及原生刷怪笼碎片1/10/100。新增可选ForbiddenSpawnerProducts读取真实模组存在及forbidden_arcanus:spawner_scrap；无FAA不改变原行为。原生物材料保持，同批只扣一次费用；空掉落蝙蝠也产额外物质。仅原SpawnerBlockEntity及子类、片状接口，母岩/聚合器不加产物。
- 混合GenericStack批次共同模拟9格返回库存，全部可容纳才扣时/写入，避免不同数量分别预留抢同一空槽。网络拒收保留实际余量、支持NBT及拆卸打包，普通物品盘接收。成功仍冻结同一刷怪笼10刻、原去重/离线/替换检查保持。超越无穷原材料保留原门槛/补量，FAA额外物质始终有限按10000 B付费且满足原门槛，不补Long.MAX_VALUE。
- FAA2.6.1+Valhelsia1.1.4服务端22项通过build/forbidden-spawner-fixed-tests.log，含新7项和原15项；三档少1拒绝/准确扣费与产物、原骨头保留、停刷、返回NBT/拆卸、真实分区物品盘、整批空间不足、满盘部分接受余量、离线/空掉落/母岩隔离、无穷有限产物。无FAA同22项完成build/forbidden-spawner-absent.log，6项FAA依赖用例条件跳过，原15项与可选加载实际执行。初次测试Item类名遮蔽包编译错误已修正。
- FAA+Packaged+JEI实际客户端72项通过build/forbidden-spawner-client.log及build/forbidden-essence-client/forbidden-essence-result.txt，包括原48项及新增三档真实在线/准确扣时/终端四物质和碎片。已查看forbidden-spawner-terminal.png，四物质2000和碎片100清晰可见。首轮测试通用来源注入时间被既有权限拒绝，改接口来源后通过；失败结果保留build/forbidden-spawner-client-first-result.txt，正式权限规则未改。独立测试世界，未改用户存档，不声称独立第三方刷怪机适配。
- 完整离线build通过build/forbidden-spawner-build.log；1685正式文件逐字节一致、全部既有贴图资源不变且无测试类，build/verify-forbidden-spawner-package.py及build/forbidden-spawner-package.json。两旧业务类加新产物类；附带重新编译的Lease/枚举switch类仅调试信息变化，javap代码逐字一致。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 9b4475286c1787438b5f632f9ac18e01927b2a4f528769697837cbcf1cfcfb23。说明docs/attached-interface-production.md及docs/designs/forbidden-essence/README.md同步。

## 四种禁忌与奥秘抽象物质允许物品磁盘存储（2026-11-17）

- 用户要求四物质正常存入物品磁盘，覆盖此前仅罐/熔炉存储限制。ForbiddenEssenceItemCellMixin仅拓展BasicCellInventory.insert里的类型检查：物品盘接受EssenceKey，保留独立类型及全部原生容量/63种/分区/升级/存取/NBT逻辑，不改变全局AEKeyType.items定义。1单位按1物品容量，每字节8单位，每类占1种且原生类型开销；时间仍拒收，流体盘不扩展。ForbiddenEssenceCellConfigMixin在CellConfig两个指定类型入口为物品盘允许四物质标记。
- 包含Packaged FAA实际8项服务端通过build/forbidden-essence-item-cell-fixed-tests.log：新增五档原版1K至256K混存/完整ItemStack NBT/模拟实际提取、满盘/63类型/白名单/反相/等量分配、真实超时空IO端口四罐→磁盘→四罐守恒、真实驱动器保存/取盘/重插，加原罐/熔炉回归。首次测试net变量遮蔽Java包编译失败已修正，更名后通过。未安装FAA同8项完成build/forbidden-essence-item-cell-absent.log，4个FAA依赖项条件跳过，磁盘/驱动器/序列化实际执行。不宣称所有独立实现存储逻辑的第三方盘适配。
- FAA+Packaged+JEI实际客户端48项通过build/forbidden-essence-item-cell-client.log及build/forbidden-essence-client/forbidden-essence-result.txt。断言确认纯物品盘来源四物质700/701/702/703与9钻石正确同步，同菜单取盘全空、NBT恢复重插准确。已查看forbidden-essence-item-cell-terminal.png，但悬停提示遮住库存行，不作数量外观验收；状态依据实际客户端数据包仓库检查。保留新灵魂/耀金图与JEI收藏，未改用户存档。
- 完整离线build通过build/forbidden-essence-item-cell-build.log；1684正式文件逐字节一致，发行变化仅mixin配置及两个新类，旧正式类/资源完全一致、无测试类，build/verify-forbidden-essence-item-cell-package.py及build/forbidden-essence-item-cell-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 7dd74754abccb8bc2aadc9aef5098b840e2a0e5e876c688d78309d4ee1d316d3。说明docs/designs/forbidden-essence/README.md已同步。

## 灵魂与耀金贴图按禁忌与奥秘重构（2026-11-17）

- 用户要求两者均参考禁忌与奥秘。读取本机FAA2.6.1真实gui/sprites/icon/{souls,aureal}.png、item/soul.png、item/aureal_bottle.png：灵魂改灰白/淡紫幽灵、灰绿面孔，耀金改青白亮心/浅蓝过渡/蓝紫暗边光团。均手绘静态透明16×16，未将原模组参考文件加入发行包。血/经验图及资源功能保持。
- 可重现docs/designs/forbidden-essence/generate.py及说明同步，已查看preview.png。完整离线build通过build/forbidden-essence-texture-build.log，build/forbidden-essence-texture-package.json确认1682正式文件一致、发行包仅两张指定贴图变化，其余逐字节相同。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本次未启动客户端或修改用户存档。

## 禁忌与奥秘四种抽象物质与 JEI 收藏（2026-11-17）

- 用户要求参考 Packaged FAA，为时间科技加入血、灵魂、经验、耀金四种抽象物质，可由存储总线读取、JEI 收藏，自拟贴图。新增独立 AEKeyType ae2ts:forbidden_essence 及四个单例键，原生单位 1，不注册普通物品/流体/配方；保留未安装 FAA 时加载和已存键序列化。JEI 仅安装 FAA 时显示四条，支持终端悬停收藏及 AE2 JEI Integration 标记转换。
- 可选反射 API 一次解析，原生 Essence Utrem Jar/Hephaestus Forge 通过 ExternalStorageStrategy 接入真实缓冲，遵守罐类型及熔炉分别容量，模拟不扣料、实际原生存取/保存同步。只访问总线实际相邻已加载目标，不扫描/强载；拆除旧实体后适配失效，原生总线刷新清除。共存 Packaged FAA 时仅在这些原生容器总线去除同余额虚拟流体视图，其他容器流体与实际物品适配保持。
- 原创静态16×16红血滴/青魂/绿经验/金耀金，docs/designs/forbidden-essence/generate.py 可重现，preview.png 已查看；显式图集来源，AE GUI/世界面和 JEI 共用。未更改旧纹理/模型/数据。
- 原生 FAA2.6.1/Valhelsia1.1.4 服务端4项通过 build/forbidden-essence-native-tests.log；加 Packaged FAA1.0.3+build.22/PackagedAuto4.0.8.21/Kotlin5.12.0 共存同4项通过 build/forbidden-essence-packaged-tests.log。覆盖四罐真实缓冲模拟/实际存取/限制/NBT、真实总线数量/原生变更/拆除、原生一阶熔炉四余额/存取/总线。熔炉测试面原生无物品能力，不声称普通物品读取实测；先前夹具错误超容量及假定物品能力失败记录保留。无FAA独立加载/键序列化通过 build/forbidden-essence-absent-tests.log，3个依赖FAA项条件跳过。
- FAA+Packaged+JEI19.70+AE2JEI1.2.1实际客户端检查通过 build/forbidden-essence-client-final.log；真正关闭重开后四收藏均恢复，34项通过 build/forbidden-essence-client-reload.log 及 build/forbidden-essence-client/forbidden-essence-result.txt。已查看 forbidden-essence-terminal.png，终端真实数量和左侧收藏四图正常。含原生变化/拆罐清除/无重复虚拟流体、标记转换。早期测试缺悬停渲染、重复罐残量失败已修正夹具并保留日志。未修改用户存档，不宣称所有FAA附属/整合包版本验收。
- 完整离线 build 通过 build/forbidden-essence-build.log；1682正式文件逐字节一致、仅4旧文件变化及16新增、旧纹理模型数据不变、无测试类，build/verify-forbidden-essence-package.py 与 build/forbidden-essence-package.json。成品 build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 120e588ede094e31b8aa861b63fbb7f8aec81191305987fbc34a5119d976788d。说明 docs/designs/forbidden-essence/README.md。

## 时间合成器自动回槽与任务期间最高转速驱动（2026-11-17）

- 用户追加产物自动返回供应器返回槽、无外部应力也由嵌入供应器驱动至任务结束、默认Create最高转速。覆盖旧必须外接动力/出口回收限制。TimeCrafterTask持久化批次UUID、供应器与实际参与格位；原子投料后仅本批原生合成器getSpeed使用Create实际maxRotationSpeed（默认256 RPM），不写原生speed、不改变外部轴/应力网络；任务结束解除，使用当时原生速度。客户端同步任务数据以显示实际转动。
- 原生tryInsert完成阶段拦截真实groupedItems，将实际产物/容器逐项转入本批供应器原生返回槽，AE原生ticker回网。只移除实际接收数量，满槽保留INSERTING并每刻重试；全部回收后调用原生整组清理并解除驱动。普通手工合成器不受影响，无替代产物/外部地面回收。
- 十项真实Create服务端GameTest通过build/time-crafter-auto-tests.log，含零外部动力21/25格粉碎轮、精确回槽/无地面掉落、AE CPU正式下单自动结单、满槽保留腾空续传、参与格原生NBT重载、最高转速/结束恢复、普通机器无影响与原有回归。测试夹具无真实轴源setSpeed(32)被Create原生校验清理，断言改为恢复当前原生速度，不强求不存在动力源的32值。两项无Create回归通过build/time-crafter-auto-no-create.log。
- Create+Jade实际客户端13项通过build/time-crafter-auto-client.log及build/time-crafter-client/time-crafter-results.txt，包含真实无轴任务最高RPM同步、完成停转、两产物回槽及既有36/72槽界面。已查看time-crafter-auto-drive.png确认原生材料合并画面；不宣称所有光影/附属模组或移动结构实测。
- 完整离线build通过build/time-crafter-auto-build.log；1666正式文件逐字节一致、全部资源保持、无测试类，build/time-crafter-auto-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 05c8480dfe2bcc834f40db4a4d7d136b5378d0d89ed3603632153607649c8a73。说明docs/molecular-scissors-create.md，未修改用户存档。

## 分子剪刀与机械动力时间合成器（2026-11-17）

- 用户确认现有加工样板自动匹配机械动力配方、只改造点击的一格。潜行持剪刀右键原生Create动力合成器记录时间渗透状态，持共轭/扩展共轭供应器嵌入后成为时间合成器；普通36槽、扩展72槽两页，空手右键打开。保留原方块、动力/应力/箭头与真实动画，不新增替换方块。Jade显示两阶段名称、在线状态和「动力合成器缺失」。嵌入版不使用原网络桥接、普通发配或机器标记。
- 原生PatternProviderLogic接入AE、占1频道；从实际create:mechanical_crafting有序配方按输入/输出自动分配真实材料至格位，原生配方验证方向/镜像后原子投料，再由Create完成。缺格/停转/占用/盖板不扣半份料，最多256格、只查实际相连已加载方块。单次机械配方加工样板，当前不含倍增编码、流体、普通工作台或自定义非有序配方。出口产物需正常导入回网，AE收到真实产物才结单。
- 拆除掉落原生动力合成器、正确供应器、真实样板与返回库存，移动时保留NBT不额外掉落。配置模板按AE原生空白样板支付规则恢复，避免复制；read注入覆盖全部RETURN，修复Create提前返回漏读改造数据。Jade仅给Create类注册，不全局重复注册既有设备状态。
- 八项真实Create6.0.10服务端检查通过build/time-crafter-complete-tests.log，含21格非矩形与25格布局均真实产出两个粉碎轮、原生AE CPU正式下单和回网、交互只改一格、消耗/掉落/重载/72槽分页/拒绝扣料/样板配置保护。两项无Create回归通过build/time-crafter-no-create-tests.log。十项Create+Jade实际客户端界面检查通过build/time-crafter-client.log及build/time-crafter-client/time-crafter-results.txt，已查看两版界面截图；不宣称全整合包/光影/所有附属配方验收。
- 完整离线build通过build/time-crafter-build.log；1663正式类/资源逐字节一致、既有贴图模型不变、无测试类，build/time-crafter-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 b86bbdfba72aeb70b3ba16728d1f2633789f80e36c5f67c6e3ef356b5309c622。详情docs/molecular-scissors-create.md；未修改用户存档。

## 分子剪刀防止玩家主动存入网络（2026-11-17）

- 用户要求参考ME网络工具，无法主动放入网络。MolecularScissorsMenuMixin在AEBaseMenu创建背包槽前，按实际分子剪刀位置调用原生lockPlayerInventorySlot，生成与ME工具箱相同的DisabledSlot，保护全部剪刀所在背包/快捷栏槽。NetworkStorage玩家来源insert额外拒绝该物品，覆盖已在鼠标上的手动存入/滚轮等；不影响机器来源或提取，旧网络库存可取回。无新工具功能/外观变化。
- 两项真实服务端GameTest通过build/molecular-scissors-protection-tests.log，覆盖三个实际槽位、点击/Shift保留、普通物品可移动/入网、模拟及实际玩家入网拒绝、自动化保持和旧剪刀取出。完整离线build通过build/molecular-scissors-protection-build.log；1649正式文件一致、两旧文件加一新mixin、全部纹理保持且无测试类，build/molecular-scissors-protection-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮未启动实际客户端或修改用户存档。

## 分子剪刀正式写入（2026-11-17）

- 用户确认写入、功能稍后定义。注册ae2ts:molecular_scissors分子剪刀/Molecular Scissors，普通Item、单个堆叠，创造栏紧接向量；正式贴图和handheld模型逐字节采用docs/designs/molecular-scissors/v1_pixel/candidate。无交互/剪羊毛/耐久/配方/能量等额外行为。
- 完整离线build通过build/molecular-scissors-build.log，包核验build/verify-molecular-scissors-package.py与build/molecular-scissors-package.json；Ae2ts$ClientModEvents随外部类源码行号变化，正式资源字节一致、旧文件仅注册/创造栏/语言相关变化。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未启动客户端或修改用户存档。候选说明保留历史，正式状态见IMPLEMENTED.md。

## 分子剪刀外观候选（2026-11-17）

- 用户要求设计工具“分子剪刀”，本轮按项目已有外观候选流程制作，功能待用户定义。候选docs/designs/molecular-scissors/v1_pixel为16×16原创透明像素图，银灰双刃、深灰镂空双握柄、青蓝刃线与紫晶转轴；静态贴图，无额外发光或动画。
- design.py可重现贴图、候选handheld物品模型及preview.png，已查看放大和物品栏预览。尺寸/透明边距/握柄孔及正式源码未变化校验通过。仅候选，未注册物品、定义功能/耐久/配方或更新JAR，未启动游戏。

## 两透镜条纹材质修复与力场原点照明（2026-11-17）

- 用户截图两镜条带错乱，要求力场光先到0,0,0再传播15格且此前不照明。11个透镜模型正背面改各一张完整UV平面，圆形透明遮罩及独立逐行侧边保持，生成脚本同步；原贴图/物品图标/倾角/支架不变。已查看实际光影近景，两种镜片表面完整无条带破碎。
- CollapseLight保留同侧50格入射，原点前只渲染、不放光照标记/不给镜片照明来源；原点开始15级，每格减1，第14格1级、第15格0，可见束到第15格边界。导入渲染沿实际0,0,0，路径仍阻挡/不强载，原点后可镜面反射，断光/遮挡清理保持。该规则覆盖旧10格立即照明。
- 独立26项服务端测试通过build/lens-origin-fixed-tests.log，含六方向50格入射不发光、原点15级/15格边界/前后阻挡及原透镜/力场回归；独立光影两透镜27项客户端检查通过build/lens-face-origin-client.log。力场光影客户端15项检查通过build/lens-origin-field-fresh-client.log及build/collapse-excited-client/collapse-client-result.txt，已查看内部照明截图。初轮旧场景残留基座/入射段镜片挡光，后续测试出生在力场维度而外部坐标被拒，已调整隔离测试初始化；旧区域光照数据曾出现服务端10、客户端0，重发原生光照包可恢复；最终全新独立力场区域无需测试补包即通过真实照明/断光清理。失败及诊断日志保留。未修改用户存档。
- 完整离线build通过build/lens-origin-build.log；包核验build/verify-lens-origin-package.py、build/lens-origin-package.json；说明docs/designs/lenses/origin-light-and-face-fix-2026-11-17.md。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 浮光透镜按镜面反射定律传播（2026-11-17）

- 用户要求光路符合入射角等于反射角。LensBeam按现有135°镜面的法线用r=d−2(d·n)n计算：下入射→facing，沿facing水平入射→下，逆facing水平入射→上，上入射→反facing；沿转轴平行镜面的光不激发。覆盖旧同向水平直通/反向拒绝规则，双面反射，六轴方向，原10格/每格减1/日光源/无源不自持保持。
- LensBlockEntity按六方向实际亮度/长度/接力计算并保存同步，真实照明/清理和CollapseLight激发均读取实际出光方向。Renderer改窄平行光束，每条线与源/目标真实斜平面求交，消除汇聚锥面与水平平行束不连续硬折；坍缩导入光也在目标镜面求交。暖白色/宽度/光影材质、模型/贴图/安装规则保持，不声称任意角度折射或全物理模拟。
- 独立25项服务端GameTest全部通过build/lens-physics-verified-tests.log，新增反射角/切向/可逆公式和四朝向真实下反射/翻转上反射/NBT/无直通/拆除清理，加原透镜和力场回归。旧直通预期两项失败后更新，后续一项测试位置误改为上方，恢复原下方后全通过；失败日志保留。独立Sodium/Iris+ComplementaryUnbound/Euphoria实际客户端27项检查通过，报告build/lens-client-shader/shimmer-client-result.txt，已查看shimmer-day-horizontal.png与shimmer-mirror-close.png，第二镜向下反射，含遮挡/夜晚/真正关闭重开/照明清理。未修改用户存档。
- 说明docs/designs/lenses/specular-reflection-2026-11-17.md；完整离线build日志build/lens-physics-build.log，成品核验build/verify-lens-physics-package.py及build/lens-physics-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 逻辑门在线状态改由 Jade 显示（2026-11-17）

- 用户截图逻辑门要求设备在线与否用Jade显示而非机器内部。TimeMachineJadePlugin为SpacetimeLogicGateBlock及实体注册服务端数据/客户端组件，按真实gate.node.isActive同步，复用AE原生灰色设备在线/离线文本，首次数据缺失按离线显示；删除逻辑门界面底部在线状态行。未改合成、频道或方块外观。
- 独立真实客户端32项检查全部通过build/logic-gate-jade-client.log及build/logic-gate-client/logic-gate-client-result.txt，包含Jade实际瞄准、服务端同步在线→断电离线→重新供电在线，原菜单交互回归保持。已查看logic-gate-jade-online.png、logic-gate-jade-offline.png和logic-gate-menu.png，确认悬浮信息正确、机器界面状态行已移除。仅独立测试世界，未修改用户存档。
- 完整离线build通过build/logic-gate-jade-build.log；build/verify-logic-gate-jade-package.py及build/logic-gate-jade-package.json核验正式类资源、仅Jade插件及Screen相关四个类变化（含随源码行号更新的内部按钮类）、498纹理保持且无测试类；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 块状三接口离线向量传递（2026-11-16）

- 用户要求块状接口离线也能向量收发，标记物品从本地返回槽取出，联网后返回库存入网。VectorConnections取消离线整体停机，仅保留非时间资源输入；OfflineVectorInventory仅按物品标记提供真实返回库存，有限数量为单次上限、无限模式仍不超真实库存，模拟不扣料，拒收余量归还返回槽。原生菜单本就支持离线标记，无需新增UI。在线备货/时间/作物规则保持。
- 块状源向块状目标输出直接进入目标返回槽，满槽不扣源，普通外部自动化仍不可抽取返回槽；片状源和目标原有逻辑保持。原连接模式/拒绝/目标面/轮转预算/拆目标清理及不强载保持，接网后按原返回入网规则处理。
- 独立56项服务端GameTest全部通过build/offline-vector-tests-final.log，新增5项含三种实际离线接口原生菜单标记、真实收取/筛选输出/NBT/真实驱动器重新入网、接口间满槽恢复及部分拒收回滚，加原51项回归。首轮3项菜单测试错误使用原版点击路径，改AE实际虚拟槽操作后通过，记录build/offline-vector-tests.log与build/offline-vector-tests-fixed.log。未启动实际客户端，未修改用户存档。
- 完整离线build通过build/offline-vector-build.log；正式包核验build/verify-offline-vector-package.py及build/offline-vector-package.json，详情docs/offline-vector-interfaces-2026-11-16.md，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 逻辑门不占频道与删除开关悬停描述（2026-11-16）

- 用户要求删除截图“标记左右物品并设置合成数量”的悬停说明，逻辑门属于AE设备、不占频道、六面可各传递8频道。删除Screen自定义开关状态提示渲染；原生物品提示保持。节点setFlags()清除REQUIRE_CHANNEL，保留原六面暴露/SMART线缆/1 AE/t空闲耗电/ICraftingRequester原生服务，默认普通导体8频道，非密集节点，不虚构48频道总容量。
- 10项实际服务端GameTest全部通过build/logic-gate-channel-tests.log，新增六方向独立物理连接各8个真实频道消费者全部在线、连接实际usedChannels=8、节点无自用频道，真实节点重载后规则保持，加原9项实际合成回归。独立客户端29项通过build/logic-gate-channel-client.log及build/logic-gate-client/logic-gate-client-result.txt，已查看logic-gate-switch-hover.png，右侧开关悬停无描述、实际客户端世界节点不占频道且容量8。未修改用户存档。
- 完整离线build通过build/logic-gate-channel-build.log；1645正式类资源与成品一致、498纹理保持、无测试类，build/verify-logic-gate-channel-package.py及build/logic-gate-channel-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 dfc6ff1cece3fae896f25acf620525a80089f4b2cfb711a948339c09506790ab。

## 逻辑门删除合成按钮列，功能保持（2026-11-16）

- 用户要求删除右侧整列“合成”按钮、功能不变。Screen只创建左侧32个比较按钮，移除右侧合成按钮，数量框/最右整组√×/其他位置保持；原按钮状态提示移至最右开关，不残留旧区域悬停提示。无服务端逻辑/菜单/贴图/模型变更。
- 独立实际客户端28项通过build/logic-gate-remove-craft-client.log及build/logic-gate-client/logic-gate-client-result.txt，已查看更新logic-gate-menu.png，合成列消失，左右标记/开关/滚动/重开保持。完整离线build通过build/logic-gate-remove-craft-build.log；build/verify-logic-gate-remove-craft-package.py验证1645正式类资源一致，旧包1644个其他条目逐字节保持，服务端类不变且无测试类，结果build/logic-gate-remove-craft-package.json。未修改用户存档。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 5e9abf883e2e1fbca9b043414bc99d593e317401048016daa6c43174438057a6。

## 逻辑门删除中间开关与底部描述（2026-11-16）

- 用户要求删除中间√，最右侧√统一控制整组规则，并删除“同一行配对；完成后再次检查条件”。Screen仅创建右侧32个开关、每页6个，点击先提交左右数量再切换整组，连接线延伸覆盖旧按钮位置；底部描述及中英文键删除。右侧√/×同时更新对应左右启用状态，不影响其他组，原进行中合成继续完成。
- 旧双开关配置加载时按两侧逻辑与合并，保留原有效状态；原左侧关闭/右侧开启迁移整组关闭，右侧可重新开启，无隐藏开关。32对标记、比较、同排共享滚动与原合成机制保持。
- 9项真实服务端GameTest全部通过build/logic-gate-single-toggle-tests.log，包含旧配置迁移及整组开关/实际合成回归；独立实际客户端28项通过build/logic-gate-single-toggle-client.log及build/logic-gate-client/logic-gate-client-result.txt，已查看更新logic-gate-menu.png，中间按钮与底部描述消失、右侧单开关控制两半。未修改用户存档。
- 完整离线build通过build/logic-gate-single-toggle-build.log；1645正式类资源一致、498纹理保持、无测试类，核验build/verify-logic-gate-single-toggle-package.py及build/logic-gate-single-toggle-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 34867fe7beea6c2645b91072867994065ed36b6f316c8dabc2803397dfb3ffaf。

## 超时空逻辑或与非门条件联动合成（2026-11-16）

- 用户要求参考超时空网络请求界面与ME请求器，确认同一行左右配对、完成后可再合成。将原静态ae2ts:spacetime_logic_gate升级AE设备，保留方案02全部贴图/模型。空手/手持右键打开，32对原生虚拟标记、每页6对，同排连接底板/连接线、共用滚动条；左侧保留≥/= /≤，右侧比较按钮改固定合成标签，分别设置数量，两边√/×任一关闭停止新任务，进行中继续并入网。JEI标记/背包不消耗，银灰按钮及青蓝标题保持。
- 六面AE节点、需要一个频道、空闲1 AE/t，沿用网络请求默认。每20加载刻使用库存缓存判断、提交前实际库存再核验；左边条件不消耗/预留，右边为每批合成数量而非库存补货目标。每行最多一个原生ICraftingRequester任务，最多两份异步计划，真实样板/材料/CPU/供应器/机器加工，不凭空产物；无样板/缺料/无CPU等待，状态可悬停合成查看。
- 原生合成连接UUID随NBT保存，真实方块实体卸载重建后重新接回同CPU任务；拆除取消运行任务，带数据掉落仅保存配置及已收到的真实产物。满仓测试发现AE会在返还拒绝时结束任务，新增有界真实产物暂存，恢复空间按正常耗能入网，暂存未清空停止新批次，无外露物品库存。首轮7项通过build/logic-gate-tests.log，扩展满仓旧断言失败build/logic-gate-tests-final.log；修正后9项全部通过build/logic-gate-tests-storage-fixed.log，涵盖连续真实装配、配对/开关、缺料/条件重查、比较/long边界、菜单安全/保存、真实重载衔接、满仓、断电/无CPU恢复与拆除取消。
- 独立实际客户端28项全部通过build/logic-gate-client-fixed.log及build/logic-gate-client/logic-gate-client-result.txt，已查看logic-gate-menu.png，同排连接与实际界面正常。首测首次同步前空串解析失败build/logic-gate-client.log，补默认值后复测通过。JEI两边标记/末行/同步滚动、两侧开关、保存/重开、手持/空手打开均通过。未装ME请求器本体，不声称对其运行验证；未修改用户存档。
- 完整离线build通过build/logic-gate-build.log；build/verify-logic-gate-package.py验证1645正式类资源与成品一致，7项选定v2资源逐字节一致、498旧纹理保持、无测试类，结果build/logic-gate-package.json。详情docs/designs/spacetime-logic-gate/functionality.md，成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 d0b61189b9fe0d47bbd3b91f12c6c837bd3d217606af63f339780ace443046da。

## 超时空逻辑或与非门按截图方案02正式写入（2026-11-16）

- 用户附图明确选择方案02并要求写入，正式采用docs/designs/spacetime-logic-gate/v2_native_ae_gray/candidate，覆盖v3/v4后续候选选择。五张16×16不透明静态贴图及方块/物品模型逐字节一致，灰白外壳、银灰线路、深色符号窗保持。
- 注册ae2ts:spacetime_logic_gate方块及物品，中文超时空逻辑或与非门/英文Spacetime Logic Gate，64堆叠，创造栏在超时空IO端口后。完整立方体、水平四向，正面朝向玩家，支持结构旋转/镜像；金属音效、硬度5/抗爆6，铁镐及以上正确采掘掉落自身。仅外观，无方块实体/ticker/红石逻辑/AE网络/供电/界面/配方/动画/发光，功能仍待用户定义。
- 完整离线build通过build/spacetime-logic-gate-build.log；build/verify-spacetime-logic-gate-package.py核验1636正式类资源与成品一致、7项选定v2资源逐字节一致、493旧纹理保持、四向状态/名称/标签/掉落/唯一创造栏注册且无测试类。结果build/spacetime-logic-gate-package.json，详情docs/designs/spacetime-logic-gate/installed.md。本轮未启动客户端或修改用户存档。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 f34cde1824759e3ae668956b08a1b9c8e5b96cf3004a3d2fdc8153bfd0eea6dd。

## 逻辑门参考原版侧面降低外壳亮度（2026-11-16）

- 用户截图AE原版通用侧面并指出外壳过亮。最新候选docs/designs/spacetime-logic-gate/v4_ae_shell_shading仅调整五种壳色：亮边#dedfe3、灰白#d5d6dc、主壳中银灰#bfc1cd、压边#9a9fb4、阴影#787e97，均取实际原版generics/side.png；删除前版亮白壳边配色。图案/线路/符号等v1原色及像素位置保持，模型不变。
- design.py逐像素核对仅壳色变化、模型一致及原版参考SHA256/色板；已查看shell-comparison.png（原版/调整前/后）及appearance-preview.png。仅外观候选，功能待定义，未改正式源码资源/JAR或用户存档，未启动游戏。

## 逻辑门仅外壳改AE银灰，恢复图案原色（2026-11-16）

- 用户澄清仅外壳材质参考AE原版，非图案本身。最新候选docs/designs/spacetime-logic-gate/v3_ae_shell_original_patterns覆盖v2全灰误解：仅外壳五种基础色使用AE银灰/灰白取样，线路/芯片/∨∧¬符号/接点/深蓝凹槽恢复v1原配色，图案与模型保持。
- design.py逐像素核对v1仅五种壳体色变化、其他像素原色不变，模型逐字段一致；保留16×16静态贴图与预览。仍仅设计外观，未注册/改正式资源或JAR、未启动游戏/改存档。

## 逻辑门整体改AE原版银灰/灰白材质候选（2026-11-16）

- 用户要求整体材质参考AE原版银灰/灰白。最新候选docs/designs/spacetime-logic-gate/v2_native_ae_gray直接读取AE2 19.2.17实际io_port_front_off及generics/side贴图取样；主壳#dedfe3、灰白#e8e8ea、亮边#f2f2f2、银灰#b3b6c6，线路/芯片/符号/接点均替换为同套原版灰阶。覆盖v1青蓝与淡紫主配色，保留原版深凹槽少量固有紫灰底色。
- 完整立方体几何、UV及各面像素布局不变。design.py验证参考SHA256、五张16×16贴图所有像素均属原版参考色板、六面引用及v1模型逐字段一致；已查看appearance-preview.png及ae-palette-comparison.png。仅外观候选，功能仍由用户之后定义；未注册或改正式资源/JAR，未启动游戏/改存档。

## 超时空逻辑或与非门外观候选（2026-11-16）

- 用户要求设计，随后明确只设计外观、功能之后定义。候选docs/designs/spacetime-logic-gate/v1_silver_cyan为完整立方体、16×16静态像素，银白机壳/灰蓝压边/青蓝线路/淡紫接点；正面∨∧¬深色符号窗、顶部芯片、侧面方形接点、背面四凹槽、底面检修板。
- 符号与接口仅装饰，不沿用先前助手关于可切换红石门/真值表的推测，不定义功能、方向、供电、网络、界面、配方或动画。候选资源ID仅预览引用，未正式注册或写入src/main，未重新构建JAR。
- 可重现design.py通过五张16×16贴图、六面模型引用及静态校验；已查看appearance-preview.png，包含正背立体与五面展开，系模型UV投影而非游戏截图。未启动游戏或修改存档。

## 分区界面JEI悬停与拖动图标显示修复（2026-11-16）

- 用户反馈JEI拖动仍无过程、悬停没有截图式高亮。原TerminalGroupReleaseMixin将AEBaseScreen.render鼠标坐标整体改为-10000，连带JEI容器前景使用错误坐标；移除整段坐标改写，改仅isHovering(Slot,double,double)返回false来屏蔽被覆盖的真实槽位，保留原工具提示/物品查询/槽位高亮屏蔽。原生JEI物品悬停高亮与提示恢复。
- 新可选TerminalPartitionJeiRenderMixin只在分区面板打开时将JEI原生drawForScreenForeground提升1000层，使拖动图标与提示不被400层面板覆盖；普通界面不变，无JEI目标自动跳过。继续shouldHighlightTargets=false，用户要求不高亮的是标记目标格，不是JEI源物品。不新增假光标、假提示或替代库存操作。
- 独立实际客户端126项通过build/terminal-jei-client-final.log，真实MouseHandler坐标跨帧验证悬停像素变化、两个位置拖动图标及旧位置清空、松手图标清理和实际登记、底层终端悬停屏蔽及原背包/终端隔离回归。已查看terminal-partitions-jei-hover.png与terminal-partitions-jei-drag-first/second.png，原木高亮/提示及面板上方随鼠标图标正常。首次手动重绘检查不正确，改真实逐帧检查；随后旧失败残留测试分区导致布局检查失败，补独立测试偏好重置再全部通过。未修改用户存档。
- 完整离线build通过build/terminal-jei-build.log；1625正式类/资源逐字节一致、493纹理保持、无测试类，build/terminal-jei-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 be851650ef3fd3836a0a99cb854eae5b93b1908afb63a272efad1ed58c468ad6。详情docs/terminal-partition-isolation.md。

## 终端标记拖放过程与取消格子高亮（2026-11-16）

- 用户要求标记拖动类似元件工作台，并明确可放置标记格无需高亮。保留虚拟图标随鼠标移动，手持/背包拾取后放置均在松手时登记，按下标记格不立即登记；拖出取消、Esc取消、返回/关闭清理拖动状态。不消耗背包或真实手持物品，分区独立保存保持。
- 删除面板标记格悬停蓝色覆盖，同时本模组JEI处理器shouldHighlightTargets=false，保留原生JEI拖放目标及松手接收，不修改其他界面的JEI高亮设置。
- 独立实际客户端122项通过build/terminal-drag-client-final.log及terminal-partitions-client/terminal-groups-client-result.txt，包括松手前无登记、落格登记、拖出/Esc取消、背包数量及真实手持保持、JEI真实拖放、标记格背景像素前后一致及原独立终端回归。已查看terminal-partitions-inventory-drag.png，虚拟金锭可见、标记格原底色保持。首次测试窗口异常1×1导致旧布局断言失败，固定测试窗口及比例；早期截图时机不正确，改绑定主画面后复验。未改用户存档。
- 完整离线build通过build/terminal-drag-build.log；1624正式类/资源逐字节一致，493纹理保持，无测试类，build/terminal-drag-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 b3e9ec7b3cffb7a69330ff38845180221b71aa686e2990bd8175e659d7c3aa2a。

## 终端分区银灰按钮、标记与独立保存（2026-11-16）

- 用户截图要求按钮背景统一银灰、收藏改标记、每终端分区互不影响。TerminalPartitionPanel所有新建/改名/删除/排序/分页/返回/关闭按钮统一SilverButton银灰底/深灰字/浅银悬停，保留原尺寸输入布局；中英文分区提示统一标记/Mark，虚拟手持/背包/JEI拖放与不消耗物品保持，JEI本身的书签功能不改。
- 原TerminalPartitions全局单例不再用于实际Repo/分区编辑器/折叠/刷新，各Repo持有独立偏好。普通终端按世界路径或服务器地址+维度+AE序列化位置/面+菜单类型SHA256保存config/ae2ts-terminal-partitions目录，重开同位置重载。旧全局文件保留不覆盖且不自动传播，新终端默认无分区，分别标记。改世界路径/服务器地址/终端位置视为不同设置，显示偏好仍仅本客户端。
- 无线终端服务端AEBaseMenu.setLocator给实际物品原CustomData追加ae2ts:partition_terminal UUID，保留其余数据；客户端按世界/UUID/菜单类型保存，移动背包/饰品格或维度不改变身份。创造复制完整NBT也复制身份，未承诺自动区分克隆。AE原客户端fromNetwork不设locator，新增精确客户端Mixin记住包内原定位；未知未注册定位仅会话独立，身份未同步的无线终端等待正常同步后再允许编辑。
- 实际普通客户端111项通过build/terminal-isolation-client-verified.log及terminal-partitions-client/terminal-groups-client-result.txt，含原1009数据版本折叠/真实取出/JEI拖放/菜单兼容/小屏，新增真实网络打开菜单定位、两个序列化物理位置分区/标记/折叠隔离及重开磁盘读取、服务端两个无线终端不同UUID和移动格身份保持。查看概览/编辑截图银灰正常、Mark文字，测试英文，中文由包内校验。最初测试误用不存在TerminalScreen，改实际MEStorageScreen；中间检查缺客户端定位后补充并以真实断言复验。独立测试世界，未改用户原存档。
- 完整离线build通过build/terminal-isolation-build.log；1624正式类/资源逐字节一致、原493纹理保持、无测试类、中文分区无收藏文字，build/terminal-isolation-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 2e7ffc794984bb45e6cb265e2f8e5a0bad329ab0ee763b04b71fccc654cb8cc1，说明docs/terminal-partition-isolation.md。

## 超时空IO端口追加下移与删除悬停说明（2026-11-16）

- 用户要求位置再下移一点并删除鼠标移上说明。四格标记与银灰按钮一起下移4像素：CONFIG(71,53)、按钮(65,90)，保持2×2及原间距；删除按钮setTooltip。标记物品本身的正常物品提示保持，传输/耗电/筛选行为不变。
- 完整离线build通过build/spacetime-io-offset-build.log，1621正式类/资源逐字节一致、492旧纹理与空间60格保持、无测试类，位置核验见build/spacetime-io-filter-package.json。本次未重启客户端，旧截图为下移前；未改存档。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 e35436cfd4d1b6377fc1f773082e907a8fdd6b62d272e355a98d5cbbee7dabc8。

## 超时空IO端口中央四格与银灰按钮（2026-11-16）

- 用户截图要求标记槽在箭头下红框且只能四格2×2，黑白名单设置在下方，删除速率/耗电描述，按钮银灰背景。FILTER_SLOTS正式6→4，CONFIG起点(71,49)、2列间距18，按钮(65,86)46×18银灰底/亮边/深灰字，悬停浅银。旧标记NBT只载入前4槽，第5/6虚拟标记不再生效；没有隐藏可操作槽。速率/耗电文字渲染和翻译移除，筛选提示不再写耗电，实际传输/能源/六输入六输出/四卡/频道保持。
- 独立实际客户端30项验证见build/spacetime-io-layout-client-final.log与spacetime-io-client-result.txt，含四真实配置槽及2×2位置、实际标记包/不消耗、银灰按钮点击切换/重开保持与原装卡/六面材质。已查看最终spacetime-io-filter-whitelist.png。首轮中途下移槽位后独立客户端仍载旧资源，重新启动后验收最终(71,49)，避免紧贴箭头；截图移走鼠标并清手持以免遮挡。仅布局/槽数变动，未新写重复服务端测试；未改用户存档。
- 完整离线build通过build/spacetime-io-layout-build.log；1621正式类/资源逐字节一致，原492纹理及空间60格蓝图/动画保持，无测试类；build/spacetime-io-filter-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 40d4fa1fef2d800c471ff649b7190bc68e995ed1ccebd65b7fec9289a3cbbc7f，说明docs/spacetime-io-port.md。覆盖下文六格与速率描述布局。

## 超时空IO端口每刻速率、耗电与白黑名单（2026-11-16）

- 用户追加公式(2.1G/4)×加速卡数，确认每游戏刻，随后改零卡1M/t。正式0～4卡速率为1,000,000/525,000,000/1,050,000,000/1,575,000,000/2,100,000,000物品/t，工作耗电上限同数值AE/t，按实际成功传输1物品扣1AE。真实每刻网络调度，六槽同刻共享额度，重复回调不重置，无离线补额度；批量MEStorage存取与真实能源模拟/扣除、低电量缩量，不逐物品循环，不再使用初版原生256～4096额度或poweredInsert转移费。六面8频道/自身不占用、四卡槽、原版IO行为保持。
- 界面下方新增六虚拟物品标记槽与白名单/黑名单按钮，精确物品组件匹配，双向生效；空白名单拒绝全部、空黑名单全部允许，默认空黑名单兼容旧端口。磁盘分区及反相卡仍决定磁盘可接受内容，两层限制同时生效，不修改磁盘。标记/模式/NBT、真实按钮同步与菜单重开保持，不消耗或掉落标记物品。新扩展背景204高，状态行显示速率和同值耗电上限，背包下移。
- 真实来源快照避免刚变动的网络缓存错过内容。模拟后若第三方拒绝实际插入，返还来源；来源也拒绝时保存恢复库存，先尝试返还网络，拆除真实掉落。预扣未用能源余额保存，无物品丢弃路径；异常恢复保护未声称所有第三方库存实机覆盖。
- 五项GameTest全部通过build/spacetime-io-filter-tests-verified.log，含旧频道/卡槽/NBT/真实元件回归、新五档高容量测试元件实际传输/同刻共享、原生64K筛选/真实反相卡组合/空名单/标记NBT无掉落、有限AE真实扣费及物品守恒。首轮GuiSync5与父类冲突修正为100/101；有限能源测试等待网络上线；磁盘组合读取缓存失效问题已改真实快照。普通实际客户端26项通过build/spacetime-io-filter-client-final.log和spacetime-io-client-result.txt，实际Shift装四卡、标记包/不消耗/点击切换及重开保持，已查看spacetime-io-filter-whitelist.png布局正常。首轮背景资源缺textures前缀，修正完整路径并复验。未跑光影，未改用户原存档。
- 完整离线build通过build/spacetime-io-filter-build.log；1620正式类/资源逐字节一致，原492纹理与空间60格蓝图动画保持，无测试类，build/spacetime-io-filter-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 1811afcd55e8ea97e06a490b688e89f6f658520a19d93d1a2cbed8a74c9304bd，说明docs/spacetime-io-port.md。覆盖下文初版额度及仅原生传输描述。

## 超时空IO端口正式写入（2026-11-16）

- 用户授权写入，并指定自身不占频道、AE设备、最多4张加速卡、六面均传递8频道。注册ae2ts:spacetime_io_port，继承AE原生IO端口真实传输/耗能/红石/元件与掉落流程，清除REQUIRE_CHANNEL、六面公开普通节点，无DENSE_CAPACITY。普通节点共享8频道容量，遵循AE全局频道模式，不宣称六面合计48频道。四升级槽，最多4加速卡或共用槽位的一张红石卡；六输入六输出、右键原生风格界面、Shift装卡。无新增配方，创造栏可取。
- 精确子类Mixin扩大父类私有升级库存至4，原生存档/传输/掉落共用实际库存；第四卡调度基础额度4096，0～3卡仍256/512/1024/2048，原版IO仍3槽。不是每游戏刻固定速度承诺。七张已确认16×16贴图逐字节写入，2模型/8变体，补AE物品显示变换，几何/UV保持，无新动画/发光。
- 三项真实服务端GameTest全通过build/spacetime-io-tests-final.log，含四卡/拒绝第五张/菜单/NBT/掉落/原版保持，六方向八消费者与物理连接频道数/拆除断网，五档真实元件卸载及四卡反向装载守恒/完成输出。首轮两项因远处测试区块不活动及测试复用旧库存包装器失败，修正测试后通过，见build/spacetime-io-tests.log。
- 独立普通实际客户端18项通过build/spacetime-io-client.log及spacetime-io-client-result.txt，覆盖两态六面材质、实际右键四槽和六进六出、Shift点击装四卡及服务端同步；已查看放置与四卡界面截图。未重跑光影客户端，未修改用户原存档。完整离线build通过build/spacetime-io-build.log；1618正式类/资源逐字节核验、旧485贴图和60格空间结构资源保持、7贴图与候选相同、无测试类见build/spacetime-io-package.json。
- 成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 5ba872f26acc44a631dd4d2dfa4850cde77858252c2d9e23755b0e52c9c9f8ae。说明docs/spacetime-io-port.md。覆盖下文候选未注册状态。

## 超时空IO端口外观候选（2026-11-16）

- 用户要求参考AE原版IO、EAE扩展IO、闪电科技过载IO设计超时空IO端口。读取本地AE2 19.2.17、ExtendedAE2.2.29、ae2lt2.1.3真实模型及纹理，三者完整立方体、上方读写窗/中部横带/下部状态口/顶部主槽及六小槽共用布局。参考图及原资源哈希位于docs/designs/spacetime-io-port/v1_ae_family/reference，不进入成品。
- 候选银白面板、灰紫凹槽与青白→淡紫细横带，读写窗同双色，顶部薄框和六小槽分色接点；背面小网络口、底部检修板。7张16×16静态PNG、2模型和水平四向×两态8候选状态，无动画/粒子/发光渲染。design.py已校验模型六面/尺寸/纹理引用，已查看appearance-preview.png及family-comparison.png，含真实像素立体投影和小尺寸对比。
- 仅外观候选，ID ae2ts:spacetime_io_port，功能/配方待定义；未注册、未改正式资源/JAR、未启动游戏或改存档。当前成品仍为前轮空间阵列60格版本。

## 空间阵列压缩至60×60×60（2026-11-16）

- 用户要求巨构压缩至60³并同步JEI、动画、成型与使用规则。正式固定壳由原47格三轴圆环参数重新体素化为60³，范围端口各轴−30～29，共3792块：时间约束1896、空间约束864、时间水晶624、卢克斯288、石英120；中央3³端口+26模块及白名单/容量/样板/频道/100AE与10tick加工规则保持。参考离地30。SpatialStructure共享尺寸用于区块加载、事件失效、JEI标题/分层/缩放，蓝图启动校验尺寸与中心排除；调度器与拆壳均共用新蓝图。
- 18刚体重新划分实际整块，使用原72秒Hermite动作源生成新中心/关键帧/速度/姿态样本，不缩放真实方块。特效StructureScale=.6，极点先还原比例再整体缩放，避免双重缩放，宽度同步；完整运动包围盒[-57,-48,-57,57,50,57]。纹理485项与上版逐字节相同；缓存、光影精确放行保持。可重现源docs/designs/progressive-spatial-entropy/size-60，重新生成两正式资源哈希不变。
- 21项真实服务端回归全通过build/spatial-size60-final-tests.log，含新增60格边界破坏/恢复、旧49格位置不参与、实际合成/结算/权限及18部件精确覆盖/姿态/刚性/包围盒。首轮新增检查同刻读取视觉过早失败，修正按正常更新等待后通过。新版整壳生存拆除3项通过build/spatial-size60-shell-verified.log；旧测试目录被占用及一次脚本路径失败后换全新独立目录成功，不能仅凭Gradle成功判断测试，最终日志含All 3 required tests passed。
- 实际Sodium0.8.13/Iris1.8.14-beta.1、ComplementaryUnbound_r5.9.3+EuphoriaPatches_1.10.5独立客户端12项通过build/spatial-size60-client-final.log及build/spatial-size60-client/spatial-size60-result.txt。真实调度器3792块、成型同步、18GPU网格与静态隐藏、真实缩放shader编译、JEI类别/材料/分层−30/29/规则、破坏恢复静态通过；已查看JEI材料/规则与两时刻动画截图。首次测试目录缺JEI启动失败，补本地JEI后通过。721时刻×3视向特效包围盒检查build/spatial-size60-effects.json通过。未声称无光影客户端或全周期外观实测，未修改用户原存档。
- 完整离线build通过build/spatial-size60-build.log；1598正式类/资源逐字节一致、485纹理保留、无测试类见build/spatial-size60-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 8625ae3ed1c80002dc519b817d0890909372846728131cb03f6035fcf7a79abd。旧100格壳不会自动迁移/成型，升级前用旧版拆壳或升级后手工清理重建；新版拆壳仅识别新壳，中心与库存不自动改动。使用/迁移说明已同步implementation.md、size-60/README.md与docs/spatial-shell-dismantle.md，旧验收明确标为历史。

## 空间访问端口外壳破坏（2026-11-16）

- 用户要求右键空间访问端口显示界面，右上角“外壳破坏”。沿用已有右键状态菜单（离线/未成型也可开），新增右上56×15按钮、青蓝色无阴影标题同字体，标题限宽避免重叠。真实菜单按钮服务端核对当前打开菜单、距离、权限与端口身份。
- SpatialShellDismantle仅拆匹配SpatialStructure固定蓝图的外壳，显式保留中央3×3×3端口及26模块，其他替换方块保留。允许残缺结构清理，先核验全部目标权限及BreakEvent再动工，不强载；实际掉落合并普通堆叠投至端口上方，刷新成型/视觉/供应器，菜单保留，无二次掉落。
- build/spatial-shell-tests.log 3项全部通过：真实右键/残壳/27中心格/替换保留/精确掉落/重复及关闭菜单拒绝，保护否决全体不变及远距拒绝，完整11880格生存拆除全部材料准确与端口/视觉保持。独立实际客户端7项通过build/spatial-port-client.log和spatial-port-result.txt，已查看spatial-port-shell-button.png，标题和按钮无重叠，实际点击拆壳保留中心且菜单不关闭。未修改用户原存档。
- 完整离线build通过build/spatial-shell-build.log；1598正式类/资源逐字节一致、无测试类，build/spatial-shell-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 70ba8df3c035e951fe56824fed8acdaeeb3399e46d7cc08afeef1799cd922e14。

## 关联存储按钮青蓝色字体（2026-11-16）

- 用户要求“关联存储/返回”字体青蓝色，样式与终端标题一致。按钮改用与标题相同font及普通字符串drawString，关闭阴影，颜色0xff346d7c，保持原字号/居中/按钮行为。
- 完整离线build通过build/associated-storage-font-build.log；1596正式类/资源逐字节核验、无测试类，build/associated-storage-font-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮仅文字渲染调整，未重启客户端、未改用户存档。

## 时间坍缩力场激发、光照及能源限制（2026-11-16）

- 透镜真实光路击中成型球面后暖金激发，内部入射同侧距中心50格、沿原方向导入亮度，继续衰减和透镜接力；持续照光保持，夜晚/遮挡/拆源/拆力场清理。只登记加载实体、有界检查、不强载。内部普通天空/方块光0、透镜光例外；旧区块每刻2个源检查迁移，迁移实际重开未验收。部分光影自行绘天空/云/发光泛光不等于原版光照，不能承诺视觉全黑。
- FE/AE公开能力、AE电池/工具/网络阻断，频道计算保留；MEK/FluxNetworks私有路径、AppliedFlux资源另拦截。用户明确EU=MI、OP=龙之研究；官方1.21.1 MI2.5.12/DE3.1.4.633核对并新增可选电缆、水晶平衡/无线及模块链接入口，保留已有存量，无硬依赖。跨维度AE同网存在内部节点时保守阻断该网能量。放置限制X/Y/Z各[-100,100]含角点，普通和直接区块写入均覆盖。
- build/collapse-excited-optional.log 24项通过；MI/DE真实环境最终25项全通过build/collapse-mi-op-tests-clean.log（23原光路/力场/透镜，2真实EU/OP测试，含正常世界对照及DE水晶60刻保持）。早期OP测试包名、未初始化能力和重复旧存量问题已修正测试，不声称每种私有路径端到端验收。实际Iris/Sodium+用户光影14项通过collapse-client-result.txt，已查看内外截图。说明docs/time-collapse-excited.md。
- 与关联存储一并完整离线build、1596正式文件逐字节核验通过，build/associated-storage-build.log、build/associated-storage-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 4433e94af89b322541b623f401827b5d1fd8f14704a60161924cc2ff9954160c。未修改用户原存档。

## 终端关联存储与10秒定位（2026-11-16）

- 用户要求标题红框增加“关联存储”。已添加原生按钮/返回页，六行分页及滚轮，左侧驱动器+磁盘图标/槽号或存储总线目标容器，右侧数量/定位针；整行和针均可定位，复用原10秒闪烁、关闭GUI继续计时。保留原传输统计/标记/背包界面。
- 仅读真实已挂载ProviderState，不重复挂载、不模拟抽取、不改账本、不强载。菜单打开时每刻16库存、最短20刻一轮；真实同网在线/标记/挂载/实体身份及当前可见令牌复核。盘/箱拆除和替换令牌立即失效。原版IChestOrDrive与存储总线容器覆盖；接口聚合子网不递归定位、无位置全局虚拟源无物理条目，未知附属聚合需专门适配，说明docs/designs/spacetime-inventory-terminal/associated-storage.md。
- build/associated-storage-tests.log 10项通过（含无AppFlux时条件跳过的旧用例）；build/associated-storage-client-final.log与associated-storage-client-result.txt 18项实际客户端通过，已查看入口/列表/第二页。高闪目标和10秒状态断言通过，截图可能处于关闭半周期，不作亮框外观验收。首次测试玩家菜单过早打开及未设中文导致失败，修正测试后通过。
- 完整离线build通过build/associated-storage-build.log；1596个正式类/资源逐字节一致、原引力镜面保留、无测试类，build/associated-storage-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未修改用户原存档。

# AE2TS 项目协作约定

## 引力透镜恢复原贴图（2026-11-15）

- 用户不喜欢新蓝紫实心镜面，要求改回之前的。引力透镜放置正背面恢复docs/designs/lenses/v1_pixel/gravitational_lens.png原图，正式block/gravitational_lens_face.png逐字节一致；模型按原图透明轮廓生成，保留独立edge侧面、薄片/夹装/旧兼容布局，不恢复六面贴整图的拉伸问题。浮光透镜与135°朝玩家放置保持。
- 已更新可重现generate.py及包内核验，查看face-preview.png确认原图恢复。完整离线build通过build/gravity-texture-restore-build.log；正式文件逐字节核验通过build/gravity-texture-restore-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮未启动客户端、未改用户存档。

## 浮光透镜135°朝玩家放置与双透镜材质修复（2026-11-15）

- 用户要求浮光透镜135°放置且镜面朝玩家、修复两透镜放置材质。LensItem按玩家朝向反方向设置镜面/水平出光，轴向冲突按玩家所在侧选朝玩家方向。相对于玩家视线为135°斜面，Minecraft元素仅允许±45°，以反向facing配合±45°表示，不写非法135角。两柱转轴、光路/衰减/旧facing数据保持，取下重放采用新朝向。
- 旧模型把透明物品图标同UV贴六面导致侧面压缩及透明边缘异常。新增各镜独立16×16圆形face和不透明edge，共4张块贴图，按像素行构造真实圆片，正背面各行UV、侧面独立edge；片厚2/16→0.75/16，保留原支架/短夹臂/物品栏图标。引力银边蓝紫、浮光金边浅青。旧非夹装引力模型同步修复。可重现脚本docs/designs/lenses/placed-models/generate.py及说明README.md。
- 16项服务端GameTest通过build/lens-model-fix-tests.log，四向真实放置均朝玩家且原光路/取下/掉落回归通过。25项实际光影客户端检查通过build/lens-model-fix-client.log及build/lens-client-shader/shimmer-client-result.txt，独立正面/侧面烘焙且无缺贴图、真实重载与照明保持；已查看固定视角shimmer-mirror-close.png和gravity-mirror-close.png，两镜完整入镜、无原侧面重复图案。第一次近景视角偏移后已固定并复验，未改用户存档。
- 完整离线build通过build/lens-model-fix-build.log；1559个正式文件逐字节一致、原物品图标不变、无测试类，build/lens-model-fix-package.json与build/lenses-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，SHA256 31dee20b024fa48af6d7b6463bf9ecfdedd3439601bfef38fbc27e5fc5adc632。

## 透镜光束改为日光亮芯与柔和光晕（2026-11-15）

- 用户截图要求光纹理改为现实光般亮色。LensRenderer平涂黄色光线改为连续横截面渐变：RGB(255,252,233)暖白亮芯，经淡金过渡到透明边缘，光晕半宽为既有线半宽2.5倍、亮芯alpha原值1.6倍；锥面RGB(255,243,207)。入射/汇聚/水平/焦点共用，保留逐段衰减与真实光照逻辑，不改透镜/支架贴图。渐变数组静态复用，不引入贴图/粒子/着色器或扫描，原深度与Iris兼容保持。
- 实际光影客户端19项通过build/lens-sunlight-client.log，已查看更新shimmer-day-horizontal.png，暖白光线与淡金柔边可见，实际重载/夜间/清理保持。完整离线build通过build/lens-sunlight-build.log；1555个正式文件逐字节核验、无测试类见build/lens-sunlight-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar，未改用户存档。

## 浮光透镜45°安装与水平导光（2026-11-15）

- 用户定义浮光透镜只能倾斜45°、角度随朝向、水平传光，并确认也夹装在相邻双浮光支架中。保留ae2ts:shimmering_lens原ID/64堆叠/已确认物品图，升级LensItem；ShimmeringLensBlock继承共用夹装/取下/掉落规则，低边指向输出，东西支架轴可南北导光、南北轴可东西导光。按玩家水平朝向选方向，正对安装轴时按所在侧选远侧。8模型变体镜片均45°，不添配方或说明。
- 共用实体/光路支持引力透镜下传至浮光透镜后折向水平，同朝向浮光透镜可继续水平接力；每段10格、每格减1、接力不恢复，浮光透镜露天不自行起光，不定义水平90°转向。暖黄色与加粗平行光束、真实两列照明、遮挡/夜晚/拆除清理、NBT与重载保持，预算随距离递减防无源循环，水平查询不强载。原引力透镜缺facing默认北且不影响下传，旧mounted状态保留。
- 16项真实服务端GameTest全部通过build/shimmering-lens-tests.log，含新增6项四向真实放置/取下/掉落、四向折光、水平衰减/反向拒绝、遮挡/拆柱清理、无源/循环与夜间真实照明，加原10项回归。测试曾有位置互相干扰、远处区块ticker未就绪与光照引擎异步导致失败，隔离位置和等待实际状态后通过。19项实际光影客户端通过build/shimmering-lens-client.log及build/lens-client-shader/shimmer-client-result.txt，已查看白天下传转水平再接力画面，包含真实关闭/重开世界与照明恢复/清理。夜间截图被创造物品栏遮挡，不作为夜间外观验收，夜间状态/光照断言通过。
- 完整离线build通过build/shimmering-lens-build.log；1555个正式文件逐字节一致、8镜片模型45°、保留原像素资源、无测试类，build/shimmering-lens-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。实现/使用边界docs/designs/lenses/shimmering-lens-gameplay.md，未改用户存档。

## 引力透镜光束加粗（2026-11-15）

- 用户要求光束粗细程度增大一点。LensRenderer入射线半宽0.008→0.014、汇聚线0.009→0.016（约1.8倍），焦点短线0.018→0.024，维持暖黄色、透明度、汇聚路径、接力及真实照明。仅客户端几何宽度调整。
- 完整离线build通过build/lens-thicker-build.log；1544个正式文件逐字节核验通过build/lens-thicker-package.json，无测试类，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮未重启客户端或修改用户存档。

## 引力透镜光束改为亮黄暖色（2026-11-15）

- 用户要求光为亮黄暖色。LensRenderer统一顶点颜色由RGB(220,244,255)改为(255,221,112)，入射光、汇聚光线、锥面及焦点均用同一暖黄色，原透明度/逐格亮度衰减/接力/真实照明逻辑保持。原版环境照明无独立RGB，本轮仅改变可见特效颜色。
- 完整离线构建通过build/lens-warm-build.log，1544个正式文件与成品逐字节一致、无测试类，build/lens-warm-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮单纯改色，未重跑客户端或修改用户存档。

## 引力透镜改为相邻双支架间夹装（2026-11-15）

- 用户截图并确认两列支架在方块网格上紧挨着、透镜在两列之间，覆盖旧“中间空一整格”的新放置规则。LensItem点击任一内侧面安装，规范锚点西/北柱，mounted=true；镜面水平、中心在两格交界处，保留两根原支架及其外观/碰撞，只有镜片短夹臂。旧mounted=false的已放透镜保留兼容，新物品拒绝旧空格放置。无新增配方/描述。
- 空手潜行右键安装端可只取回透镜，双柱保留；拆对侧柱掉镜还原锚点支架，打掉安装端掉一支架一镜片。连续双柱不遮挡中间光路，按实际轴接力，不恢复亮度；光束偏移半格并扩大包围盒。两列沿途支架用level状态承载真实照明，无BE，5刻计划任务失去来源清零；空气仍专用光照方块，不替换支架或液体/机器。旧外观资源保留。
- 10项服务端检查build/lens-adjacent-final-tests.log，真实内侧点击两轴/两侧、单柱/重复拒绝、消耗/掉落/潜行取回、连续两列保留/照明/接力/拆柱复原及原光路回归。38项实际光影客户端通过build/lens-adjacent-client.log及build/lens-client-shader/lens-client-result.txt，已查看双连续柱夹装截图，包含重开世界与真实光照清理。未修改用户存档。完整离线构建build/lens-adjacent-build.log，正式包一致性build/lens-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 引力透镜水平安装、真实光照与衰减接力（2026-11-15）

- 用户确认10格内可加透镜接力，亮度起始15、每向下1格减1、接力后继续衰减。保留原引力透镜物品ID/64堆叠/已确认像素贴图，升级BlockItem；浮光透镜保持原样，无新增配方/物品说明。两根同高度相对浮光支架之间留一格放置，东西/南北安装轴，镜面始终水平；模型细臂伸至支架，支架仍仅单根竖柱。缺支架不能放置，拆除所需支架后透镜掉落。
- lens包按实际竖直光路计算，白天/天空光维度且上方完全露天起始15；每段最多10格，正下方1～10格透镜重新汇聚而不恢复亮度，14格亮度1、15格归零。方块/液体含玻璃均遮挡。实体每5刻有界检查，利用高度图，不周边扫描、不强载区块。支持缺失在邻居更新和ticker都检查；未加载邻居不误判拆除。
- 专用lens_light无物品/掉落/碰撞/外观，只替换空气，真实原版光照引擎发光，5刻保存计划任务按实际来源自清理；不覆盖液体/其他方块/原版光源。不可用Properties.air，原版空区段会拒绝写入。拆除来源立即清理，下游/夜晚/遮挡最多5加载刻更新，未加载不操作。小包同步段长/接力，亮度方块状态同步；独立满亮深度遮挡lens_beam材质，Iris精确放行并跳过阴影阶段。
- 9项独立服务端GameTest全部通过build/lens-final-tests.log，含真实BlockItem放置、两轴/缺支架/掉落、真实光照、两次接力、10/11格边界、夜晚、遮挡恢复、支架/来源清理、孤立光照计划任务、实体NBT恢复、未加载不强载及液体/原版光源保护。普通实际客户端31项通过build/lens-client.log，已查看白天接力/夜晚截图。完整离线构建build/lens-build.log；1541项正式类/资源逐字节一致、已确认两透镜与支架外观保留、无测试类，build/lens-package.json及三个verify脚本。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未修改用户存档。
- 实现与使用边界见docs/designs/lenses/gravitational-lens-gameplay.md。光影副本使用Iris/Sodium及用户当前ComplementaryUnbound+Euphoria，36项实际客户端检查最终全部通过build/lens-client-shader.log及build/lens-client-shader/lens-client-result.txt，已查看白天接力/遮挡/夜间截图；真实退出重开世界后亮度/光束/照明恢复且再次拆除无残留。测试程序曾有渲染回调重入和缺正常断开请求的退出等待问题，均修正后通过，正式代码不含测试类。

## 浮光支架单根外观正式写入（2026-11-15）

- 用户确认写入v2单根立柱。注册ae2ts:shimmering_support浮光支架/Shimmering Support，静态普通方块及物品，默认64堆叠，创造栏紧接浮光透镜。正式贴图、单杆模型、无方向状态及立体物品模型逐字节采用docs/designs/shimmering-support/v2_single_post。
- ShimmeringSupportBlock直接继承Block，无水平连接属性或侧臂，固定竖直上下接长，相邻横向仍独立；选择/碰撞均Block.box(7,0,7,9,16,9)，等同原版无连接铁栏杆，端面遇上下同类时隐藏。银白/浅金/青白静态16×16，无动画/方块实体/ticker/AE节点/功能/配方/额外物品说明。与原版铁栏杆同普通镐采掘要求，掉落自身。
- 两项真实GameTest通过build/shimmering-support-tests.log：全部64种六面相邻组合均无连接扩张，碰撞及选择框与原版单根铁栏杆一致，邻居更新后保持、无方块实体、木镐正确采掘/单个掉落/64堆叠。覆盖旧仅候选未写入状态。未启动实际客户端或修改用户存档。
- 完整离线build日志build/shimmering-support-build.log，正式类/资源和候选一致性核验build/verify-shimmering-support-package.py及build/shimmering-support-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 浮光支架仅单根上下连接修订（2026-11-15）

- 用户纠正不能转角或横向连接，只能单根连接，仅碰撞体积参考铁栅栏。最新候选docs/designs/shimmering-support/v2_single_post为固定竖向单根立柱、上下接长，水平方向相邻各自独立，无侧臂/横杆/转角/十字。不沿用v1原版multipart连接规则，覆盖下文v1连接与模型复用描述。
- 已读取Minecraft1.21.1实际IronBarsBlock/CrossCollisionBlock源码，原版无水平连接形状为Block.box(7,0,7,9,16,9)，宽深各2/16格、高1格。候选实体单杆模型与此范围一致，银白杆身、浅金束环、青白中段，16×16静态贴图，无新增动画。
- design.py校验单元素范围、水平邻居不添臂、上下接合，已查看appearance-preview.png（单根/三格上下/横向独立摆放）。仅设计修订，未注册或修改正式资源/JAR，未启动游戏。

## 浮光支架铁栏杆模型外观候选（2026-11-15）

- 用户要求以原版铁栅栏模型为参考设计浮光支架。候选docs/designs/shimmering-support/v1_iron_bars读取本地Minecraft1.21.1真实iron_bars六组件模型与multipart连接条件，保留全部几何/UV及16种水平连接组合；16×16贴图逐像素透明遮罩与原版一致，银白杆身、浅金横向接点、少量青白亮纹。静态cutout，不添加发光渲染或粒子。
- design.py生成候选六模型、方块状态、物品模型、贴图及基于真实面/UV投影的appearance-preview.png，含原版对照、连续、单根、转角、十字连接。几何/透明遮罩/16连接态校验通过，预览已查看。reference目录仅本地原版参考，不进入模组包。
- 仅外观设计，未修改正式注册/资源/JAR，未定义功能或配方，未启动游戏。此前“先写入”授权针对两种透镜，不扩大为本次支架写入。

## 引力透镜与浮光透镜正式写入（2026-11-15）

- 用户要求“先写入”。注册普通物品ae2ts:gravitational_lens引力透镜/Gravitational Lens与ae2ts:shimmering_lens浮光透镜/Shimmering Lens，默认64堆叠，创造栏紧接熵，按引力→浮光排列。
- 正式16×16静态透明贴图和minecraft:item/generated模型逐字节采用docs/designs/lenses/v1_pixel已确认候选。不添加功能、配方、动画或额外物品说明；覆盖旧仅候选/未写入状态。
- 完整离线build通过build/lenses-build.log；build/verify-lenses-package.py核对全部正式类/资源、两种贴图/模型与候选相同、中英文名称、注册及创造栏无重复、无测试类，结果build/lenses-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未启动游戏或修改用户存档。

## 引力透镜与浮光透镜物品外观候选（2026-11-15）

- 用户要求设计两种物品。候选源docs/designs/lenses/v1_pixel：16×16原创静态透明像素贴图与item/generated候选模型，参考现有空间水晶、卢克斯水晶和引力弹弓的银灰/蓝紫/浅金配色。
- 引力透镜采用银灰厚环、深紫镜心、绕暗心弯折的双光弧与青白接点；浮光透镜采用浅金细框、半透明青白镜面、分段斜向反光。无泛光/粒子/动态资源。preview.png含最近邻放大与1×/3×物品栏示意，已查看；design.py校验尺寸/透明边距/资源输出。
- 仅外观候选，未修改正式注册/资源/配方/JAR，功能与配方未定义，未启动游戏。模型与英文名为候选，不代表物品已写入。

## 原版装配室与处理器成品瞬发适配（2026-11-15）

- 用户确认原版分子装配室/压印器处理器成品。装配室瞬发现在在原生ticker产物完成后刷新真实供应器返还缓存，并用原执行器继续实际投料；每轮最多32次，保留共享投料预算、耗能、暂停/取消、容器返还、事件与原生动画。不恢复CPU内部工作台算术产物，超大工作台仍分批完成。后续实际投料登记新机器，替换机器继续生效。
- 原版供应器sendList按真实sendDirection及同维度相邻目标共同归属，修复128份处理器样板部分入机/其余暂存时瞬发无法结算。压印上下槽按真实INSCRIBE非消耗模板识别，不依赖完整getTask；等比例压印样板原子记账，可核对已产1个与剩余127份，保留模具/命名模板及未知物品。共轭原生相邻缓存与其远程缓存均纳入，其他目标缓存不动。
- 修复前3个新装配用例失败build/vanilla-instant-before.log；中间版明确复现暂存处理器失败build/vanilla-instant-first-fix.log。最终新7项加工作台16项通过build/vanilla-instant-final-tests.log；包含原瞬发/欧拉64项通过build/vanilla-instant-regression.log；ExtendedAE/Glodium实际附属工作台16项通过build/vanilla-instant-addon-tests.log。缺可选模组条件项按原测试跳过，不声称全部附属覆盖。旧2000金块测试改真实装配有界完成并验证18000金锭。
- 独立实际客户端16项通过build/vanilla-instant-client.log及build/array-physical-client/array-physical-result.txt：普通/Exact远程各40原木→160木板，收到真实原生动画；原版压印先产1个处理器再点击，128成品准确入网且机器/供应器无残留。截图未对准装配室，不作为动画外观验收。未修改用户存档。详情docs/vanilla-instant-crafting-2026-11-15.md。
- 完整离线build及成品核验日志build/vanilla-instant-build.log、build/vanilla-instant-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar，保留既有光影/元件/神秘农业修复。

## 神秘农业作物精华实际入网（2026-11-15）

- 用户截图硫作物紧邻时间接口但无精华。真实MA8.0.29/Cucumber8.0.16复现：MysticalCropBlock/InferiumCropBlock覆写Java getDrops，无作物掉落表；旧表读取空。新增可选MysticalCropProducts从真实Crop公开定义读取精华/种子及启用的肥料精华分支，Inferium专有覆写不产肥料精华；不按ID猜产物、不抽随机掉落、不改变作物/世界掉落、无硬依赖，入口按类缓存。
- 共用三型块状接口原扣费/每类产量/满仓保留/冻结流程，范围仍同高度紧邻四格，时间备货截图已由用户撤回、不改。修复前新增5项全失败build/mystical-crop-before.log；最终独立MA5项通过build/mystical-crop-fixed.log，无MA原版8项通过build/mystical-crop-vanilla-regression.log。混合组和一轮边界时序失败如实记录docs/mystical-crop-compatibility-2026-11-15.md，不宣称所有特殊附属作物覆盖。
- 独立实际客户端15项通过build/mystical-crop-client/mystical-crop-result.txt：两株0%硫作物实际扣600 B、硫精华/种子/肥料精华各2000进真实物品盘，原生终端显示并取出64后1936；已查看sulfur-essence-terminal.png和sulfur-essence-extracted.png。未修改用户存档。
- 完整离线build及正式类/资源一致性见build/mystical-crop-build.log、build/mystical-crop-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar，保留前轮合成/光影/元件修复。

## 时间阵列工作台合成恢复真实装配投料（2026-11-15）

- 用户要求修复“木板数量增加但分子装配室不收料/无动画”。移除普通/Exact批量及可复用工具CPU内部结算；瞬发不再拦截工作台投料或凭空完成待执行行，实际provider.pushPattern后等待机器产物。覆盖旧工作台65536算术批量/整行瞬发规则，保留Euler每刻256次共享物理投料预算。
- 瞬发仅对已证明属于该任务、物品未变化且同网在线的单腔装配室调用真实ticker，最多10次一步调用且首个物品变化停止，保留升级能耗、配方事件/容器、原生动画和共轭远程回收；未知/多线程装配器及矩阵由设备自身加工，不宣称已加速。Exact优先使用任务内返还材料再取无限来源缺额，其他加工瞬发保持。
- 无附属23项通过build/array-physical-dispatch-tests.log；含ExtendedAE的独立16项工作台/矩阵通过build/array-physical-addon-tests.log。首次附属整组旧欧拉符号存档180刻超时，详情docs/array-physical-dispatch-2026-11-15.md，不声称该压力项在附属环境通过。实际独立客户端10项通过build/array-physical-client/array-physical-result.txt，普通/Exact瞬发各40原木→160木板且收到真实动画包；已查看normal-assembler-animation.png、instant-assembler-animation.png。未修改用户存档。
- 完整离线build通过build/array-physical-dispatch-build.log；1512项正式类/资源一致且无测试类build/array-physical-dispatch-package.json，保留既有光影/元件修复，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 超时空元件与 MEK 物流管道现场复核（2026-11-15）

- 用户明确为两个ExtendedAE超大接口通过MEK物流管道抽取。只读存档新的世界 (2)：源(16,-60,-22)配置1000原木，目标(16,-60,-20)无配置，两网独立；终极物流管道源侧WEST已PULL。
- 独立存档副本、用户附属及配置（无Sodium/Iris）真实客户端10项PASS，build/spacetime-cell-mek-destination.log与build/spacetime-cell-client/saved-cell-result.txt。9.2E时源实际补货1000，管道侧模拟/实际取64成功；目标无配置时真实网络原木3640→4152且缓冲0，副本改保留后管道实际送入1024。取盘同菜单及重开原木/元件均0。已查看插盘截图，未修改原存档。
- 本轮未复现用户原会话卡住或幽灵库存，不宣称已修复；无正式逻辑改动/无重新打包，保留上轮成品。详情docs/spacetime-cell-mek-audit-2026-11-15.md，测试类不进入成品。

## 超时空元件混合普通盘后终端物品消失（2026-11-15）

- 用户截图元件标记已保存，独立测试复现：Long.MAX_VALUE虚拟库存后继续累加普通盘同物品会溢出负数，终端按无库存移除。旧元件自身补剩余额度无法覆盖后枚举普通盘。SpacetimeCellInventory直接set虚拟上限，新增SpacetimeCellNetworkMixin在NetworkStorage枚举结束对当前直接挂载/原生DriveWatcher中的本模组元件重新设上限；保留递归防护，无全局KeyCounter改变或世界/节点扫描，其他键和真实存取路由保持。
- 修复前新增混合用例明确失败build/spacetime-cell-before.log；修复后4项GameTest全通过build/spacetime-cell-fixed.log，含顺序/正负优先级/包装/移除/负数归一、原63标记/存档/真实工作台驱动器回归。
- 独立实际客户端11项通过build/spacetime-cell-client.log：真实网络包显示原木/铁锭各Long.MAX_VALUE和钻石7，GUI点击取64原木保持虚拟数量，同菜单取下元件恢复64/20/7、重插/重复元件/重开正常。已查看build/spacetime-cell-client/cell-{mixed,removed}-terminal.png，显示9.2E及真实有限数量。未修改用户存档，不声称全部第三方驱动器/跨网包装验收。
- 完整离线构建build/spacetime-cell-terminal-build.log；正式类和资源一致、无测试类核验build/spacetime-cell-terminal-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar，保留前轮动画修复。说明docs/spacetime-cell-terminal-2026-11-15.md。

## 时间坍缩力场与维度立方动画光影兼容（2026-11-15）

- 用户要求两者也适配光影。真实隔离结构复现维度立方开光影后内部动画消失、静态外框仍在；共用Iris精确放行增加ae2ts:hollow_structure，保留阴影pass跳过、缓存VBO、原有一阶内环/二阶笼架及24连杆动画与Sodium精确隐藏。未改用户Iris配置。
- 力场原生实体材质可见但存在不同光影明暗/涟漪亮度差异。新增TimeCollapseFieldMaterial与ae2ts:time_collapse_field无光照颜色材质，黑球写颜色/深度，光环/两倾斜旋转弧/贴地涟漪普通透明混合、只写颜色且检查深度，同样仅正常pass放行。原颜色/透明度、球面及地形缓存、波形/成型/传送保持，无新扫描或粒子；光影雾、曝光、泛光仍可改变最终效果，不承诺不同光影像素一致。
- 独立实际客户端14项通过：Sodium0.8.13/Iris1.8.14-beta.1，用户同款ComplementaryUnbound_r5.9.3 + EuphoriaPatches_1.10.5、BSL_v10.1.1、ComplementaryReimagined_r5.9.3及关闭光影；真实一/二阶成型同步、43格力场消耗及半径、损坏全部静态内环恢复、修复二阶动画。build/field-hollow-shader-fixed.log；修复前/后截图build/field-hollow-shader-before与build/field-hollow-shader-client，已查看三光影、无光影、一阶/损坏截图。
- 无Sodium/Iris实际客户端14项通过build/field-hollow-vanilla-client.log，已查看两种结构截图。全部测试在独立世界，不改用户存档，不声称全整合包/所有光影版本验收。说明docs/field-hollow-shader-compatibility-2026-11-15.md。
- 完整离线build通过build/field-hollow-shader-build.log；1512项正式类/资源一致、无ClientChecks等测试类、四种私有程序精确放行及新shader入包，build/field-hollow-shader-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 空间阵列原存档成型与Iris私有材质屏蔽修复（2026-11-15）

- 用户图为114514世界run/saves/新的世界 (2)，空间端口(54,-9,-29)。只读核对26格合法（六核心/12样板/8中天）、11880外壳零差异。独立副本无重建即loaded/shell/formed=true、online=false，客户端formed=true；不是搭法错误，不套时间阵列7层规则。
- 原版正常，同款Sodium0.8.13/Iris1.8.14-beta.1及ComplementaryUnbound_r5.9.3 + EuphoriaPatches_1.10.5复现私有结构/特效完全隐藏。Iris allowUnknownShaders=false屏蔽自定义材质，真实结构又已按动画隐藏。SpatialShaderCompatMixin仅放行两个ae2ts空间私有材质的正常pass，阴影仍跳过；无Iris自动跳过可选注入，未修改用户配置，不放行其他材质，保留缓存VBO/动画/深度规则。
- 修复后同款光影实际副本画面恢复并已查看build/spatial-player-client/spatial-later.png，build/spatial-player-shader-fixed.log；无Iris副本状态/画面回归及完整离线build通过build/spatial-player-final-build.log。1508项类资源包内一致build/spatial-player-package.json，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。详细docs/spatial-player-formation-2026-11-15.md。副本未加载全部用户AE附属，不声称实时原会话恢复；未修改原存档。离线需另行接入供电及有频道的AE网络，成型不依赖在线。

## 递归时间阵列 Sodium / Iris 光影兼容（2026-11-15）

- 用户截图中的圆环锯齿已在截图相同区域副本复现。只读定位ATM10“新的世界”存档、allthemodium:mining维度，玩家(-163.7457,262.6132,864.2607)、端口(-184,254,820)。原结构完整；测试仅复制该区域到独立主世界，不改原存档，不声称全ATM10/原维度运行验收。
- Sodium 0.8.13区块编译绕过renderBatched，导致静止和动画圆环重复绘制。新增客户端可选@Pseudo SodiumMovingStructureMixin接入renderModel，共用既有精确隐藏缓存（含时间/空间/空洞，但本次实机仅验证时间）。无Sodium自动跳过，无新增硬依赖/扫描/逐帧重建；原缓存和区段刷新预算保持。
- 圆环和多面体实体外壳从beaconBeam换原生entitySolid，透明外壳entityTranslucent，防止光影按信标处理引起暗纹丢失/过曝；星轨与轮廓保留发光。三光影实机11项通过，Sodium0.8.13/Iris1.8.14-beta.1、Complementary Reimagined及Unbound r5.9.3、BSL v10.1.1；2016格隐藏/缺损全恢复/修复同步通过，已查看截图。无Sodium/Iris实机8项通过，build/shader-compat-vanilla-client.log。
- 旧cube-animation-client测试因过时“Original inner capacity formula changed”断言停止，未声称旧全套通过；新原图副本显隐回归通过。细节docs/shader-compatibility-2026-11-15.md。完整离线build通过build/shader-compat-build.log，1506项正式类/资源包内一致且无测试钩子build/shader-compat-package.json；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未覆盖所有光影及第三方渲染器版本。

## 访问端口查询瞬发执行单元（2026-11-15）

- 用户要求瞬发执行单元可在访问端口查询。核心信息页标题右侧新增单元图标、实际安装数/4和状态；悬停显示名称、精确安装数与现有解锁规则。服务端只统计内部20格，缺损/非法核心时仍显示真实数量；同步不足4个、核心不支持、超过4个、结构未成型、离线及已解锁，不要求已有合成任务。保留原三类单元加减操作，查询栏不增加插入/拆除功能。
- 隔离实际客户端7项通过，包含真实打开信息页、4/4解锁、同菜单3/4实时更新、5个超额、不支持核心、缺损和离线；build/port-instant-query-client.log，结果build/port-instant-query-client/port-instant-query-results.txt。已查看port-instant-query-ready.png和port-instant-query-three.png，无重叠；未修改用户存档。
- 完整离线build通过build/port-instant-query-build.log；1505项编译类与处理后资源包内一致且无测试类，build/port-instant-query-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 阵列工作台瞬发与批量合成修复（2026-11-15）

- 用户反馈递归时间熵增阵列木板大订单瞬发不推进、普通合成缓慢。瞬发工作台路由现共用阵列装配器识别，接受真实成型在线ExtendedAE/EAEP集成矩阵；实际扣料前验证编码配方及真实产物。四瞬发单元、逆转/欧拉核心、任务归属权限保持。
- 无容器/无返还工具工作台配方新增算术批处理，普通/精确订单共用实际材料、能源及池共享额度；欧拉每刻最多65536次逻辑合成，物理加工投料仍256笔，有限核心保留实际并行和三刻窗口。工具耐久及容器仍走原验证路径。超long整行瞬发保留精确账本及真实无限来源复核，来源移除暂停；不宣称任意加工机无限吞吐。
- 基础21项、实际ExtendedAE矩阵16项、原瞬发回归36项分别通过（含共享欧拉回归；无附属时矩阵条件用例跳过，不合计去重数）。日志build/array-workbench-tests.log、build/array-workbench-addon-tests.log、build/array-workbench-instant-regression.log。覆盖262144木板单tick批量、真实按钮、1e65536瞬发与来源移除、双子任务共用额度、缺能、暂停、缺损、多级链、有限核心及真实矩阵拆除。未启动客户端，不声称截图实测；未修改用户存档。
- 完整离线build通过build/array-workbench-build.log；1505项正式编译类/处理后资源包内逐字节核验且无测试类，build/array-workbench-package.json。成品build/libs/ae2ts-1.0-SNAPSHOT.jar；说明docs/array-workbench-crafting-2026-11-15.md。

## 三接口目标拆除后清除向量连线（2026-11-15）

- 时间/追赶/超越三个方块接口共用VectorConnections：已加载目标变为空气后断开对应连接，移除目标行设置/扫描游标，刷新工作订阅、几何、包围盒并保存同步；源端口编号占位和其他端点保留，新编号不复用。原地放新方块不自动接回，覆盖旧“拆除后按坐标自动恢复”规则。
- 清理在方块原ticker中、在线检查之前运行，断电/双拒绝也生效；每世界刻最多8端口轮转核验、同刻去重，批量变更只刷新一次。未加载区块不是拆除，保留端点、不强载。片状原本无向量连线，行为保持。
- 客户端渲染用编号→目标缓存作常数查询，只检查已记录目标；目标空气更新到达即隐藏线段、双向箭头及两个文字标签，不等待断开同步。无每帧几何重建或周边扫描。服务端清理后旧存档和同步不复活旧线。
- 隔离51项GameTest通过（含三型拆除/离线/拒绝/同目标六面/其他目标/未加载/编号/NBT/包和原传输），build/vector-target-removal-tests.log。旧VectorModeGameTests材料守恒检查从单输入槽改为按TimeEngraverBlockEntity.inputSlot汇总六真实输入，匹配现有六槽布局，未改机器功能。
- 隔离实际客户端10项通过，build/vector-removal-client.log；已查看vector-before-removal.png与vector-after-removal.png，三型连线清除且放回木桶不恢复。未修改用户存档。完整离线build及包内一致性见build/vector-target-removal-build.log、build/vector-target-removal-package.log；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 共轭供应器标记栏合并与附属兼容检查（2026-11-14）

- 普通/扩展共用机器标记面板延伸AE原生左侧工具栏，左右边框一致，随可见按钮高度排列；FakeSlot和JEI排除区保持。隔离实际客户端10项通过，已查看build/provider-ui-client/provider-{base,extended}-merged.png。
- 标记名单改为数据包可扩展的29项可选方块标签ae2ts:conjugate_work_machines；新增水晶科技蚀刻/粉碎/磨具/熵变回收、闪电模拟/装配/催生成品槽回收及本模组装配单元output-only回收。只从成品视图取样板产物，投料遵守公开入口/侧面规则。
- 闪电科技分子装配变体、EAE灌装机远程任务保留产物供回收，避免推入邻接机器；NBT保存路由。灌装机仅isDone后回收。未知API回退公开能力，无附属硬依赖。
- 108项隔离服务端GameTest通过，build/provider-compat-tests.log；普通/扩展、真实投料与回收、灌装配方、AE/EAE/闪电装配、满网/重载/锁定/断网及原供应器回归。量子装配器自行取料，催生器未认可通用投料探针，不能宣称完整远程投料；Pigmee催生器不暴露AE节点，未纳入。集成矩阵不当加工接收器。详细逐项结果docs/designs/conjugate-provider-compatibility/audit.md，不声称支持全部未知附属或测试所有配方。
- 完整离线build通过build/provider-compat-build.log；包内一致性见build/provider-compat-package.log，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。未修改用户存档。

## 网络访问点逐条启停开关（2026-11-14）

- 用户要求把每条“应用”改成√/×点击切换。64条规则现各自具有enabled状态：绿色√启用、红色×停用，保留银灰按钮及原布局，停用不删标记/条件/数量。实际网络匹配跳过停用条目，其他规则和缓存页放行/删除保持。服务端菜单检查距离、权限、身份和索引，关闭菜单不能切换。
- 移除手动应用后数量编辑停顿8游戏刻或失焦自动保存；点击条件或启停也提交有效数量，自动保存不改变开关。按钮读服务端同步状态，不靠客户端假开关。Enabled0～63随方块NBT及拆除物品保存；旧存档缺字段默认true以保留原有规则。
- 13项服务端GameTest通过，新增真实入库/出库停用与恢复、独立规则、末行开关、原数据保存及旧NBT默认启用、关菜单拒绝，日志build/network-request-toggle-tests.log。隔离客户端47项通过，包含真实点击红×/绿√、自动数量保存及原滚动/缓存/Jade回归；已查看network-request-toggle-disabled.png和network-request-menu.png，日志build/network-request-toggle-client.log。完整离线build和32项包内一致性核验通过，日志build/network-request-toggle-build.log；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。不修改用户存档。

## 网络访问点32条规则与资源缓存页（2026-11-14）

- 用户确认请求进入/请求输出各32条独立规则。界面320×272，单条由原多行卡片改紧凑单行16×16标记、数量、符号和应用；每侧显示6条，滚轮和拖动滚动条独立访问全部32条。隐藏格不参与客户端悬停/JEI投放，编辑与滚动位置跨页保留。按钮保持银灰，无新增物品说明；Jade和GUI在线状态保持。
- 右上角缓存/返回按钮切换同菜单缓存页；6个可见只读资源图标、实际缓存数量、绿色√和红色×，支持滚轮/拖动。√本次绕过该设备进入条件实际尝试入网，保留容量不足/其他在线设备条件阻挡的剩余资源；不重新缓存复制；离线禁放行。×删除该资源缓存。真实服务端可见键令牌绑定操作，旧令牌不会指向列表移位后的新资源，仍检查菜单/权限/距离。120秒自动删除、隐藏缓存能力保持。
- 标记和缓存升级为通用AEKey，支持物品精确组件、流体及可选应用通量FE；数量用原生资源单位，缓存显示mB/FE，悬停数字显示精确值。原先两槽0/1直接保留为第一条输入/输出，版本1物品缓存自动读取，版本2通用键保存；拆除数据/倒计时保留。重复规则交集、私有缓存只收一次。标记键只在改变后重算，网络传输不逐次解码64个包装。
- 12项真实服务端测试通过（含应用通量实际FE单元、32号双向规则、独立第二物品、流体无物理容量保留、手动放行/删除、失效令牌、旧NBT、跨网与原终端回归），日志build/network-request-multi-tests.log。旧拆除检查改为等待AE网络拆分后读取实际存储网，避免使用已失效网络对象。
- 隔离客户端43项检查通过：真实右键、末行标记/数值、独立滚轮/拖动、JEI可见格、缓存物品/流体图标、实际放行/删除、缓存滚动及Jade在线/断电离线；截图位于build/network-request-client/network-request-{multi-rules,cache,cache-scrolled,menu}.png，日志build/network-request-multi-client.log。不修改用户存档。完整离线构建日志build/network-request-multi-build.log，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 网络访问点简化说明、Jade状态与银灰按钮（2026-11-14）

- 用户要求删除截图中的缓存说明、显示设备在线情况并将按钮改银灰。移除缓存栏悬停说明及双语cache_hint，保留真实缓存数量/清理倒计时；两个比较和两个应用按钮改银灰底、深灰文字，悬停提亮与键盘焦点描边，沿用原生按钮事件。界面布局、规则和方块材质保持。
- 可选Jade插件注册NetworkRequestBlock/BlockEntity，服务端读取真实node.isActive()同步设备在线/离线；客户端无数据时不声称在线，不依赖未同步客户端节点。GUI原有在线显示保持。
- 隔离实际客户端32项检查通过，包含真实右键、数量应用、比较切换、虚拟标记拖入、缓存同步，以及Jade真实服务端在线数据/断电后离线数据和本地化提示。已查看network-request-menu.png、network-request-jade-online.png、network-request-jade-offline.png；日志build/network-request-ui-client.log。不修改用户存档。完整离线build与成品一致性核验完成，核验新增Jade插件类；成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 网络访问点真实右键崩溃修复（2026-11-14）

- 用户右键崩溃，真实报告`run/crash-reports/crash-2026-11-14_22.03.25-client.txt`和latest.log显示`IllegalArgumentException: Menus must be opened on the server`，调用链为客户端预测`NetworkRequestBlock.useItemOn → open → MenuOpener.open`。旧open漏判逻辑侧；现明确仅非客户端Level的ServerPlayer调用MenuOpener，客户端仍正常返回交互成功等待服务端菜单包。空手和手持路径共用该检查，不改规则/库存/材质。
- 旧客户端检查直接在服务端调用MenuOpener，未覆盖真实右键；现改为客户端`MultiPlayerGameMode.useItemOn`执行实际包与预测，验证手持、关界面再次手持、空手均正常打开。隔离客户端测试已完成且无FAILED，日志`build/network-request-right-click-client.log`，结果`build/network-request-client/network-request-client-result.txt`。重复测试会先清除隔离测试方块旧缓存，避免旧缓存污染固定300预期；不修改用户存档。
- 完整离线build通过`build/network-request-right-click-build.log`，27项成品一致性核验通过；成品`build/libs/ae2ts-1.0-SNAPSHOT.jar`。修复仅一处开菜单条件，既有服务端传输规则不变。

## 超时空网络访问点功能正式写入（2026-11-14）

- 用户授权安装前后双面驱动器候选并定义全网进出规则。注册`ae2ts:spacetime_network_access_point`，名称超时空网络访问点；16×16五张正式纹理和模型来自`docs/designs/spacetime-network-access-point/v5_front_back_drive`，前后同纹，铁镐掉落自身、水平朝向，不添加配方或物品说明。覆盖旧“仅候选/未写入”。六面真实AE节点，需1频道，自身常驻1AE能耗；未在线/拆除/卸载/换网无旧网规则残留。
- 右键280×220原生AE双栏界面，请求进入/请求输出各一个真实虚拟标记（精确物品及组件/NBT）、非负long阈值、比较符号和应用按钮。用户确认按数学含义≥/=/≤。进入侧按入库后的数量：≤限制到上限，=精确补足，≥本批实际入库后足够才放行；超出/不满足部分进入私有缓存。输出侧按每次请求前实际网络数量判断，符合才允许整次取料，并非保证输出后仍保留阈值。未标记物品保持原行为，只规则物品键，不扩展FE/流体/时间。
- `NetworkRequestStorageMixin`包裹真实AE NetworkStorage insert/extract，模拟和真实调用均判断；模拟不改缓存/库存，等于或至少不能因物理容量不足而部分漏入。匹配规则时实时读真实库存，避免同刻缓存越限；AE递归防护保持。同网多个访问点规则取交集，冲突不放行，私有缓存只收一次。其他机器/接口/样板供应器通过AE该入口调度均受限；不承诺阻止绕过AE直接修改存储元件的第三方逻辑。
- 缓存无Container/ItemHandler/MEStorage能力、不挂载，存储总线和漏斗无法读取；每20刻至多重试32种，符合进入规则才入库；用户明确每120秒直接删除，按2400加载游戏刻执行。缓存及倒计时NBT保留，卸载暂停。每种long/最多256种，满时退回发送者，网络本身容量不足的规则允许部分也由发送者保留。正常拆除单个带缓存/配置/倒计时数据物品，不海量掉落，不重置删除时间。
- `build/network-request-test.gradle`十项服务端GameTest通过（四项新测试及六项终端回归，未安装应用通量的FE专项按缺模组跳过），包括实际双向调度、SIMULATE、等于/至少/上限、物理容量不足、真实样板供应器来源、多规则交集/冲突、跨网不泄漏、缓存隔离/删除/大数/NBT、菜单及非法请求。日志`build/network-request-tests.log`。
- 独立测试存档副本客户端19项通过，含真实模型、双栏标记位置、数量应用真实原生包、比较符号切换、物品列表拖入、在线状态/缓存/倒计时同步；已查看`build/network-request-client/network-request-menu.png`和`network-request-world.png`。过程中曾因仅等40帧早于服务端同步而误判，改为真实时间等待后通过，正式按钮采用原生事件。未修改用户存档。
- 实现`src/main/java/org/ae2ts/ae2ts/request`，规则说明`docs/designs/spacetime-network-access-point/implementation.md`；构建日志`build/network-request-build.log`，成品检查脚本`build/verify-network-request-package.py`逐字节核对正式类、双语、菜单、方块资源及已确认纹理、无测试类。成品`build/libs/ae2ts-1.0-SNAPSHOT.jar`。

## 库存终端删除冗余历史提示（2026-11-14）

- 用户圈出设备图标旁“历史记录（当前无传输）”要求删除。设备行不再绘制状态文字，整行悬停也去掉历史/状态说明；保留设备图标、中部定位针、累计/速率和悬停设备名/位置/完整数量。定位灰针及不可定位原因、失效来源过滤、真实账本与累计均保持。覆盖旧的设备行显示历史状态规则。
- 完整离线build通过，日志`build/spacetime-flow-clean-label-build.log`；29项包内一致性核验通过，成品`build/libs/ae2ts-1.0-SNAPSHOT.jar`。本次仅删显示文字，未重启客户端或改用户存档。

## 库存终端逐行设备定位（2026-11-14）

- 用户要求每行中间添加参考镂空定位针，点击对应设备高闪10秒。输入/输出每条明细中部现有7×9像素青蓝定位针，11×11点击区；状态文字预留宽度、数字必要时缩放，保持280×232。无可定位设备地址、其他维度或未加载来源显示灰针不可点，折叠与翻页保持。
- 服务端通过原AE菜单动作接收稳定来源ID和图标，核对当前菜单/权限、已同步可见行、真实账本与现存方块/片状安装面，拒绝伪造、过长、失效或已拆除来源，不接受客户端坐标。`TerminalFlowLocation`复用原位置身份核对，不加载区块；移除行过滤与累计保留规则不变。
- 只向点击玩家发送单个青蓝3像素透视线框，每500ms明灭，按真实时间持续10秒。关菜单后继续；重复定位覆盖旧位置并重新计时，目标卸载/移除/替换、换世界/断线清除。片状高亮宿主方块并核对安装面。192格/视锥裁剪，无范围扫描/粒子，与搭建受阻红标独立。实现`TerminalFlowLocatorNetwork/Highlight`，双语提示齐全。
- 六项真实服务端GameTest通过，新增可见片状地址/面、包往返、伪造/畸形/超长/关菜单请求拒绝、移除前同步竞态、方块身份与跨维/未加载拒绝；`build/spacetime-flow-locator-tests.log`。隔离实际客户端62项通过，含原生点击发包、普通方块/FE片状定位、关界面继续、实际10秒清除，已查看`spacetime-flow-locator-menu.png`、`spacetime-flow-locator-world.png`与FE定位界面；`build/spacetime-flow-locator-client.log`。完整离线build及29项包内一致性通过，成品`build/libs/ae2ts-1.0-SNAPSHOT.jar`。未修改用户存档。

## 库存终端移除失效来源行（2026-11-14）

- 用户要求不要显示已移除设备的历史坐标/历史提示，直接移除。界面在分页前过滤确定已拆除/替换的来源，因此其图标、坐标悬停、历史提示和占用页同步消失；总累计与真实账本保留。未加载位置不当作设备移除。覆盖下文“已移除历史行仍展示”规则。
- 为保证跨页移除后分页正确，菜单对记录来源的已加载目标做身份核对；不强制加载区块，不扫描网络或世界范围。原有每刻GUI同步、两刻世界显示与输入正绿/输出负红保持。
- 六项服务端GameTest通过，包含源片状拆除下一刻明细/坐标消失、分页归一且总累计保留，日志build/spacetime-flow-removal-tests.log。完整离线build及包内一致性核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。本轮不重复启动客户端。

## 库存终端及时刷新与历史设备状态（2026-11-14）

- 用户反馈FE速率为零及来源坐标(-9,-60,-33)设备已不存在。原逐设备行为保留历史累计但无状态说明，不能将累计行当作仍在供能的证据。可见行新增实时状态：当前有传输、历史闲置、设备已移除、位置未加载；检查该行真实维度/宿主坐标/片状安装面/物品身份，卸载不判拆除，不加载区块。累计不删除，最近20刻速率正常过期归零。
- 界面每游戏刻检查变化，世界面板从20刻改为2刻节流比较同步，无变化不发包；不改20刻滚动统计窗口、网络传输或真实FE生成。仅最多四个可见行查询当前方块/片状身份，不扫描网络或世界。片状记录坐标指承载线缆方块及安装面。
- 六项真实服务端GameTest通过，新增菜单不重开、交易后三刻世界库存/净量刷新、供能片状拆除下一刻标历史且保留累计、速率归零；build/spacetime-flow-sync-tests.log。独立客户端54项既有回归通过，已查看历史移除标签及FE实况，build/spacetime-flow-sync-client.log。完整离线build/成品一致性核验通过。未修改用户存档；磁盘存档快照在该坐标为空且FE账本尚为空，不能据此重建用户截图时的实时历史，不声称该坐标仍在供能。

## 库存终端FE资源适配（2026-11-14）

- 用户反馈标记FE后显示通用包装名、世界图标消失及库存/吞吐为零。标记由GenericStack.fromItemStack解包得到真实AEKey，匹配/库存读取/NBT恢复/世界流同步改为通用资源键，保留普通物品精确NBT比较。相同FE资源的包装数量变化不清零账本，不把通用包装物品当FE统计。
- 世界渲染通过原AEKeyRendering分发到应用通量能量图标，GUI名称用实际资源名；FE累计/库存显示FE，速率显示FE/s。输入正绿/输出负红、净量输入－输出、青蓝底和设备图标保持。正式实现不直接加载应用通量类，应用通量仍可选，无新硬依赖，不把AE电力混算成FE。
- 含应用通量/Glodium的隔离服务端五项通过，真实FE存储元件输入12000、输出3000、库存9000、不同包装数量同键、模拟排除、存档/流同步与空闲归零；日志build/spacetime-flow-fe-tests.log。无应用通量环境五项通过（FE项按缺模组跳过），日志build/spacetime-flow-no-fe-tests.log。独立客户端54项通过，含实际FE拖入包、真实网络交易、FE图标/资源名、FE/FE/s显示与世界库存；已查看spacetime-flow-fe-open.png和spacetime-flow-world-fe.png。完整离线build及包内一致性/无应用通量类引用核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 库存终端方向更正与设备图标（2026-11-14）

- 用户更正向网络输入绿色正号、从网络输出红色负号，覆盖下文旧的独立输入红负/输出绿正规则。顶部累计、展开栏累计/速率、逐设备数值及悬停统一；净吞吐仍为输入－输出，世界库存/吞吐布局保持。
- 设备明细行名称换成10像素对应物品/方块图标，悬停保留设备名称、维度/坐标/安装面与精确累计/速率。服务端从AE节点物品外观取得注册ID，普通方块回退方块物品；片状设备优先自身图标，不显示承载线缆。玩家用玩家头、无可识别图标用屏障。客户端按ID缓存图标，不每帧遍历注册表；只同步当前可见设备行。
- 账本额外保存Icon，原有无Icon历史加载时用保存的item/block翻译键恢复；真实后续交易可补更新来源图标，不改变累计或记录身份，不读取/扫描世界。
- 四项服务端GameTest通过，增加真实终端/ME驱动器来源图标、可见行同步、NBT保留、旧历史恢复和输入正绿/输出负红检查；实际独立客户端49项通过，验证方块/片状设备图标并查看界面截图。日志仍为build/spacetime-flow-tests.log、build/spacetime-flow-client.log。完整离线build及成品一致性核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 库存终端库存与净吞吐显示（2026-11-14）

- 用户确认总吞吐按“输入－输出”的每秒净量显示，正值绿色加号、负值红色负号、零中性色；覆盖其原句两次“输入大于输出”的歧义。界面中的独立输入记录仍按用户明确要求为红色负号，独立输出绿色加号。颜色/符号仅展示，真实Ledger不改为负数。
- 世界面板保留低亮青蓝，上方物品、中央当前网络库存、靠下净吞吐，替换原IN/OUT双行。库存读取AE当前网络缓存的精确所选AEItemKey，不从账本累计推算、不抽取实物；沿原20刻节流刷新，库存变化也会触发小摘要同步。净值以BigInteger精确相减后再缩写，不把1M－1M误当零。世界包新增格式化库存/有符号净值，原记录、存档与网络行为保持。
- GUI保持280×232，顶部总输入/总输出右侧显示总吞吐；名称适当裁剪，顶部文字按列宽缩放。输入/输出总计、速率与逐设备数字及悬停均带各自符号。中英文净吞吐提示解释“输入－输出”。
- 四项服务端GameTest通过，覆盖实际预存40件、关界面库存100→70更新、净值正负零、接近大数先精确相减、超long和摘要包；日志build/spacetime-flow-tests.log。独立客户端47项检查通过，已查看真实GUI红绿符号和世界库存/正负净吞吐截图，结果build/spacetime-inventory-terminal-client/spacetime-terminal-client-result.txt。完整离线build及包内一致性核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。测试动态流量仅独立测试客户端注入，不进入成品，不改用户存档。

## 库存终端面板低亮青蓝背景（2026-11-14）

- 用户反馈青白太亮，要求改青蓝。标记后世界面板背景改为RGB(52,107,131)，输入/输出文字改浅灰青以保持对比；安装脚本及正式纹理同步。覆盖下文青白背景，仅改面板配色，功能与未标记/断电外观保持。
- 独立客户端44项检查通过，已查看青蓝版本实机截图；完整离线build及包内一致性核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 库存终端面板青白背景（2026-11-14）

- 用户要求背景为青白色。标记后世界面板中央40×40像素改为固定青白RGB(215,237,240)，IN/OUT文字改为深青灰以保持对比；外框、物品位置、数值、未标记黑洞、断电外观和功能保持。安装脚本同步使用同一颜色，覆盖下文“标记后深色屏”。
- 实际独立客户端44项既有检查通过，已查看青白背景世界面板截图；完整离线build及包内类/纹理一致性核验通过，成品仍为build/libs/ae2ts-1.0-SNAPSHOT.jar。

## 库存管理终端总量与世界面板（2026-11-14）

- 用户要求标记旁显示总输入/总输出，标记后终端外表参考AAE的ME吞吐量检测器。界面保持280×232，右上两行常驻总量，不受下方折叠影响；悬停可查看精确累计及速率。名称裁剪避免挤占总量。
- 实际参考本地AdvancedAE 1.6.11的ThroughputMonitorPart物品上方/吞吐下方布局，使用AE原生六向/扳手旋转与物品面板绘制。世界面板标记后换干净深色屏，上方物品，下方IN/OUT分别显示累计及每秒量，青白固定色、满亮、保留深度遮挡；无标记恢复原黑洞，断电暗屏，无额外AAE依赖，仍占1频道。不抄AAE库存净差统计，继续旁听真实成功双向交易。
- TerminalFlowDisplay仅包含标记及四个格式化摘要；20刻比较变化才通知，标记改变立即通知，不同步设备明细/整个账本。纯数值和物品种类变化动态显示不请求静态重建，有无标记切换才更换模型。BigInteger实际账本不缩小，超大数量显示科学计数以保持包/面板有界；完整值仍在界面悬停查看。TerminalFlowFaceRenderer仅客户端调用，面板新模型/纹理纳入安装脚本。
- 3项服务端GameTest通过，增加真实面板流同步、标记添加/清空重建规则、数字变化不重建、超long/1e200、空闲速率归零与小包检查；实际客户端独立FlowScreenCheck共44项通过，含新模型满亮/无染色、真实GUI和世界流同步、清空恢复，已查看完整世界面板截图。日志build/spacetime-flow-tests.log、build/spacetime-flow-client.log及build/spacetime-inventory-terminal-client/spacetime-terminal-client-result.txt。完整离线build及build/verify-flow-package.py核验通过，成品build/libs/ae2ts-1.0-SNAPSHOT.jar；未改用户存档。

## 木桶输出排查：相邻追赶接口竞争备货（2026-11-14）

- 用户截图中时间接口配置/备货1000橡木板、输入拒绝、输出时间与物品且白线有效，木桶为空。不可仅凭线色推断是木桶物品被抽回；该图实际有另一个追赶接口抽取源时间接口。
- 只读检查`run/saves/新的世界 (1)`：时间接口(-12,-60,-33)端口6输出到木桶(-11,-60,-37)，相邻追赶接口(-13,-60,-33)端口1输入BOTH连接源时间接口，且其橡木板槽开启无限按需取料。按用户相同模组和config复制存档复现：源在线/有电/频道足，自动输出已尝试但木桶0；只在副本把相邻追赶接口输入改REJECT，31游戏刻后木桶1728、源仍备货1000。竞争抽取源库存后补货导致观察上一直满备货，非木桶拒收、输入输出模式失效或缺少ticker。
- 无正式功能/传输顺序改动，不改原存档，不重复打包。建议关闭相邻追赶接口对源的输入或断开该连接。三接口真实木桶回归3项通过，`src/test/java/org/ae2ts/ae2ts/VectorBarrelGameTests.java`与`build/vector-barrel-test.gradle`，日志`build/vector-barrel-tests.log`；实际复制存档全模组/config诊断`VectorBarrelClientCheck`、`build/vector-barrel-client.gradle`，最终结果`build/vector-barrel-client/barrel-check.txt`含前后对照与PASS。诊断脚本仅测试环境，不进入成品。

## 超时空库存终端逐设备流量界面（2026-11-14）

- 用户确认左上角单格标记物品，下方“向网络输入”“从网络输出”独立折叠，并要求同时显示累计和每秒数量、列出各设备明细。现专用`SpacetimeInventoryMenu/Screen`替换原库存终端页；280×232紧凑AE背景、原生玩家背包与FakeSlot、每栏2台独立翻页，悬停显示设备维度/位置/安装面及精确数量。设备名称在客户端本地化；不添加物品描述。固定黑洞外观、通电发光、六向安装、1频道保持，旧视图元件NBT保留。
- 手持点击、Shift背包、AE原生物品列表拖入只设置单个虚拟图标，不消耗或生成真实物品。标记按AEItemKey精确组件/NBT匹配；重复同物品保留累计，换物品/清空开始新一轮。累计从标记时开始，仅当前网络在线期间记录，关界面继续；NBT保留累计与逐设备记录，重载速率归零。
- `TerminalFlowStorageMixin`仅在`NetworkStorage.insert/extract`返回后观察MODULATE实际成功数量，不改变返回值、物品、配方、接口或调度。模拟、失败、零数量不计；部分成功按实收，输入输出独立计。同一位置/片状安装面为设备身份；玩家直接操作归玩家，未提供来源的第三方操作归未知。直接绕过AE修改外部库存不计，不能从余额猜来源。
- `TerminalFlowTracker`按网络弱引用登记，仅有终端监听时处理匹配物品，没有世界/库存扫描；每20刻刷新网络且逐交易核验当前真实网络，避免旧网络误计。BigInteger累计与20游戏刻环形桶速率，不逐物品数量循环；无256台记录截断，界面每5刻仅同步当前最多4行。首次新流量立即标脏，每20刻合并同终端保存通知。
- 三项真实服务端GameTest通过（实际网络、标记不扣物品、模拟/部分/失败/不同物品、逐设备、断电、NBT、超过long、20刻归零、301台记录、六面/线缆色回归）；实际客户端独立复制存档验证资源、真实菜单包、折叠、独立翻页、物品列表虚拟格拖入与服务端重置，小窗口截图已查看。日志`build/spacetime-flow-tests.log`、`build/spacetime-flow-client.log`及`build/spacetime-inventory-terminal-client/spacetime-terminal-client-result.txt`。完整离线build与成品核验见`build/spacetime-flow-build.log`、`build/spacetime-flow-package.json`。未逐一验证所有第三方设备。
- 说明`docs/designs/spacetime-inventory-terminal/flow-monitor.md`；外观安装脚本不再覆盖功能界面布局。覆盖下文“沿用原生库存菜单/管理能力未定义”的历史状态。

## 超时空库存管理终端正式写入（2026-11-14）

- 用户明确该终端占用一个频道；现实现继承`ItemTerminalPart → AbstractTerminalPart`，构造传入`requireChannel=true`，由原生AE设置`GridFlags.REQUIRE_CHANNEL`，已经满足一个终端占一个频道。缺少可用频道时无法正常访问库存；遵循AE网络全局频道模式。本次核验确认，无需更改代码或重新打包。
- 用户确认写入，并要求白色吸积盘收细、终端发光且颜色独立于背部线缆。正式来源`docs/designs/spacetime-inventory-terminal/v5_installed_thin_disc`：白色半宽1.65→0.75、灰白外带3.0→1.6，其余参考图黑洞轮廓与AE面板保持，64×64静态纹理。注册`ae2ts:spacetime_inventory_management_terminal`，中文“超时空库存管理终端”，创造栏接口之后，六向片状安装。
- `SpacetimeInventoryTerminalPart`沿用原生`ItemTerminalPart`库存/视图元件/NBT/权限/频道/耗能。独立菜单标题使用该物品名，原生AE存储界面支持既有分区/NBT折叠；不安装未确认的早期界面页签、不定义额外管理能力或配方。没有添加物品描述。未写入另一个“超时空网络访问点”候选。
- 所有正式世界/物品/断电模型均无`tintindex`，面板与机壳颜色固定，不修改原生AE颜色处理或线缆本身。通电屏幕单静态四边形使用FULL_BRIGHT、自身关闭方向明暗，`isLightSource`通过原生AE发出15级环境光；断电使用暗屏并停止光照。无每帧渲染器/扫描/粒子。
- 2项真实服务端GameTest通过：网络接入/右键菜单/精确提取40件/视图元件存档/断电状态与光照/六面安装/全部线缆色模型保持；日志`build/spacetime-inventory-terminal-tests.log`。实际客户端18项资源检查通过，含模型烘焙、全部面无染色、四个屏幕顶点FULL_BRIGHT、物品模型、本地化和样式加载；`build/spacetime-inventory-terminal-client/spacetime-terminal-client-result.txt`。已查看细化后像素投影；客户端检查未进入存档，不声称游戏画面验收。
- 完整离线build通过，`build/spacetime-inventory-terminal-build.log`；成品相关类/模型/纹理/菜单/双语逐字节一致、不含测试类，核验`build/spacetime-inventory-terminal-package.json`。成品`build/libs/ae2ts-1.0-SNAPSHOT.jar`。

## 超时空库存管理终端参考图黑洞候选（2026-11-14）

- 用户否定v3环形符号，提供黑洞图作为形状参考。最新候选`docs/designs/spacetime-inventory-terminal/v4_reference_black_hole`提取上方弯曲透镜光弧、左下至右上的斜向前景吸积盘和黑色中央视界；沿用此前白色图标要求，次级弧为低对比灰蓝，不复制参考图星空/红黄色细丝。AE原版边框、模型和青蓝内框保持，64×64静态像素图支持该轮廓，未添加泛光/粒子。
- 已生成并查看模型投影和正面预览，检查原medium层保持、中心深色及图标位于内屏范围。仅外观候选，未写入游戏，功能待定义；v3保留历史。

## 超时空库存管理终端白色黑洞图标候选（2026-11-14）

- 用户要求中央改为白色黑洞图标。最新候选`docs/designs/spacetime-inventory-terminal/v3_white_black_hole`沿用v2实际AE终端模型、UV、原银白边框和青蓝medium层，将中央横条替换为白色环带/横向吸积盘和露出深蓝底层的视界中心。贴图采用32×32以容纳简洁像素环，原16像素边框按最近邻放大，无泛光/粒子/动画。
- 已生成并查看原模型投影及正面贴图预览，检查medium层未变和中心镂空。仅静态外观候选，未写入游戏；功能仍未定义。

## 超时空库存管理终端原版材质修订（2026-11-14）

- 用户要求以原本终端为参考，否定v1贴图。最新候选`docs/designs/spacetime-inventory-terminal/v2_native_terminal`直接读取AE实际`terminal_bright/medium/dark`、`monitor_front/sides/back`和`monitor_base`几何/逐面UV生成预览，保留原银白边缘和青蓝三层屏幕。中央仍为原版四横条，只将中间两条中央共4个亮像素移入暗层，呈双列库存符号；medium层逐字节保持。取消v1九点面板，自设计界面未于本轮调整。
- 已查看同色原版/新版对照，修复符号层重叠与预览投影裁切，检查实际层像素差异。仍仅静态外观候选，未写入游戏或定义功能。
## 超时空库存管理终端设计候选（2026-11-14）

- 用户要求设计新终端。候选`docs/designs/spacetime-inventory-terminal/v1_clean_ae`参考AE实际`monitor_base`的12×12面板和2模型单位厚度，采用银灰边框、灰紫内框、青白屏幕及九格库存标识，16×16静态贴图；建议片状线缆终端形态。生成外观和界面布局草案：左上名称、顶部搜索及其左侧分区设置、库存/收藏/分区入口、紧凑分区标题、右滚动条与下方玩家背包。
- 已查看并修正预览九格标识、投影比例和缺字图标。仅设计候选，无注册、正式资源、菜单或功能实现；界面物品数量仅布局示例。容量、频道、能耗、跨维访问及具体库存管理规则未定义，后续按用户说明落实。

## 超时空网络访问点前后双面驱动器候选（2026-11-14）

- 用户要求前后部分均融入ME驱动器。最新候选`docs/designs/spacetime-network-access-point/v5_front_back_drive`将背面改为与v4正面相同的双列三层插槽与青蓝状态接点；正面、侧面、顶面和底面与v4逐像素保持。16×16静态，前后同纹，功能尚未定义。
- 已生成并查看正背两个视角预览，前后相同/其余纹理保持核验通过。仅外观候选，未写入游戏。

## 超时空网络访问点融入ME驱动器候选（2026-11-14）

- 用户要求融入ME驱动器的影子。最新候选`docs/designs/spacetime-network-access-point/v4_drive_influence`参考本地AE真实驱动器正面纹理与双列机架模型，在v3青白缓存器外框内将正面改为双列三层、共六个浅银灰插槽纹样和镜像青蓝状态接点；侧/顶/背/底逐字节沿用v3。保持16×16静态、正面主纹左右对称，插槽仅外观，不定义库存或功能。
- 已生成并查看像素投影与AE正面纹理对照预览，尺寸/主纹对称检查通过。仅外观候选，未写入游戏。

## 超时空网络访问点原图青白换色候选（2026-11-14）

- 用户继续否定v2，明确要求将EAE原料缓存器黑灰线条换为青白色查看。最新候选`docs/designs/spacetime-network-access-point/v3_buffer_cyan_white`直接读取本地EAE原始16×16纹理，仅将两档深灰紫线条RGB(65,63,84)/(77,77,103)映射至(143,202,213)/(174,221,229)，其余像素逐字节保持。保留原图案和原有像素明暗，不添加自设计访问口或接点。
- 原版与换色版并排预览已生成并查看，未改像素一致性检查通过。仅预览，未写入游戏、未定义功能；v1/v2均为被否定的历史候选。

## 超时空网络访问点简化候选（2026-11-14）

- 用户否定v1纹理太多。最新候选`docs/designs/spacetime-network-access-point/v2_clean_panel`删除多层回纹和四向装饰接点，改为大面积银白面板、单层浅灰边框、小型灰紫凹口与中央2×2青蓝接口；16×16静态六面同纹、旋转和镜像对称。生成并查看预览，未写入游戏，功能仍待定义。v1保留历史，不作为后续默认安装来源。

## 超时空网络访问点外观候选（2026-11-14）

- 用户要求以EAE原料缓存器为参考设计AE设备。候选`docs/designs/spacetime-network-access-point/v1_ae_buffer`读取本地ExtendedAE 2.2.29真实`ingredient_buffer`模型和纹理后原创绘制，保留银白嵌套方框、灰紫凹槽，增加四向青蓝接点和小型中央访问口；16×16静态六面同纹、完整单格、四向旋转与镜像对称。参考资产仅文档对照，不进入正式资源。
- 已生成并查看对照预览，生成器尺寸/对称检查通过。仅外观设计，未注册或写入游戏，不定义库存、频道、网络能力、能耗、界面或配方，不添加物品描述。后续写入以该候选为来源，功能待用户说明。

## 分区短标题与工作台式收藏拖放（2026-11-14）

- 用户要求不显示未分类标题、其余标题变窄、收藏拖动参考元件工作台。未分类分支不再生成标题/空标题行，真实未分区条目直接放在已命名分区之后，忽略旧未分类折叠状态，避免隐藏后无法展开。其他标题仍占一行用于对齐，色条和点击宽度按75%字体文本宽+10计算，最小24、上限整行；原无tooltip/格子高亮保持。
- 参考本地AE `CellWorkbenchScreen`及`AEBaseScreen`的FakeSlot逻辑，收藏入口为不消耗物品的过滤图标。背包点击只选取一个客户端图标，不再立即收藏；图标跟随鼠标，拖到单格松开或再点单格才归区。拖到其他区域取消，ESC优先取消图标；真实carried栈可直接点击或拖入单格且不扣数量。源背包/真实cursor均不改。仍支持原JEI ghost拖入，收藏去重和区内“−”移出保持。
- 独立存档104项真实客户端检查通过，新增实际鼠标拖入/点取放入、源背包12个物品与真实cursor保持、未分类无标题和旧折叠状态不隐藏物品、短标题宽度检查；既有JEI拖放与两侧显示、1009种物品及真实取出回归保持。已查看标题/列表/收藏截图，日志`build/terminal-partitions-workbench-client.log`，结果`build/terminal-partitions-client/terminal-groups-client-result.txt`。完整离线build通过（`build/terminal-partitions-workbench-build.log`），成品相关类/配置/双语资源逐字节一致且不含测试类，核验`build/terminal-partitions-package-verification.json`。无线仅菜单入口检查，第三方通用终端未逐一运行。

## 分区列表与区内单格收藏（2026-11-14）

- 用户要求入口在搜索栏左边并放大，改16×16无背景齿轮；搜索左侧预留20像素，宽度缓存避免重初始化递减。覆盖上一节右侧8像素入口。
- 编辑先显示全部分区，单击仅选中、同一条目250ms内双击进入；新建/改名/删除/上下排序在列表页，8区分页。每次打开回列表。区内左上角单格收藏入口，JEI拖入或手持物品点格只登记一次种类并归属当前区，格子不存真实物品、不扣料，重复加入去重。区内下方14×6图标、84项分页，每项右上角“−”标识，左键点击项取消当前区归属；底部背包图标可点击登记。返回/ESC回列表，列表ESC关闭。
- `TerminalPartitionPanel`改288×304布局，最大95%居中并按两侧JEI空间缩放。未进入区内无JEI目标，区内仅一个18×18收藏格目标。旧分区、名称/顺序/归属配置沿用，不迁移真实库存；原终端折叠、标题与悬停保护保持。覆盖旧三栏编辑流程。
- 独立复制存档95项真实客户端检查通过，包含单/双击、单格手动收藏12个金锭不扣量、重复去重、图标左键移出、JEI唯一目标与真实拖入、返回/ESC、左右JEI、底层悬停保护及既有1009种物品/实际取出回归。已查看列表页/区内页/终端截图；日志`build/terminal-partitions-two-level-client.log`。完整离线build通过，`build/terminal-partitions-two-level-build.log`；成品类/双语资源/配置一致且不含测试类，沿用`build/terminal-partitions-package-verification.json`。

## 分区界面紧凑化与悬停修复（2026-11-14）

- 用户反馈入口位置、面板遮挡JEI收藏及底层悬停、分区标题过大。入口由左工具栏迁至搜索栏右侧8×8小齿轮，搜索留12像素空位，重新初始化不重复缩短。原终端设置按钮保持。
- 编辑器最大68%比例居中，左右各预留至多100 GUI像素，窄屏继续缩放，不再全屏暗化JEI两栏。底层AE渲染时使用屏外鼠标坐标并禁止其tooltip/物品查找，面板和JEI仍取真实坐标；原菜单/库存保持。分区标题为10像素窄条、75%字形，覆盖整行原槽背景；标题整行含填充槽禁止原生高亮、格子tooltip和占位物品查找。覆盖上一节左栏入口与原大小描述。
- 81项独立客户端检查通过，新增搜索旁按钮位置/尺寸、居中两侧留白、真实JEI左侧钻石收藏可见及右侧真实拖入、底层hoveredSlot清空与物品查询阻断、标题填充格不暴露占位物品。截图已查看，日志`build/terminal-partitions-compact-client.log`；沿用相同成品核验入口。

## 终端分区抉择（2026-11-14）

- 用户确认可手动/JEI收藏图标，自定义分区名称与顺序。所有沿用`MEStorageScreen`的终端左栏增加齿轮入口；嵌入式编辑保留原服务器菜单/合成网格，左上收藏、中间分区、右侧成员，下方网络与背包图标可点击收藏。支持新建/改名/删除/上下排序，收藏点击归区、成员右键取消归属；JEI可拖至收藏或当前分区，无物品消耗。为右侧JEI留出宽度，小窗口整体缩放。
- 客户端`TerminalPartitions`按注册物品ID保存归属，不同NBT版本同区；每物品至多一区，未分类最后。`TerminalGroups.Section`独占整行，整行点击折叠；原NBT折叠、真实可合成版本优先及青蓝无数量代理保持。原始entries/AEKey/serial/库存/配方/接口/CPU保持，标题不发送服务器操作。Shift冻结期间既有槽位及分区边界固定，新类型等松开后出现；改变行宽时重新对齐。
- 设置`config/ae2ts-terminal-partitions.json`为客户端跨存档/服务器共用，48字符名称/128区/16384收藏，原子保存、读错保留原文件并提示。面板关闭不关闭底层终端；终端关闭清理引用。网络图标缓存按真实Repo刷新修订，支持等数量类型替换。
- 可选JEI插件注册收藏目标及实际面板边界；JEI会调用多个继承处理器，故仅编辑打开时通过可选`@Pseudo`路径将运行时目标限制为本面板，防止拖入影响被遮住的编码槽。普通界面返回空自有目标，保留第三方原处理器；鼠标事件在JEI之后接管未处理输入。
- 独立复制存档真实客户端76项检查通过，含17盘1009种剑及真实取出、收藏/分区/排序/折叠/重载、原库存不变、Shift冻结、280×230布局、真实JEI拖拽松开加入收藏及目标隔离、原生合成/编码/无线菜单构造与入口。无线菜单入口检查不等于无线联网实测；本地天枢/水晶科技通用终端继承关系已检查，未逐一运行第三方界面。结果`build/terminal-partitions-client/terminal-groups-client-result.txt`，日志`build/terminal-partitions-client-drag.log`；详细说明`docs/terminal-partitions.md`。
- 完整离线build通过（`build/terminal-partitions-build.log`），成品相关类/混入配置/中英语言逐字节一致且不含测试类；核验`build/terminal-partitions-package-verification.json`。

## 终端折叠箭头青蓝色（2026-11-14）

- 用户要求箭头改青蓝色，`TerminalGroupsScreenMixin`标记颜色调整为`0x884bc9e3`；5×5GUI像素、53%透明度、无背景及全部交互保持。覆盖上一节灰色规则。完整离线构建见`build/terminal-cyan-marker-build.log`，本轮仅颜色修改，未重新进行客户端视觉实测。

## 终端可合成版本优先及图标简化（2026-11-14）

- 用户要求供合成的样板位列第一，落实为展开同种物品组时，真实可合成条目优先于普通库存版本；多个可合成版本及其余版本分别按原服务器编号稳定排列，不受终端升降序影响，不逐个读取NBT名称。代表组头保留收起入口，不改变真实配方/编号/调度。
- 代表图标取消库存合计数字绘制，真实子版本仍保留AE原数量及可合成标记；右下角三角由3×3调整至5×5GUI像素、53%透明度灰色，无背景。仅名称悬停、原点击范围和松开防误取保持。覆盖上一节3×3标记及历史代表图标显示合计的规则。
- 专项客户端检查在`TerminalGroupsClientSmoke`追加高编号可合成版本仍位居首个子条目、其余编号稳定及排序方向切换；日志`build/terminal-craftable-first-client.log`及`build/terminal-groups-client/terminal-groups-client-result.txt`。完整离线构建、包核验见`build/terminal-craftable-first-build.log`、`build/terminal-craftable-first-package-verification.json`。

## 终端折叠标记弱化（2026-11-14）

- 用户要求删除新增悬停描述并大幅缩小箭头。组头悬停只保留物品名称，取消版本数/合计与展开收起操作说明；真实子条目的原生提示保持。右下角改为最大3×3GUI像素、44%透明度的灰色小三角，取消原7×7底板及亮青大标记；原点击范围、展开/收起、鼠标松开保护和实际库存逻辑保持。
- 完整离线构建与包核验见`build/terminal-marker-build.log`、`build/terminal-marker-package-verification.json`。本轮未重新启动客户端进行视觉验收，沿用此前36项功能验证。

## AE终端物品数据版本折叠（2026-11-14）

- 用户要求同一种物品的不同耐久/附魔/电量NBT默认折叠，以普通版本图标代替，并在右下角三角展开/收起。`TerminalGroups`在真实条目过滤后、排序前按Item分组，代理图标为默认物品，long库存合计饱和防溢出。展开保留组头并列出全部真实子条目，子项按服务器编号稳定排序，保留具体数据和原取出/Shift/合成行为；新终端默认折叠。普通点击组头也切换，手持物品点击仍可存入。普通无变体物品/流体不合并。
- 仅客户端Repo可见列表改变，实际entries、AEKey、服务器serial、库存、盘NBT、配方填充和isCraftable保持。代理负serial在组头点击、快捷键和Shift滚轮拦截，不发送到服务端；无损代理不会凭空生成。三角鼠标按下/松开均消费，避免展开后松开误触刚出现的真实物品。原AE搜索检查真实子项，视图单元、类型/可合成过滤、置顶精确版本和Shift冻结整理保留；删除的冻结组头仍为不可操作代理，不降级成真实条目。
- 空搜索不再读取每个数据版本的名称/提示，按物品组排序并缓存本次刷新名称；展开子项也不逐个读名。仍保留原完整网络数据同步，不声称消除所有初始同步或第三方物品渲染延迟。覆盖沿用AE的MEStorageScreen/Repo的终端，不承诺独立第三方终端。
- 专项真实客户端：`build/terminal-groups-client.gradle`、`TerminalGroupsClientSmoke`，独立复制测试存档，17张真实盘存1000种下界合金剑与9种木剑，真实包同步仅两组，三角反复展开/收起，实际鼠标取出保留指定耐久且其余1008种完整；附魔、电量自定义数据、过滤/搜索、置顶、long溢出、真实配方查找及暂停增量更新检查见`build/terminal-groups-client/terminal-groups-client-result.txt`。完整构建和成品核验见`build/terminal-groups-build.log`、`build/terminal-groups-package-verification.json`。说明`docs/terminal-variant-groups.md`。

## 空心界匣动画降低饱和度与亮度（2026-11-14）

- 用户反馈截图中空心界匣动画过亮。新增独立`HollowMaterial`与`hollow_structure`着色程序，将运动青环、八面体及24条连接杆的饱和度调整为72%、亮度为78%；白色255变为约199，保留银白/青蓝色系、暗部和透明度。静态外框/底板、普通方块原贴图、其他巨构保持。
- 沿用原26个共享GPU网格、60秒动作、原生雾、深度测试及写入，不增加逐帧扫描或网格上传。着色程序随资源重载管理。
- 完整离线构建通过，日志`build/hollow-material-build.log`；隐藏OpenGL实际编译/链接GLSL150并读回白、青、灰、暗、黑及半透明六组像素，全部符合预期，见`build/hollow-material-check/verification.log`。包核验见`build/hollow-material-package-verification.json`。未启动Minecraft客户端，未进行游戏内视觉验收。

## 创造模式第二层免费搭建（2026-11-14）

- 用户要求创造模式随意搭建。`HollowTierBuilder`按原生instabuild跳过材料不足检查及实际扣料，空背包可搭建/补建第二层，已有物品保持原数量；生存仍按实际成功补建扣除。覆盖旧“创造也扣料”规则。第一层调度器原创造免费保持，成型、阻挡高闪、区块/边界/权限规则保持。
- 菜单悬停及JEI中英文追加创造免费说明；专项检查空背包完成第二层、缺块免费修复且现有两种材料堆数量不变，并保留生存缺料/精确扣料测试。
- 45项GameTest通过，`build/hollow-creative-upgrade-verification.log`；生存专项显式关闭测试玩家默认instabuild。完整离线构建与包资源核验见`build/hollow-creative-upgrade-build.log`、`build/hollow-creative-upgrade-package-verification.json`。未启动Minecraft客户端。

## 空心界匣第二层正式写入（2026-11-14）

- 用户明确现有空心界匣为第一层，第二层按截图恢复八面体与24条角点连接。连接用现有空间约束立方（“空间约束单元”按该方块落实），八面体线框用穹顶装配单元；不是实心八面体。49³尺寸、底板/外框/夹具/核心静止保持。新增680空间约束+202穹顶装配，合计882，完整二级4080格。八面体与青环重叠的56格沿用原青环，不重复覆盖。正式生成源`docs/designs/megastructure/hollow-tier-two/generate.py`、数据`data/ae2ts/multiblock/hollow_dimension_tier_two.json`。
- 菜单新增“搭建第二层”，服务端检查菜单、距离、权限/边界、一级结构、阻挡及完整材料，只有成功放置才从玩家主背包扣料，创造也实际扣料。已有材料保留，重复点击不复制/不重复扣；障碍沿用真实高闪。二级成型由真实方块判断，菜单同步第6项；按钮完成后背景银白，损坏恢复原色。JEI顶部切两级并同步材料/模型/层及用途入口，一级调度器容许合法二级材料、不覆盖它。
- 恢复原60秒八面体+青环内部矩阵，24杆外端固定在框角、内端随对应相邻顶点，保留同顶点身份。26个共享静态GPU网格，渲染只更新矩阵，无逐帧世界扫描/模型重烘焙/上传；块模型、连接纹理和深度测试保持。只有完整二级隐藏真实二级静态绘制并播放，失效降回一级，修复重新起转；客户端tick同步隐藏映射，视角外降级也恢复。服务端Second标记通过实际onDataPacket与初始标签一致同步。方块实体位置、碰撞、账本不移动。
- 破坏按钮同时拆除二级新增材料，保留两维度立方，按真实方块掉落；加工仍按原接口，不添加新功能数值。44项GameTest通过，日志`build/hollow-tier-two-verification.log`；含721时刻24杆端点跟随、四朝向成型、真实材料扣除/补缺、阻挡高闪、升降级/包/存档相位与拆除掉落。未启动Minecraft客户端，不声称视觉实测。

## 穹顶装配单元六面材质正式写入（2026-11-14）

- 用户选中v1侧面图并要求六面统一、写入游戏。注册`ae2ts:dome_assembly_unit`及普通方块物品，中文“穹顶装配单元”，英文“Dome Assembly Unit”，创造栏置于四种AE单元之后。完整单格、金属音效、默认64堆叠、铁镐及以上采掘掉落自身。
- 正式纹理逐字节采用`docs/designs/dome-assembly-unit/v1_ae_vault/side.png`，银白面板、浅银灰框、两侧青点及中心蓝点；`cube_all`六面同纹、16×16静态。确认源及安装核验脚本`docs/designs/dome-assembly-unit/v2_all_sides`。覆盖v1穹拱正面/五面异纹候选，禁止以旧正面覆盖。
- 仅写入方块外观，没有方块实体、ticker、频道、库存、菜单、FE、加工配方、动态效果或额外物品说明，功能待定义。未启动Minecraft客户端，不声称游戏内视觉实测。

## 穹顶装配单元外观候选（2026-11-14）

- 用户要求设计“穹顶装配单元”。候选`docs/designs/dome-assembly-unit/v1_ae_vault`延续中天装配单元材质家族，银白底/浅银灰边框、灰紫凹槽和青蓝识别纹。正面阶梯穹拱、对称双夹臂和中央青白装配台；顶部收束八角纹，侧面简化，背面四向青白接点。完整单格立方体，五张16×16静态纹理，左右侧共用。
- 设计源`design.py`检查各面尺寸及左右镜像对称；实际像素立方体投影已查看，预览内附中天装配单元参照。仅候选，未注册/写入正式资源/JAR，未定义库存、频道、配方、FE或加工功能，不添加物品说明。未启动Minecraft客户端。

## 空心界匣时间约束底板（2026-11-14）

- 用户要求底部除框架还放时间约束立方。控制器同层y=0，空间约束外框内x=-23～23、depth=1～47铺满47×47，共新增2209块时间约束立方；边框、底层控制器/供应器、中央核心、内部青环及60秒动作保持。正式蓝图总3198格，默认单供应器：时间约束2463、空间约束646、卢克斯48、石英38、维度立方2、供应器1；双供应器空间约束645、供应器2。
- 成型全验及分批复核、调度器搭建/扣料/阻挡、JEI逐层预览/材料表/中英文说明和破坏按钮共用更新蓝图。底板缺格或空间约束替代时间约束均不能成型。64格/刻复核预算保持，3198格最多50刻覆盖一次；变更即时失效保持，不提高逐刻扫描额度。
- 验证四向完整47×47底板、缺格/错料/修复的菜单与动画状态，以及调度器底板障碍、已建底板保留和精确缺料扣除；拆除按新蓝图核验全部3196个可拆材料。旧仅边框结构需补齐底板后成型。
- 42项GameTest和完整离线build通过，日志`build/hollow-floor-verification.log`、`build/hollow-floor-build.log`；正式类/蓝图/语言和成品逐字节核验`build/hollow-floor-package-verification.json`。未启动Minecraft客户端，未声称游戏内视觉实测。

## 空心界匣入口侧禁止留空（2026-11-14）

- 用户截图指出单供应器另一侧缺格却成型。此前将“至少一个供应器”解释为另侧可空气，现明确撤销：左右紧邻控制器两格均必须占满，至少一个普通共轭供应器，另一格仅可普通供应器或空间约束立方。空气、扩展供应器和其他方块均不合法；结构固定989格，旧988留空规则失效。
- 服务端统一`matchesCell`规则覆盖成型全验、分批复核及拆除识别，JEI中英文同步。调度器已有补齐未用侧逻辑保持。四朝向/左右单供应器测试改为拆侧方块立即失效、动画包关闭、菜单未成型，填空间约束恢复；双空间约束没有供应器仍不成型。

## 空心界匣界面破坏按钮（2026-11-14）

- 用户要求右上角“破坏”，拆除结构并在地上掉落，维度立方保留。`HollowScreen`右上角40×16按钮经原生菜单按钮包调用服务端`HollowDismantler`；底层控制器和悬浮中心的两块几何解构维度立方均保留，其他实际蓝图材料按正常destroyBlock掉落（创造同样掉落），供应器库存/缓存沿用原生掉落。
- 支持不完整结构清理；只处理蓝图格且材料匹配的现存方块，忽略空腔/非结构替换物。服务端验证菜单身份、距离、权限、全部区块已加载及全部目标可编辑，不强载、不扫描49³空间。拆除后更新成型与动画，保留控制器工作账本和菜单，重复点击无额外掉落。
- 42项GameTest通过，新增实际菜单按钮、双供应器精确987块结构掉落与样板/钻石缓存、两维度立方保留、外来空腔方块保留、重复点击及远程/无权限拒绝，`build/hollow-dismantle-verification.log`。未启动Minecraft客户端，未声称界面视觉实测。

## 空心界匣实时动画同步及拆块成型复核（2026-11-14）

- 用户实测成型无动画、拆块仍显示成型。明确修正普通BlockEntity的实时数据包入口：NeoForge默认`onDataPacket`调用`loadWithComponents/loadAdditional`，不会转发自定义`handleUpdateTag`，此前仅验证初始区块标签遗漏了此差异。现在实时包和初始区块标签共用只读Formed/VisualStart处理，不把视觉包当加工库存存档读取；成型/破坏/修复均通过真实数据包更新动画状态。
- 保留方块变更即时失效，另对已成型结构增加每世界刻最多64个蓝图格的轮转复核，989格最多16刻覆盖一次，多次菜单/供应器查询共用本刻额度。漏通知时也不能永久显示成型；不每刻扫描49³空腔，不强载区块、不改变合法单入口或动画。
- 新增真实`destroyBlock`即时菜单失效/修复、`onDataPacket`启动停止重启，以及故意跳过通知后20刻内自愈测试。40项GameTest全部通过，`build/hollow-live-update-verification.log`；未启动Minecraft客户端，未声称视觉实测。

## 空心界匣空间外框及单入口成型（2026-11-14）

- 用户要求外壳石英改空间约束、成型动画、左右供应器存在一个即可。正式外框541块石英换为空间约束，中央38块石英保持。左右入口至少一个普通共轭供应器，双侧也可；未用侧接受空气或空间约束，扩展及其他方块不接受。覆盖旧双入口强制/外框石英规则。
- 正式蓝图及JEI默认单右入口、左侧空间约束补齐：989块＝空间约束646、时间约束254、卢克斯48、石英38、维度立方2、普通供应器1。另一侧留空时988块/空间约束645；双供应器时989块/空间约束645/供应器2。调度器保留已有任一侧/双侧入口，无入口默认右侧，未用侧补空间约束；生存真实扣料、阻挡高闪保持，不删除或转换旧石英。
- 成型判定改OR且仍校验完整外框与空腔；Formed/VisualStart同步控制原60秒青环动画，缺最后入口或破坏外框时停止。外框/核心静止、去缝、配方待定和原7³工厂保持。JEI用料与双语位置/规则同步，历史对话预览不代表最新正式外框。
- 38项GameTest及供应器/原工厂回归通过（四向左右单入口、双入口/无入口、未用侧空气/空间约束、旧石英拒绝、调度器入口保留与真实扣料、动画成型数据包），`build/hollow-single-inlet-verification.log`。完整离线build和成品类/蓝图/语言核验通过，`build/hollow-single-inlet-build.log`及`build/hollow-single-inlet-package-verification.json`。未启动Minecraft客户端，未声称游戏内动画视觉验收。

## 空心界匣JEI结构查询（2026-11-14）

- 用户要求加入JEI。新增可选独立`HollowJeiPlugin`，类别`ae2ts:hollow_dimension_structure`，控制方块和多方块调度器为入口，六种材料用途关联。即使没有加工配方也能查询结构，不添加虚构生产配方。
- `HollowStructureWidget`读取正式`HollowStructure`蓝图及989块精确用料，展示49³、正面底层双供应器/控制器及悬浮中心的位置；支持拖动旋转、滚轮缩放、剖视、0～48层/全层和复位。模型面缓存按层/剖视重建，同类约束材质读取原生连接模型；四页中英文规则包含空腔、普通/扩展限制、网络及调度器高闪与材料规则。
- 完整离线build通过，日志`build/hollow-jei-build.log`；JEI类、双语规则和正式蓝图与成品一致，测试类未进入JAR，核验`build/hollow-jei-package-verification.json`。未启动Minecraft客户端，未声称JEI运行界面视觉验收。没有修改加工、成型、动画或既有巨构JEI。

## 空心界匣49³正式功能结构（2026-11-14）

- 用户要求第一层中央维度立方、左右普通共轭供应器、材料供给、调度器/阻挡高闪及右键UI。落实为正面底层中央控制器及左右紧邻各一普通供应器，替换3块石英；悬浮中心原维度立方保持。正式总989：石英579、时间约束254、空间约束104、卢克斯48、维度立方2、普通供应器2。蓝图`data/ae2ts/multiblock/hollow_dimension.json`，四向、49³空腔留空，不强载区块。
- 控制方块升级`HollowBlock`/持久实体，外观cube_all保持，普通右键打开“空心界匣”状态UI，未成型可查看；成型/两入口在线/加工状态由服务端同步，菜单距离、身份及权限校验，无编造加工槽位或物品说明。旧存档缺实体按区块调色板筛选恢复。
- 两普通供应器成型时暂停原服务并保留库存/配置、频道与AE节点，扩展不接受；失效恢复。两个入口轮流尝试，单笔工作固定入口，不合并不同网络。独立`ae2ts:hollow_dimension`配方接口，正式配方为空，输入/输出/ticks/ae_energy等待用户后续定义。真实网络扣料/失败退款/满网保留、暂停、NBT与带数据掉落保持，不凭空材料。
- 调度器潜行右键底层维度立方，范围内障碍含空腔均预检，首障红字/高闪，正确材料保留，生存只扣成功放置，创造免费。全结构仅变更后重验；独立/中心维度立方缺相邻双入口不全扫。原7³工厂及其他巨构保持。
- 安装原青环60秒动作：共享GPU静态网格、原模型和同刚体连接纹理、服务端起始刻，外框/核心固定，仅隐藏成型青环静态绘制；资源模型改变重建。未启动Minecraft客户端，不声称游戏内视觉实测。
- 37项无界面专项及普通/扩展/回收供应器和原工厂回归通过，`build/hollow-test.gradle`、`build/hollow-verification.log`；完整离线build及成品类/蓝图/语言一致、无测试类/正式配方核验通过，`build/hollow-build.log`、`build/hollow-package-verification.json`。详细说明`docs/designs/megastructure/six-motion-studies-v1/hollow-implementation.md`。早期预览未加底层三入口，以正式蓝图为准。

## 空心界匣预览连接去缝（2026-11-14）

- 用户要求去缝。12号预览对时间/空间约束立方使用正式47种连接纹理和与`ConstraintCubeConnections`一致的六面边/角/高差掩码。相同固定部件共享固定邻域，运动青环使用独立刚体邻域；只去除同类共面连接边，保留外缘、缺角、台阶及异材质边界。不在每帧重新查询邻域或生成网格。
- 图集扩展256×512并追加94张正式连接贴图，原材质位置及10号基础绘制保持；12号按原生面UV方向映射。989坐标、数量、49³、60秒运动保持。覆盖此前“预览未去缝”规则；仅预览，不修改游戏正式资源/Java。
- 实际WebGL39画面/六个12号时刻、播放/窄屏通过；六面独立/右连接/缺角/实角/异类30例掩码核验加入`check_browser.cjs`。已查看去缝后的预览截图。

## 空心界匣实际方块材质（2026-11-14）

- 用户要求采用本模组或原版方块。12号49³候选989个坐标完整保持：原版石英582、时间约束立方254、空间约束立方104、卢克斯水晶48、几何解构维度立方1。外框石英544，夹具时间约束252/空间约束12，青环空间约束56；中央5³剩余125格包含正中几何解构维度立方。未定义该中心新功能。
- `assign_hollow_materials.py`输出`hollow-actual-blocks.json`逐格ID及`hollow-materials.md`精确用料；四向对称、无重复、坐标/总量/49³保持。预览从正式资源与本地Minecraft石英原图读取第一帧，复用原图集并追加中心材质，不更改10号材料源。连接纹理预览仍为基础逐格贴图，未声称去缝。
- 外框/核心静止、青环60秒原运动、无内部白架与杆保持；运动/边界721样本及实际39帧WebGL、播放/窄屏核验通过。仅材质蓝图与设计预览，未修改游戏Java/正式资源/JAR或在存档搭建。

## 空心界匣内部去线（2026-11-14）

- 用户要求去掉内部连接线，只留中央和青蓝圈。12号候选删除全部24条动态实体连接杆及内部白色八面晶架202格；保留外部方框/四夹具、中央5³核心、原青蓝菱形环。49×49×49边界、外框静止、核心固定、青环原60秒运动保持。覆盖下文保留24杆及内部白架的历史规则。
- 固定用料989格（白835、青104、金48、银2），其他五个蓝图逐字节保持。生成源、蓝图/目录、运动分组和两份对话预览同步；不只隐藏显示。连接API返回空数组，正式预览不再创建或绘制杆网格。
- 721时刻检查零连接杆、内部仅原青环、49³全程边界；运动守恒/刚体/闭环及39个实际WebGL画面、另6个零杆时刻、播放/窄屏通过，查看0/18秒。源和结果位于`docs/designs/megastructure/six-motion-studies-v1`。仅设计预览，未写入游戏Java/正式资源/JAR。

## 空心界匣49³尺寸（2026-11-14）

- 用户最终尺寸为49×49×49，覆盖此前63³请求及旧43×41×43候选。12号预览蓝图重新按整数方块生成，三轴坐标均为-24～24；外框角为(±24,±24,±24)，夹具向内收拢，内部六顶点为(±14,0,0)、(0,±18,0)、(0,0,±14)，中央5³保持。1191个固定方块（白1037、青104、金48、银2），不缩放单个方块。
- 外框/夹具静止、内部原60秒换轴与24条0.65格实体杆保持。连接仍绑定同一顶点；721时刻逐个检查所有方块和杆的八角，全程位于49³边界内，最大绝对坐标24.5；端点误差小于6e-15格。其他五个蓝图逐字节不变，原运动守恒/刚体/闭环检查通过。
- 更新生成源、12号蓝图、目录、分组、锚点与对话预览。仍仅设计候选，不修改正式游戏巨构、Java或JAR；杆未换算固定方块用料与碰撞。源及核验见`docs/designs/megastructure/six-motion-studies-v1`。

## 空心界匣24条连接杆候选（2026-11-14）

- 用户确认外框8角各连接内部相邻3顶点，共24杆。`MegastructureMotion.hollowConnections`固定外角(±20,±20,±20)，绑定初态对应的±X/±Y/±Z内部顶点，沿原内部运动矩阵随动，保持同一顶点身份不跳接。银白实心方杆截面0.65格，朝向/长度连续随动，两端不断开；外框/夹具静止、原内部动作与中心固定、60秒保持。
- 复用一个单位杆网格并绘制24矩阵，无粒子、光束或拖影。原1063方块不改；24杆是新增概念几何，未换算固定方块用料或定义游戏碰撞/搭建。仅更新设计及对话预览`hollow-cube-inner-motion.html`和六方案源，未写入游戏正式资源。
- `check_hollow_connections.cjs`721时刻验证8×3、6×4、两端连接、实体面及闭环，最大端点误差约5e-15；所有原部件241时刻与修改前矩阵一致。浏览器39个原画面及12号另6个时刻24杆、播放/窄屏检查通过，查看0/18秒截图。源与结果位于`six-motion-studies-v1`。

## 空心界匣外框停转（2026-11-14）

- 用户要求删除12号空心界匣外壳动画、只保留内部动画。设计源`docs/designs/megastructure/six-motion-studies-v1/motion-core.js`对`frame`及四个`clamp`部件全程返回单位矩阵；框架和夹具原位保留，内部`inner`复合换轴动画与中心固定保持，60秒循环、1063方块和原材质不变。其余五方案动作逐矩阵保持。
- 六方案对话源已重新生成，新增默认12号入口`hollow-cube-inner-motion.html`。241时刻外框恒定、内部及其他五方案与修改前逐矩阵一致，共13014样本，核验`build/hollow-cube-static-shell-verification.json`；既有运动守恒/刚体/闭环检查通过。仍仅设计预览，不改游戏正式三轴天仪资源或Java渲染。

## 几何解构维度立方外观正式写入（2026-11-14）

- 用户授权“先写入游戏”。注册`ae2ts:geometric_deconstruction_dimension_cube`及普通BlockItem，中文“几何解构维度立方”，英文“Geometric Deconstruction Dimension Cube”，创造栏紧接递进空间核心，单一入口。使用普通Block，完整单格、金属音效、默认64堆叠，铁镐及以上掉落自身。
- 16×16静态六面同纹贴图与cube_all模型逐字节使用`docs/designs/geometric-deconstruction-dimension-cube/v1_segmented_frame`确认源；银白壳、灰紫分离直角框、白色十字及青蓝中心保持。没有实体/ticker、功能、库存、AE节点、能耗、菜单、配方、动画或额外物品悬停说明，功能待用户定义。覆盖下文未授权/未写入状态。
- 实现`GeometricDeconstructionCubeRegistration`，安装与成品核验源`install_material.py`；完整离线build日志`build/geometric-deconstruction-cube-build.log`，包核验`build/geometric-deconstruction-cube-package.log`。未启动Minecraft客户端，不声称游戏内视觉实测。

## 几何解构维度立方外观候选（2026-11-14）

- 用户要求设计新方块。候选`docs/designs/geometric-deconstruction-dimension-cube/v1_segmented_frame`为16×16静态六面同纹：银白壳体、灰紫凹槽、四组分离直角框沿白色十字隔开，青蓝内层与青白小中心。主纹样四向旋转及水平/竖直镜像对称，完整单格cube_all草案，已按真实像素投影检查预览。
- 仅外观设计，未授权写入；不注册或修改正式资源，不设功能、能耗、库存、AE节点、配方、动态特效或额外物品悬停说明。生成源`design.py`，对话预览`appearance-preview.png`；未启动Minecraft客户端。

## 超时空缔造工厂7³结构（2026-11-14）

- 用户确认7×7×7：正面底层中央为既有`spacetime_factory_nucleus`，面对正面时右邻普通`conjugate_pattern_provider`，明确排除扩展版。完整顶底及四条竖边使用时间约束立方116块，四面闪光玻璃100块；内部5×5九根五格高柱间隔一格，时间/卢克斯普通水晶交错，四角与中心时间，共25时间、20卢克斯；另有核子/供应器各1、80格强制留空。核子朝向决定正面，正面观察右方向为朝向的逆时针方向。
- `factory/FactoryStructure`为判定、调度器与JEI共用蓝图，检查全部343格含空腔，四向旋转；不加载区块。方块变更即时失效，20tick复核并检查完整区块。核子新增真实持久实体，外观保持；旧存档缺失实体按区块加载时调色板筛选补建，CHECK查询不在卸载回调中重建被移除实体。
- 成型普通供应器保留原AE节点/频道与库存，暂停原样板发布、投料、远程路由、回收及返回库存搬运，不显示于样板终端且原界面改为工厂状态；原库存、标记、桥接配置与历史缓冲保留。结构失效恢复全部原功能，扩展供应器共享逻辑中明确不接管。切换使原自动化能力失效重新查询。
- 提供独立`ae2ts:spacetime_factory`加工配方类型，不添加正式加工配方或编造材料/产物/时间/能耗。每配方明确输入/输出AE GenericStack（各1～64，正long且合并不溢出）、正整数ticks与非负有限ae_energy；仅作为后续接口。在线供应器从真实网络整批模拟后扣料，部分失败退款，拒收退款保存；一笔在制工作保存产物、时间和能量，离线/缺结构暂停，满网保留产物且不再开工。拆核子时用单个带数据核子保存工作，不额外掉空核子，不迁移供应器库存。
- 调度器潜行右键核子搭建，预检边界/区块/权限/材料及空腔阻挡，生存仅扣实际成功补建。首个障碍沿用既有红字“多方块搭建受阻!”与红色高闪框；实际高闪数据包覆盖空腔预期AIR。JEI独立类别从核子/调度器及材料用途进入，完整/剖视/七层预览、旋转缩放、真实数量、两页规则。未添加物品悬停说明。
- 专项及原普通/扩展/回收供应器共34项GameTest全部通过，入口`build/factory-test.gradle`，日志`build/factory-verification.log`；含四向每格破坏/恢复、普通接管/扩展拒绝、原库存保留、真实ME扣料回滚、缺料/暂停、满网/NBT/带数据掉落、调度器生存材料/首障数据包、旧存档迁移。说明`docs/designs/spacetime-factory/implementation.md`。未启动Minecraft客户端，不声称游戏内视觉验收。
- 完整离线build通过，日志`build/factory-build.log`；成品工厂类/中英文资源与编译源逐字节一致、JEI类存在、不含测试类与虚构加工配方，核验`build/factory-package-verification.log`。

## 闪光玻璃连接去缝（2026-11-14）

- 闪光玻璃`shimmering_glass`并排或上下连续铺设时，同类共面接边去除原两像素边框；整片外轮廓连续，缺角保留内转角，台阶及异类玻璃不连接。使用既有`ConstraintCubeConnections`六面边/角判定和`ConstraintCubeClient`47种静态缓存模型，不加实体、ticker或逐帧扫描。原TransparentBlock已剔除同类相接内部面。
- 原16×16基础纹理、独立放置、物品完整边框、内侧反光和RGBA透明度保持；连接处填回原玻璃底色，模型保留translucent。共用几何烘焙读取模型render_type并传递给SimpleBakedModel，约束立方未指定时仍用默认组。生成器`docs/designs/shimmering-glass/generate_connected.py`，对照`comparison.png`。
- 六向真实放置专项`ShimmeringGlassGameTests`通过，涵盖独立、直连、L形、2×2/3×3角、台阶、异类与内部面；日志`build/shimmering-glass-verification.log`。完整离线构建及47贴图/模型/编译类/包排除核验分别见`build/shimmering-glass-build.log`、`build/shimmering-glass-package.log`。未启动Minecraft客户端，不声称游戏内视觉验收。

## 等价物质单元材料转换（2026-11-14）

- 用户确认等价物质单元可放递进空间熵减构型中央26格任意模块位置，六面可替换递进空间核心；6个及以上启用，少于6个仍合法。必须完整成型、接网在线且使用该结构实际发布的三类样板。普通装配并行公式、外观和频道不变，无新物品悬停说明。
- 纯工作台/切石机/锻造台依赖订单在数量界面点击“下一页”时同步结算，无需CPU选择、中天装配单元或额外加工能耗，只扣真实配方材料。支持原生整数和自定义精确数量入口，缺少数量以玩家真实可提取库存模拟读取，防止监视缓存延迟；旧菜单/陈旧请求不能重复结算。缺基础材料则不扣料，沿用原计划/缺料入口。
- 混合订单保留真实CPU、UUID、暂停、取消和存档，三类步骤材料齐备后直接转换，处理步骤照常。原生CPU和精确账本接入同一真实配方校验；>=6时结构不接收旧付费延时投料，防止回落后消耗100AE及CPU投料能量。已有付费工作继续保留。可选AAE/闪电普通CPU接入现有适配器；本地未加载这两个模组，不宣称其运行验收。
- `EquivalentMatter`按当前配方实际组装、剩余物及有限输入验证材料方程，再压缩数量；可复用输入必须具备初始种子，不能用编码缓存伪造目标产物。`ExactCount`保留超long数量与凑整多产，真实无限来源每次复核；数量不是循环次数。配方图/表达式预算保持，混合执行每次最多512记录探测。未知存档配方仍暂停，不提前处理。
- 全图模拟和真实结构复核完成后才扣料；实际抽取不足则退款，无法返网的材料/容器/产物存入端口`SpatialEquivalentReturns`精确账本，随NBT与带数据端口掉落保存，恢复空间后返网一次。JEI扩至三页，增加启用规则、直接订单、混合订单与产物保存说明，中英文同步。
- `EquivalentMatterGameTests`及原空间专项共32项全部通过，日志`build/equivalent-matter-verification.log`，入口`build/equivalent-matter-test.gradle`；覆盖26计数/位置、真实下一页与超int数据包、缺少数量、重复请求、三配方、多级、桶、自定义可复用工具、伪造输出、10亿批次、超long精确产物、无限来源移除、扣料回滚、NBT/掉落、无装配单元、同tick破坏、处理拒绝及真实混合CPU/精确UUID等待。瞬发权限/欧拉回归9项通过，`build/equivalent-instant-regression.log`。最终构建与成品核验日志分别为`build/equivalent-matter-build.log`、`build/equivalent-matter-package.log`；未启动Minecraft客户端。

## 瞬发执行单元限定递归阵列（2026-11-14）

- 用户确认六个贴面保留熵减单元，瞬发执行单元仅可作为递归时间熵增阵列其余20格的配置模块。时间逆转/欧拉核心允许0～4个，恰好4个才解锁瞬发，超过4个不成型；稳定/计算核心放入任何数量均不成型。全部20格及完整7³头部/外壳仍必须齐全，内存/并行公式保持。
- 瞬发执行单元不再属于递进空间熵减构型的合法模块；JEI白名单、用途和中英文帮助同步。保留独立放置、现有外观及真实32频道导通，不拦截普通玩家放置，不新增物品悬停说明。
- 只有该成型、在线、恰好4单元的阵列实际负责的子任务显示瞬发按钮。AE菜单GuiSync传递选中任务权限，切换选择先清除旧状态；控制器池自身、同网普通CPU、超时空计算单元、附属CPU均不能借用。实际请求强制重新验证结构、核心、计数与归属，原生/精确/可选执行和批量停投入口共用服务端权限。
- 每个控制器共享权限缓存；真实方块变更通过既有区块变更Mixin和蓝图位置集合使缓存立即失效，区块加载/卸载同样撤销缓存，不做逐任务、逐配方或逐帧世界扫描。第四个单元移除、第五个加入、换核心或外壳破坏立即停用；临时失效时原UUID、请求、完成品队列继续保存，恢复后继续。既有真实配方、有限材料、真实无限来源及有界逐行处理保持。
- 专项`ArrayInstantExecutionGameTests`及入口`build/instant-unit-test.gradle`覆盖84种核心/计数组合、六面限制、空间白名单、真实菜单同步、伪造请求、同网CPU隔离、同tick外壳和模块撤销、存档恢复、逆转核心10000件真实压印配方、欧拉1e65536精确订单/来源移除恢复；同组包含既有欧拉4项回归。结果`build/instant-unit-verification.log`。原瞬发引擎正向回归已迁移到真实4单元欧拉阵列，原非阵列正向预期改为拒绝，缺失可选模组的测试直接跳过。相关入口`build/instant-regression-test.gradle`和`build/instant-compat-test.gradle`。不启动Minecraft客户端，不声称已实测客户端画面或未安装的附属版本。
- 最终9项专项、36项瞬发/欧拉回归及39项兼容/空间巨构回归均通过（各组包含共享回归，不合计为去重覆盖；未安装附属模组的条件用例跳过），完整离线build通过。日志分别为`build/instant-unit-verification.log`、`build/instant-regression-verification.log`、`build/instant-compat-verification.log`和`build/instant-unit-build.log`。正式类及语言资源一致、测试类未进入成品的核验见`build/instant-unit-package-verification.log`。

## 欧拉核心固定容量与无数值上限订单（2026-11-13）

- 用户明确欧拉核心忽略内存/并行单元影响，为递归时间熵增阵列提供固定9.2E内存和并行。现有`euler_supercomputing_cube`对应核心索引3，两个真实容量均为`Long.MAX_VALUE`（9,223,372,036,854,775,807）；不使用倍率。覆盖下文历史“欧拉未定义/不提供容量”规则。其余核心仍按每内存单元2G、每并行单元256及4/16/32倍率计算。
- 保留完整外壳、7³头部、六面熵减与20格合法单元填满的成型条件；20格可全用手性单元，内存/并行单元数量不再改变欧拉容量。端口菜单与CPU共用Snapshot，长整数并行不截断，界面显示9.2E，悬停显示精确数值与固定容量说明；不添加物品说明或改变外观。
- 欧拉CPU池和各任务对AE持续提供MAX容量，不因已提交任务而耗尽超大订单入口；超long容量需求通过既有`ExactCpuJob`精确整单账本提交，保留符号数量、原UUID、存档、暂停、取消、有限材料与真实无限来源检查。没有新增数值上限；表达式长度/复杂度、计划和包预算保持。换回有限核心时所有预留超出总容量的子任务保留并暂停，恢复欧拉后继续，不删除或缩小任务。
- 真实并行为long；AE原生int协处理API安全投影到`Integer.MAX_VALUE-1`，避免原生加一溢出。欧拉每tick全池最多256笔真实投料，按任务公平轮转，多次调用共用额度，数量不成为循环边界；普通核心原三tick共享额度保持。逻辑并行不是凭空材料、无限机器速度或每tick9.2E次服务器调用。
- 四项无界面专项及完整离线build通过。专项`src/test/java/org/ae2ts/ae2ts/EulerTimeArrayGameTests.java`，运行入口`build/euler-core-test.gradle`；覆盖全部231种模块计数组合、真实阵列/菜单和普通核心公式、完整结构、超long符号整单、双订单、NBT/UUID、有限核心拒绝与降级暂停、来源移除、原生暂停、共享投料额度、真实600件普通订单和3件精确订单完成。最终结果见`build/euler-core-verification.log`；成品类及语言与编译源一致、不含测试类，核验`build/euler-core-package-verification.log`。未启动Minecraft客户端，不声称完成视觉实测。

## 时间内存单元基础容量2G（2026-11-13）

- 用户更正“一个时空内存单元提供2G”，按现有阵列的`time_memory_unit`（时间内存单元）落实，不另注册或改名。每单元提供2×1024³＝2,147,483,648字节合成内存，覆盖旧每单元1G规则。最终内存＝实际内存单元数×2G×实际核心倍率；稳定×4、计算×16、逆转×32、欧拉未定义和并行规则保持。
- `TimeCubeCapacity`将单元容量与`BYTES_PER_GIB`显示单位分离，端口界面与悬停按固定1024³字节换算G，避免容量翻倍但显示不变；中英文帮助/公式同步为2G。真实AE CPU池和菜单共用该容量，无需迁移库存/已有任务；旧存档实际单元数自动按新规则计算。
- 更新既有容量/CPU/动画检查的固定预期。完整离线build及实际编译类的0～20单元、三种倍率、最大1280G、G换算、并行不变与不完整/欧拉拒绝容量核验通过，日志`build/time-memory-2g-build.log`和`build/time-memory-2g-verification.log`；未启动Minecraft客户端。

## 巨构动画回亮与中央端口受光修复（2026-11-13）

- 用户反馈动画太暗且中央端口发黑。空间运动外壳亮度系数86%→96%，88%色度保持，纯白约245；空间律令片元RGB乘1.18并以0.94封顶，透明度、几何、72秒时序和混合规则保持。覆盖旧86%亮度规则，不改时间阵列或方块贴图。
- 成型中央端口此前仅禁用邻面剔除，仍会受周围26个真实模块的封闭环境光与AO影响。`TimeArrayRingRenderMixin`现在对`showsPort`标记的中心走`SpatialPortLighting`：保留实际朝向模型、ModelData、渲染层、位置、UV、深度遮挡，直接绘六面及无方向面，使用FULL_BRIGHT和上1/下.78/Z.94/X.88定向明暗，不读取邻域光照/AO。仅区段重建时执行，不新增每帧方块扫描；取消成型后原重建路径恢复正常世界照明。未成型端口及其他方块不受影响，不修改真实光源、碰撞、库存或频道。
- 完整离线build通过。实际`SpatialPortLighting`与原生VertexConsumer离线验证24个顶点/六面、满亮度、四档明暗、坐标与ModelData保持；隐藏OpenGL实际编译/链接并读回两种正式片元程序各六组颜色，亮度与alpha符合预期。日志`build/spatial-material-check/port-lighting-verification.log`、`brightness-verification.log`、`effects-brightness-verification.log`及`build/spatial-brightness-port-build.log`。未启动Minecraft客户端，游戏内效果尚未实测。

## 递进空间巨构空间律令正式写入（2026-11-13）

- 用户确认“写入”，正式安装`effects-v1`已预览的空间律令：中心三轴封印/八面刻度与六极角括常驻，按原72秒交接六极刻度、三层界面、十二瓣光冠、交错曲带和归序封印。柔和灰蓝/白/青配色与透明度保持，中央访问端口可见；不更改原动作、外壳柔化、时间阵列或加工规则。覆盖下一节“仅预览”。
- `SpatialEffectsRenderer`使用共享3294四边形的参数网格（13176顶点），一次上传；实际位置、曲面和阶段透明度由GLSL150计算。每座巨构增加一个绘制批次和六个真实运动极点的uniform更新，没有每帧几何分配/上传、方块扫描、实体粒子、拖影缓存或补算。极点由原`SpatialMotion`求值，沿用服务端起始刻与partial tick。着色程序由资源重载管理，模型/程序变化时关闭旧GPU网格并重建。
- 标准透明混合、双面、保持深度测试、只写颜色及原生雾；不取消遮挡。沿用成型与外壳准备完成后播放/失效停播、原全局实体渲染、160格与完整包围盒规则。721个实际动作采样中全部特效含额外一格镜头宽度裕量均处于原包围盒，峰值5748个有效三角形。
- 隐藏OpenGL上下文实际编译/链接正式着色程序，并用transform feedback比对19组时刻/视角的每个有效顶点和颜色：均与预览一致，真实Java极点位置误差小于0.000008格。含正上方/侧面退化方向及72秒闭环。脚本和说明位于`docs/designs/progressive-spatial-entropy/effects-v1`，结果`build/spatial-effects-check`；完整离线build通过，未启动Minecraft客户端，不声称已实测游戏内FPS。

## 递进空间巨构特效候选（2026-11-13）

- 用户要求设计巨构特效，本轮新增`docs/designs/progressive-spatial-entropy/effects-v1`“空间律令”对话预览：中心三轴封印常驻，六极刻度、三层界面、十二瓣光冠、交错曲带与归序封印按原72秒动作平滑交接，灰蓝/柔白/青色，无闪白、拖影或实体粒子。原运动与柔化外壳保留，中心端口可见。
- 仅设计预览，不修改正式Java、资源或JAR；后续写入需以此目录为候选来源。几何与循环检查、真实WebGL八时刻、播放/开关和窄屏检查通过，已查看阶段截图，未启动Minecraft。浏览器几何生成不作为游戏FPS保证，正式实现需复用静态网格并限制曲面更新。

## 递进空间巨构动画材质柔化（2026-11-13）

- 用户反馈巨构动画苍白刺眼，空间三轴天仪运动外壳采用独立`SpatialStructureMaterial`：纹理与原方向明暗相乘后，按亮度权重混合至88%色度，再乘86%亮度。大面积白色由255降至约219，青蓝适当柔化，黑色不抬白；保留透明度、雾、深度遮挡、连接纹理和72秒动作。
- 通过原生`RegisterShadersEvent`注册，资源重载管理着色程序，继续使用18个共享GPU静态网格；不增加逐帧烘焙或世界扫描。不改普通方块图集、中央端口、时间阵列、多面体和星环。
- 完整离线build通过；隐藏OpenGL上下文实际编译/链接GLSL150，白/青/灰/暗/黑/半透明六组像素读回与预期一致，日志`build/spatial-material-check/verification.log`。未启动Minecraft客户端，游戏内观感尚未实测。

## 四种单元统一传递频道（2026-11-13）

- 用户要求等价物质单元、超时空样板单元、中天装配单元、瞬发执行单元均支持真实AE密集节点；四种统一六面接网、默认传递32频道，自身不占频道，遵循AE频道模式。递进空间核心原有导通保持，不依赖巨构成型才导通。
- 共用`AeUnitBlock`和`SpatialModuleBlockEntity`，注册实体类型覆盖四种单元及递进核心；节点保存所有者和NBT，拆除/卸载销毁，重新加载正常恢复。仅样板单元具有512样板槽和原有成型后共享界面，其余单元/递进核心不分配样板槽、不显示于样板终端、不打开样板菜单；既有材质、并行和未定义额外功能保持。
- 旧存档原本无实体的三种单元在服务端区块加载时补建缺失实体，保持原方块及朝向。先按区段调色板排除无关区段，只扫描包含这三种方块的区段；只操作正在加载的区块，不查找/加载相邻区块、不每tick扫描，不覆盖已有实体或样板NBT。JEI中英文频道规则同步。
- 专项20项GameTest通过，包含四种单元串联传递32个真实需求频道、六面能力、拆断与重连、原样板保留，以及旧状态无实体补建/重复加载/非样板零槽。完整离线构建通过；日志`build/spatial-all-units-channels-verification.log`，最终说明资源打包日志`build/spatial-all-units-channels-package.log`。未启动Minecraft客户端。

## 递进空间巨构成型外观与样板界面（2026-11-13）

- 本节覆盖旧的“未安装72秒运动”“54格分页”和“未成型可打开单模块界面”描述。超时空样板单元仅所属真实巨构成型时允许右键打开，独立放置/结构失效不能打开；`createMenu`及菜单操作同时检查成型、整组成员和权限。失效后旧菜单禁止操作。每单元512真实槽和原NBT保留，不把库存集中搬迁。
- 统一界面参考用户EAE装配矩阵截图及本地`GuiAssemblerMatrix`：195×201主区，左侧AE原生图标按钮、顶部搜索和真实运行份数、9列×4行样板、右侧原生大滚动条，下方玩家背包。36个可见槽同步，以9格一行滚动；12单元6144槽，最大行679，最后四行实际33槽。支持跨模块、整组Shift插入、隐藏空槽、清空搜索与帮助；不添加无功能的取消任务按钮。中文搜索由客户端本地物品名匹配为有界ID列表，服务端在当前真实配方输出中筛选并映射槽位，不信任客户端选取库存。仓内36个样板槽常态显示样板主产物图标，使用AE原生缓存输出显示接口；不替换真实槽内容、取放、同步或悬停，背包和鼠标持有样板仍显示样板本身。无法解码时保留原样板图标。旧处理样板仍可取出。
- 成型时安装已认可的10号三轴天仪“天序重铸”72秒连续刚体循环，原始`motion-core.js`保持。`six-motion-studies-v1/install_motion.cjs`导出原动作Hermite关键点、18部件划分及预览矩阵校验样本至`assets/ae2ts/animations/spatial_tri_axis.json`。正式11880格外壳逐格恰好归属一次，材质读取正式服务端蓝图，不恢复历史材料。中央3×3×3仅隐藏周围26个模块，正中央空间访问端口始终保留原位外观；27格均不加入运动网格，仍是原来的方块、碰撞、节点、交互和库存，不移动或删除实际结构。端口在成型显示期间烘焙时关闭邻面剔除，避免仍实际存在的26格模块把端口六面挡掉；不影响其他方块或时间阵列。
- 视觉由服务端同步成型标记和持久起始世界刻，更新包不含任务/库存。结构未成型、破坏、控制器卸载或换世界恢复原位显示，重新成型重新起转；完整结构存档重载保留既有相位。动画取决于成型，离线暂停加工规则不变。时间阵列的动画与原7³头部隐藏逻辑保持。
- 渲染每个部件只上传一个共享GPU静态网格，剔除同部件内面；每帧最多64方块模型查询/约1ms准备和一个部件上传，全部网格就绪才替换静态外壳，不每帧烘焙或扫描世界。运行只提交18矩阵，按真实世界刻加partial tick连续求值原Hermite动作，复用矩阵和四元数，不再把空间巨构锁到30Hz或逐帧分配姿态数组；时间阵列原30Hz规则不变。资源重载释放旧GPU网格并重建。隐藏查表具有区段快速排除，改变时每tick最多请求4个相关区段重建。空间端口采用全局方块实体渲染路径，避免中心区段遮挡/视角裁剪导致整座消失；仍由NeoForge按完整运动包围盒作视锥剔除，160格距离按相机至整座包围盒最近点计算。
- 动画网格准备时使用每个独立刚体的不可变方块邻域，通过与静态世界相同的连接纹理模型计算六面边/角掩码。相邻同类时间/空间约束方块的同平面内部边框消除，异类材质、台阶和不同运动部件交界保留收边；不在运行帧读取世界或重新计算纹理。
- 样板产物图标与中央端口保留修订：18项无界面专项GameTest及完整离线build通过，日志`build/spatial-pattern-display-port-verification.log`；成品类已核验，未启动Minecraft客户端进行视觉验收。
- 2026-11-13渲染修复专项18项GameTest与完整离线build通过；新增连续子帧/复用矩阵对原JS样本、真实18部件同材质连接/拆分边界及六向完整面内角检查。日志`build/spatial-render-fix-verification.log`。未启动Minecraft客户端，不声称已完成游戏内流畅度与转动视角实测。
- 专项16项GameTest及完整离线build通过：成型/独立访问、6144真实槽、筛选/中文查询编解码、跨511/512、末行、Shift、长整数运行数、破坏重组、视觉同步不泄露库存、18部件/11880格一一覆盖、JS/Java姿态比对与闭环刚性、既有真实加工和调度器回归。界面纹理已离线查看；未启动Minecraft客户端，游戏内渲染尚待视觉验收。界面确定性源`docs/designs/progressive-spatial-entropy/pattern-gui/generate_panel.py`。

## 递进空间巨构样板类型（2026-11-13）

- 用户所称“递进时间熵减阵列”按当前有统一样板界面的递进空间熵减构型落实：仅接收合成、锻造台、切石机三类已编码样板，拒绝处理样板、空白样板及普通物品。`SpatialPatternRules`统一约束手动槽、Shift转移、实体库存及AE样板终端插入，并用于服务端配方发布；中英文JEI规则同步。
- 三类样板沿用AE真实分子装配器接口执行，仍每份100配置AE、10tick；锻造台与切石机走普通逐份调度，原工作台长整数批处理范围不扩大。旧NBT中的处理样板保留、可正常取出/拆除返还，不再发布或执行，不静默删除库存；直接库存恢复接口保留。

## 巨构搭建受阻提示（2026-11-13）

- 两个调度器发现第一个实际阻挡方块时，额外只向搭建玩家发送该位置的红色3像素透视线框，每500ms亮/灭、最多30秒；每次重试替换旧标记，成功或其他失败清空，移除障碍/换成目标材料、切换世界或断线后清除。沿用蓝图确定顺序，只检查实际生成格，不把空腔和正确材料误判为障碍；权限拒绝的空格不标记。
- 参考本地EAE无线集线器的`EAEHighlightHandler`及Glodium `HighlightRender`（红色、500ms闪烁、3像素透视框），独立实现，不增加EAE/Glodium依赖。单标记、每tick至多读一个已加载方块；渲染无扫描/粒子，独立图层仅写颜色并仅提交自身缓冲，192格/视锥裁剪。服务端确定位置和维度，客户端不参与搭建判定。未启动游戏客户端。
- 时间阵列与递进空间巨构的调度器在搭建位置存在阻挡时，均在左下角聊天栏以红色显示“多方块搭建受阻!”。预检、停止搭建、保留阻挡方块与材料规则不变。

## 递进空间熵减构型统一样板界面（2026-11-13）

- 用户要求参考装配矩阵，同一成型巨构所有样板单元作为一个样板整体，右键任意样板单元打开相同界面。`SpatialPatternGroup`只查询入口周围中央3×3×3的真实成型空间端口，按确定的x/y/z顺序组合其全部样板库存，不按AE网络合并其他结构或附近单元。
- 每单元仍512个真实槽、数据仍保存原模块NBT，不复制/迁移/新增中央库存。总容量=模块数×512，界面54格分页，动态页数，支持前后页及首页/末页；页可跨模块511/512边界。Shift插入面向整个组合库存，所有入口取放立即作用于同一份实际样板。未成型时保留单模块512槽整理入口；成型后重新打开为整体。
- 菜单固定本次模块身份快照，服务端检查入口距离、实体、整组权限和成型状态；成员增减/替换、结构破坏、卸载或入口移除后旧菜单失效，禁止自动把旧槽映射到新模块。重新成型后重开获得新容量。拆掉一个样板单元仅返还它实际保存的样板，其余保留；既有AE样板访问终端与配方发布继续使用真实模块库存。
- 参考本地ExtendedAE-1.21-2.2.29-neoforge.jar的ContainerAssemblerMatrix、ClusterAssemblerMatrix与TileAssemblerMatrixPattern：矩阵统一查看成员库存，实际模式仍由部件持有。不添加ExtendedAE硬依赖，不改外观、能耗、并行或频道规则。专项加入12入口/6144槽、跨模块操作、Shift溢出、末页42槽、NBT与成员移除测试。

## 递进空间熵减构型JEI与离地标注（2026-11-13）

- 新增独立JEI巨构类别`ae2ts:progressive_spatial_entropy`，从空间几何访问端口及多方块结构调度器进入，材料/模块的用途也关联该页面。真实100×100×100蓝图预览支持旋转、缩放、平移、逐层查看；核心区以六面递进核心、八角中天、十二棱样板为对称示例，明确可替换，不作为固定模块要求。
- 固定外壳11880块与端口用料来自服务端同一蓝图，另需26个自选模块。两页规则列出位置白名单、512槽、10亿/8个及以上9.2E并行、32频道、接网与CPU需求、100AE/10tick加工及调度器搭建方法。
- JEI顶部和Jade空间端口提示显示“参考离地高度：50格”，明确以主核心底面到平整地面顶面计；JEI悬停解释最低外壳贴地为参考，不改变成型规则。数值从真实蓝图最低Y=-50计算，不使用旧时间阵列的2格。Jade显示参考值，不声称测量实际地形距离，不添加物品悬停说明。
- JEI为可选独立插件，不从公共注册路径加载其类；几何面片按页面缓存。未启动Minecraft客户端，视觉需后续游戏内验收。

## 递进空间熵减构型功能（2026-11-12）

- 本节覆盖递进空间核心、超时空样板单元及空间几何访问端口此前“仅外观、无节点/库存/菜单”状态，所有已确认模型和纹理保持。采用已确认10号三轴天仪100×100×100固定外壳，资源`data/ae2ts/multiblock/progressive_spatial_entropy.json`，外壳11880格；中央3×3×3中心为空间几何访问端口，周围26格必须全部填满。
- 核心六个贴面位置仅允许递进空间核心、瞬发执行单元、中天装配单元、等价物质单元；其余20格仅允许超时空样板单元、中天装配单元、等价物质单元。用户确认“递进合成核心”就是递进空间核心，不另注册。“中天”每个增加10亿并行，8个及以上统一Long.MAX_VALUE（9.2E），0个没有加工并行。
- 每个超时空样板单元提供512个真实编码样板槽，54格分页共10页，末页26格；支持AE样板访问终端。四种单元与递进空间核心均具有真实AE密集节点，默认传递32频道并遵从AE频道配置，自身不占频道。空间端口占一个频道，成型时连接内部样板节点，因此六个贴面全用被动模块时也能从外侧样板单元接网。
- 成型端口作为真实ICraftingProvider处理AE工作台编码合成样板，使用配方实际组装结果和剩余容器；加工消耗与无加速AE分子装配室相同，每份100配置AE、10tick，CPU原生调度能耗另循AE。标准原版有序/无序配方支持按long数量压缩批次，原生AE CPU与本模组精确订单不逐份遍历十亿次；自定义配方回调走普通单份提供器。其他模组CPU仍可用标准提供器，未单独承诺其批量调度吞吐。
- 已付费任务、未能返网产物和不足一次加工的已扣能量信用保存NBT。断电/离线/缺结构/区块不全时暂停，网络满保留产物；拆除有内容端口掉落一个带任务数据的端口物品，避免海量掉落与额外空端口。样板单元拆除返还实际样板。
- 多方块调度器潜行右键空间端口只搭建固定外壳，保留玩家中央26格选择；预检边界、区块、障碍与权限，生存只扣实际成功补建材料，创造免费。不会强制加载区块。完整外壳采用事件失效及20tick检查节流，中央26格实时检查；每tick最多256异质工作记录/产物种类，数量以long压缩，不按并行数分配对象。
- 等价物质单元、瞬发执行单元当前仅允许作为结构模块，额外作用待用户定义，不编造资源费用或效果。此前72秒运动候选本次未安装。界面和Jade读取服务端真实成型、在线、样板容量及并行，不添加物品悬停说明。
- 实现`src/main/java/org/ae2ts/ae2ts/spatial`；说明`docs/designs/progressive-spatial-entropy/implementation.md`；专项`build/spatial-entropy-test.gradle`，无界面GameTest，不启动Minecraft客户端。

## 递进空间核心外观正式写入（2026-11-13）

- 用户授权写入方块。注册`ae2ts:progressive_spatial_core`方块及物品，中文“递进空间核心”，英文“Progressive Spatial Core”，创造栏列于时间核心组之后。默认64堆叠，铁镐及以上采掘掉落自身；完整单格、金属音效，无方块实体或ticker。
- 纹理和cube_all模型逐字节采用`docs/designs/progressive-spatial-core/v2_memory_winding`已确认细线缠绕版，16×16静态六面同纹，银白底板、青蓝错位折返细线及青白小内核。禁止用v1菱形晶阶覆盖。
- 仅外观落地，不增加配方、加工、库存、AE节点、FE、菜单、动态效果或额外悬停说明；功能仍待用户定义。覆盖下文“未注册/未写入”历史状态。完整离线build及成品包资源核验通过，未启动Minecraft。

## 递进空间核心细线缠绕候选（2026-11-13）

- 用户要求像内存单元一样有细线缠绕。最新候选`docs/designs/progressive-spatial-core/v2_memory_winding`参考正式时间内存单元，取消v1大菱形晶阶，改为单像素青蓝纵干线、错位折返缠绕和浅银灰外回路，绕过中央小型青白内核；银白大面保持。16×16静态六面同纹、180度旋转对称，预览含内存单元对照。
- 仅设计候选，未注册或写入正式资源，无功能、动态特效、立体导线或额外悬停说明。覆盖v1外观候选，v1保留为历史。

## 递进空间核心外观候选（2026-11-13）

- 用户要求设计“递进空间核心”。候选源`docs/designs/progressive-spatial-core/v1_ae_steps`，16×16静态六面同纹、银白外壳及菱形逐级收束晶阶，AE深灰紫凹槽、蓝青内层和2×2白色中心；四边青蓝短接点，四向旋转/镜像对称。保留干净白色角面，与样板单元方回纹区分。
- 仅外观预览，未注册、修改正式资源或定义功能；不添加库存、AE节点、FE、菜单、配方、粒子或额外悬停说明。模型草案为完整一格cube_all，预览为按实际像素生成的几何示意，未启动游戏。

## 四种AE单元外观正式写入（2026-11-13）

- 用户授权四种方块写入。注册`equivalent_matter_unit`等价物质单元、`spacetime_pattern_unit`超时空样板单元、`zhongtian_assembly_unit`中天装配单元、`instant_execution_unit`瞬发执行单元及对应普通方块物品；创造栏列于超时空装配单元之后，顺序同上。
- 正式资源逐字节采用`docs/designs/four-ae-units/v4_white_pattern`：等价物质与瞬发执行保持v2重构，中天装配保持v1，超时空样板使用最新白色/浅银灰供应器回纹和青白接点。20张16×16静态纹理、完整单格模型，水平朝向放置正面对玩家，可旋转镜像；铁镐及以上掉落自身，默认64堆叠。
- 共用轻量`AeUnitBlock`及`AeUnitRegistration`；没有方块实体、ticker、库存、菜单、AE节点、加工、能耗、配方或额外悬停说明。仅落地外观，实际功能待用户定义。覆盖下文“未注册/未写入”的历史说明。
- `install_material.py`安装及核验正式资源与确认源、包内资源；离线完整build通过，未启动Minecraft。

## 超时空样板单元白色回纹（2026-11-13）

- 用户要求紫色换成白色。最新候选`docs/designs/four-ae-units/v4_white_pattern`仅将样板单元v3淡紫大面换为白色、深紫回纹换为浅银灰以保留层次；青白接点、外边及凹框、方形图案、16×16静态六面同纹保持。其余三种全部资产逐字节不变。仍仅外观预览，未写入游戏。

## 超时空样板单元参考原版AE供应器（2026-11-13）

- 用户要求超时空样板单元以原版AE样板供应器为参考。最新候选`docs/designs/four-ae-units/v3_pattern_provider`读取AE2 19.2.17实际纹理/模型后重绘，取消v2竖卡匣，改为银白窄框、深灰紫内框、淡紫层叠方形回纹及四边/中心青白接点，16×16静态六面同纹，与原版cube_all表达一致。仅设计预览，未写入游戏或定义功能。
- 等价物质单元、中天装配单元、瞬发执行单元保持v2全部贴图、预览模型和立体图，逐字节核验。对照图`pattern-provider-comparison.png`展示原版与候选同视角比较，原版参考资源不进入发布包。

## 四种单元中三种重构候选（2026-11-13）

- 用户要求“除了装配单元其余重构”。最新候选`docs/designs/four-ae-units/v2_rebuilt`：中天装配单元保留v1全部纹理、模型和立体图，逐字节核验；等价物质单元改为阶梯八角聚合腔，超时空样板单元改为单片竖立卡匣，瞬发执行单元改为双银灰闸片与竖直青白缝，三个正面及侧顶背底全部重绘。
- 仍16×16静态、银白大面/灰紫凹槽/蓝青或淡紫内件，核心图案左右对称，原v1保存为历史。仅外观候选，未确认写入、不添加功能或修改正式资源。

## 四种AE单元外观候选（2026-11-13）

- 用户要求设计等价物质单元、超时空样板单元、中天装配单元、瞬发执行单元，材质紧贴AE并各有风格。候选源`docs/designs/four-ae-units/v1_pixel_family`，16×16原创静态贴图、银白窄框及深灰紫凹槽，参考AE实际接口、样板供应器、聚合器与装配室。
- 四种主纹样分别为青色双腔平衡、淡紫三层样板、青蓝四向夹具、浅青直通脉冲。正面主纹样左右对称，侧顶面同族且降低细节；完整单格立方体。预览含实际像素贴图及透视，不是游戏截图。
- 仅外观候选，尚未确认或注册，不添加功能、配方、库存、AE节点、储能、工作动画或额外悬停说明；功能需用户后续定义。未改正式资源或启动游戏。

## 三轴天仪72秒连贯运动候选（2026-11-13）

- 用户要求整体更连贯、尽量72秒。10号“天序重铸”现为准确72秒，覆盖下文96秒。保留解锁、三层环阵、十二瓣王冠、对向换层、三轴重组构图，删除中途成冠与换层停驻，归位衔接不再排队等待；起始和最终仍短暂定形。
- 平移改为保持范围的单调三次曲线，朝向使用符号连续的归一化四元数三次曲线；关键点两侧位置和速度连续，不再逐段完全停转。主要内部衔接时刻仍有环弧运动。11907方块、材质、核心固定及其余五套保持，仅更新预览。原96秒源留作历史`motion-core-v2-96s.js`。
- 通过刚体、循环、关键点速度连续及39帧WebGL检查，进度半程显示36/72秒；未启动游戏或写入正式渲染器。

## 三轴天仪多阶段拆解重组候选（2026-11-13）

- 用户喜欢拆开再重组，要求丰富运动。仅10号预览改为96秒“天序重铸”：六极退锁、三轴环弧错时分离、三层水平天阶、中层与上下层反向错位、十二瓣直立王冠、上下层对向穿行换位、三轴重新对准、分批咬合与六极锁定。核心全程固定，缓启停和阶段停驻，首尾精确复原；覆盖此前10号64秒动作。
- 保留11907个原方块、最终六种材质、3×3×3核心及静态100×100×100。构件只作刚体平移旋转，无粒子、光束、拖影或额外环；其余五方案动作保持。运动展开范围另计，不承诺运动中实体无碰撞。仍仅设计预览，未改正式Java、游戏资源或成型规则。
- 源`docs/designs/megastructure/six-motion-studies-v1`；检查原方块守恒、刚体、循环和关键帧连续、主要构型环弧中心不重叠，以及39个实际WebGL画面、播放和窄屏。对话预览默认10号，可拖动进度检查各阶段。

## 三轴天仪立场外壳改石英（2026-11-13）

- 用户最新要求原360块立场外壳全部换成原版石英块`minecraft:quartz_block`。其余五种材料、11907块总量、3×3×3核心、100格静态占地及动画保持；材质坐标与预览同步。覆盖此前立场外壳及全部材料属本模组的描述，仍未写入游戏。

## 三轴天仪约束立方材质定稿候选（2026-11-13）

- 用户最新逐项替换10号三轴天仪材料，按替换前类别同时映射，禁止连锁替换：时间水晶→时间约束立方，空间水晶→空间约束立方，磨制时间/卢克斯水晶→对应普通水晶，海晶灯→立场外壳，原时间约束立方保持，时间稳定核心→空间约束立方，中央核子→空间访问端口`ae2ts:spatial_geometry_access_port`。
- 当前六种实际材料：时间约束立方6000、空间约束立方2936、普通时间水晶块1440、普通卢克斯水晶块1170、立场外壳360、空间访问端口1，总11907块。核心仍3×3×3、端口位于正中；环体静态100×100×100及纯运动保持。坐标、贴图预览和数量验证同步，覆盖此前材质说明；仍仅候选，未写入游戏或添加功能。

## 三轴天仪3格核心与水晶外壳（2026-11-13）

- 用户最新指定中间核心为3×3×3，外壳石英换成本模组时间水晶块`ae2ts:time_crystal_block`，青色混凝土换成空间水晶块`ae2ts:spatial_crystal_block`；不是磨制时间水晶或染色混凝土。原磨制时间水晶分段、卢克斯锁点、海晶灯保持。
- 10号中央核心现为27个整数方块、总用料11,907块；外环静态100×100×100保持。偶数外环半格中心与奇数核心最近整数中心相差半格，不缩放方块。覆盖此前12,880块及放大核心描述。图册、材质蓝图和纯运动预览同步，仍未写入游戏。

## 三轴天仪实际方块材质（2026-11-13）

- 用户要求巨构使用本模组及原版方块，当前明确对象为100×100格的10号三轴天仪。12,880个原坐标完整保留，主环石英块与磨制时间水晶块、青色混凝土及少量海晶灯嵌条、磨制卢克斯水晶锁点，核心使用时间约束立方、时间稳定核心与超时空缔造工厂核子；不填实空心环面，不增加其他模组材料。
- 逐方块ID及精确数量见`docs/designs/megastructure/six-motion-studies-v1/tri-axis-actual-blocks.json`和`tri-axis-materials.md`。动画预览读取本模组正式贴图与本地Minecraft 1.21.1贴图原像素，支持材质近观，19组刚体动作保持。海晶灯只显示本体，无外加光晕或特效。当前仍为材质蓝图和预览，未搭建世界、写正式结构或改变功能；其余五套仍保留概念配色。

## 三轴天仪100格占地（2026-11-13）

- 用户指定截图中的10号三轴天仪水平占地为100×100格。当前按静态外框占地落实，三轴等比例为100×100×100；整数方块坐标-50～49，几何中心(-0.5,-0.5,-0.5)保证偶数宽度四向对称。保留三环、六极及中央核相对比例，精确用量12,880块。
- 六方案图册、坐标及动画预览同步。10号运动平移按100/47比例适配、固定镜头容纳展开；原64秒动作保持，运动展开边界另计，不承诺全程限在100×100内。其他五方案不变；仍仅设计预览，未写入游戏。

## 六巨构运动候选（2026-11-13）

- 用户要求为06、10、12、14、16、20设计华丽、威严壮观且具有高维造物感的纯运动动画，暂不加特效。候选分别为对穹开天56秒、天轴改律64秒、易维巡礼60秒、层天展卷56秒、四翼加冕60秒、经纬重宪72秒。
- 保留每个原方块及材质，中心核固定，构件只做刚体平移旋转、缓启停、首尾闭合；无粒子、光束、拖影或额外复制环。06整穹、12整框、16整翼保持完整；10环弧与20经纬接点允许解锁运动。
- 设计源及专项在`docs/designs/megastructure/six-motion-studies-v1`；对话预览`six-megastructure-motion.html`可选六结构、播放暂停、进度、速度和远观/仰视。已核验原方块守恒、刚体及循环连续、实际WebGL和窄屏。仅预览，未写游戏代码、正式资源或结构成型规则。

## 巨构候选保留六方案（2026-11-13）

- 用户从20张巨构预览中选定06双穹光井、10三轴天仪、12空心界匣、14星海透镜、16折光圣翼、20天穹圣球，其余舍去。沿用原编号，后续以这六个方案为候选。
- `docs/designs/megastructure/twenty-concepts-v1`图册、蓝图、生成源、汇总图与下载包已仅保留六方案；`index.html`切图按06→10→12→14→16→20循环。仍属设计预览，未写入游戏结构或定义功能。

## 巨构星环轮换与进档渲染优化（2026-11-13）

- 用户要求减少同时存在的星环、总量不变，覆盖下文八条常驻规则。仍保留8条身份、六青两白、框内轨道半径/宽度/白芯，改为最多3条同屏，每约2.93秒换入下一条，每条持续8.8秒，首尾0.35秒平滑渐变；完整8轨轮换约23.47秒，任何时刻保持至少2条可见，无轨迹虚影。
- 星环每轨从160段降至80段，三条邻接带共享边界保持；8轨静态网格只建一次，逐帧用旋转姿态复用，不再30Hz生成八轨顶点和临时逐顶点对象。单帧星环面片上限从3840降至720。保持轮转方向、尺寸、真实遮挡和形态切换时的连续运动。
- 多面体30Hz及72秒时序保持，曲面边缘细分8→4、内面递归深度3→2，缓存上限48→12；动作、端点、白金青配色保持。实体双环首次模型查询分帧，每帧最多64格/约1ms预算（单格查询无法强制中断），资源重载后重建；减少重复随机源和法线对象分配。隐藏实体环的区段刷新改为只标记实际受影响区段、每tick最多2区段，替代一次性标记所有邻区，换世界清空队列。
- 无画面测量记录`build/array-animation-before.log`与`build/array-animation-after.log`：曲面缓存未命中临时分配约7,130→3,190KB/次，中位耗时4.34→2.02ms；复用星环姿态约0.1KB/次。只是本机Java测量，不当作游戏FPS或所有进档卡顿已解决。此前日志还记录JEI启动10.87秒。专项`build/polyhedron-subcycle-test.gradle`、性能`build/array-animation-performance.gradle`，未启动游戏。

## 工作机器FE条截图校色（2026-11-13）

- 用户指出亮紫储能条与闪电科技灰蓝参考差异明显。三机共用条改为按用户第一张截图逐像素重建的`textures/gui/machine_energy_bar.png`，灰蓝/深灰分段及浅白框，完整6×18（已含边框），内芯4×16，位置（151,37），不再额外包一层框或使用AE原生亮紫纹理。覆盖下文8×20及原生紫色纹理规则。空态20%透明度、按真实比例自下填充与真实FE悬停保持。
- 源`docs/designs/machine-gui-lightning-reference/install_energy_bar.py`；截图原像素为4倍最近邻，原生6×18还原后与参考24×72区域完全一致。仅视觉修订，容量、同步、存取及输出配置保持。

## 工作机器储能条与装配单元界面修订（2026-11-12）

- 三台机器共用FE条改为闪电装配室同款AE原生压印器6×18储能纹理，外加一像素浅色框，总8×20，位于输出旁（150,36），替代此前8×36长条。空态原生纹理20%透明度，按实际FE比例从底部向上裁切填充，保留真实数值悬停、容量和同步，不新增模组依赖。
- 超时空装配单元中间改为闪电装配室式31×10细灰右箭头，位于（82,41），浅白进度从左往右覆盖；删除旧粗空心描边箭头。进度只取真实同步数据，未定义配方仍为0。参考来自本地ae2lt-2.1.3实际资源及界面代码，记录在`docs/designs/machine-gui-lightning-reference`。
- 装配单元输出配置完整沿用注入器/镌刻机：默认自动输出关闭，开启后才显示第二个输出面配置按钮，使用相同图标、六面十字面板、清空/返回和服务端操作规则；关闭自动输出保留已选面。取消独立输入配置及旧向上箭头按钮，输入九格始终六面开放；旧存档inputMask忽略并不再写入，库存、FE与输出选择保留。本条覆盖下文独立输入面配置的旧描述。

## 超时空装配单元机器基础（2026-11-12）

- 用户后续定义为AE工作方块，覆盖下文“仅外观/无节点/无库存”等历史状态。接入真实AE节点，六面可连网，不占频道；从AE网络转换补充本地100,000,000 FE。对外FE能力只读供Jade显示，不开放外部FE灌入或抽取。Jade按服务端真实节点显示在线/离线。
- 176×176机器界面，名称在左上角；左侧3×3九格输入（20,20起、18间距），中间向右进度箭头，右侧单格输出（122,38）及共用FE条（150,28）；右栏四个独立加速卡槽，每槽一张AE加速卡。输入/输出遵循普通物品堆叠上限，不自行推定65,536容量。槽位悬停仅正常物品信息。
- 左栏自动输出、输入面配置、输出面配置三按钮；输入输出六相对面独立保存，同面可同时启用。默认六面输入、输出面全关、自动输出关；输出面决定自动化提取权限，自动输出开关仅控制主动推送。自动化只暴露九输入及单输出，不暴露卡；输入不可自动抽取，输出不可手动或自动插入。保留句柄实时读取面配置，不加载目标区块。服务端校验距离、实体及编辑权限。
- 库存、卡、FE及面配置保存NBT，旧纯外观存档获得默认设置；拆除返还实际库存。保留已确认模型、纹理和腔内工作特效。用户尚未定义加工配方、耗能或时长，当前不消费材料、不虚构进度或自动激活工作特效；卡槽与倍率就绪，实际加工待用户继续定义。GUI源`docs/designs/spacetime-assembly-unit/machine-gui`，专项`build/assembly-machine-test.gradle`。

## 时间镌刻机六格输入（2026-11-12）

- 用户要求左侧输入改为6格，后续最终布局改为3列×2行（覆盖原2列×3行），起点（20,20）、间距18，每格保持65,536容量。此次布局调整其余不变。仅扩大输入缓存，不增加并行：仍按单槽单配方、原2048批次上限、原时间和16M FE任务能耗逐批加工；空白/无配方的前格不挡后格，启动新批次优先选与当前输出兼容且容量足够的输入，进行中的批次绑定来源槽并保存。
- 为旧存档兼容，保留输入0、输出1、升级卡2～5，新增输入6～10；NBT布局版本3，原大数量库存和旧卡布局迁移保持。自动化暴露7槽（输入0、输出1、新输入2～6映射内部6～10），所有六输入可自动插入，升级不外露，仍只按原规则抽取输出。菜单总47槽，支持全部输入大数量取放、Shift合并/填空、正常堆叠提取与拆卸掉落。FE条、工作扫描、输出/升级位置、普通悬停及注入器保持。面板源`docs/designs/time-machines/engraver-six-inputs`；专项`build/engraver-six-input-test.gradle`。

## 今后工作机器的FE储能显示（2026-11-12）

- 已按用户后续要求适配时间注入器与时间镌刻机：在输出槽右侧（150,28）加入8×36浅灰边框、淡紫分段储能条，悬停显示实际整数FE与真实容量（注入器8,000,000、镌刻机16,000,000），配置面板时隐藏。客户端只读菜单服务端同步数据，储能和容量各拆成两个16位字段传输，避免大数截断；真实能耗、补能和库存规则不变。共用`MachineEnergyBar`，专项`build/machine-energy-test.gradle`验证能耗及同步边界。
- 用户要求今后新增的工作机器参考闪电科技截图，在输出槽旁设置细长竖直FE储能条，按真实当前储能/最大容量显示填充比例，鼠标悬停显示“当前储能 / 最大容量 FE”（如`0 / 20000000 FE`）。沿用AE风格浅灰边框与分段能量条，数量由服务端真实储能同步，不以动画或估算值代替。
- 此要求为机器界面的储能条及其悬停提示，不在机器物品或输入/输出物品槽的悬停中添加容量说明，与此前删除“已存储：… / 65536”规则兼容。本次记录未来设计规范，未要求改动现有机器；没有FE储能机制的纯外观方块不编造储能或容量。

## 时间注入器顶部与左右回纹（2026-11-12）

- 用户要求注入器左右两侧与顶部都加入背部同款青蓝方形回纹。正式图集覆盖源为`docs/designs/time-machines/v7_injector_spirals`，从V6银灰版本的背部复制8×8回纹至顶部（4,4）与两侧共用岛（18,16）；两状态和别名同步，背部、银灰底部、内侧及其余像素、UV、几何、功能不变。镌刻机保持V6，旧脚本不得覆盖V7注入器图集。

## 时间机器银灰面板与深灰底部（2026-11-12）

- 用户随后根据游戏截图要求底部也改为银灰色，覆盖本节原深灰底部配色。V6底部外框和中心板改为与外壳同族的浅银灰，保留较深银灰凹槽、亮银倒角和原蓝青嵌条；两台、两种状态和别名同步，图案、UV、几何及动画不变。
- 用户以两张机器材质截图要求注入器、镌刻机采用浅银灰大面板及深灰嵌框底部，并附蓝青纹理。正式设计源改为`docs/designs/time-machines/v6_silver_panels`：外壳由冷白陶瓷调整为中性浅银灰，顶面为干净矩形面板、灰色倒角和对称蓝青短槽；底部为深灰外框、暗凹槽和灰色中心板，蓝青嵌条置于两侧边框。
- 保留V5背部青蓝回纹与原透明区、模型几何、UV和实际功能。注入器底部使用原64×64图集（32,0）处16×16岛；镌刻机新增`engraver_bottom{,_active}.png`，仅将最下层元素朝下外表面的纹理引用从`#top`分离至`#bottom`，避免顶面随底部变暗。待机与工作同步，外壳静态，镌刻机原8帧从左至右扫描与元数据保持。更早脚本不得覆盖V6正式资源。

## 时间机器青蓝回纹背部（2026-11-12）

- 用户参考截图要求时间注入器和时间镌刻机背部采用AE压印器式方形凹槽回纹，紫色部分改为青蓝色。正式资源使用`docs/designs/time-machines/v5_cyan_rear`，保留AE原像素回纹、深色凹槽及层次，只将三档紫色替换为浅青、青蓝和深蓝。
- 注入器64×64图集仅修改背板的8×8核心区域（1,24），镌刻机16×16背面仅修改（4,4）处8×8区域；待机/工作和别名资源同步。其他像素、透明通道、几何、UV、静态外壳及镌刻机从左至右工作扫描不变。旧版本脚本不应覆盖本次背部修订。

## 今后工作方块的悬停说明（2026-11-12）

- 用户随后明确本次两台机器是时间注入器与时间镌刻机，针对机器界面槽位额外的“已存储：数量 / 65536”提示。已删除镌刻机自定义容量提示与中英文语言键，统一走正常物品悬停；注入器原本已使用正常物品悬停，无此自定义容量行。保留物品自身原生提示、按钮操作提示、真实库存容量和数量角标；今后机器槽位不另加此类容量描述。
- 用户要求今后新增的工作方块不在物品悬停提示中添加截图所示的额外描述，例如“已存储：… / …”、容量、功能介绍或实现状态说明。默认保留正常物品名称及原版/模组环境自动提供的信息；功能与状态放在实际界面中，后续用户明确要求悬停说明时再添加。
- 此约定面向今后新增的工作方块，不据此删除已有存储元件等物品明确要求的容量与类型提示，也不全局屏蔽其他模组的提示。

## 熵物品占格大小（2026-11-12）

- 用户反馈熵偏小，要求与原版AE奇点占格大小一致。正式图集主体及内缘亮纹以中心放大1.2倍，主体直径由约20/32提高到24/32，对应原版奇点常态12/16的物品格宽度；外围碎片位置保持，避免越出物品格。模型不额外放大，32×32帧、64帧与8秒周期保持。安装脚本调用`pixels(time,1.2)`，原预览默认比例保留为历史记录。

## 超时空装配单元外观正式写入（2026-11-12）

- 用户要求先写入、功能稍后说明。注册`ae2ts:spacetime_assembly_unit`方块与物品，中文“超时空装配单元”，加入创造栏时间镌刻机之后；铁镐及以上采掘掉落自身。使用确认的`docs/designs/spacetime-assembly-unit/v2_ae_family`16×16静态透明框架纹理及AE原13元素/UV布局，保留四节点与上下装配台共12个内饰元素。
- 已确认六秒角括汇聚、光栅上扫、逐层体素装配、锁定复位及脉冲写入客户端渲染器；实际Java与候选逐顶点/颜色/透明度比对。所有动态元素在单格内，30Hz采样、共享LRU最多16帧、64格视距。渲染基底使用独立纯白贴图，不依赖巨构的资源。
- 默认`lit=false`静态待机，预留`lit=true`显示工作特效及亮节点，现阶段没有自动触发、红石启动或右键开关；不编造正在加工。只注册轻量渲染宿主，无加工ticker、配方、库存、菜单、AE节点、能力、消耗或多方块行为，等待用户定义功能。可用原版设置方块状态方式核验工作外观，普通放置始终待机。
- 确认资源由`v2_ae_family/install_material.py`安装，逐字节一致；专项`build/assembly-appearance-test.gradle`与`check_installed_parity.cjs`核验实际动画，不启动Minecraft。以下“仅预览”文字保留为历史记录。

## 超时空装配单元外观候选（2026-11-12）

- 用户要求参考AE分子装配室、EAE扩展分子装配室、闪电装配室先设计外观和特效。用户已认可v1腔内特效，否定通用白色框架；当前候选`docs/designs/spacetime-assembly-unit/v2_ae_family`直接采用AE实际13元素模型和逐面UV，16×16银白细边、深蓝内框、青色节点及玻璃斜向像素反光，预览下方有三台参考同角度外观。
- 已认可的6秒腔内角括汇聚、光栅上扫、3×3×3体素逐层成形和复位保留，特效段与v1规范换行后完全相同；四节点及上下装配台保留，全部位于单格范围。仅预览，未注册方块、写正式资源或定义功能，后续由用户决定。

## 熵物品外观正式写入（2026-11-12）

- 用户已确认并要求写入`docs/designs/entropy-item/v1_preview`：注册`ae2ts:entropy`，中文“熵”、英文“Entropy”，普通物品默认64堆叠，加入模组创造栏卢克斯水晶之后。
- 使用已确认32×32透明像素：深色坍缩内核、银白裂壳、青色内缘流动与青紫碎片逸散。64帧，2/3tick交替，总160tick＝8秒循环，关闭插值保留像素边缘；原生generated物品模型及PNG动画，不添加实体粒子或自定义渲染器。
- `install_material.py`直接求值已确认`entropy-core.js`生成正式图集与mcmeta，设计源与正式资源逐字节一致；AE原奇点仅作外观参考，不复制其贴图发布。本次不增加配方、能力或游戏机制。说明见`docs/designs/entropy-item/v1_preview/design.md`。

## 星环白色替换（2026-11-12）

- 用户要求黄色星环改为白色。正式轨道索引2和6整条改为青白色`#f4fcff`，其余六条青色星环与白芯保持；覆盖下文“六青两金”。不改变几何构体的金色细边、星环尺寸、框内范围、动画或相邻带防闪烁结构。

## 星环白芯闪烁与框内范围修正（2026-11-12）

- 用户游戏截图指出白芯闪烁、星环穿出框架。正式星环改为相邻的“彩边/白芯/彩边”三条带，共享同一组边界顶点；删除覆盖在彩带上的共面白色层，从几何上消除深度争抢，不使用靠镜头偏移或取消遮挡。
- 半径改为16.4/17.2/18.0/18.8格，倾角改为±0.28/0.38/0.48弧度，宽1.10格及白芯0.24格保持。最外缘19.35格，真实上框蓝图内切半径20.5格，全周转动及框架任意自转角均至少留1.15格水平间隙。覆盖下文22～25.3格旧尺寸。八条、六青两金、常驻、8.8秒周期和无虚影规则保持。
- 专项读取真实蓝图验证完整轨道边界，在0～80秒扫描每个实际顶点及白芯边界共享，避免只验证截取的一帧。实际几何/动画比对脚本同步采用修订后的星环尺寸；旧对话预览保留为历史设计。修复未启动Minecraft。

## 阵列特效与几何外观正式写入（2026-11-12）

- 用户明确授权“特效写入，巨构上的几何构体外观也写入”。正式实现以庄严感对话预览版本6为准，覆盖以下各节的“仅预览/未写入”、旧暗色材质及旧30/36秒独立子动画描述；以下内容保留为历史记录。
- 正式构体采用纯净白色大面、沿真实面轮廓对称的细金/青边，无电路噪点或偏置纹样。1×1纯白基底由`docs/designs/megastructure/polyhedron-material/v5_confirmed_white/install_material.py`安装，颜色与轮廓带在实际几何中生成；旧材质脚本不得覆盖正式资源。
- 6秒首次显现后，72秒往返四→六→八→十二→八→六→四，每段2秒停驻和10秒一体化演化；子动画结束即为下一多面体，禁止恢复原形后另播转场。各段分别采用支撑面生长、90度轴转收角、连续扭流束腰伸极、三瓣晶面潮汐及返程动作。整体216秒竖轴缓转，实体上下环96秒相反方向缓转，均平滑起转。
- 八条星环亮弧常驻，六青两金、白芯，半径22～25.3格、主体宽1.10格、白芯宽0.24格、可见弧长34%圆周；起转后8.8秒一周，跨形态切换不重置。只绘亮弧，无完整灰轨、柔光副层或拖影。
- 仅替换客户端视觉，真实方块、碰撞、多方块校验、CPU和动画起始时间同步规则保持；30Hz采样，几何共享LRU缓存上限48帧，星环独立于主体自转。维持160格渲染范围并扩大包围盒覆盖星环。
- `checkPolyhedronSubcycles`验证闭壳、法线、颜色、起止连续、时序、缓存及八弧；`check_installed_parity.cjs`将实际Java输出与确认预览逐点比对。安装说明见`docs/designs/megastructure/polyhedron-subcycles/installed-effects.md`。本次不启动Minecraft。

## 阵列整体动画庄严感候选（2026-11-12）

- 用户要求只显示星环、不显示截图中的轨迹虚影。对话版本6移除整圈低亮灰轨与外侧半透明柔光；只保留8条宽1.10格的青/金亮弧及白芯，各弧占圆周34%、全强度硬边显示并连续绕行。8条始终存在，不随周期消隐；轨道半径22～25.3格不变。已查看新版截图并通过常驻/跨周期及浏览器检查。覆盖下文版本5完整低亮圆轨的外观，仍仅预览。
- 用户最新要求星环一直存在，覆盖旧的一周后消失规则。对话候选版本5改为八条完整闭合星环：启动时一次显现，运行/停驻/形态切换期间始终常驻，环上亮纹按8.8秒一周连续流转，不随12秒阶段重置或消隐。保留版本4放大加宽后的尺寸及六青两金；已核验完整2π闭环、持续透明度、跨阶段/循环连续性及浏览器画面。仍仅对话预览，以下消失描述为历史记录。
- 用户要求重新考虑显现、构体动作及形态切换，远观体现严肃、庄严、洁净；先给建议与对话动画。新增独立候选`solemn-array-preview.html`，不覆盖此前已认可的动作预览，也未写正式Java、贴图或JAR。
- 用户反馈星环过细小，当前对话候选版本4将轨道半径加至22～25.3格（约原1.37倍），主光带宽从0.24格增至1.10格（约4.6倍），白芯及柔边同步加宽、倾角略增；近远镜头放宽以容纳新轨迹。8条、配色、每条转满一周后消失及原多面体演化保持。已查看新版远/近观截图，并通过原有轨道/循环与浏览器检查。以下版本3尺寸为历史值。
- 用户新增约八条星环围绕中心构体绕圆一周后消失。对话候选状态版本3已加入8条中心圆轨道，半径16.1～18.5格、不同倾角与起点、交替方向，六条淡青两条浅金，细光带与短尾迹。每段演化开始错开0.12秒显现，各用8.8秒转满一周后淡出消失，下一段重新出现；与实体双环独立，真实方块无变化。已检查一周闭合、轨道恒定半径、八条同时存在、终点透明度/销毁与真实浏览器远近观画面，仍仅预览。
- 用户最新澄清覆盖先前分段方案：子动画本身就是变成下一多面体的过程，结束时必须已经为下一形态，不能先恢复原形再另播形变。当前对话候选状态版本2按此重做：启动6秒后运行72秒，四→六→八→十二→八→六→四，每段12秒＝2秒停驻＋10秒一体化演化，不再有归稳原形/独立转场阶段。
- 六段动作分别为棱角生长（四→六）、轴转收角（六→八）、扭流结晶（八→十二）、潮汐凝极（十二→八）、反转展棱（八→六）、对角归一（六→四）。支撑面生长/退让与扭流、潮汐或轴转共用同一进度；动作结束直接得到目标闭壳。每段终点、运行中连续性、演化时已离开源形态、返程六面体及循环连接均已检查。该变化属于按用户要求修正的预览，正式Java/JAR仍待后续写入指令。
- 双环按96秒反向缓转并平滑起转，构体单一竖轴216秒缓转；固定中心与外观尺寸，白色大面、细金/淡青边。外壳按真实蓝图10137格合并示意，材质简化只用于观察比例及遮挡，不修改实际结构。默认整体远观暂停，点击从显现开始，提供近观、原速/2倍及拖动，后续循环不重复显现。
- 源及重建/检查脚本见`docs/designs/megastructure/polyhedron-subcycles/solemn-preview.md`；已检查真实浏览器WebGL绘制、启动/暂停/拖动/循环及320～736宽度，并查看亮暗背景截图。未启动游戏。

## 阵列几何构体材质（2026-11-12）

- 用户否定v4外观，要求材质至少对称，远观保持巨构威严与洁净感，并要求预览直接显示在对话框。当前v5仅为对话预览：白色大面、沿真实三角/方形/五边形面轮廓对称排列的浅金/冰蓝/细青边，取消所有斜向花纹与偏置装饰。对话预览可切换形态、展开程度和近远尺度，使用明亮候选光照，属于设计示意而非游戏截图。正式材质/渲染器/JAR不变。用户拒绝了本次启动游戏预览请求，不再重复启动。
- 用户继续要求完全重构外观材质、先生成预览图。新候选`docs/designs/megastructure/polyhedron-material/v4_crystal_armor_preview`重做为白色错层晶甲、蓝青三向夹层及分段金轨，移除旧中央菱形/四扇区/细断纹构图。仅预览，不写正式资源或发布包；仍沿用白、蓝、青、金亮色要求。
- 最新反馈：v2色调太暗，用户要求白、蓝、青、金亮色为基底，先生成预览。候选位于`docs/designs/megastructure/polyhedron-material/v3_luminous_preview`，仅供预览；其生成脚本不写正式资源，测试客户端通过`-PpolyhedronMaterialDir`临时加载。正式资源与发布包仍为v2，待用户后续确定写入。
- 用户最新明确：巨构动画无需遵循之前贴合AE材质的要求，可以自行设计。正式材质使用`docs/designs/megastructure/polyhedron-material/v2_astral_prism`：128×128静态蓝灰晶壳、疏朗大切面、青紫分段空心菱形及两条短断纹，1×1冷银边缘。移除v1白色机器面板/凹框/嵌芯，不使用密集电路、随机噪点或泛光。此自由设计范围针对巨构动画，不覆盖其他机器与物品的已确认外观。
- `v1_ae_white`白色陶瓷版及更早银灰双菱形版保留为历史参考，旧生成脚本不得覆盖当前正式资源。
- 通过原UV映射安装到`textures/entity/time_polyhedron_surface.png`及`time_polyhedron_edge.png`，设计源和正式资源逐字节一致。四种形态及展开面片共用同一材质，保持原几何、刚性UV、子动画/变形周期、双环、光照、裁剪缓存及实际方块/CPU规则。

## 阵列多面体子动画（2026-11-12）

- 用户明确要子动画与形态变换串成往返循环。当前对话预览版本7新增默认“完整往返循环”，序列为四面体→六面体→八面体→十二面体→八面体→六面体→四面体；每段4秒子动画＋2秒连续几何变形，6段共36秒，返回阶段同样完整播各子动画。不再在返程跳过六面体。点击播放后自动重复整轮，保留单独子动画查看与全程拖动。已认可后两种动作不变，正式Java/JAR未写入。36秒仅为本候选，覆盖预览旧30秒设定，尚不代表游戏正式周期改变。
- 用户指出前两种仍太相像，当前对话版本6仅把四面体改为“截角演化”：同步截去四尖角、原三角面变六边形并长出四个新三角晶面，再恢复；无面片分离，外壳全程闭合且对称。六面体空间剪切和已认可八/十二面体保持。检查包含新截角拓扑每条边恰邻两面和零面积晶面出生连续性。仍仅预览。
- 用户认可当前八面体“时空扭流”和十二面体“晶面潮汐”，要求保留；对话候选仅重做四面体为“顶点轮替”（四个顶点方向的正定伸缩轮换、归一体积），六面体为“空间剪切”（连续三轴错切与互逆伸缩、体积保持）。两者全程封闭连接、不再整体翻滚或展开平面网；四种均4秒后复原。状态版本5。已用`accepted-surface-sha256.txt`核验已认可的后两种运动代码未变；当前仍仅预览，不写正式Java/材质/JAR。
- 用户指出“全都是拆面再组装”的公式化问题，当前对话候选改为四种不同拓扑/运动语义：四面体完整刚体三轴翻滚；六面体各面始终通过五条层级铰链相连、连续折叠成平面网再折回；八面体共享封闭表面按高度连续扭转、束腰伸极；十二面体共享晶壳作三瓣径向潮汐和整体呼吸。后两者允许面内连续变形，覆盖候选旧刚性面片限制，但只限对话预览；正式Java仍未写入。对称白金青材质保持，周期各4秒。状态版本4。检查改为验证完整刚体/铰链连接/连续表皮与起止复原，不继续要求后两种刚性平面。
- 用户要求“子动画花里胡哨一点”，对话候选已强化为：三翼天仪（翻翼后离座自转一周、整组环转一周）、三轴轮舞（三轴对向面错相公转一周并自转一周）、双锥回天（上下逆旋两周并叠加进动/摆轴）、螺旋星冠（三层反向整周公转、面片自转翻倾及升降）。材质不变，4秒后刚性复原；本轮仍仅对话预览，未写正式Java动画/材质/JAR。原对话片段路径不变，状态版本升至3以免载入旧动作末帧。
- 最新反馈要求每种子动画各有风格，当前先更新对话候选预览`polyhedron-distinct-cycles.html`：四面体以水平底面稳驻、三翼沿共用基棱翻折；六面体三轴对向面分组依次解锁、转位并回收；八面体由上下两组保持连接的四棱锥分离逆旋再咬合；十二面体按纬度分层外展并沿星冠轨道巡游回收。四者各4秒且起止完全复原，保留v5对称净白材质；可单次播放、拖动进度和切换近远尺度。此为新动作设计预览，不代表已修改正式Java动画或发布包。检查脚本`docs/designs/megastructure/polyhedron-subcycles/check_distinct_preview.cjs`验证刚性、法线/平面、连续、复原、八面体组连接和预览控件。
- 用户要求每个正多面体先完成一个子动画循环再变形，并授权自行设计。保留四面体→六面体→八面体→十二面体→八面体→四面体、30秒整轮及96秒上下双环反转。
- 每段6秒：0～4秒本形态展开并回收，4～6秒平滑变形；0～0.4秒及3.6～4秒为闭合停稳，1.6～2.4秒展开停留。四面体三角面片向外翻展，六面体六面法向平移，八面体上下两组反向扭展，十二面体五边形面片外展并绕自身法向小角度旋转。返回阶段八面体同样完整播放，完全复原后才变形。
- 材质以后续“阵列几何构体材质”约定为准，不加粒子/光束/额外核心；只变换渲染面片，真实方块、碰撞、材料、成型、CPU及起始时间同步规则保持。面片刚性移动，法线和纹理基底随动；预缓存30Hz几何、UV与三角网格，复用闭合网格，维持160格距离和视锥裁剪，并扩大垂直边界覆盖展开轨迹。
- 几何专项`build/polyhedron-subcycle-test.gradle`的`checkPolyhedronSubcycles`；实际材质预览`build/polyhedron-subcycle-client.gradle`。记录与预览见docs/designs/megastructure/polyhedron-subcycles。

## 超时空缔造工厂核子外观（2026-11-12）

- 用户已确认并要求写入`docs/designs/spacetime-factory-nucleus/v3_front_detail`：16×16静态贴图，白色大面板、银灰边缘、小型青蓝核心，正面浅银灰凹框及上下短青蓝刻线；其余面沿用v2简洁版。正式五张纹理逐字节复制，不使用v1繁复图案。
- 注册`ae2ts:spacetime_factory_nucleus`方块/物品，中文“超时空缔造工厂核子”，加入创造栏机器组。完整单格模型，水平朝向放置时正面对玩家，支持旋转镜像；铁镐及以上可采掘并掉落自身。
- 本次仅落地已确认外观，功能由用户稍后定义；不擅自添加配方、界面、库存、AE节点、能量/时间消耗、加工或多方块规则。无动画、粒子或发光渲染层。

## 片状追赶/超越接口 FE 访问（2026-11-12）

- 用户确认“9.2E内存”指FE能量，生成仅片状超越。安装可选AppliedFlux后，追赶/超越片状安装面提供标准FE网络真实存取，并向紧邻目标反面逐刻主动输出；独立于原时间/物品按钮，无向量、无新按钮。在线/频道/真实容量/模拟、同网目标防回输、卸载/拆除与未加载目标约束生效；不转换成时间或AE网络运行电量，不新增时间接口或块状FE能力。
- 仅片状超越现有无穷开关开启且真实网络时间严格大于Integer.MAX_VALUE B时，每10世界刻尝试向网络插入Long.MAX_VALUE FE（9.2E）。按mB精确比较，只作门槛不扣费，不要求朝向/接地/配置/目标，拒收不缓存或补发，不改变既有生产规则。无AppliedFlux时无FE功能但其他功能正常，不硬依赖。
- 主动供能遵守AppFlux输出限额及标准FE int单次上限；预留真实返回槽以保存目标实际少收的已扣FE，沿用NBT和拆卸打包。返回空间不足暂停主动供能。当前只适配标准FE，无额外专用能量API。详见docs/interface-flux-access.md，专项build/interface-flux-test.gradle，-PwithoutFlux验证可选缺失。

## 时间注入器与时间镌刻机外观（2026-11-12）

- 用户最新修改覆盖下文动态外观约定：正式资源采用`docs/designs/time-machines/v4_static_work_scan`。时间注入器删除腔内中央晶体、上下导流台与接触件，保留外框；两台机器外壳及注入器全部纹理改为单帧静态。仅时间镌刻机工作态的正面刻写口和内床保留从左到右的8帧扫描动画（2tick/帧），待机静止，沿用真实工作状态LIT，不新增行为或费用。v2/v3仅供历史参考，不能运行旧脚本覆盖正式资源。
- 2026-11-12用户否定v2外观，正式资源改为`docs/designs/time-machines/v3_ae_white`：逐一研究用户指定的EAE四机、AAE反应仓、水晶科技六机、ECO集成工作站及闪电科技四机共16台真实模型/贴图。以白色面板为主，银灰AE倒角和深色凹槽，四周嵌入青蓝流光；注入器导流槽/晶体与镌刻机双侧流光槽/分段刻写床分别设计。只用原生PNG帧动画，24帧、2tick/帧，外壳和几何静止，不添加粒子或机器行为。保留模型几何/UV与每帧64×64、16×16尺寸，mcmeta声明纵向帧图集；v2脚本不得覆盖正式v3资源。
- 已重构两台机器的正式贴图，保持现有方块模型、UV、碰撞结构、激活状态和功能不变。时间注入器采用蓝白陶瓷面板、青蓝金属包边、青白时间导流纹路、中央晶体与少量紫色时间闪点；时间镌刻机采用同一材质家族，但以分段刻写床、注册导轨和青白刻线区分，不复用注入器的导流图案。
- 注入器资源保留64×64主图集及16×16核心/接触点/场贴图、32×32刻度盘和激活资源；镌刻机资源保留各16×16面贴图及激活对应版本。透明通道、静态像素边缘和原模型引用不变。
- 设计源与确定性重绘脚本位于`docs/designs/time-machines/v2_blue_white`；本次不改变配方、动画逻辑、模型几何或机器行为。

## 片状接口物质聚合器生产（2026-11-12）

- 时间/追赶/超越片状接口安装面紧邻AE物质聚合器CondenserBlockEntity（含子类）时，每10世界刻从在线网络真实消耗3000k=3,000,000 B（3,000,000,000 mB），分别生产10k=10,000、100k=100,000、1M=1,000,000个。读取聚合器当前CONDENSER_OUTPUT选择物质球或奇点，销毁模式不收费不生产。此规则不要求聚合器存储组件、原料或积存能量，不改变其库存、功率或原生工作。
- 三档均预留完整真实返回缓冲才扣费；时间少1 mB或整批空间不足则不收费，网络满保留已付产物，沿用NBT和拆卸打包。双IO拒绝也能运行，目标更换唤醒，不加载未加载区块；离线/拆除/不支持目标停止，无补算。只适用于片状安装面，不增加块状或向量远程生产。超越开启无穷模式时对此目标仍按上述付费1M规则，不产无穷物质球/奇点，也不触发维度矿石。说明及专项见docs/attached-interface-production.md、build/infinity-ore-test.gradle。

## 片状超越接口无穷模式（2026-11-11）

- 2026-11-12扩展：安装面贴住刷怪笼或已识别母岩时，无穷模式无需朝下或接地；仍需在线且网络时间严格大于Integer.MAX_VALUE B，仅作门槛不扣费。每10世界刻将目标每种产物尝试补至Long.MAX_VALUE，刷怪笼保留普通/稀有掉落和武器护甲过滤，母岩保留内置及ae2ts_mother_rocks数据包映射。此时只生产目标产物，不同时生产维度矿石。开启后替代原付费5M生产，门槛不足不退回扣费档，关闭恢复原档。仅实际接收过产物的刷怪笼暂停本周期10刻，下一周期网络满/拒收则恢复，时间失格、断网、替换或移除立即失效；母岩始终自然生长。拒收产物不进返回槽或积存补发，已有真实返回库存保持。
- 2026-11-12新增块状：ME超越接口两种形态均在侧栏最下方提供无穷模式（块状在向量之后，片状在怀表之后），共用白色启用/灰色关闭图标、服务端校验和保存；时间/追赶两形态均无此开关。块状只作用同高度东南西北紧邻作物，无需接地，网络时间严格大于Integer.MAX_VALUE B、不扣费，每10刻按真实库存补各成熟产物（含种子/稀有掉落）至Long.MAX_VALUE。实际接收产物后暂停该株10刻，下周期拒收/满额恢复生长，门槛失格或离线立即失效。开启时替代10,000 B/5M付费档，关闭恢复，不改变向量/加速/库存。开关保存NBT及普通/打包拆卸物品，旧存档默认关；块状不执行维度产矿或刷怪笼/母岩生产。
- 片状 ME 超越接口在侧栏最下方（怀表按钮之后）提供“无穷模式”按钮，使用16×16静态透明白色莫比乌斯无穷环图标；块状扩展见上条。
- 默认关闭，点击切换，服务端校验当前菜单及编辑权限后保存并同步；开启时无穷环为正常白色并显示侧线，关闭时无穷环为灰色，悬停显示开启/关闭状态。保存至NBT与拆卸物品，旧存档默认关闭，其他类型拒绝开启。
- 用户后续定义的实际功能：片状超越接口朝下（Direction.DOWN）且所接触方块到该维度getMinBuildHeight()最底格的整列均为完整碰撞方块时接地；玻璃可用，空气、半砖、台阶、植物、纯流体不可用。不扫描或加载远端区块，不改变柱中方块。
- 无穷模式开启、接口在线接地、真实网络时间严格大于Integer.MAX_VALUE B（2,147,483,647 B）时，每10世界刻将该维度各矿石方块尝试补至Long.MAX_VALUE个。时间仅作门槛，不扣费；按1000mB/B精确比较，不要求配置时间备货。默认仍关闭。
- 使用实际网络库存即时计数，补入量=Long.MAX_VALUE-该矿石现有数量，避免同刻多个接口重复补入；网络容量、过滤与真实接收量生效，不将拒收物品放入返回槽或积存补发。无效接地、门槛不足、离线、拆除或关闭即不再产矿，无离线补算。
- 按当前维度生成器的生物群系及修改后的生成配置识别矿物，支持嵌套配置与模组矿石，默认仅识别c:ores标签的矿石方块本身，不产粗矿/宝石掉落，不把石头矿脉当矿物。特殊不透明算法或漏标签模组可用ae2ts_dimension_ores数据包按维度显式补充，重载清理缓存；不虚称自动识别任意未知算法。已用真实MEK 10.7.19.85验证。其他生产、时间供应、加速、输入输出及单格无限备货规则保持。详见docs/interface-infinity-mode.md，专项build/infinity-ore-test.gradle。

## 超越接口目标产物（2026-11-11）

- 超越接口块状与片状统一每个目标每10世界刻消耗10k=10,000 B真实网络时间，每种目标产物5M=5,000,000个。块状沿用四方向作物规则，每株单独收费，四株共40,000 B/10t；片状沿用安装面刷怪笼/母岩规则。两形态共用生产档位定义，不受单格备货8192 B上限限制，直接从在线网络自动取时。
- 沿用时间/追赶接口的整批空间预留、真实扣费及返回缓冲：时间或缓冲不足不收费、不生产，作物/刷怪笼恢复自然运行；成功付款暂停作物或刷怪笼10刻，母岩始终自然生长。网络满时保留全部已付产物，NBT及大数量拆卸打包不丢失；稀有掉落、装备过滤与目标兼容边界保持。

## 追赶接口目标产物（2026-11-11）

- 追赶接口两种形态统一每个目标每10世界刻消耗3000 B真实网络时间，每种目标产物100k=100,000个，按用户最终修改不使用1M。块状沿用时间接口同高度东南西北四格作物规则，每株单独收费（四株12000 B/10t）；片状沿用安装面刷怪笼/母岩规则。
- 块状成功付费暂停作物10刻，片状成功付费暂停刷怪笼10刻，时间不足/整批缓冲不足时不收费并恢复自然生长/刷怪；母岩始终继续自然生长。保留稀有产物与武器护甲过滤、真实返回缓冲、网络满保存、在线要求及无需时间配置的自动取时。时间接口仍为300 B/每种1000个，超越接口使用上文10,000 B/5M。

## 片状时间接口刷怪笼与母岩生产（2026-11-11）

- 片状时间接口安装面紧邻刷怪笼时，每10世界刻自动从在线网络提取300 B；成功后暂停该刷怪笼10刻（包括倒计时），按当前实体掉落表展开所有可能掉落，每种1000个写入返回槽；片状追赶接口使用上文3000 B/100k的同一流程。剑、斧、远程武器、三叉戟、重锤与护甲排除，普通与稀有材料保留；不生成或杀死实体。时间不足、返回槽无法容纳整批、断网或拆除时不扣费并恢复刷怪，网络满时已付产物留在返回槽。原生刷怪笼执行前同样核验付费周期且按世界刻去重，避免每10刻边界漏停；停刷绑定真实刷怪笼实体，替换后的新实体和路过的刷怪笼矿车不继承。
- 安装面紧邻已知母岩时同样每10刻消耗300 B并将目标产物1000个写入返回槽；母岩继续自然生长，不冻结。内置紫水晶、AE赛特斯石英及本模组时间/卢克斯/空间母岩映射。其他模组使用 `ae2ts_mother_rocks` 数据包声明 `{"block":"mod:mother_rock","product":"mod:crystal"}`，未知方块不收费、不猜测。
- 片状超越接口沿用同一流程，使用上文10,000 B/5M档位；所有块状接口不执行刷怪笼/母岩生产。片状不接受向量连接的既有规则保持。专项测试入口 `build/attached-production-test.gradle`，文档见 `docs/attached-interface-production.md`。
- 此生产不依赖输入输出按钮的模式；双拒绝时目标变更仍唤醒接口。生物掉落来自真实掉落表，不触发死亡事件/全局战利品修改器；仅通过这类事件添加的掉落或独立实现的刷怪方块需要额外适配。

## 块状时间接口作物生产（2026-11-11）

- 块状时间、追赶、超越接口检测同高度东南西北紧邻四格作物；时间按300 B/1000个，追赶按3000 B/100k，超越按10,000 B/5M。不涉及片状接口或更远/斜角/上下位置，不要求向量连接。
- 每株每10世界刻成功消耗300 B真实网络时间，成熟目标产物每种1000个（含种子及稀有掉落），进入真实返回槽并回送网络。四株分别付费，总1200 B/10t；不足时继续自然生长，不补算。
- 作物生产所需时间由块状时间接口自动直接从所属在线AE网络提取，不要求配置格设置时间、手动备货或启用向量输出时间；不套用机器加速的配置总量门槛。遵守网络有电/频道、真实余额及创造时间元件规则。
- 成功付款后暂停该株10刻的随机生长及age/growth递增。网络满保留产物于原返回缓冲；缓冲不能容纳整批则不扣费、不生成并恢复生长。断网、卸载及接口移除停用，保持原库存保存/打包规则。
- 支持CropBlock父类、crops标签、带age/growth的可催熟BushBlock及原版已知作物，读取真实成熟掉落表并枚举稀有分支；未知特殊掉落或生长机制需显式适配，不能虚称全部模组作物已覆盖。详见docs/time-crop-production.md；专项入口build/crop-test.gradle，可选-PcropCompat验证真实Ars作物。

## 三种接口片状形态（2026-11-11）

- 怀表倍率按钮及面板标题的共用16×16图标改为白色/银灰像素配色，保留原轮廓、表针、透明区和静态格式，源文件位于docs/designs/interface-acceleration/v2_white。删除倍率行的“时间配置总量需至少…B”悬停说明；面板配置总量、档位与费用、配置不足置灰及服务端门槛规则保持。
- 三档片状接口背部使用docs/designs/interface-backs/v2_frame_only用户最终确认的16×16静态透明贴图，逐字节复制为textures/block/me_<time/catchup/surpass>_interface_back.png；保留原版AE背板的银灰框、凹槽和中心纹样，仅外框按时间冰蓝、追赶青色、超越淡紫配色区分，中心原紫色像素统一改为青白色，不使用v1时钟/双箭头/菱核图案。安装模型back/particle与物品模型back均使用各档背面；正面、侧面、形状及方块六面原贴图保持。
- 注册me_time_interface_part、me_catchup_interface_part、me_surpass_interface_part，中文与方块形态同名：ME时间/ME追赶/ME超越接口，加入创造栏；使用AE原生线缆片状形态结构、状态指示及现有各档方块正面材质，不新增动画；按原版ME接口添加单格1:1双向形态转换，保留物品携带的资源与组件数据。
- 片状形态与方块共用176×253界面、9格配置/备货及9格返回槽；三档单格2048/4096/8192个或B，追赶/超越支持原无限模式，时间片状形态禁止无限。支持数量子菜单、升级、优先级、真实网络取料/回送、存档及大数量/非物品打包拆卸恢复；按原生AE部件面暴露能力。
- 片状形态提供输出、输入及怀表侧栏按钮，各IO按时间→物品→时间与物品→拒绝循环，独立保存、同步；怀表打开倍率面板，可按接口类型选择128×（时间）、128/256/512×（追赶）或128/256/512/1024×（超越）。只显示该类型支持的档位，所有时间配置格总量不足对应50/100/200/400 B门槛时置灰并由服务端拒绝；当前档位在配置减少后保持但暂停加速，不自动降档。选择结果保存到接口NBT及拆卸物品，实际加速沿用真实网络扣费。只操作安装方向紧邻方块的相对面：输入至真实返回槽再回网络，非时间输出由真实备货每10tick尝试；输入逐tick，不加载目标区块。默认输入时间与物品、输出拒绝。工作时间收集和向量共用实际基础刻×500mB、平分、互斥及装配排除规则。仅安装面对应目标生效，无向量端口、连线或管理按钮。两方向模式保存NBT及拆卸物品。
- 用户明确片状形态不接受向量连接：片状形态不持有向量连接，不提供向量侧栏；服务端菜单拒绝向量管理请求，工具和connect拒绝以片状形态为目标，已存连接在目标面变成片状形态后也停止向量传输。方块接口原功能保留。
- 专项入口build/interface-part-test.gradle；客户端沿用build/interface-eaep-client.gradle增加三片状形态模型与UI验证；发布包不含测试。

- 用户澄清：这里是原版ME接口式的方块/片状两种形态，两种形式同名，不添加括号后缀；保留已有注册ID以兼容存档。片状形式继续不接受向量连接。

## 创造时间元件（2026-11-10）

- 注册 `ae2ts:creative_time_cell`，中文“创造时间元件”，堆叠1，加入时间盘组末尾。使用 `docs/designs/creative-time-cell/v1_hourglass/creative_time_cell.png` 紫白沙漏16×16静态透明贴图及generated平面模型；不新增配方、动画、能耗。
- 装入原生ME驱动器即固定拥有Long.MAX_VALUE B时间（9,223,372,036,854,775,807 B），AE对外计数饱和Long.MAX_VALUE mB。模拟/实际提取均返回请求量且不减余额、不写物品或宿主；仅TimeKey，种类1。2026-11-11用户最终显示要求：创造时间元件悬停改为资源图标和数量角标，显示时间图标及9.2E缩写（按完整Long.MAX_VALUE B计算），移除字节占用/类型两行，不变更真实容量、存取及外部计数。普通十一档继续原有原生字节/类型文本与有限存储。
- 2026-11-11数量显示统一：在线网络挂载创造时间元件时，原生及沿用MEStorageScreen的终端时间角标同样显示完整容量9.2E，悬停数量显示精确Long.MAX_VALUE B；大字体设置两处共同使用AE三字符缩写。通过菜单GuiSync同步真实挂载状态，不凭Long.MAX_VALUE计数猜测创造源；移除创造盘后立即恢复有限盘的真实mB换算（即使有限余额仍达到网络计数上限）。不修改TimeKey单位、有限盘格式、网络long mB计数、物品数量或实际调度。
- 在线网络通过原有三接口调度；创造源优先于任何优先级有限盘提供时间，加速扣费也不减少创造余额或同网有限盘。遵守现有网络有电/频道及接口时间配置、倍率、冲突规则。2026-11-11用户最终修改：创造时间元件同时是无限回收端，模拟/实际插入正数TimeKey均返回请求量，实际进入的时间直接销毁，固定余额不变且不写物品或宿主；在线网络存在创造元件时优先由其接收所有回送时间，不填充有限盘。取消/减少配置及返回缓冲均可正常回送；卸下元件或驱动器离线后不再供应或销毁，没有创造元件时有限盘按原真实存取规则接收，满额则接口保留。其他资源和来源授权不变。

## 向量时间输出加速（2026-11-10）

- 侧栏输入/输出与多连接：仅一条已配对连接时，侧栏对应方向的四模式直接更新该连接；未配对端口不计数量。出现两条及以上连接时，将已有行的有效设置固定保存，普通侧栏模式变化不改变各行；在向量页逐条设置。侧栏切入输入拒绝/输出拒绝时，无论连接数量或是否已单独编辑，将全部已连接行的对应方向设为拒绝并停用，保留另一方向、倍率、连接和库存；普通侧栏模式恢复不重新启用多连接，需逐行设置。断开至单连接后侧栏恢复直接控制；新增连接使用当前侧栏默认值，旧存档多连接在加载时固定原有效设置。

- 接口倍率逐级开放：时间接口仅128×；追赶接口可选128×、256×和512×；超越接口四档均可选。类型不支持的倍率按钮从对应向量页删除，不显示也不响应点击；本类型支持但时间配置总量不足的档位仍置灰。服务端拒绝越档、运行再次核验。新接口默认128×；旧全局或逐端口不支持的档位在加载/同步时归一到128×，合法旧档、输入输出模式及连接保留，不绕过实际时间配置门槛。

- 最新逐目标设置：向量页每条连接中间栏提供输入/输出两行点击循环与本类型支持的倍率按钮（时间1档、追赶3档、超越4档）；左栏仅显示接口及配置时间总量。设置按稳定端口号单独保存、同步，仅作用于该目标所选面，传输、工作采集、加速和连线箭头均读取该行设置。多连接行固定自身模式，普通侧栏变化不覆盖，统一拒绝按上条执行。断开删除该行设置，不重排其他端口。

- 输出时间/时间与物品将真实网络时间用于工作机器加速，不再把时间存入目标时间能力。各类型起始倍率均为128×，方块形态在向量管理页逐连接选择，片状形态在侧栏怀表面板选择本类型支持的倍率，滚轮不改倍率；每台目标每世界刻成功加速分别消耗50/100/200/400 B，按用户最新要求50/100/200/400 B/t（内部乘1000转mB）。接口全部TimeKey配置格数量相加决定可选档位，未达对应门槛的按钮置灰、服务端拒绝设置；非时间和无限模式网络投影不增加配置额度。配置减少使当前档位不达标时停止加速，不自动降档。档位、配置总量同步，档位持久化。
- 同一目标只要同时存在在线的收集时间与输出时间接口，两者均停止：保留正常机器速度，不收集、不扣加速时间；跨面、跨接口和网络统一判断。物品/流体仍独立传输。输入物品＋输出时间可正常加速。
- 每目标每世界刻最多一次加速，不按连接面重复；多个符合配置门槛的输出接口只生效最高倍率，不叠乘或重复扣费。最高倍率无足额时间时不退用低倍率；同倍率可由其他来源支付一次。真实网络余额不足、空闲或不能推进不扣费，不创造时间。遵守真实配方、燃料、能量和机器原生规则；未知且无法确认工作推进的机器不加速。
- AE 原版及附属合成 CPU、分子装配器、扩展分子装配器、多方块装配矩阵及其他 AE 网络调度装配变体不接受额外时间加速；水晶科技 AE2 Crystal Science 自装配式样板供应器 `ae2cs:meteorite_pattern_provider` 及其方块实体子类同样排除且不扣加速费用。保留原生调度、并行预算、能量规则和物品/流体向量传输；分子装配及其变体的时间收集也禁用，见下文。
- 熔炉、本模组加工机、Ars灌注/附魔和Occultism仪式沿用真实工作报告；通过机器ticker增加执行，仪式使用局部虚拟时间推进自身时间门槛，不修改世界时间。加速过程不产收集时间。详见docs/time-output-acceleration.md。

## 时间规划样板信息（2026-11-10）

- 管理及关联样板功能仅时间规划可用，其他模组附属规划、原生AE规划及未标记时间规划的精确数量规划禁用。已完成计划必须带本模组timePlanning标记，不能仅凭残留计算状态放行；计算中无计划时才采用时间规划状态。客户端不打开/接收关联面板，服务端拒绝查询、翻页和取出；切换到其他计划清理会话、移除记录及重算状态，不过滤其他规划条目。

- 时间规划表左键点资源，右侧蓝白面板分“合成”（产出该资源）与“被合成”（使用该资源）展示同网在线可访问PatternContainer真实编码样板，两栏独立8格分页。格内图标显示该样板主产物，接收响应时缓存，不逐帧解码；删除样板悬停描述。
- 仅Shift＋左键从对应供应器真实库存取样板入背包，普通左键、普通右键及Shift右键均不取出。服务端拒绝旧的取到鼠标请求；禁止复制，重新检查菜单、网络、容器在线、查询版本、服务端槽位句柄及完整物品内容。背包满/断网/换样板拒绝，不强制加载区块。
- 拿走样板后规划中该步骤独占材料与产物消失，共享材料保留；重新规划仍应用此显示规则。保留原请求数量，关闭自动开始、禁止提交旧计划，5tick合并后真实重算，不把隐藏条目当作免除执行材料。
- 查询分片每tick最多256槽/2ms，响应只发送当前两页。渲染/交互/JEI排除区域共用布局，主面板腾空间且小窗口缩放。原蓝白贴图与时钟不变。详见docs/planning-patterns.md，测试入口build/planning-pattern-test.gradle和build/planning-pattern-client.gradle。

## 工作时间收集（2026-11-10）

- 跨模组通用发现扩展：读取真实加工组件/配方上下文（recipeLogic、processor、ctx、context、executor、cache等），按类缓存访问器，运行时组件声明为Object也可识别；有界遍历最多3层、16个对象，配方封装最多8步，去重循环引用，不扫描任意集合/NBT/世界。配方支持Optional/RecipeHolder、常见缓存包装、当前Recipe ID直接查已载入配方，以及提供明确时长的第三方配方对象；支持继承与接口默认访问器、刻/显式秒/毫秒/java.time.Duration换算。基础预算与真实进度保持分离；组件替换、暂停、取消不补收入，无法区分的多加工流交给显式适配。此层只扩展收集，保留精准报告优先、装配排除、分摊、在线/冲突及返回缓冲规则。测试入口build/universal-work-test.gradle，测试不入发布包。
- 水晶科技 AE2CS 1.2.1 晶能粉碎机、晶能聚合器及电路蚀刻器按真实能量加工进度收集。基础处理速率固定200AE/刻，配方基础刻=ceil(配方总能耗/200)，任务总产时=基础刻×500mB，按实际进度比例精确分段；速度卡和过载卡不增加单任务总量。工作报告在实际进度写入后、完成归零前采集，缺能/空闲及堵塞后无进度不产时；不以“配方只提供能耗”当作无法适配的理由。自装配式样板供应器仍按装配变体排除。
- 2026-11-11 通用收集：保留精准钩子、WorkTimeSource、Observer/数据包适配优先级；无专用适配时，自动识别当前实际Recipe/RecipeHolder、配方基础刻时长与机器实际进度/倒计时，按基础时长×进度比例×500mB计量，支持继承与常见访问器。只观察已连接且在线的收集目标；缺能/堵塞/暂停无进度不产时，不追补连接前的进度。完成归零须有真实完成计数或产物增加佐证，取消/换配方不补剩余时长。自动发现结果不作为未知机器加速许可，分子装配排除优先；无法确认时间单位、进度、完成边界或多任务语义的特殊机器继续通过显式适配接入，不宣称全模组全覆盖。
- 通用采集基础时长按任务固定：优先明确的未升级基础时长访问器/常量（含父类BASE_TICKS_REQUIRED），其次配方的基础加工刻；机器升级后的总进度/倒计时仅用于计算真实推进比例，不当作产时基础。每个任务预算=基础刻×500mB，观察期间固定；中途速度切换、进度条缩放或回退不能重复发放同一任务进度，完成须有真实佐证再结清。100基础刻的任务用100/10/200/3个实际刻完成仍总50B，两接口各25B；推进40%后暂停只得20B，恢复后仍以原任务预算为准。
- 2026-11-11 更新：分子装配室（分子装配器）及其变体不能收集时间，包括扩展分子装配器、装配矩阵及其部件、超级装配矩阵、量子装配变体与水晶科技自装配式样板供应器。按已知实体类型及父类统一排除，真实工作报告、可选Observer/能力与向量时间提取均不可绕过。输入“时间与物品”仍可传输非时间资源，普通合成、库存、连接及已有时间余额不变；继续遵守原有禁止加速规则。
- 三接口向量输入时间/时间与物品时，在线且目标真实推进才收集；总量=实际推进基础刻×500 mB，由当前收集接口平分。同接口多面只算一份，整数余数轮转，100基础刻总50 B，加速不增总量。暂停、离线或未加载不产时、不补算。
- 支持广义工作：原版熔炉类、本模组刻印/注入机、新生魔艺灌注室及附魔装置、神秘学仪式；真实版本验证Ars Nouveau 5.13.5、Occultism 1.226.0（MC1.21.1）。未知机器不根据灯光/名称猜测，提供WorkTimeSource及显式Observer适配扩展，无法可靠识别的不收集。
- 收入真实返回缓冲并回网络，网络满保留已收余额；缓冲满时当次未接收份额不隐藏积存、不转赠其他接口。注册按源接口身份和目标去重，生命周期及时更新，不遍历世界或加载远端。
- 网络TimeKey只路由11个有限时间元件及创造时间元件，存取/模拟仅允许在线三接口的机器操作来源；玩家、其他机器、普通盘及外部储存不得调度或储存网络时间。保留接口真实缓冲、时间盘精度/容量、其他资源与现有UI图标。
- 详见docs/work-time-collection.md；基础回归build/work-time-test.gradle，可选真实魔法模组回归build/magic-work-time-test.gradle。可选测试位于src/compatTest，不进入普通编译或发布包。

## 时间存储元件外观（2026-11-09）

- 十档带外壳存储盘物品，1K、4K、16K、64K、256K、1M、4M、16M、64M、256M，ID `ae2ts:time_storage_cell_<档位小写>`；堆叠上限1，按容量顺序加入创造栏，中文“<档位> 时间存储元件”。
- 使用 `docs/designs/time-storage-cells/v2_animated` 用户确认的动画图集及元数据，正式资源逐字节复制。单帧16×16、48帧、每帧2tick、4.8秒循环；晶面流光、沙漏微亮，金属外壳和透明轮廓不动。不增加粒子或逐物品渲染逻辑。
- 已接入真实有限时间存储及原生ME驱动器：仅接受 `TimeKey.INSTANCE`，种类上限1；十档按1024进位，档位直接表示可用B，不扣种类开销、不套用字节八倍折算。保持原静态组件及动画，不添加配方和新增待机能耗。详见 `docs/time-storage-cells.md`。
- 悬停统一使用AE原生 `Tooltips.bytesUsed` / `typesUsed` 的两行格式、颜色与翻译，移除自定义“已存储/种类/仅存储时间”三行。总字节=档位B容量（Long Max为Long.MAX_VALUE），已用字节=真实mB除1000向上取整；种类空盘0/1、非空1/1，随实际存取和物品数据同步。不套用TimeKeyType通用8000mB/字节规则，不改变容量或扣种类开销。

## Long Max 时间组件与元件（2026-11-09）

- 新增 `ae2ts:time_storage_component_long_max`（Long Max 时间存储组件）和 `ae2ts:time_storage_cell_long_max`（Long Max 时间存储元件），分别加入两组创造栏末尾，堆叠上限分别64和1。
- 组件使用 `docs/designs/long-max-time-component/v2_infinity/long_max_time_storage_component.png` 静态青白∞贴图；元件使用 `docs/designs/long-max-time-cell/v1_infinity/long_max_time_storage_cell.png` 及元数据，48帧/4.8秒循环流光。逐字节复制确认文件，保留原外壳与材质。
- 用户最终要求容量按B达到Long.MAX_VALUE：9,223,372,036,854,775,807 B，不是mB上限。种类1，仅真实时间，有限存取，不创造供应。盘内用BigInteger算术，保存long完整B及int的0～999 mB余量；满盘余量0，禁止long乘1000或double丢精度。
- AE单次传输与数量计数以long mB为界，分次传输；网络对外数量饱和Long.MAX_VALUE mB，物品提示及盘内余额保留完整精度；不因显示封顶截断容量。多盘汇总不能绕负。变化立即保存ItemStack并通知宿主，仅读取不改数据，模拟不写入。
- 专项 `TimeStorageCellGameTests` 覆盖十档、真实驱动器、有限满盘存取、NBT/驱动器重载、mB进退位、Long Max 1000次满长整型分批填满/取空及多盘汇总。运行 `./gradlew.bat -I build/time-storage-cell-test.gradle runGameTestServer --offline --console=plain`。

## 时间存储组件（2026-11-09）

- 十档：1K、4K、16K、64K、256K、1M、4M、16M、64M、256M，另有上述Long Max，ID `ae2ts:time_storage_component_<档位小写>`；普通组件物品，加入模组创造栏，默认64堆叠。
- 严格使用 `docs/designs/time-storage-components/v10_selected_k` 用户确认的16×16静态透明贴图，正式资源逐字节复制；4K、16K、64K、256K为V8指定版本，1K与M档为V9版本。依次为正3至正12边形像素轮廓，不自行调整材质。
- 平面 `minecraft:item/generated` 模型；组件本身仅物品与外观，真实存储功能属于对应元件。配方未定义，不得将组件档位当作阵列CPU容量。详见 `docs/time-storage-components.md`。

## 三种接口外侧按钮（2026-11-09）

- 时间、追赶、超越接口左侧栏依次提供原生“从指南获取帮助”、输出、输入、向量四个按钮。帮助沿用EAE同用的AE `OpenGuideButton` 问号图标，独立界面样式指定AE接口指南页，使其可见并可打开；不重复创建帮助按钮。
- 输出/输入使用AE上/下箭头，各提供时间、物品、时间与物品、拒绝四模式，鼠标点击循环；拒绝停用对应方向，其余模式启用对应向量传输方向，各自记住模式；默认输入时间与物品。输入与输出独立，可任意搭配四档模式（含输出时间与物品＋输入物品、两侧同时选择时间与物品）；切换一侧不改变另一侧模式或启用状态，不再按资源类别互斥。输出遵守机器插入规则，输入遵守提取规则，由机器槽位及所选面决定真实流向。这里“物品”包含所有非时间资源（含流体），通过真实能力存取。服务端校验菜单、同步并持久化模式及两个独立启用状态，悬停显示当前模式和启用状态、每个已启用按钮标记青蓝侧线。向量侧栏按钮打开连接管理页，使用独立16×16静态图标`textures/gui/interface_vector.png`：上方弯曲右箭头、中间笔直左箭头、下方弯曲右箭头，不修改向量物品贴图。
- 沿用AE侧边栏间距、背景、悬停提示与缩放布局，不改176×253主面板和返回槽；保留原生模糊卡控件及EAEP六倍率按钮屏蔽，不影响原版接口。

## 向量输入输出拒绝（2026-11-10）

- 输入/输出四模式分别使用静态图集 `textures/gui/interface_input_modes.png` 与 `interface_output_modes.png`，每格16×16，保留AE向下/向上箭头与侧栏背景，右侧分别为青色小时钟、银灰小方块、两者组合及淡红减号；由真实服务端同步模式切换。设计源文件分别位于 `docs/designs/interface-input-modes/v1` 与 `docs/designs/interface-output-modes/v1`，不新增动画或改动传输规则。

- 三种接口输入/输出各自按时间→物品→时间与物品→拒绝循环；“输入拒绝”停止向量输入，“输出拒绝”停止向量输出，不影响另一方向。双方拒绝时不显示连线、箭头与端口标签，保留连接编号和缓存，恢复其他模式即可继续传输。
- 拒绝模式同步、持久化，按钮无启用侧线，悬停及连接管理页显示对应拒绝名称；读取拒绝模式即使旧启用标志为真也拒绝传输。不改变库存、返回槽已有资源及自动回送网络，不改变原有模式ordinal及旧档默认配置。

## 向量连接管理（2026-11-10）

- 三种接口“向量”侧栏按钮打开当前菜单内独立管理页，左侧显示真实接口图标与名称，右侧每条显示目标方块图标、名称、端口号及选定面，中间显示接口当前输入/输出模式和启用状态，右侧“断开”移除对应连接。
- 每页4条，支持前后翻页、滚轮及小窗口缩放，目标信息由服务端读取实际已加载方块后同步，不强制加载目标区块；悬停显示完整名称/坐标/面。目标未加载时明确提示。空列表有提示，删除末页后自动调整页数。
- 断开校验当前菜单、管理页启用及玩家源接口编辑权限，只能更改该菜单的接口。同步清除连线与传输，保存移除结果；保留端口编号占位，不重排其他端口、不改真实目标方块或已接收资源。返回或Esc恢复原接口，管理页不穿透操作底层槽位/按钮；保留EAEP倍率屏蔽、原界面尺寸与独立双向模式。
- 返回按钮绘制、悬停和点击共用面板布局变换与按钮矩形，左右键沿用AE按钮语义。管理页打开时通过AE排除区域及独立JEI容器处理器保留整个实际缩放后的面板区域，避免配方浏览器在原窄接口右侧截获返回/断开按钮点击；关闭后恢复原接口区域。

## 三种接口单格容量与无限模式（2026-11-09）

- 2026-11-11：JEI/收藏栏时间拖入通过可选AE JEI Integration的IngredientConverter转换为真实TimeKey、默认1000mB（1B）的配置请求；显示/过滤包装数量0再次放入不会清除时间配置。不创造物品或时间。片状库存达到配置量、NBT/拆卸设置恢复后仍唤醒定向传输，避免原生备货完成休眠阻断输出。
- 时间／追赶／超越接口单格普通配置与备货上限分别为2048／4096／8192个或B；流体与时间使用每B1000内部单位，服务端库存和原生数量子菜单共同限制，原版AE接口不变。
- 只有追赶、超越接口支持无限模式；Shift＋左键或右键格上方齿轮逐格切换，均播放原生按钮点击音效并显示∞。时间接口仅有限模式，服务端拒绝无限请求且读取旧存档时清除无限标志、保留真实库存。普通左键齿轮仍打开数量设置并恢复有限模式，修改或清空过滤器也恢复有限模式。标志逐格保存，独立于返回缓冲。
- 无限模式参考过载接口按需提取真实AE网络资源，遵守电力、频道和能量限制，优先消耗已有本地备货；不将网络投影预取、存档或掉落，不生成资源。有限模式保留原生补货、合成卡及模糊逻辑。
- 较大本地库存或非物品备货随单个接口掉落物保存，重新放置恢复，避免大量物品截断与流体／时间消失。原返回缓冲、176×253尺寸、静态箭头及EAEP倍率按钮屏蔽保持。
- 专项测试`TimeInterfaceLimitGameTests.java`覆盖三档三资源上限、真实无限提取、菜单取料、存档与打包恢复；与已有接口、返回槽测试合计12项。详见`docs/interface-stock-modes.md`。

## 三种接口返回槽（2026-11-09）

- 时间、追赶、超越接口在原有两排槽位下新增独立9格返回缓冲，保留原生配置、备货与EAEP按钮兼容。独立界面样式与贴图，不修改原版AE接口。
- 六面自动化库存保留原备货槽序号，末尾追加9格返回槽；每格最多存储`Integer.MAX_VALUE`个真实物品，返回槽不向自动化提供提取。服务端每tick在端口有电且频道可用时回送AE网络，全部返回槽共享`Integer.MAX_VALUE`上限，按网络实际接收量扣减；网络满、部分接收或离线时保留余量，不生成物品。
- 返回缓冲保存恢复，回送期间阻止自动化自插入；小数量拆卸正常掉落。超过4096个时打包于唯一掉落的接口物品，重新放置恢复真实返回库存，避免海量掉落实体或AE原生掉落截断。
- 专项测试`TimeInterfaceReturnGameTests.java`覆盖三种接口及真实逐tick上限；`TimeInterfaceEaepClientSmoke.java`覆盖第三排坐标、大数量显示、20次刷新和缩放，原版接口保留EAEP六倍率按钮。
- 界面尺寸以ExtendedAE接口为参考，固定176×253；返回区上方为9个静态向下箭头，下方为9个真实返回槽（Y=131），不为箭头新增配置槽。删除三个界面中的“返回槽”文字标签与返回槽自定义悬停说明，保留物品原生提示。

## 三种接口的 EAEP 界面兼容

- 时间、追赶、超越接口共用 `TimeTechInterfaceScreen`，不显示 EAEP 添加的左侧 ×2/÷2、×5/÷5、×10/÷10 六个倍率按钮。
- 初始化及每次 `containerTick` 后从渲染与交互列表移除上述按钮，避免 EAEP 刷新重新加入；不影响原版 AE 接口及其他模组界面，不移除 AE 原生帮助、优先级、模糊模式或数量设置控件。
- 实际 EAEP 1.6.4 客户端回归覆盖三种接口的初始化、连续20次刷新及缩放，并确认原版接口保留六个倍率按钮；测试源码 `TimeInterfaceEaepClientSmoke.java`。

## 向量工具

- 注册 ID：`ae2ts:vector`，中文“向量”，英文“Vector”；堆叠上限1，加入模组创造栏。
- 严格使用 `docs/designs/vector/approved/vector.png` 用户确认的16×16静态透明贴图；原图保存在同目录 `user-approved.png`，保持像素布局、配色与轮廓。
- 平面 `minecraft:item/generated` 物品模型；不添加配方、耐久或物品特效。现支持Shift右键三种接口创建递增编号主端口，再Shift右键同维度其他方块指定面创建从端口并完成同号配对；只有该工具已有待配对主端口才能创建从端口，有待配对时点击另一接口也按从端口处理。手持向量Shift右键空气取消该工具选中的未配对主端口，实际移除端口记录但不重排或复用其他编号；普通右键不参与配对。多个目标与多个源接口均可，同一接口可连接同一目标的多个不同面，各面独立编号；拒绝重复的同目标同面及自身连接，保存加载也按目标与面去重。
- 默认输入时间与物品，从目标选定面提取当前模式允许的真实资源到九格返回槽并沿用原回送网络逻辑；输出按钮则从接口备货槽送至目标选定面。物品包含所有非时间资源，支持通用库存、物品/流体及独立时间能力；离线/未加载/满槽暂停，不加载远端区块。返回槽支持AE注册资源，时间/流体等非物品键在拆卸时打包保留，其他普通AE库存拒收时间规则不变。
- 输出每10世界tick尝试全部已连接目标面（含第9个及之后端点），同一tick不重复执行；目标满或不接收时保留真实库存、下一周期重试。输入仍逐tick最多轮询8端点，原返回缓冲回送网络频率不变，各能力每轮64槽及独立扫描游标保持。
- 两方块之间显示约1/16格粗的线段及同号端点文字：输入青色、末端箭头指向接口，输出白色、末端箭头指向目标所选面；输入输出同时启用时显示平行错开的青白两条线与相反箭头。缓存线段、两方向箭头网格、偏移及包围盒，距离与视锥裁剪，每帧不重建几何；不创建实体或替换方块。连接与编号保存同步，向量待选保存于物品且校验接口身份；旧互斥方向存档按原方向迁移。详见 `docs/vector-connections.md`。
- 2026-11-10 箭头缩小并淡化：箭头长度上限0.2格、半宽上限0.07格（原尺寸各减半），白色/柔和青色箭头使用144/255透明度；线段宽度、颜色、端口文字、双向偏移与传输逻辑保持。沿用缓存几何和原半透明深度渲染，不增加粒子或每帧网格重建。

## 时间规划（2026-11-08）

- 完整在线递归时间熵增阵列所在网络的普通与超大订单自动使用时间规划；缺损或离线端口不触发。普通订单保留原生 AE 提交、CPU 选择与连续下单语义。
- 性能优先：服务端分片快照、去重依赖图、后台精确批量计算、有界队列及取消；不得用小订单乘比例近似材料、余料或内存，不承诺任意路线必定秒算。
- 确认标题为“时间规划”，保持原生 AE 布局。本次未重做已确认的蓝白贴图。实现范围、测试与已知边界见 `docs/time-planning.md`。

## 用户授权与工作方式（2026-11-07）

- 用户明确授权在 `D:/D/ae2ts` 项目内，按其任务要求直接读取、新增和修改代码及资源、修复问题、执行验证和构建模组包。无需重复询问是否允许项目写入或构建。
- 用户授权为项目任务联网查询资料、获取依赖；允许读写 `C:/Users/19799/.gradle` 构建缓存。
- 本文件记录用户意愿，不改变应用实际权限。若后续会话或回合缺少所需权限，使用提供的权限申请工具申请具体目录或网络访问，不再次用普通问题重复询问相同授权，也不绕过限制。
- 对明确的实现请求完成必要修改与验证；设计预览请求只生成预览，待用户要求写入后再修改正式资源。
- 保留其他已有功能和资源。新增方块沿用项目注册方式，避免覆盖整个共享采集标签、语言文件或资源列表。
- 使用中文简洁汇报实际变更、验证结果和模组包位置；未启动游戏验证画面时明确说明。

## 空间水晶块当前要求

- 注册 ID：`ae2ts:spatial_crystal_block`；包括可放置方块及对应物品，加入模组创造栏。
- 使用已确认的 16×16 蓝紫、银灰静态贴图，六面相同，物品栏使用立方体模型。
- 用户明确“不添加特效”：不添加动画元数据或新特效。
- 保持现有空间水晶、空间母岩、晶簇的资源和特效；空间水晶块不沿用卢克斯水晶的金白扫光。
- 当前规则为铁镐及以上采集掉落自身，未添加配方。
- 发布包位置：`build/libs/ae2ts-1.0-SNAPSHOT.jar`。
- 2026-11-07 更新为 `docs/designs/spatial-crystal-block/v2_ae_reference/spatial_crystal_block.png` 已确认方案：参考 AE2 赛特斯与福鲁伊克斯水晶块的切面边框和晶面，保留蓝紫银灰配色、16×16 静态六面。

## 多方块结构调度器当前要求

- 注册 ID：`ae2ts:structure_scheduler`；普通物品，堆叠上限 1，加入模组创造栏。
- 使用 `docs/designs/structure-scheduler/v5_lux/structure_scheduler.png`：EAEP 终端式轮廓、空间水晶色面板、卢克斯水晶金白按键。
- 使用 `minecraft:item/generated` 平面物品模型；Shift 右键时间访问端口消耗背包外壳材料搭建递归时间熵增阵列，创造不消耗；核心魔方不自动搭建。
- 递归时间熵增阵列的 JEI 使用独立“多方块结构”分类：交互三维预览、材料总数、分层、核心参考开关；预览与搭建共用结构蓝图。

- 时间访问端口是递归时间熵增阵列主核心，端口底面距水平地面顶面 2 格仅是玩家参考距离，不是搭建规则，不限制结构搭建高度；JEI 与 Jade 使用参考措辞。顶部魔方单独搭建，不能将其混称为主核心。JEI 使用本模组蓝紫、青白、金色的独立界面，右侧固定显示材料清单，不设详情页。

- 递归时间熵增阵列顶部魔方与上方悬环在此前下调10格后，再整体下调20格：魔方中心相对端口 Y=26，悬环 Y=25..27；基座及下方悬环不变，外壳蓝图尺寸 63×29×63。魔方材料不计入右侧清单。

## 时间核心方块

- 四个独立方块：`time_stability_core`（时间稳定核心）、`time_reversal_core`（时间逆转核心）、`time_computation_core`（时间计算核心）、`euler_supercomputing_cube`（欧拉超算立方块）。
- 采用 `docs/designs/time-cores/v3_ae` 已确认 AE 风格贴图，16×16 静态六面同纹，物品为立方体模型，均加入模组创造栏；铁镐及以上掉落自身。
- 稳定、计算、逆转核心现提供下文规定的容量与并行倍率；欧拉倍率暂未定义。不添加配方、能耗、动画和特效，顶部魔方材料不计入外壳清单。

## 时间运算单元方块

- 注册 `time_memory_unit`（时间内存单元）、`time_parallel_unit`（时间并行单元）、`chiral_isomer_unit`（手性异构单元）、`time_entropy_reduction_unit`（时间熵减单元），均可放置并加入模组创造栏，铁镐及以上掉落自身。
- 采用 `docs/designs/time-units/approved` 已确认 16×16 静态贴图：内存为 AAE 256M 存储器参考版，并行为双组运算阵列，手性为四面体中心与四种基团的镜像构型，熵减为四向汇聚纹样。
- 手性异构单元相对面使用 A/B 镜像纹样（north/east/up 为 A，south/west/down 为 B），其余三种六面同纹；不添加动画、特效或配方；内存、并行单元现参与下文规定的魔方容量统计，手性异构单元处理逻辑未定义。

## 时间立方访问端口界面

- 普通右键打开 AE 浅灰一体式界面，包含阵列总览与真实玩家背包（已删除单元构成）；保留调度器 Shift 右键搭建操作，空间几何访问端口不受影响。
- 外壳状态同步既有 shellBuilt 标志；按实际中心方块识别核心，容量与并行按下文公式显示，无有效核心或六面熵减单元不齐时显示 —，不得虚构完整魔方已成型。核心图标不是存储槽位；左右箭头按稳定→计算→逆转→欧拉切换，下方为自动搭建核心按钮。消耗选中核心 ×1、时间熵减单元 ×104（紧贴六面6个＋外围层98个）与立场外壳 ×218，放置于端口正上方 Y+26 的魔方中心、六面与外围两层；内部20格保留玩家搭配；已有正确方块不重复消耗，阻挡或材料不足不搭建，创造不消耗。不添加配方、能耗与处理逻辑。

- 界面不再显示外壳结构、顶部魔方两行。仅完整外壳允许普通右键打开；按共享蓝图核验实际方块（支持手动搭建，不依赖历史标志），破坏外壳后关闭界面并拒绝核心搭建；调度器 Shift 右键仍可搭建/修复。

- 调度器不再要求预放石英支撑；蓝图底部缺失的石英块（含端口正下方）与其他外壳材料统一自动补齐，生存扣除实际缺少数量，创造免材料。失败时反馈边界/高度、未加载区块或阻挡原因。成功/已完整均给出提示。

- 核心识别标题旁提供“外壳破坏”按钮，按共享蓝图拆除匹配的外壳方块，掉落物合并成正常堆叠集中在端口旁（创造也生成），完成后退出界面；保留访问端口、顶部魔方、中心核心和六面熵减单元及无关方块。破坏权限检查通过后执行。

- 调度器搭建前检查全部外壳目标格：已正确的蓝图方块允许保留，其他非空气方块（含草、雪层、流体）均阻止整次搭建，不放置、不扣材料；聊天栏红字提示“多方块建造遭到阻碍!”。

## 魔方容量与并行（2026-11-07）

- 核心倍率：稳定 ×4、计算 ×16、逆转 ×32；欧拉暂未定义倍率，容量不虚构。
- 仅统计端口正上方 Y+26 核心周围3×3×3中，除中央核心和紧贴六面熵减单元外的20格；其他位置的单元不计入。
- 每个时间内存单元提供2 G（2×1024³字节），每个时间并行单元提供256并行；最终内存=内存单元数量×2 G×实际核心倍率，最终并行=并行单元数量×256×实际核心倍率。
- 外壳完整、实际核心已识别、六面熵减单元及新增的两层包裹就位时容量生效；空单元为0，预览核心切换不改变实际容量。界面同步真实单元数量并显示计算结果，内存使用long避免超过2G溢出。

## 顶部多面体与双环动画（2026-11-07）

- 完整外壳及端口Y+26的实际7×7×7分层魔方成型后显示已确认的银白多面体：三角锥→六面体→八面体→十二面体→八面体→三角锥，30秒平滑循环并多轴转体。采用银灰静态晶面、细青灰边线及双菱形刻纹，不采用已撤回的内存单元材质，不添加粒子、光束或泛光。
- 上方外环（Y=25..27）与下方悬环（Y=13..15）沿水平面反向旋转，俯视上环顺时针、下环逆时针，96秒一圈；基座固定。动画显示时只隐藏原位置悬环的静态渲染，真实材料、碰撞与蓝图校验不移动；成型失效后恢复静态显示。
- 中央为四种核心之一、紧邻六面为熵减单元、其余20格为内存/并行/手性异构单元；缺块或错误方块不成型。欧拉可触发外观动画，仍不虚构容量倍率。容量与材料清单规则保持原要求。
- 替代原26秒小方块重构及15秒呼吸待机动画。沿用服务端每10 tick核验、缺损停止、修复重启、保存同步起始时间，渲染使用partial tick；不消耗实际方块或产生物品。

## 魔方分层成型更新（2026-11-07）

- 用户最终确认7×7×7：中心原3×3×3不变，核心紧贴六面的6个时间熵减单元，其余20格可自由搭配内存/并行/手性单元；再包完整的5×5×5熵减层（98个时间熵减单元），再包完整的7×7×7立场外壳层（218个立场外壳）。共343格，熵减总数104。两层的面、棱和角均必须完整且材质正确；原3×3×3不能单独触发动画。
- 内存、并行仍只统计最内层原20格，倍率和空单元规则不变；新增包裹不计容量或外部巨构外壳材料清单，不由调度器搭建。自动搭建核心现放置选中核心1个、熵减单元104个及立场外壳218个，内部20格不填充。
- 核心中心从端口Y+46移至Y+26；上方悬环从Y45..47移至Y25..27。外壳形状及材料数不变，基座和下方悬环不变，外壳尺寸63×29×63；包含顶部实体魔方时总体尺寸63×31×63。JEI核心参考展示真实分层方块，支持分层切开查看内部；20格为示例搭配。
- 成型后继续使用已确认的银白多面体及双环反转动画，中心与上环同步下调。已有世界方块不自动迁移或删除，旧位置结构需由玩家重新搭建。

## 核心自动搭建与信息入口（2026-11-08）

- “自动搭建核心”一次补齐中心核心、紧贴六面熵减单元、98个外围熵减单元和218个立场外壳。已有正确方块不扣材料；材料不足、阻挡或权限拒绝时整次不扣材料、不残留放置。生存按实际缺失数量扣除，创造免费。内部原20格不填充、不修改；调度器外部巨构搭建范围不变。
- 端口界面顶部右侧新增“核心信息”按钮，在原界面内展示内存、手性、并行三类单元的图标、实际数量与加减按钮；关闭或Esc返回原总览，信息面板覆盖区域不穿透触发搭建或拆除。

## 核心信息单元管理（2026-11-08）

- 核心信息改为三个并列卡片，依次为时间内存单元、手性异构单元、时间并行单元；各自显示真实安装数量，数量左边减号、右边加号。仅操作核心中心3×3×3内原20格，排除中心和六面熵减，不改外围两层。
- 每次加号消耗背包对应单元1个（创造也按本次明确要求消耗），只寻找空气空位；无材料、无空位或权限拒绝时不放置、不消耗。减号拆除对应单元1个，返回背包，满了按正常物品堆叠掉落在端口旁；创造也生成回收物品。服务端校验菜单有效、真实核心、范围加载及放置/破坏权限，操作后同步数量和容量，并立即核验成型动画。
- 信息面板不再显示之前的说明列表；保留顶部入口、关闭/ESC返回和真实玩家背包。

## Jade阵列状态显示（2026-11-08）

- 时间立方访问端口的Jade附加信息替换为两行：结构成型程度（未成型/半成型/完全成型）和设备状态（在线/离线）；删除原主核心说明、参考离地高度、旧半成型长句与实际离地距离。JEI参考高度保持原要求，其他设备的Jade显示不变。
- 由服务端请求时核验实际外壳与7×7×7魔方：外壳不全为未成型，外壳完整但魔方未完成为半成型，全部完整为完全成型。设备在线须完整结构通过检测且访问端口真实AE节点接入有电、满足频道要求的网络；未接网、无电、缺频道或结构不全均离线。客户端只使用服务端状态，不依赖本地历史成型标志。

- 设备状态行直接使用AE2原生`InGameTooltip.DeviceOnline/DeviceOffline`灰色样式，不加“设备状态：”前缀，不使用红绿状态字。时间端口暴露六面的AE节点并占1频道，不新增待机能耗、容量接入或处理逻辑；空间几何端口不受影响。节点保存读取及卸载销毁遵循AE生命周期。

## 阵列AE合成CPU（2026-11-08）

- 时间访问端口接入AE网络后注册一个独立、可命名识别的“递归时间熵增阵列”原生合成CPU。合成内存和并行使用实际20格统计×实际核心倍率，不是物品存储盘容量；欧拉倍率未定义，不提供合成容量。
- 结构完整、节点有电且频道可用，并且合成内存与并行均大于0才可接单；0并行不能获得AE默认赠送的1并行。AE显示协处理器=规定并行数−1，原生实际调度=规定并行数。仅内存或仅并行时保留真实统计，但不能执行合成。
- 动态单元/核心变更同步容量。缺损、断网、无电或缺频道时停止调度，保留任务和材料，修复接网后继续；端口保存原生任务与缓冲区，区块卸载移除网络注册，重载恢复，网络CPU列表重建不能丢失或重复注册。破坏端口取消任务并优先返还已保留材料，剩余按正常掉落，不影响其他CPU和脑机接口。

## 阵列动态分裂（2026-11-08）

- 阵列采用无固定任务槽数的动态CPU池：网络显示一个剩余容量入口及各个有任务的独立子CPU。提交时按实际计划内存预留，内存不足拒绝；任务结束且材料缓冲返还完成后回收，取消同理。任务数受真实总内存及运行资源限制，不表示无限内存。
- 所有子任务共享原核心与20格单元提供的总内存和总并行，不因分裂复制容量；原生AE调度沿用三tick操作窗口并公平分配，普通与精确数量订单均从同一池预留。入口本身不执行任务，任务独立显示编号，可单独监控、暂停与取消。
- 保存所有子任务的真实UUID、内存预留、执行状态与缓冲材料；断网/缺损暂停，重载与CPU列表重建恢复且不重复，端口破坏回收所有子任务材料。旧单任务存档保留原任务，按保守全额预留直至任务结束。

## 神秘农业精华升级（2026-11-08）

- 阵列子CPU识别真实神秘农业四级精华升级工作台配方与编码样板，必须存在未锁定且能路由至装配器的在线样板供应器。直接在该任务保留材料中循环使用真实注魔水晶，避免每次送装配器再返还的串行等待；不需要点击立即合成。
- 每次按加载的实际配方消耗精华、返回普通水晶真实耐久结果或大师水晶，扣AE能量并占用原共享并行预算。无水晶/精华/路由/能量时不得凭空合成；普通耐久水晶按配方损耗直到破损。处理与其他合成CPU无关，未知配方保持原流程。
- 同时支持普通和精确数量订单；精确订单不再受64次或每种样板一轮1次的额外调度限制，仍服从阵列总预算与轮转公平。

## 通用返还物合成优化（2026-11-08）

- 将注魔水晶专用优化扩展为所有模组的AE工作台合成样板：按真实配方识别返还工具、模具、催化物和容器，不依赖模组ID、物品名称或精华等级。使用样板编码的确切配方，支持紧凑有序/无序配方、耐久与物品组件变化、多个返还物和返还物耗尽。
- 普通和精确数量订单共用优化；返还物留在任务内连续复用，每次实际扣材料、AE能量和共享并行预算。仍需未锁定、在线的供应器及可接受工作台样板的装配器路由；流体替代、无返还物及加工样板沿用实际机器流程，不猜测机器配方或复制催化物。

## 装配矩阵返还物路由兼容（2026-11-08）

- 通用返还物优化同时识别ExtendedAE装配矩阵、EAEP普通/超级/终极装配矩阵的集成样板供应器，不能将供应器限定为PatternProviderLogic。集成路径必须有真实已形成、未销毁、在线可用且未繁忙的矩阵集群；保留正常材料、配方、耐久、能量与CPU共享预算校验。

- 工作台样板按AE的IMolecularAssemblerSupportedPattern接口识别，兼容EAEP StrictMolecularAssemblerPattern包装；不得只判断AECraftingPattern具体类。真实存档副本验证：EAEP超级矩阵集成供应器、包装样板及四级嵌套精华链，首次执行12288操作，65536下级精华→256顶级精华共用一颗大师水晶，80tick内完成；拆坏矩阵后不能路由。


## 阵列持续吞吐修复（2026-11-08）

- 阵列普通订单在原生每刻执行入口直接使用阵列共享三tick预算，不再叠加原生记录前三tick的子CPU窗口；普通AE CPU及其他CPU保留原调度。分裂共享总额度、轮转公平和暂停规则不变。
- 精确订单含无限源物品时仍可使用通用返还物优化；每次从真实网络提取不足的数量，先使用已保留的返还工具，提取不全或能源不足时返还已取材料，不凭空产生材料或每次重新取工具。
- 原生阵列复用合成将输入/返还物的状态通知汇总到每次批执行末尾；精确原生CPU减少逐次反射调用，装配器/矩阵路由只在同一次服务端调度中缓存，下一次重新核验。
- 真实存档副本与真实AE规划器、EAEP集成矩阵验证：12288并行，从230400低级精华经四级升级生成100顶级精华块，原27tick约1306ms，修复后21tick约1018ms；饱和阶段每三tick推进12288次。耗时是此工作负载实测，不能承诺所有加工机器同速。
- 独立网络回归：通用双返还物2048次、命名耐久工具3次后破损、精确1500次、原版蛋糕3个桶及加工样板排除均通过；无限源精确2048次实际取2048原料及1工具，工具/容器最终各1个。

## 性能优先渲染策略（2026-11-08）

- 新增或修改动画、特效、巨构渲染时，优先采用预生成网格、采样缓存、距离裁剪、视锥剔除和区段级快速判断，避免每帧创建大量对象、遍历方块或重建几何。
- 性能优化保持既有动画周期、材质和交互语义；远距离优先降低细分或关闭地形附加波纹，不改变核心结构逻辑。
- 默认先做编译、单元/游戏逻辑测试和静态性能检查；只有界面、渲染结果或交互行为无法由代码验证时才启动游戏，并集中到一次验证。
- 这次时间坍缩立场与巨构优化：立场球面使用预生成高低两档网格并按距离切换，地形波纹缓存延长且细分减半；巨构多面体使用30Hz几何缓存、渲染距离降至160并关闭离屏强制渲染，环隐藏判断增加区段集合快速筛选。

## 时间规划修复（2026-11-08）

- 在线递归时间熵增阵列启用时间规划，计算期间即同步状态并显示蓝白AE布局，采用白浅蓝背景、深蓝像素框、蓝色分格和底部电路；换色不影响其他AE界面。保留CPU选择、材料缺失、取消和实际执行容量限制。
- 嵌套返还物配方只对实际复用种子检查循环来源，不能因普通消耗原料存在配方而退回原生慢算。不变催化物在安全输入顺序下只预留一次，消耗原料批量规划，内存账仍计入每次使用；耐久及组件变化不能当作稳定无限复用。
- 真实神秘农业终极精华块五配方链专项通过，100、100万、20亿个的后台计算约4–5ms，整链一颗大师水晶；测试存档副本的实际EAEP网络100万块请求约133ms且无兼容回退。耗时仅代表已测工作负载，任意循环或第三方回调不保证一秒。详见`docs/time-planning.md`，新增回退原因及请求耗时日志。
- 时间规划界面适度扩大为262×229（原238×206），材料三列每列76、显示六行，CPU按钮同步加宽；整体向左偏移最多16个GUI单位。小窗口不足310×245时使用原尺寸。界面单独复制样式，不修改共享AE样式；背景、表格悬停、滚动条和控件使用一致坐标。
- 时间规划界面细节精修：保留上述尺寸和位置，背景使用每GUI单位3像素的1024静态图集，细蓝白双层边框、浅蓝材料格、细线侧边电路及底部并行折线。按钮沿用AE无阴影文字与长文本裁剪，问号与滚动条统一蓝白；普通AE界面不换色。不增加粒子或动态纹样。
- 外框继续增加浅蓝镶嵌面板、角部接缝与微型固定点、侧轨刻度、底边分段接缝及少量斜向蚀刻；保持标题、材料数据和状态区留白，沿用静态贴图，不新增动画。
- 左上角时钟最终位置：40GUI单位蓝白表盘置于规划面板和帮助页签后方，跨过左上角，只露出被面板遮挡后剩余的部分，呈现被规划界面盖住的效果；撤销问号下方加长区域，保留问号点击。三根指针平滑旋转，仅为装饰，不表示规划进度；每帧只绘制静态表盘和少量指针，不读取世界、不增加粒子或重建网格。
- 亮度最终要求：外框、标题与底部背景及按钮恢复原亮蓝白色，仅材料表格背景保留压暗后的柔和灰蓝。时钟外轮廓及同心边框使用正16边形；指针采用单调连续时间，装饰秒针24秒一圈、分针144秒、时针864秒，保持原左上角遮挡位置。

- 本轮截图采集得到旧帧/黑屏，不作为并行文字布局目视通过证据；实际客户端功能断言通过，最终视觉位置待整合包复核，详见本轮文档。


















## 三接口向量显示开关（2026-12-17）

- 时间、追赶、超越接口左侧工具栏增加显示/隐藏按钮，分别保存每个接口自己的向量显示状态，默认显示，旧存档无字段时继续显示；客户端同步。隐藏时不绘制向量连线与端点标记，不影响端点设置及实际投料。服务端权限校验，中文和英文按钮/状态提示齐。
- 完整强制build/test/check过。向量GameTest共13项，含显示状态持久化、数据流同步测试通过；3项既有接口输入测试失败，报`Registered ticker pulls real chest`，未确认为本次改动引起。本轮未做客户端截图或菜单点击实机测试。
- 2.9 `build/libs/ae2ts-2.9.jar` SHA256 `6A47E286E82F88CBB7C9F122D9E9C3C19805C6A5CA084C8E8DEFB0CBB689B5A7`，docs/vector-display-toggle-20261217.md。用户run及beta包未改。

## 分子拆配台全屏预览写入（2026-12-17）

- 原分子拆配台方块 ID/掉落保，改为带菜单方块实体与水平FACING，放置方向资源状态旋转。打开进入独立全屏UI，白蓝相间13×13网格，四边随方块朝向映射，多个示意物品沿四侧缓慢穿越，ESC关闭。
- 当前是UI预览骨架，无真实输入/输出能力；图标为演示样例。上下不能输入输出及四侧真实物品能力/拆配逻辑仍未实现，避免替用户决定交互规则。定向GameTest验证BE、菜单无物品槽与四向状态全过退出0。完整强制build/test/check过，资源JSON过。未做客户端截图或实际菜单点击实测。
- 3.0 `build/libs/ae2ts-3.0.jar` SHA256 `C24A7B305469A19E032D56B2381CAAC9499F5E313A80D0B666F71C53D94477D8`，docs/molecular-disassembly-preview-20261217.md。用户run和旧beta包未改。

## 核子与维度解离立方真实并行上限（2026-12-17）

- 核子工厂并发配方任务和每批真实处理并行均设为65,536，维度解离立方设为262,144。`TierRecipeCatalog.Entry.maxCopies`已接入有效上限，原有5刻/1刻机器时长、材料及时间费用按实际份数扣除。状态UI与网络任务限值读取同一配置。
- 定向TierMachine GameTest六项全过，含核子65,536份和维度立方262,144份实际接单并输出、独立支线、继承配方时长、材料守恒和NBT；完整离线`build --rerun-tasks`及`test/check`通过。未进行用户整包服务器性能基准，用户run目录未改。
- 3.1 `build/libs/ae2ts-3.1.jar` SHA256 `A4BC5CA09DDA33800A405CB5B6824162C9D457063B9CC59496BCF1EDE876BA4F`，docs/tier-parallel-20261217.md。

## ExtendedAE矩阵装配机瞬发监视卡死修复（2026-12-17）

- 用户崩溃报告主线程在Advanced AE批量派发后进入`ImmediateExecution.afterBatch`→`PaidImmediateWork.accepted`，再由`PaidImmediateWork.snapshot`调用`saveWithoutMetadata`，编码ExtendedAE矩阵装配机八个CraftingThread的pattern ItemStack。采样堆栈停在`ItemStack.save`及`CraftingThread.writeNBT`。确定AE2TS全量序列化监视路径为直接触发点，报告未确定具体哪种存储pattern组件使编码异常缓慢。
- 为ExtendedAE `TileAssemblerMatrixCrafter`加轻量内存快照，比较线程计划身份/进度/唤醒状态、槽位物品与数量及组件映射身份、输出缓冲，不再在CPU派发/所有权检查时完整编码BE或pattern ItemStack。其他机器仍用原快照路径。
- 3.2完整离线`build --rerun-tasks`和`test/check`通过。没有使用用户确切AdvancedAE/ExtendedAE/附属模组整包复现，故待用户替换版本后确认实机。日志中加载的是ae2ts 3.0，用户运行目录未改。
- `build/libs/ae2ts-3.2.jar` SHA256 `4BD277AC3B94AAFB99E556E5AE6F8A76EB19AE10FF7FE176A665D3A86C34FF0B`，docs/paid-immediate-matrix-snapshot-20261217.md。


## 瞬发 CPU 内部结算（2026-12-18）

- 用户批准停投、撤回、CPU 内扣料出结果，保留点击时左至右上至下逐格显示。ImmediateExecution 删除旧受控补料循环；原生订单转 ExactCpuJob 持久账目，精确订单沿 witness，内部模式禁止 dispatch。核子/维度 TierNetworkWork 按 UUID 移交在制与费用，新增 ActiveMaterials 用于未付费取消退料；旧缺字段欠能批次保机器等待。工作台用实时配方与返还物，显示固定 serial 每3t推进并保原格；最终显示后交付。CPU NBT 存材料费用与显示索引，取消退未用料或已付产物。时间盘仅内部付费作用域许可 CPU 来源。
- build/internal-instant/server7.log 最终7required全过正常保存退出0，含两巨构4096撤回/NBT/零新投料、取消退料、原生订单转账、铁锭4→铁粒36实时工作台、16384时间精扣和排序编码。早期启动模板/旧工作台夹具失败、时间消费者缺许可失败保。未客户端目视/用户全包完整超越树；未知第三方在制归属不足等真实返料，未全第三方费用/概率回调适配。
- docs/internal-instant-settlement.md，最终构建 build/internal-instant/build-final.log；用户运行实例未改，交付 build/libs/ae2ts-3.2.jar。

## 分子拆配台实际粒子规则（2026-12-18）

- 用户授权真实输入输出/边缘反弹/奇点雪球→阴离子黏液球、奇点岩浆膏→阳离子黏液球，两产物各自原向逆时针90度。BE真实每件1粒子/中央5格随机/8t每格/同格及交叉反应每步每粒子至多1次/三面模式互斥/按面缓冲及推送、竖面无cap。满256拒收，反弹不删，NBT及旧库存迁入，破坏掉真实库存；网络改同步位置方向插值。旧SideModesV2数组别名读覆盖修clone。
- build/molecular-rules/server2.log真实3required全过正常保存退出0，含两反应转向/NBT、反弹输出提取关闭拒/竖面拒、模拟零副作用中央5格容量守恒。首次边缘测试失败保日志。最终build/molecular-rules/build.log；未客户端目视/全第三方管道，docs/molecular-workbench-rules.md，用户实例未改。
