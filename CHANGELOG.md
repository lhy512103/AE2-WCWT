# Changelog

## v1.5.0

### English

1. Optimized: The terminal compares the network inventory only when it has been rescanned, which removes most of the server time an open terminal costs on large networks.
2. Optimized: The terminal draws the items and amounts of the network slots together, which more than halves the draw calls of the terminal.
3. Optimized: The drive panel draws its list layer by layer and reads the state of each storage cell once per tick instead of several times per frame.
4. Fixed: Inventory Profiles Next no longer takes most of the render time of the terminal.
5. Optimized: The drive panel only sends the storage cells that changed instead of the contents of all drives.
6. Fixed: Drives can no longer be operated through the terminal without an installed Drive Card.
7. Optimized: Only changed pattern providers are synchronized instead of the whole list, and open provider slots no longer search the network every tick.
8. Fixed: Programmed circuits of GregTechCEu Modern recipes were missing from patterns encoded through JEI or EMI.
9. Added: Client options choose whether inputs that GregTechCEu Modern machines do not consume, and their programmed circuits, are encoded.
10. Fixed: Failures of integrations with other mods were hidden, and are now logged once with their cause.
11. Fixed: A pattern could end up both uploaded and in the terminal if an integration failed after the upload.
12. Fixed: Items in Curios slots could be lost in the practice room or carried out of it.
13. Fixed: The practice room can no longer be entered during a fight or rebuilt without a pause, and does not heal the player.
14. Fixed: The server now checks that the terminal has the upgrade card for an extended panel before it opens the panel.
15. Fixed: Manual crafting with substitution lost containers such as empty bottles in recipes smaller than 3x3.
16. Optimized: Storage updates only move the changed entries of the item list instead of filtering and sorting all of it.
17. Optimized: Recipe previews in JEI and EMI share one index of the stored items and no longer search the whole network.
18. Fixed: Editing the encoding area or the magnet filters could also change copies of the same terminal, and was not synced to the client.
19. Optimized: Transferring a recipe saves the encoding area once instead of once per slot, and unchanged restock amounts are no longer sent.
20. Fixed: Multiplying, swapping, replacing or converting a stack of encoded patterns left only a single pattern.
21. Fixed: Favorites of mods that are missing in one world were deleted for all worlds as soon as another favorite changed.
22. Optimized: The manual workspace only recalculates the workstation that is open.
23. Optimized: Split pattern encoding, uploading, stored patterns and the cell workbench out of the terminal menu, and compute the pattern preview again only when the ingredients change.
24. Fixed: Changing the filter of a storage cell that was already in the terminal was lost the first time after opening the terminal.
25. Fixed: A terminal in the offhand could be taken out of its own offhand slot while open, which could corrupt empty slots in the whole game until a restart.
26. Optimized: Split equipment slots, the toolkit, the cell workbench data, the magnet filters and the quantum connection out of the menu and its host.
27. Removed: The perf, frameSync, slotHit, repo and providerUi debug switches.
28. Optimized: The settings page, the amount page and the view cells of the terminal screen are classes of their own.
29. Optimized: The pattern provider list and the toolkit of the terminal screen are classes of their own.
30. Fixed: The search mode button of the pattern provider list was a black square without ExtendedAE, and now has its own icon and texts.
31. Fixed: The button that shows or hides provider slots had no readable tooltip.
32. Fixed: After encoding a pattern the provider list could be filtered by a different text than the one in Provider Search.
33. Fixed: The provider list and the toolkit in its place shared one scroll position.
34. Optimized: The small multiplier buttons are drawn in one step, which halves the draw calls in processing mode.
35. Optimized: The manual workspace, the pattern cache and the encoding area of the terminal screen are classes of their own.
36. Optimized: The extended panels, the guide, the type filters and the item list of the terminal screen are classes of their own.
37. Fixed: Clicking an extension button or a free area of an extended panel dropped the item on the cursor.
38. Fixed: One click on the result of the smithing table, the anvil or the stonecutter in the manual workspace crafted twice.
39. Fixed: Right-clicking a setting button or the terminal switch button went forward instead of back to the previous option.
40. Fixed: Clicking the inventory closed the cell editor of the drive panel, so upgrade cards could not be inserted there.
41. Fixed: Releasing the dragged scrollbar of the cell editor over a filter slot cleared that slot.
42. Optimized: Pattern directions and cell filters in the advanced coding panel are drawn in batches.
43. Added: All buttons of the extended panels show a tooltip, including the one that closes a panel.
44. Optimized: Dragging an ingredient from JEI or EMI only highlights the cell filter slots that accept it.
45. Fixed: Ignoring components could not be switched off again for an item of an overload pattern of AE2 Lightning Tech.
46. Updated: Client and server both need v1.5.0 because the synchronization changed, and an older version on one side is now refused when connecting instead of failing in the terminal.

### 中文

1. 优化：终端仓库同步，库存未变时不再逐 tick 整库复制与比对。
2. 优化：网络物品区合批绘制，绘制调用减少一半以上。
3. 优化：驱动器面板分层合批绘制，存储元件状态每刻只读取一次。
4. 修复：安装 Inventory Profiles Next 时终端帧耗时大幅升高。
5. 优化：驱动器面板只同步有变化的存储元件，不再重发全部驱动器内容。
6. 修复：未安装驱动器卡时仍可通过终端操作驱动器。
7. 优化：样板供应器列表只同步有变化的供应器，供应器槽不再逐刻搜索整个网络。
8. 修复：通过 JEI 或 EMI 编码 GregTechCEu Modern 配方时丢失编程电路。
9. 新增：可在客户端配置中选择是否编码 GregTechCEu Modern 配方的不消耗输入与编程电路。
10. 修复：与其他模组的联动出错时没有任何日志，现在会记录一次原因。
11. 修复：上传后联动出错时，样板可能既已上传又留在终端内。
12. 修复：练习室中 Curios 饰品栏物品可能丢失或被带出。
13. 修复：战斗中可进入练习室脱战、练习室可被无间隔重建、离开后生命值被回满。
14. 修复：未安装对应升级卡时，服务端仍会打开扩展面板。
15. 修复：开启替代后手动合成小于 3x3 的配方时，空瓶等返还物品会丢失。
16. 优化：仓库更新时只移动物品列表中变动的条目，不再整表过滤和排序。
17. 优化：JEI 与 EMI 的配方预览共用一份库存索引，不再逐个遍历全网物品。
18. 修复：编辑编码区或磁力过滤器会改到同一终端的副本，且不会同步到客户端。
19. 优化：填入配方时编码区只保存一次，补货数量未变化时不再重复发送。
20. 修复：对叠放的已编码样板进行倍增、换位、替换或转换后只剩一张。
21. 修复：某个世界缺少对应模组时，改动任一收藏会永久删除这些模组的收藏。
22. 优化：手动工作区只重新计算当前打开的工作台。
23. 优化：样板编码、上传、已存样板和元件工作台独立成类，原料变化时才重算样板预览。
24. 修复：打开终端后首次修改已放入元件的过滤设置会丢失。
25. 修复：终端在副手时可从自身界面取出，可能导致整个游戏的空槽数据损坏直到重启。
26. 优化：装备槽、工具包、元件工作台数据、磁力过滤和量子连接独立成类。
27. 移除：perf、frameSync、slotHit、repo、providerUi 调试开关。
28. 优化：界面的设置页、数量页和显示元件拆成独立的类。
29. 优化：样板供应器列表和工具包界面拆成独立的类。
30. 修复：没有安装 ExtendedAE 时，样板供应器列表的搜索模式按钮是黑块，现在有自己的图标和文字。
31. 修复：显示或隐藏供应器槽位的按钮没有可读的提示文字。
32. 修复：编码样板后，供应器列表的筛选词可能和供应器搜索框里的文字不一致。
33. 修复：供应器列表和显示在同一位置的工具包共用一个滚动位置。
34. 优化：小号倍率按钮一次绘制完成，处理样板模式的绘制调用减少一半。
35. 优化：手动工作区、样板缓存和编码区界面拆成独立的类。
36. 优化：终端界面的扩展面板、新手引导、类型筛选和物品列表独立成类。
37. 修复：点击扩展按钮或扩展面板空白处时，光标上的物品会被丢出。
38. 修复：手动工作区中锻造台、铁砧和切石机的成品点一次会制作两次。
39. 修复：右键点击设置按钮或终端切换按钮时不会切回上一个选项。
40. 修复：驱动器面板编辑存储元件时点击背包会关闭编辑区，导致升级卡无法放入。
41. 修复：拖动元件编辑区滚动条后在配置格上松开，会清空该格配置。
42. 优化：高级编码面板的样板方向和元件配置合批绘制。
43. 新增：扩展面板的全部按钮显示提示文字，包括返回按钮。
44. 优化：从 JEI 或 EMI 拖动材料时，只高亮可接受该材料的元件配置格。
45. 修复：AE2 Lightning Tech 过载样板的忽略组件开启后无法关闭。
46. 更新：同步格式有变，客户端和服务端都需要 v1.5.0，版本不一致时在连接阶段就会提示。

## v1.4.1

### English

1. Fixed: Reopening the terminal with Amount sorting no longer crashes on Neo ECO AE Extension versions that use Computatio amounts.
2. Fixed: Encoded patterns can be taken from and placed back into pattern provider slots in the pattern management panel.
3. Updated: The Drive Card item texture has been updated.

### 中文

1. 修复：使用 Computatio 数量接口的 Neo ECO AE Extension 版本中，按数量排序时重开终端会崩溃。
2. 修复：恢复样板管理区供应器槽的编码样板存取。
3. 更新：驱动器卡物品贴图。

## v1.4.0

### English

1. Added: The Drive Card opens a drive panel where right-clicking a storage cell opens the cell workbench drawer.
2. Added: The terminal starts in collapsed mode, which hides batch processing and the pattern cache and can be toggled from the extended UI toolbar.
3. Added: A manual stonecutter workspace, bottom tabs for switching between four modes, and a filter for pattern providers that already contain patterns.
4. Updated: Upgraded the Just Enough Characters runtime dependency and enabled it in the local client runs.
5. Fixed: Large Integrated Working Station interfaces from Neo ECO AE Extension are excluded from crafting-pattern upload targets, and the terminal warns when multiple crafting systems make the target ambiguous.
6. Added: An interactive spotlight tutorial to the left of Wireless Terminal Settings.
7. Added: A separate practice room for storing and retrieving items, uploading patterns, and fixing mappings, with automatic restoration of the player's inventory and position on exit.
8. Added: A setting to fill Provider Search on recipe transfer, disabled by default.
9. Fixed: Automatic upload to a uniquely matched pattern provider works when the client and dedicated server use different languages.
10. Optimized: Batch rendering for pattern slot backgrounds and icons while preserving clipping, tooltips, and highlights.
11. Optimized: Cache the layout, sort order, and search text in the pattern management panel.
12. Optimized: Reduce redundant pattern synchronization during searches and periodic refreshes, then apply updates received in a subscreen upon return to the terminal.
13. Fixed: Inventory counts from Neo ECO AE Extension infinite cells consistently display infinity.
14. Optimized: Reduce inventory reordering costs when quantities change in large inventories.

### 中文

1. 新增：驱动器卡和驱动器扩展界面，右键元件打开元件工作台抽屉。
2. 新增：新增终端折叠模式，可在扩展UI按钮出切换，默认折叠模式，折叠后隐藏批处理区与样板缓存区。
3. 新增：新增手动切石机工作区、底部四模式切换标签与已有样板供应器筛选模式。
4. 更新：升级 Just Enough Characters 运行时依赖版本并在本地客户端环境启用。
5. 修复：Neo ECO AE Extension 的大型集成工作站通信接口不再被误判为合成系统，多个合成系统冲突时会提示。
6. 在无线终端设置左侧新增交互式聚光灯新手指南教程。
7. 新增：独立教学房间，实操存取物品、上传样板和修正映射，退出后恢复背包与位置。
8. 新增：拉取配方时填入供应器搜索词的设置，默认关闭。
9. 修复：客户端与专用服务器语言不同时，唯一匹配的供应器无法自动上传。
10. 优化：批量绘制样板槽底图和图标，保留裁切、提示和高亮。
11. 优化：缓存样板管理区布局、排序和搜索文本。
12. 优化：减少搜索和定期刷新时的重复样板同步，返回终端后应用子界面期间收到的更新。
13. 修复：Neo ECO AE Extension 的无限元件库存数量在无穷和普通数字之间跳变。
14. 优化：减少大量库存数量变动时的列表重排开销。

## v1.3.12

### English

1. Fixed: Create basin recipes are only referenced while Create is loaded, so transferring a recipe whose displayed inputs or outputs cannot be converted no longer crashes the client without Create.
2. Fixed: The toolkit network tool locator and toolbox lookup read the shared toolkit directly instead of building a full terminal menu host on every AE2 menu tick.
3. Fixed: The extended panel requested by the toolkit hotkey is only consumed when the opened terminal reads it, so temporary hosts no longer discard it.
4. Fixed: Recipe pulls take one network snapshot and resolve each ingredient's candidate items once instead of rescanning every stored key per ingredient and per transfer set, and a request is capped in total alternatives and to one per tick.
5. Fixed: Pattern providers are sorted with keys computed once per provider instead of resolving the terminal group on every comparison, the per-tick scan no longer sorts unless a list is needed, and provider slots resolve through an id map.
6. Fixed: Provider list requests are only served to the terminal that shows the list, management actions are throttled and reuse the menu's per-tick provider cache, and several actions in one tick share a single list refresh.
7. Fixed: Enum ordinals in seven packets are range-checked while decoding and reported as decoder errors instead of array index errors.
8. Fixed: Provider search text, mapping text and dimension ids carried in packets are capped in length on both sides, so a client can no longer bloat encoded patterns with oversized search text.
9. Fixed: The Better Combat and EMI mixins no longer refuse to start or hard-crash when those mods change shape; a mismatch now only loses the paired feature, and the EMI button reads EMI internals reflectively.
10. Fixed: The client recomputes the pattern preview only when the encoding inputs, mode or selected stonecutting recipe change, instead of running a full crafting or smithing recipe lookup every frame.
11. Fixed: The stonecutting recipe list is cached per input and only consulted in stonecutting mode, instead of scanning every stonecutting recipe each frame whenever the first encoding slot held an item.
12. Fixed: The EMI fill button rebuilds the set of available network items at most once per client tick instead of once per recipe per frame.
13. Fixed: JEI previews of Useless Mod alloy furnace and multiblock recipes no longer build the full transfer, which sorted the whole client inventory every tick; the slot counts a preview needs are computed once per recipe.
14. Fixed: The advanced coding panel reads the cell's config inventory from a copy parsed once per cell item instead of re-parsing it about twenty times per frame, and the MEGA compression cutoff is only resolved when the cell changes; a cell without a config inventory no longer crashes the panel.
15. Fixed: The terminal screen checks the installed upgrade cards once per client tick instead of rebuilding the upgrade inventory seven times per frame.
16. Fixed: Favorite lookups use a hash set instead of a linear search per slot per frame, and the favorites-first view is skipped entirely while no item is favorited.
17. Fixed: Rebuilding the pattern management rows computes each provider's sort key once and keeps the translated input and output names of every pattern, instead of decoding every pattern and re-resolving names on each keystroke and list refresh.
18. Fixed: The provider list sent to the terminal is capped in total synced patterns (new server option maxSyncedSlotsTotal) and providers, so very large networks can no longer produce a packet that disconnects the player.
19. Fixed: The pattern multiplier overflow check no longer overflows itself, and two pattern decoding calls no longer assume the client level exists.
20. Fixed: The terminal hotkey path only consults JEI's search focus when JEI is loaded, and JEI's internal info recipe classes are matched by name instead of being referenced directly.
21. Fixed: Remote provider menu sessions are dropped when the player logs out or the server stops, instead of keeping the old player and block entity referenced.
22. Fixed: Manual crafting with item substitution takes one indexed network snapshot per action instead of copying the whole network inventory per craft and walking every stored key per emptied slot.
23. Fixed: Magnet pickup and insert filters are rebuilt only when the terminal's filter config changes, instead of once per tick and once per nearby item entity.
24. Fixed: Toolkit slot writes mark the toolkit dirty and are written to player data once per server tick, before any reload, on logout and across the respawn clone, instead of serialising the whole toolkit on every write.
25. Fixed: ExtendedAE Plus class lookups are cached, including misses, so each pattern upload no longer throws and swallows a ClassNotFoundException per provider on 1.6.4 and later.
26. Fixed: The processing input merge that runs every server tick while merging is enabled now returns immediately unless the encoding inputs changed.
27. Fixed: Several per-frame constant costs in the terminal screen were removed: layout rectangles are parsed from JSON once, button texts are constants, key-type filter buttons and Cosmetic Armor toggles refresh once per tick, the pattern management scroll limit is computed in one pass, and the HUD mixin no longer allocates a resource location per frame.
28. Removed: The slot protection mixin, which never matched (it compared lower-case names against upper-case ids) and duplicated what AE2 already does for those slot semantics.
29. Fixed: Items pulled for a recipe that fit neither the inventory nor the network (out of power or storage) are dropped at the player instead of disappearing.
30. Fixed: Reflective calls into optional mods that resolve but fail at invocation are now reported once in the log instead of silently degrading.
31. Fixed: Dropping the selected extra-bar item no longer leaves an empty shell stack in the toolkit, and toolkit pickups credit the right item statistic and play the pickup animation.
32. Fixed: A failing upload integration no longer leaves an encode half finished; the pattern stays in the output slot as a normal un-uploaded encode and the cause is logged once.
33. Fixed: The Just Enough Characters and AE2 JEI Integration bridges switch themselves off after their API fails to link, instead of throwing and swallowing a linkage error on every search entry or previewed slot.
34. Changed: Every optional integration mod the code checks for is now declared as an optional dependency in neoforge.mods.toml, so it loads before this mod.
35. Changed: The mod version is 1.3.12 and the README states the same version.
36. Added: Unit tests for the pull candidate index and reservation order, provider sorting, the enum packet codec, string clamping and the request-wide alternative limit, with one shared test bootstrap.
37. Fixed: The toolkit layout sync and packet container checks compile with direct toolkit lookup and bounded enum decoding.
38. Changed: Textures are licensed under CC BY-NC-SA 3.0, the same license AE2 uses for its textures, while the code stays MIT, and the jar ships both licenses with the full license text.
39. Added: The README credits rianfalltwilight-lab for the recent refactoring and the Minecraft / NeoForge 26.1.2 migration.
40. Changed: Development runtime dependencies are updated to Neo ECO AE Extension 21.3.0, AE2 Lightning Tech 2.1.4-beta3, Thunderbolt Core 2.0.3 and Applied Create 1.1.8, and the sanitized Neo ECO AE Extension jar keeps its nested computatio library while still dropping the Registrate copy that Create provides.
41. Fixed: Item screens opened from the toolkit extra bar, such as the Shrink personal shrinking device, no longer disconnect the player, and screens that lock the held slot are refused with a hint instead.

### 中文

1. 修复：仅在加载 Create 时引用工作盆配方类，未装 Create 时传输无法转换材料的配方不再崩溃客户端。
2. 修复：工具包网络工具定位器与工具箱查找直接读取共享工具包，不再在每个 AE2 菜单 tick 构造完整终端宿主。
3. 修复：工具包快捷键预设的扩展面板改为在终端真正读取时消费，临时宿主不再把它清掉。
4. 修复：锤子拉取改为一次网络快照并预先筛选每格候选物品，不再按每格、每轮扫描全网，并限制备选总数与每 tick 请求次数。
5. 修复：样板供应器排序改为每个供应器只算一次排序键，每 tick 扫描不再无谓排序，供应器槽位改用 id 映射查找。
6. 修复：供应器列表请求只响应打开终端的玩家，管理动作加节流并复用菜单的供应器缓存，同一 tick 的多个动作只刷新一次列表。
7. 修复：七个数据包的枚举序号在解码时做范围检查，越界按解码错误报告而非数组越界。
8. 修复：数据包中的供应器搜索文本、映射文本和维度 id 双端限长，客户端无法再用超长搜索文本撑大样板数据。
9. 修复：Better Combat 与 EMI 的 mixin 在对方版本变动时不再拒绝启动或硬崩，只会失去对应功能，EMI 按钮改为反射读取其内部成员。
10. 修复：客户端只在编码输入、模式或所选切石配方变化时重算样板预览，不再每帧做整表合成或锻造配方查找。
11. 修复：切石配方列表按输入缓存且仅在切石模式下读取，不再在第一格有物品时每帧扫描全部切石配方。
12. 修复：EMI 填充按钮每个客户端 tick 最多重建一次可用网络物品集合，不再每个配方每帧重建。
13. 修复：JEI 预览无用之物合金炉与多方块配方时不再构建完整传输数据（每 tick 排序整个客户端库存），预览所需槽位数改为每个配方只算一次。
14. 修复：高级编码面板读取元件配置改为每个元件只解析一次，不再每帧重建约二十次，MEGA 压缩截断只在元件变化时解析，没有配置库存的元件不再让面板崩溃。
15. 修复：终端界面每个客户端 tick 检查一次已安装的升级卡，不再每帧重建七次升级卡库存。
16. 修复：收藏判断改用哈希集合，不再每槽每帧线性查找，没有收藏时直接跳过收藏优先视图的重建。
17. 修复：样板管理行重建时每个供应器只算一次排序键，并缓存每张样板已翻译的输入输出名称，不再在每次键入和列表刷新时重新解码全部样板。
18. 修复：发给终端的供应器列表增加样板总数（新增服务端配置 maxSyncedSlotsTotal）和供应器数上限，超大网络不再生成会把玩家踢下线的网络包。
19. 修复：样板倍增器的溢出检查自身不再溢出，两处样板解码不再假定客户端世界存在。
20. 修复：终端快捷键只在装有 JEI 时查询其搜索框焦点，JEI 内部信息配方类改为按名称匹配而非直接引用。
21. 修复：玩家登出或服务器停止时清理远程供应器菜单会话，不再持有旧玩家与方块实体引用。
22. 修复：开启材料替换的手动合成改为每次操作只取一次网络索引快照，不再每次合成复制整张网络库存并逐格遍历全部物品。
23. 修复：磁力拾取与存入过滤器只在终端过滤配置变化时重建，不再每 tick 和每个附近物品各重建一次。
24. 修复：工具包格子写入改为标脏后每 tick 写回一次玩家数据，重载前、登出时和重生克隆时也会写回，不再每次写入都序列化整个工具包。
25. 修复：ExtendedAE Plus 的类查找加缓存（含未命中），1.6.4 及以上每次上传不再对每个供应器抛出并吞掉一次类未找到异常。
26. 修复：开启材料合并时每 tick 执行的处理输入合并，在编码输入未变化时直接返回。
27. 修复：移除终端界面若干每帧常数开销：布局矩形只从 JSON 解析一次，按钮文本改为常量，类型过滤按钮与装饰盔甲开关每 tick 刷新一次，样板管理滚动上限单次遍历计算，HUD mixin 不再每帧分配资源路径。
28. 移除：从未生效的槽位保护 mixin（用小写名称匹配大写 id），其作用 AE2 对这些槽位语义本就已提供。
29. 修复：拉取配方材料时背包放不下且网络也收不回（无电或存储满）的物品改为掉落在玩家处，不再消失。
30. 修复：可选模组的反射调用在查找成功但执行失败时在日志中报告一次，不再静默降级。
31. 修复：丢弃副页选中物品不再在工具包里留下空壳物品栈，工具包拾取记录正确的物品统计并播放拾取动画。
32. 修复：上传集成抛出异常时不再让编码中途中断，样板按未上传的正常流程留在输出槽，原因只记录一次。
33. 修复：Just Enough Characters 与 AE2 JEI Integration 桥接在 API 链接失败后自行关闭，不再对每个搜索条目或预览槽位反复抛出并吞掉链接错误。
34. 优化：代码中检测过的全部可选集成模组都在 neoforge.mods.toml 中声明为可选依赖，保证其先于本模组加载。
35. 优化：版本号升至 1.3.12，README 同步更新。
36. 新增：拉取候选索引与预留顺序、供应器排序、枚举包编解码、字符串限长和请求级备选上限的单元测试，并统一测试启动引导。
37. 修复：工具包布局同步与容器校验兼容直接读取工具包和枚举范围校验。
38. 优化：材质改用与 AE2 相同的 CC BY-NC-SA 3.0 协议，代码仍为 MIT，jar 内附带两份许可证与协议全文。
39. 新增：README 致谢 rianfalltwilight-lab 的近期重构与 Minecraft / NeoForge 26.1.2 迁移工作。
40. 优化：开发运行依赖更新至 Neo ECO AE Extension 21.3.0、AE2 Lightning Tech 2.1.4-beta3、Thunderbolt Core 2.0.3 与 Applied Create 1.1.8，Neo ECO AE Extension 开发 jar 保留内置的 computatio 库。
41. 修复：工具包拓展栏打开 Shrink 个人缩放装置等物品界面被踢出服务器，锁定手持槽位的界面改为提示。

## v1.3.11

### English

1. Added: Support for Useless Mod 2.4.6 omniversal pattern encoding, automatic upload and duplicate returns (#34).
2. Fixed: Refreshed inventory counts after transfers to prevent overflow and infinite-storage cache drift (#35).
3. Fixed: Compressed empty-slot click targeting and stale patterns after remapping (#37).
4. Fixed: Pick block skips Neo Favorite Items locked slots to prevent network item loss (#32).
5. Fixed: The recipe-pull button now appears with EMI's default settings (#30).
6. Fixed: Toolkit hotbars recognize terminals held in the offhand (#31).
7. Fixed: Reading toolkit hotbar settings before config loading no longer crashes startup (#36).
8. Fixed: Better Combat dual wield attacks no longer duplicate toolkit items or overwrite hotbar slots.
9. Fixed: Default recipe mappings use the same client language as EAEP.
10. Fixed: Partial-component recipes encode full ingredient data to prevent stalled core crafting.
11. Fixed: Automatic uploads respect EAEP settings and retain patterns when multiple crafting systems are available.
12. Fixed: Pattern clearing and substitution toggles now synchronize through the server to prevent AE2LT crashes (#38).
13. Fixed: Adapted to the EAEP 1.6.4 upload API split and moved auto-upload setting while retaining older-version support (#39).
14. Changed: README and the GuideME integrations page now reflect v1.3.11, including Some Useless Things support and removing features dropped in v1.3.9.
15. Fixed: Shift-clicking a manual anvil or smithing result moves the whole result or nothing, so inputs are no longer lost or duplicated when the inventory is nearly full.
16. Fixed: Re-encoding a pattern that already exists in NeoECO or a Tianshu array returns the blank pattern instead of consuming it.
17. Fixed: Resonating conversion is refused while its panel is closed and checks each write, so cached patterns are no longer lost.
18. Fixed: A network tool kept in the toolkit and runtime changes to toolkitSlotCount no longer give client and server different slot layouts, which disconnected players or shifted slots.
19. Fixed: Pattern-management settings synced from the server now update the client display.
20. Fixed: Combining terminals keeps stored items such as crafting-grid contents and singularities, returning any that cannot be merged.
21. Fixed: Leftover upgrade cards on a terminal crafted by automation are returned once the terminal reaches a player's inventory.
22. Fixed: Migrating old toolkit data no longer wipes unmigrated toolkits or deletes items that do not fit, with unit tests for the merge.
23. Fixed: Items put back into the network after a cancelled transfer go to the player when the network cannot take them.
24. Fixed: Moving everything into the network no longer leaves zero-count stacks in slots.
25. Fixed: Shift-taking from a pattern provider slot only hands out what the provider actually released.
26. Fixed: The selected toolkit cell can no longer be dropped while a menu is open, so a network tool's upgrade cards are no longer lost.
27. Fixed: Terminal action packets carry the menu id, so late packets no longer act on a closed or reopened terminal.
28. Fixed: A failed toolkit hotkey open no longer makes the next normal open start in the toolkit panel.

### 中文

1. 新增：兼容无用之物 2.4.6 万象样板编码、自动上传及重复退还（#34）。
2. 修复：存取后重新读取库存数量，避免大数溢出和无限库存缓存漂移（#35）。
3. 修复：压缩空槽点击定位及重新映射后的样板残影（#37）。
4. 修复：选取方块时跳过 Neo Favorite Items 锁定槽位，避免网络物品丢失（#32）。
5. 修复：EMI 默认配置下不显示拉取物品按钮（#30）。
6. 修复：工具包快捷栏无法识别副手中的终端（#31）。
7. 修复：配置加载前访问工具包快捷栏导致启动崩溃（#36）。
8. 修复：Better Combat 双持攻击复制工具并覆盖快捷栏物品。
9. 修复：配方默认映射与 EAEP 使用相同的客户端语言。
10. 修复：部分组件配方编码优先保留真实材料的完整数据，避免核心样板卡合成。
11. 修复：自动上传遵循 EAEP 开关，存在多个可上传合成系统时保留样板。
12. 修复：清除样板和切换替换选项改由服务端统一同步，避免 AE2LT 崩溃（#38）。
13. 修复：兼容 EAEP 1.6.4 上传接口拆分和自动上传配置迁移，并保留旧版支持（#39）。
14. 优化：同步 README 与指南至 v1.3.11，补充无用之物说明，移除已删除功能描述。
15. 修复：背包将满时 shift 取出手动铁砧或锻造结果丢失输入或复制物品。
16. 修复：NeoECO 或天枢阵列判定重复样板时吞掉空白样板。
17. 修复：谐振面板未打开时转换丢失缓存样板。
18. 修复：工具包放入网络工具或运行时修改工具包槽数导致掉线或槽位错位。
19. 修复：样板管理设置的服务端同步在客户端不生效。
20. 修复：合并终端时覆盖合成网格、奇点等已存物品。
21. 修复：自动化合成的终端中剩余升级卡无法取回。
22. 修复：旧版工具包迁移清空未迁移数据或丢弃放不下的物品，新增：迁移合并单元测试。
23. 修复：回存网络失败时物品消失。
24. 修复：全部存入网络后槽位残留数量为 0 的物品。
25. 修复：样板供应器拒绝取出时 shift 取出复制样板。
26. 修复：打开界面时丢弃工具包选中物品导致网络工具升级卡丢失。
27. 修复：延迟到达的终端操作包作用到已关闭或新打开的终端。
28. 修复：工具包快捷键打开失败后下次打开终端误入工具包面板。

## v1.3.10

### English

1. Fixed: Oversized counts in client packets are rejected before allocation, so crafted packets can no longer exhaust server memory.
2. Fixed: Pattern providers are tracked by a stable id, so adding or removing a provider no longer sends clicks and uploads to the wrong machine.
3. Fixed: The EMI hammer button no longer overlaps EMI Recipe Sharing's share button (#23).
4. Fixed: Using an item with a GUI from the toolkit extra bar no longer kicks the player from the server (#26).
5. Fixed: Scrolling the toolkit extra bar in multiplayer no longer disconnects players (#25).
6. Fixed: The toolkit extra bar no longer takes Shift+scroll or scrolls handled by other mods (#24).
7. Fixed: The extra bar and terminals share one toolkit inventory, so items can no longer be duplicated or lost.
8. Changed: The extra bar now works like MEST: number keys pick a slot in the current page and clicking a cell only selects it.
9. Fixed: Equipping armor, pouring buckets, swapping hands and dropping from the extra bar now update the right cell.
10. Fixed: Pick block selects a matching extra-bar cell, otherwise switches back to the vanilla hotbar.
11. Fixed: Lowering `toolkitSlotCount` returns items in removed slots to the player.
12. Added: Unit tests and a GitHub Actions build workflow.
13. Changed: Moved pattern-upload and toolkit-storage code out of the terminal menu classes.
14. Chore: Removed unused code and replaced deprecated API calls to keep the project warning-free.
15. Fixed: Toolkit quick bars now use a dedicated layer above the vanilla hotbar, preventing offhand HUD overlap.
16. Fixed: Advanced AE pattern inputs keep their encoded order, text-entry keys no longer trigger terminal shortcuts, empty terminals no longer refresh pinned rows during initialization, resonant conversion icons stay inside their buttons, and toolkit cards work with universal terminals.
17. Fixed: Toolkit quick bars now reserve the vanilla offhand well and adapt their cell width like MEST, preventing overlap when the offhand is occupied.
18. Added: Publishing a GitHub Release can automatically publish the matching NeoForge build to CurseForge and Modrinth.

### 中文

1. 修复：客户端数据包中过大的数量会在分配前被拒绝，伪造的数据包不能再耗尽服务端内存。
2. 修复：样板供应器改用稳定 ID 标识，增删供应器后点击和上传不会再落到别的机器上。
3. 修复：EMI 锤子按钮不再与 EMI Recipe Sharing 的分享按钮重叠（#23）。
4. 修复：在工具包扩展栏中使用带界面的物品不再把玩家踢出服务器（#26）。
5. 修复：联机时滚动工具包扩展栏不再导致玩家掉线（#25）。
6. 修复：工具包扩展栏不再抢占 Shift+滚轮和其他模组已处理的滚轮操作（#24）。
7. 修复：扩展栏与终端共用同一份工具包库存，不会再刷物品或丢物品。
8. 调整：扩展栏参考 MEST 实现，数字键在当前页内选格，点击格子只做选中。
9. 修复：从扩展栏装备盔甲、倒水桶、交换主副手和丢弃物品时会更新正确的格子。
10. 修复：鼠标中键选取方块时优先选中扩展栏中相同的物品，否则切回原版快捷栏。
11. 修复：调小 `toolkitSlotCount` 后，被移除格子里的物品会退还给玩家。
12. 新增：单元测试和 GitHub Actions 构建工作流。
13. 调整：将样板上传和工具包存储代码从终端菜单类中拆出。
14. 清理：删除未使用代码并替换过时 API，清理 IDE 警告。
15. 修复：工具包扩展快捷栏改用原版快捷栏上方的独立图层，避免与副手 HUD 重叠。
16. 修复：高级 AE 样板保留编码顺序;
17. 修复：输入文字时不会触发终端快捷键;
18. 修复：空终端初始化不再刷新置顶行;
19. 修复：谐振转换图标保持在按钮范围内;
20. 修复：通用终端也能识别工具包卡。
21. 修复：工具包扩展快捷栏参考 MEST 预留原版副手槽，并自适应格子宽度，副手有物品时不再重叠。
22. 新增：发布 GitHub Release 后，GitHub Actions 可自动将对应版本的 NeoForge 构建发布到 CurseForge 和 Modrinth。

## v1.3.9

### English

**Added**

1. Added a JEI/EMI hammer button that pulls items into the crafting grid and returns to the terminal; the + button now always encodes the recipe.
2. Added Ctrl+hammer on crafting recipes to arm ae2helpers auto-insert for missing craftable slots.
3. Added Shift+Encode to return the last pattern uploaded through ExtendedAE Plus.
4. Added Shift+Encode return for non-processing patterns uploaded to Neo ECO AE Extension or AE2 Lightning Tech.
5. Added an optional toolkit HUD with left/right hotbars for slots 0-8 and 9-17 for quick tool switching; toolkit capacity is now at least 18 slots and can be disabled in wireless-terminal settings.

**Fixed**

1. Fixed pattern-management UI and slot hover highlights being cropped.
2. Fixed F-key fill-search into the provider search field when EAEP's JEI proxy is missing.
3. Fixed the ingredient list and bookmarks not showing correctly on newer JEI.
4. Fixed some processing patterns not being returnable after a unique-match upload through ExtendedAE Plus.

**Improved**

1. Improved encoding auto-upload to call ExtendedAE Plus public APIs instead of WCWT's own matching logic.
2. Improved encoding upload so it only runs on a unique provider-name match; zero or multiple matches fall back to the editor or cache.
3. Improved pattern encoding to follow AE2's encode flow: write the encoded slot first, then upload. Stonecutting requires a selected recipe, and Advanced AE directional patterns use its public encoder.
4. Improved pattern-management mapping add/reload/delete to call ExtendedAE Plus public mapping APIs; Cancel now opens the mapping manager.
5. Improved pattern-management search and mapping fields to use ExtendedAE Plus's Chinese-capable text field when it is present.
6. Improved world-highlight to call ExtendedAE's public highlight APIs instead of reflection, and resized the pin button.
7. Improved overload-pattern conversion to use the public APIs of AE2 Lightning Tech and Thunderbolt Core.
8. Improved resonating-pattern conversion to call Crystal Science's public encode API instead of reflection.
9. Improved JEI ingredient conversion to use AE2 JEI Integration's public converter API, with converters cached by ingredient type.
10. Improved optional Curios, Applied Mekanistics, MEGA Cells, AE2WTLib magnet-range, JECH, and Advanced AE input/output direction editor calls to use public APIs instead of reflection.
11. Improved Inventory Profiles Next support by removing the reflection/hints writer and using IPN's public screen annotations so sort buttons sit at the player-inventory top-right.
12. Improved the wireless-terminal settings screen to size itself to its options instead of using a fixed background.
13. Improved optional upgrade-card recipes to require their companion mods; JEI/EMI hide those cards and their recipes when the mods are missing.

**Removed**

1. Removed the option to open the ExtendedAE Plus provider selector for duplicate names.
2. Removed the unused crafting-grid lock button, hotkey, config, and related transfer-border mixin.

**Changed**

1. Changed the ExtendedAE Plus requirement to 1.6.0 or newer.

### 中文

**新增**

1. 新增 JEI/EMI 锤子按钮：从网络拉取物品到合成格并返回终端；原 + 按钮固定编码配方。
2. 新增 Ctrl+锤子：拉取工作台配方时接入 ae2helpers 模组，对缺料可合成格自动填入。
3. 新增 Shift+编写撤回：安装 ExtendedAE Plus 时可撤回上次上传的样板。
4. 新增对 Neo ECO AE Extension 和 AE2 Lightning Tech 非处理样板的 Shift+编写撤回。
5. 新增工具包左右 HUD 扩展快捷栏（0-8 / 9-17 格），用于快速切换工具，工具包容量下限调整为 18 格，可在无线终端设置中关闭。

**修复**

1. 修复样板管理区部分 UI 和槽位悬停高亮被裁切问题。
2. 修复 F 键填充搜索到供应器搜索框在 EAEP JEI 代理缺失时无法工作的问题。
3. 修复新版 JEI 原料列表与书签无法正常显示的问题。
4. 修复 ExtendedAE Plus 唯一匹配上传时部分处理样板无法撤回的问题。

**优化**

1. 优化编码自动上传，改为调用 ExtendedAE Plus 公开 API，不再使用 WCWT 自研匹配上传。
2. 优化编码上传条件：仅在供应器名称唯一匹配时上传；0 个或多名则回退到编辑槽或缓存区。
3. 优化样板编码流程，对齐 AE2 原版：先写入编码槽再上传；切石机必须选手动配方；Advanced AE 方向样板改用其公开编码器。
4. 优化样板管理区映射：增加/重载/删除改为调用 ExtendedAE Plus 公开 API，取消按钮改为打开映射管理界面。
5. 优化样板管理区输入框：安装 ExtendedAE Plus 时，搜索框和映射框改用其可输入中文的输入框。
6. 优化世界高亮，改为直接调用 ExtendedAE 公开 API，调整定位针按钮大小。
7. 优化过载样板转换，改用 AE2 Lightning Tech 和 Thunderbolt Core 的公开 API。
8. 优化谐振样板转换，改为调用水晶科技公开 encode API，不再反射。
9. 优化 JEI 原料转换，改为调用 AE2 JEI Integration 公开 converter API，并按原料类型缓存。
10. 优化可选兼容：Curios、应用通用机械、MEGA 元件、AE2WTLib 磁力范围、JECH 与 Advanced AE 输入输出方向编辑界面改为调用公开 API，不再反射。
11. 优化 Inventory Profiles Next 兼容：删除反射/hints 写入，改用 IPN 公开屏幕注解，整理按钮放到玩家物品栏右上角。
12. 优化无线终端设置界面，改为按选项内容自动调整高度，不再使用固定背景。
13. 优化可选升级卡配方：增加对应模组条件，缺模组时 JEI/EMI 不再显示这些卡及其配方。

**移除**

1. 移除同名供应器上传时打开 ExtendedAE Plus 选择界面的配置。
2. 移除已无用的合成网格锁定按钮、快捷键、配置及相关转移边框 mixin。

**调整**

1. 调整 ExtendedAE Plus 兼容要求为 1.6.0 及以上。

## v1.3.8

### English

1. Fixed automatic upload treating manually typed Provider Search text as an upload target.
2. Added automatic crafting-pattern upload support for Lightning Tech's Tianshu Supercomputing Array.
3. Assembler-matrix duplicate detection now uses PatternContainer APIs, and matrix upload calls ExtendedAE Plus's public upload method instead of reflection.
4. Added a red border around JEI/EMI recipe-transfer buttons when the crafting grid is locked. This can be disabled in client config.
5. Fixed pattern-provider list names showing in English on dedicated servers.
6. Shift+left-clicking an EMI bookmarked or recipe-context stack now fills the full recipe into the terminal.
7. Fixed EMI crafting transfers not following the recipe's on-screen ingredient order.
8. Fixed duplicate tooltips on the EMI fill button when the crafting grid is locked.

### 中文

1. 修复自动上传把供应器搜索框里手动输入的文本当作上传目标的问题。
2. 新增合成样板自动上传兼容 AE2 Lightning Tech 的天枢超算阵列。
3. 装配矩阵查重改为 PatternContainer API，写入改为直接调用 ExtendedAE Plus 公开上传方法，不再使用反射。
4. 新增合成网格锁定时，JEI/EMI 在转移物品按钮边框额外绘制红色边框。可在客户端配置中关闭。
5. 修复样板供应器列表名称在专用服务器环境下显示英文名称的问题。
6. 新增 Shift+左键 点击带配方上下文的 EMI 书签/物品会把整份配方填入终端。
7. 修复 EMI 合成转移物品顺序与配方顺序不符的问题。
8. 修复 EMI 锁定网格时填充按钮出现重复tooltip的问题。

## v1.3.7

### English

1. Fixed WCWT not restoring the AE2 terminal search text when AE2's "Remember Last Search" option was enabled.
2. Added client-configurable compact display for empty pattern-provider slots in the pattern management area.
3. Added an option to open the ExtendedAE Plus provider selection screen when uploading to multiple providers with the same name.
4. Added JEI support for encoding multiblock structure information pages without real recipe outputs as processing patterns.
5. Added a top-right hidden-slot count and tooltip to compressed empty-slot summary cells.
6. Added the missing Simplified Chinese translation for the pattern-management F-key search sync option.
7. Simplified the wireless terminal's "Other Settings" section by removing four less frequently used checkboxes.
8. Reworked the WCWT crafting recipe to inherit data from all four input wireless terminals; incompatible or excess upgrade cards are returned to the player's inventory, or dropped at the player's position when the inventory is full.

### 中文

1. 修复 AE2 开启“记住上次搜索”后，重新打开 WCWT 终端搜索框仍被清空的问题。
2. 新增客户端配置，可将样板管理区中每个供应器的空样板槽压缩为汇总槽显示。
3. 新增配置选项，上传样板时遇到多个同名供应器可打开 ExtendedAE Plus 供应器选择界面。
4. 新增 JEI 通用多方块结构样板编码，能够识别没有真实配方产物的多方块结构信息页，并编码为处理样板。
5. 为压缩显示的空槽汇总格添加右上角未显示槽位数量和悬浮提示。
6. 补充样板管理 F 键搜索同步配置的简体中文翻译。
7. 精简无线终端“其他设置”分组，移除四个较少使用的复选框。
8. 重做 WCWT 合成配方，合成时继承四个输入无线终端中的数据；不兼容或超出容量的升级卡会退回玩家物品栏，物品栏已满时掉落在玩家位置。

## v1.3.6

### English

1. Fixed WCWT causing some modpacks to crash or remain stuck on the startup screen due to duplicate registration of the main, magnet, and trash menu types.

### 中文

1. 修复 WCWT 主菜单、磁力菜单和垃圾桶菜单类型重复注册，导致部分整合包启动崩溃或卡在启动界面的问题。

## v1.3.5

### English

1. Integrated WCWT with AE2WTLib's Wireless Universal Terminal, including its official terminal selector and hotkey.
2. Removed WCWT's legacy embedded-terminal merge, split, switching, recipes, and custom selector systems.
3. The Network Tool Slot Pack Card now provides a persistent 3×3 upgrade inventory without requiring a physical Network Tool.
4. Fixed the F-key search linkage and added an option to synchronize it with the pattern management search field.

### 中文

1. 将 WCWT 接入 AE2WTLib 无线通用终端，并使用其官方终端选择器与快捷键。
2. 移除 WCWT 旧有的内嵌终端合并、拆分、切换、配方及自定义选择器系统。
3. 网络工具卡槽包卡现在无需实体网络工具即可提供可持久化的 3×3 升级槽。
4. 修复 F 键搜索联动，并新增是否同步填充样板管理搜索框的配置。

## v1.3.4

### English

1. Bundled the "WCWT Dark AE-UI Textures" resource pack (by fish_dan_) as a built-in optional resource pack; enable it from the Resource Packs menu.
2. GUI text colors are now defined in a screen-style palette JSON, so resource packs can restyle text colors; the dark pack overrides them with light text.
3. Completed the Traditional Chinese (zh_tw) translation with previously missing entries.
4. Added a server config `maxSyncedSlotsPerProvider` (default 1024) limiting non-empty pattern slots synced per provider in the pattern management area; slots beyond the limit are hidden with a log warning instead of disconnecting the client.
5. Fixed the "Other Settings" header in the wireless terminal settings screen not being localized (issue #11).
6. Fixed capitalization of WCWT checkbox labels in the wireless terminal settings screen for English.
7. Updated the resonating lightning pattern coding panel background texture and nudged the resonating pattern conversion slots 1px right to align with it.

### 中文

1. 内置「WCWT 暗色AE-UI扩展材质」资源包（作者：fish_dan_），可在资源包菜单中启用。
2. 界面文字颜色改由屏幕样式调色板 JSON 定义，资源包可自定义文字颜色；暗色材质包已覆盖为浅色文字。
3. 补齐繁体中文（zh_tw）缺失的翻译条目。
4. 新增服务端配置 `maxSyncedSlotsPerProvider`（默认 1024），限制样板管理区单个供应器同步的非空样板槽位数量；超限槽位隐藏并记录日志警告，不再导致客户端断连。
5. 修复无线终端设置界面"其他设置"分组标题未本地化的问题（issue #11）。
6. 修正无线终端设置界面中 WCWT 复选框英文标签的大小写。
7. 更新谐振过载编码面板背景贴图，并将谐振样板转换区槽位整体右移 1px 以对齐。

## v1.3.3-hotfix

### English

1. Fixed remote provider menus causing startup crashes or container synchronization errors in some modpacks.
2. Fixed protocol disconnects when remotely opening machine menus that require custom initialization data.

### 中文

1. 修复远程供应器菜单在部分整合包中导致启动崩溃或容器同步异常的问题。
2. 修复远程打开需要自定义初始化数据的机器界面时导致协议失联的问题。

## v1.3.3

### English

1. Fixed severe lag caused by JEI/EMI checking very large recipe inputs one item at a time while the crafting grid is locked.
2. Fixed recipe transfer counting materials in the player inventory as satisfied without actually moving them into the manual crafting grid.
3. Improved manual crafting responsiveness with item substitution enabled, especially for ingredients with durability.
4. Fixed JEI being unable to drag special ingredient types into the component editor in the advanced encoding interface.
5. Prevented quick-move and inventory-sorting mods from automatically moving armor, cosmetic armor, Curios, and offhand items; these equipment slots now only allow manual insertion and removal.
6. Fixed AE pick-block extraction leaving the previously held item selected when the extracted block was placed into another hotbar slot.
7. Fixed mouse-wheel transfers entering the hidden crafting grid while the manual workspace was in smithing-table or anvil mode.
8. Reimplemented opening a pattern provider's target container inside WCWT, removing the dependency on ExtendedAE Plus for this feature.
9. Fixed terminal hotkeys triggering while typing an item name in the manual anvil workspace.
10. Fixed Shift-moving encoded patterns from the player inventory targeting the last provider used by the cached-pattern save action after that provider was no longer visible.
11. Added a default-enabled client option controlling whether encoding fills the resolved mapping into Provider Search while pattern upload is disabled.
12. Added bilingual Chinese and English GuideME documentation for the terminal.
13. Reduced English text throughout the terminal interface.
14. Prevented the currently open WCWT terminal from being removed through its Curios slot without affecting other terminals or accessories.

### 中文

1. 修复锁定合成网格后，JEI/EMI 对超大输入数量配方逐个检查材料导致严重卡顿的问题。
2. 修复配方拉取将玩家物品栏材料计为已满足、却未实际移动到手动合成网格的问题。
3. 优化开启物品替换后的手动合成延迟，尤其是会改变耐久度的材料。
4. 修复 JEI 无法将特殊类型材料拖入高级编码界面元件编辑区的问题。
5. 禁止快速移动和整理模组自动移动盔甲、装饰盔甲、饰品及副手物品；这些装备槽现在只能手动放入和拿取。
6. 修复从 AE 网络中键选取方块到其它快捷栏槽后客户端仍显示原手持物品的问题。
7. 修复手动工作区处于锻造台或铁砧模式时鼠标滚轮转移仍将物品放入隐藏工作台合成格的问题。
8. 在 WCWT 内部重新实现打开样板供应器目标容器的功能，该功能不再依赖 ExtendedAE Plus。
9. 修复在手动合成区的铁砧名称输入框内打字时仍会触发终端快捷键的问题。
10. 修复从玩家物品栏 Shift 移动已编码样板时，在上次点击缓存区依次保存按钮的供应器已不再可见后，仍错误转移到该供应器的问题。
11. 新增默认开启的客户端配置，用于控制未开启上传功能时，编码样板是否仍将解析后的映射填入供应器搜索框。
12. 为终端添加中英文 GuideME 指南。
13. 将终端界面内的英文文字统一缩小。
14. 禁止从 Curios 饰品槽中取下当前已打开的 WCWT 终端，同时不影响其它终端和饰品。

## v1.3.2-hotfix

### English

1. Fixed manual crafting area item substitution and fluid substitution buttons being incorrectly tied to the pattern encoding mode; they are now independently controlled by the manual workspace mode.
2. Fixed recipe pull to the manual crafting area and pattern encoding area ignoring NBT variants.

### 中文

1. 修复手动合成区物品替换和流体替换按钮错误地与样板编码模式绑定；现在这两个按钮仅由手动工作区模式独立控制。
2. 修复配方拉取至手动合成区和样板编码区忽略NBT变体的bug。

## v1.3.2

### English

1. Changed the toolkit memory-slot button position and state styling;
2. Fixed JEI/EMI recipe pull and preview matching not correctly distinguishing item data components/NBT, preventing same-item-ID variants such as Productive Bees bee spawn eggs from being treated as the same item;
3. Limited Shift one-batch recipe pulls to non-crafting recipes only;
4. Fixed the Curios card recipe not being visible in JEI/EMI;
5. Extension upgrade cards that require extra mod support now only appear after their supporting mods are loaded;
6. Fixed pattern management mappings being saved to the server config path on dedicated servers, and changed them to save to the client config path;
7. Added OP-only `/wcwt config` commands for reading and changing the WCWT server options `toolkitSlotCount` and `patternProviderActiveRefresh`;
8. Added item substitution and fluid substitution features to the manual crafting area's crafting-table mode:

- Repeated crafts can switch to another valid JEI/EMI recipe candidate when the current ingredient runs out;
- Fluid substitution can refill returned containers from ME network fluids, such as refilling an empty bucket from stored water.

9. Fixed Shift/sorting-mod quick-move unloading view cells from the view cell panel;
10. Added MEGA Cells bulk compression cutoff support to the advanced coding extension UI: when conditions are met, the cutoff button appears to the right of the cell editor copy-mode button;
11. Fixed wireless magnet, restock, pickup-to-ME, stow-held-item, and pick-block features not recognizing WCWT networks connected only through a quantum bridge.

### 中文

1. 更改将工具包记忆槽位按钮的位置与状态样式；
2. 修复 JEI/EMI 配方拉取与预览匹配未正确区分物品数据组件/NBT 的问题，避免 Productive Bees 蜜蜂刷怪蛋等同 ID 不同数据的物品变体被当成同一种物品；
3. 将按住 Shift 拉取一组配方用量限制为仅非合成配方生效；
4. 修复饰品栏卡配方在 JEI/EMI 中不可见的问题；
5. 需要额外模组支持的扩展升级卡现在只会在对应模组加载后显示；
6. 修复专用服务器下，样板管理区映射保存到服务端配置路径的bug，更正为保存至客户端配置路径；
7. 新增仅 OP 可用的 `/wcwt config` 指令，用于读取和修改 WCWT 服务端选项 `toolkitSlotCount` 与 `patternProviderActiveRefresh`；
8. 在手动合成区工作台模式下，新增物品替换与流体替换功能：

- 连续合成时当前材料用完后可切换到 JEI/EMI 配方中的其它有效物品候选；
- 流体替换可用 ME 网络流体重新填充返还容器，例如用网络里的水把空桶接回水桶。

9. 修复 Shift/整理模组快速移动时从显示元件面板卸下显示元件的bug；
10. 在高级编码扩展 UI 的元件编辑区加入 MEGA Cells 大宗压缩截断支持：满足条件时会在元件编辑区复制模式按钮右侧显示截断按钮；
11. 修复磁力、补货、拾取到 ME、收纳手持物品与鼠标中键取物等无线功能无法识别仅通过量子桥连接的 WCWT 网络的问题。

## v1.3.1

### English

1. Fixed JEI recipe transfer into the pattern encoding area replacing item variants with the same item ID but different data components/NBT, such as Productive Bees bee spawn eggs.
2. Fixed the comprehensive terminal offhand slot only accepting one item when placing a stackable item stack.
3. Restored the shapeless recipe for crafting the ME Comprehensive Work Terminal and moved the non-universal terminal upgrade recipe to a separate recipe ID.
4. Added toolkit memory slots for general toolkit slots: remembered empty toolkit slots are preferred when shift-moving matching tools into the toolkit, while the first 11 dedicated toolkit slots stay out of memory-slot mode.
5. Merged the two WCWT advancements into the same advancement tab and reused AE2's vanilla advancement background.

### 中文

1. 修复从JEI将配方拉取到样板编码区时，带数据组件/NBT的同ID物品变体可能被替换成其它变体的问题，例如Productive Bees不同蜂种刷怪蛋；
2. 修复在综合终端页面将可堆叠的一组物品放入副手栏时只会放入1个的问题；
3. 恢复ME综合工作终端的无序合成配方，并将无线综合非通用终端升级配方拆分为独立配方ID；
4. 新增工具包通用槽位记忆功能：Shift 左键将工具移入工具包时会优先进入已记忆且匹配的空槽位，并保持前11个工具包专用槽不参与记忆槽位模式；
5. 将 WCWT 的两个成就合并到同一标签下，并复用 AE2 原版成就背景图。

## v1.3.0

### English

#### New Features

1. Added an independent hotkey for opening the ME Comprehensive Work Terminal. The original AE wireless terminal open hotkey is no longer used for this terminal.
2. Added pattern search highlighting in the pattern management area.
3. Added Polymorph compatibility for the manual crafting area and pattern encoding area. Conflicting recipes can now be selected and encoded without installing Polymorphic Energistics.
4. Restored visibility of vanilla AE view cell slots and added a button to show or hide the view cell panel.
5. Added a default Curios slot for the ME Comprehensive Work Terminal. Other Curios slots can no longer accept this terminal.
6. Added an optional client config feature to prefer items favorited in the main storage area when encoding or pulling recipes with multiple candidate ingredients. Disabled by default.
7. Added the advancement "我嘞个雷霆大终端！" for obtaining the terminal for the first time.
8. Added six extension UI cards: Advanced Coding Card, Cosmetic Armor Card, Curios Card, Network Tool Slot Pack Card, Toolkit Card, and Resonating Overload Encoder Card. Extension UI buttons now only appear when the corresponding card is installed in the upgrade slots.
9. Added the Wireless Comprehensive Non-Universal Terminal:
   - Crafted by combining the ME Comprehensive Work Terminal with other wireless terminals.
   - Similar to the wireless universal terminal, but each terminal remains independent and only shares part of the switching logic.
   - Left-click the bottom-left terminal switch button to switch to the next terminal, right-click to switch to the previous terminal, and middle-click to return to the comprehensive work terminal.
   - Unlocks the advancement "什么？雷霆大终端已经满足不了你了嘛！" the first time it is crafted.
   - Hold the Wireless Comprehensive Non-Universal Terminal and Ctrl+Shift+right-click air to split out the merged terminals.

#### Fixes

1. Fixed server-side pattern provider mapping name changes not taking effect.
2. Fixed processing recipe encoding with multiple candidates not using existing network patterns.
3. Fixed EMI-only pattern encoding rendering errors caused by missing JEI classes.
4. Fixed identical pattern providers in the same pattern management provider list group not being grouped under a shared title.
5. Fixed space/shift item extraction from the network filling the offhand slot.
6. Fixed the advanced coding extension UI cell workbench upgrade scrollbar sliding outside the scroll track after inserting a storage cell.
7. Fixed the visible type configuration screen not being centered the first time it opened.
8. Fixed tool durability bars or energy bars rendering incompletely for the first 11 fixed toolkit slots when the toolkit was embedded in the pattern management area.
9. Fixed EMI pattern encoding outputs for fluids or chemicals always being encoded as 0.001B.
10. Fixed shift-left-clicking items into the terminal while out of power, unlinked, or disconnected inserting items into smithing/anvil workspace empty slots.
11. Fixed locked crafting grid processing recipe pulls not merging identical ingredients and leaving extra gaps.
12. Fixed encoded patterns not showing the encoding player information when ExtendedAE-Plus is installed.
13. Fixed shift-taking results from manual smithing mode not consuming ingredients.
14. Fixed shift-removing armor from armor slots sending it directly to the ME network, and fixed shift-inserting armor preferring armor slots incorrectly.
15. Fixed the bottom border of highlighted adjacent pattern provider list slots rendering incompletely.
16. Fixed the favorited item icon being offset by 1px.
17. Fixed inaccurate focusing after uploading patterns.
18. Fixed the quantum bridge card tooltip not showing compatibility with the comprehensive work terminal.

#### Improvements

1. Improved click interaction feel for slots in the pattern management provider list.
2. Added local runtime dependencies for Draconic Evolution and Productive Bees compatibility testing.

### 中文

#### 新增

1. 新增独立的开启ME综合工作终端快捷键，原打开无线终端快捷键不可用；
2. 新增样板管理区样板搜索高亮；
3. 手动合成区和样板编码区兼容“多态合成(Polymorph)”模组，无需安装Polymorphic Energistics模组也可编码冲突配方样板；
4. 修复原版AE显示元件槽位不可见的问题，新增显示/隐藏显示元件面板按钮；
5. 新增ME综合工作终端饰品栏默认槽位，其它饰品栏不可再放入本终端；
6. 新增多候选配方编码/拉取物品时优先使用主仓库区收藏物品功能，可在客户端配置中开关，默认关；
7. 新增首次获得终端时解锁成就“我嘞个雷霆大终端！”；
8. 新增6种扩展UI卡：高级编码卡、装饰盔甲卡、饰品栏卡、网络工具包卡槽包卡、工具包卡、谐振过载编码器卡，扩展UI按钮必须在升级槽内安装有对应卡时才会显示；
9. 新增无线综合非通用终端：
   - 使用ME综合工作终端与其它无线终端可合成；
   - 与无线通用终端功能类似，但不同终端互相独立，仅供用部分逻辑；
   - 在左下角切换终端按钮左键可切换下一终端，右键切换上一终端、中键跳转到综合工作终端；
   - 首次合成时可解锁成就“什么？雷霆大终端已经满足不了你了嘛！”；
   - 手持无线综合非通用终端ctrl+shift+右键空气可将已合并终端拆分；

#### 修复

1. 修复服务器修改样板映射名称后不生效的bug；
2. 修复处理配方多候选配方编码时不使用网络里已有样板的bug；
3. 修复EMI-only 环境下，由于 JEI 类缺失编码样板时提示渲染错误的bug；
4. 修复样板管理区供应器列表组内多个相同供应器标题不分组显示标题；
5. 修复空格/shift从网络取物品把副手填满的问题；
6. 修复高级编码扩展UI界面元件工作台放入存储元件后的升级槽滑块滑动时超出滑动条的bug；
7. 修复首次打开配置可见类型界面时界面位置未处于正中心的bug；
8. 修复工具包嵌入样板管理区时，放入前11个固定槽位的工具耐久条或者电量条显示不完整的bug；
9. 修复使用EMI编码样板且配方产物为流体或者化学品时，编码样板时数量恒为0.001B；
10. 修复终端在电源不足/未链接/断开链接时按shift+左键物品会进入锻造台区和铁砧区的物品空格栏的bug；
11. 修复合成网格锁定时，拉取处理配方物品的相同材料不自动合并到一起且存在多余空格的bug；
12. 修复在安装有ExtendedAE-Plus 模组时编码样板不显示样板编码玩家信息的bug；
13. 修复手动合成区锻造台模式按住shift取出物品时不消耗原材料的bug；
14. 修复按住shift从盔甲槽取下盔甲直接放入ME网络、shift放入盔甲优先放入盔甲槽的bug；
15. 修复样板管理区供应器列表上下相邻槽位间高亮框底部边框显示不完整的问题；
16. 修复收藏物品图标偏移1px的问题；
17. 修复上传样板时无法精准聚焦到上传样板位置的问题；
18. 修复量子桥卡tooltip不显示可用于综合工作终端的问题；

#### 优化

1. 优化样板管理区供应器列表槽位点击交互体验。
2. 新增用于Draconic Evolution和Productive Bees兼容性测试的本地运行时依赖。

## v1.2.1

### English

#### New Features

1. Added a hotkey to quickly toggle crafting grid lock while the terminal is open or when JEI/EMI is opened from the terminal.
2. Added an option to embed the toolkit into the pattern management area, configurable in the Wireless Terminal Settings screen.
3. Added a favorite items priority display feature to the left terminal button area. When enabled, favorited items are pinned to the top. Press `A` on an item in the terminal storage area to favorite it, and the key can be changed in key bindings.

#### Fixes

1. Fixed a bug where pulling processing recipe ingredients did not automatically return existing crafting grid items into the ME network first.
2. Fixed a bug where consuming a blank pattern could lead to a gray-screen ME view after reopening the terminal.
3. Fixed unreasonable priority behavior during recipe pulling.
4. Adjusted several texture layering issues.
5. Fixed the crafting-pin background not rendering completely.
6. Fixed terminal open/close hotkeys still triggering while typing in the two pattern management input fields.
7. Fixed a bug where some recipes could not be encoded into patterns.
8. Fixed a middle-click quantity adjustment conflict caused by sorting mod button injection in the pattern encoding area.
9. Fixed incorrect slot order when EMI pulled crafting recipe ingredients.
10. Fixed Ctrl + left click not auto-crafting missing ingredients under EMI.
11. Fixed the "store main hand item into the ME network" feature not working.
12. Fixed missing auto-restock behavior in manual anvil mode within the manual crafting area.
13. Fixed abnormal experience cost behavior, missing text prompt, and mismatched text color in manual anvil mode.
14. Fixed a bug where, with certain sorting mods installed, shift-moving items from the ME network could remove the upgrade card from the first upgrade slot.

#### Improvements

1. Improved auto-restock behavior in smithing and anvil modes to better align with vanilla AE restocking logic.

### 中文

#### 新增

1. 新增快捷键快速切换合成网格锁定状态功能，可在打开终端时或从终端打开 JEI/EMI 时使用；
2. 新增工具包可嵌入到样板管理区功能，可在“无线终端设置”里进行开关；
3. 在终端左侧按钮区新增“收藏物品优先显示功能”，开启后可置顶显示已收藏物品，对着仓库区物品按 `A` 键可收藏，可在按键绑定中更改；

#### 修复

1. 修复拉取处理配方物品时不自动将合成网格已有物品放入 ME 网络的 bug；
2. 修复消耗空白样板再次打开终端后，ME 网络出现灰屏的 bug；
3. 修复拉取配方时优先级不合理的问题；
4. 调整部分贴图显示层级不合理问题；
5. 修复合成置顶底图显示不完全的问题；
6. 修复样板管理区两个输入框输入时终端开启/关闭快捷键仍生效的 bug；
7. 修复部分配方无法编码样板的 bug；
8. 修复样板编码区鼠标中键调整数量时整理模组按钮注入的 bug；
9. 修复 EMI 拉取合成配方时顺序错乱的 bug；
10. 修复 EMI 环境下 `Ctrl + 左键` 无法自动合成缺失物品的 bug；
11. 修复“把主手物品放入 ME 网络”功能不生效的 bug；
12. 修复手动合成区铁砧模式下无法自动补料的 bug；
13. 修复手动合成区铁砧模式下经验消耗不正常、文字提示缺失、文本颜色不匹配的 bug；
14. 修复在安装某类整理模组时，`Shift` 快速移动网络里的物品会将升级槽中第一个槽位的升级卡卸下的 bug；

#### 优化

1. 优化锻造台模式和铁砧模式下的自动补料体验，与原版 AE 补料逻辑对齐。

## v1.2.0

### English

#### New Features

1. Added smithing table and anvil mode switching to the manual crafting workspace.
2. Added a pattern multiplier for processing pattern encoding, with a client config option to disable it.
3. Added a wireless terminal settings screen for toggling selected client-side features directly in-game.
4. Added an option to prioritize bookmarked ingredients during recipe pulling, configurable via client config.

#### Improvements

1. Improved the English localization to better fit the UI layout.
2. Added Traditional Chinese, Japanese, and Russian localization files (machine translated).
3. Added pinyin search compatibility for the pattern management provider search box.

#### Fixes

1. Fixed latency when placing a network tool into the toolkit.
2. Fixed latency when opening JEI multi-candidate and tag views from the terminal with this mod installed.
3. Fixed the inability to use middle-click quantity setting directly in the processing pattern encoding area.
4. Fixed shift-quick-move inserting items into toolkit and cosmetic armor slots even when those UIs were not open.
5. Fixed missing low-power warning popups when the terminal ran out of charge.
6. Fixed terminal hotkeys still triggering while the two pattern management text fields were focused.
7. Fixed clearing the pattern encoding area not restoring the blank pattern item.
8. Fixed JEI/EMI recipe pull previews incorrectly treating already stored network items as blue highlighted existing pattern items.
9. Fixed EMI crafting recipe pulls not following the actual visible input slot order of the current UI.
10. Fixed JEI and EMI shift-pull of one full set closing the terminal immediately and failing the transfer.

### 中文

#### 新功能

1. “手动合成区”新增切换锻造台和铁砧模式；
2. 新增样板倍增器，可对样板编码区处理样板进行倍增，可在客户端配置文件中关闭；
3. 新增“无线终端设置”界面，可直接开关部分客户端设置功能；
4. 增加拉取配方时优先使用书签栏物品的功能，可在配置文件中开关；

#### 优化

1. 优化英语语言文件，使其更贴合界面布局；
2. 新增繁体中文、日语和俄语文件（均为机翻）；
3. 样板管理区供应器搜索框兼容拼音搜索；

#### 修复

1. 修复将网络工具放入工具包时延迟卡顿问题；
2. 修复安装该模组时从终端打开 JEI 多候选/标签界面时延迟卡顿问题；
3. 修复样板编码区处理样板无法直接使用鼠标中键设置物品数量的 bug；
4. 修复 `Shift` 快速移动时，即使未打开对应界面，终端仍把物品塞进工具包槽和装饰盔甲槽的 bug；
5. 修复终端在电量不足时不自动弹出电源不足提示的 bug；
6. 修复样板管理两个输入框聚焦时终端快捷键仍生效的 bug；
7. 修复样板编码区点击清除后未还原成空白样板的 bug；
8. 修复 JEI/EMI 拉取配方样板时将网络已存在物品作为已有样板蓝色高亮的问题；
9. 修复 EMI 拉取合成配方物品时未按照当前界面里实际显示出的输入槽顺序来取的 bug；
10. 修复 JEI 和 EMI 按住 `Shift` 拉取一组物品时直接关闭终端界面且拉取失败的 bug；

## v1.1.1

### English

1. Fixed a bug where the resonating pattern cache still showed the sort button after closing the UI when `Inventory Tweaks - ReFoxed` was installed.
2. Fixed a bug where the resonating/overload encoder button was not hidden and textures were missing when `AE2 Lightning Tech` and `AE2 Crystal Science` were not installed.
3. Improved some stutter and latency issues a bit (hopefully helpful).
4. Toolkit now supports cross-terminal usage and data persistence for the same player.
5. Fixed a bug where shift-clicking curios would still send them directly into Curios even when the terminal Curios UI was not open. When the terminal Curios UI is open, shift-clicking a curio now prioritizes the player inventory first, and falls back to the terminal if full.
6. Fixed a bug where the toolkit hotkey could not open the toolkit when the terminal was equipped in Curios.
7. Fixed a bug where the pattern management provider display mode, show/hide slots toggle, and search mode toggle were reset after reopening the terminal.
8. Fixed a bug where the pattern upload enable button style did not match its text/state.
9. Added a client config option to choose whether failed pattern uploads return to the pattern editor slot or the pattern cache slot. Default is the pattern cache slot.
10. Moved the pattern management shift quick move option to client config.

### 中文

1. 修复安装 `Inventory Tweaks - ReFoxed` 模组时谐振样板缓存区在关闭界面后仍出现整理图标的 bug；
2. 修复未安装 `AE2 Lightning Tech`、`AE2 Crystal Science` 模组时过载谐振编码器按钮不隐藏，材质贴图缺失的 bug；
3. 优化了些许卡顿与延迟（可能有用？）；
4. 工具包支持同玩家跨终端使用与数据保存；
5. 修复未打开终端饰品栏时 `shift` 点击仍会直接放入饰品栏中的 bug，打开终端饰品栏界面 `shift` 点击饰品时优先放入玩家物品栏，已满则放入终端；
6. 修复当终端放入饰品栏时无法使用快捷键打开工具包的 bug；
7. 修复样板管理区的切换供应器显示模式、显示/隐藏槽位、切换搜索模式按钮重新打开终端后重置状态的 bug；
8. 修复启用上传样板功能按钮样式与文本不匹配的 bug；
9. 增加客户端可配置上传样板失败后回退到样板编辑槽或样板缓存区，默认回退到样板缓存区；
10. 将样板管理 `shift` 快速移动配置更改为客户端配置。
