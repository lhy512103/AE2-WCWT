# Changelog

## v26.1.2-0.0.2

### English

1. Fixed: Neo ECO AE infinite cell quantities display consistently, and quantity-only updates reduce inventory reordering.
2. Fixed: Exclude Neo ECO AE processing interfaces from crafting pattern upload targets.
3. Added: An opt-in setting fills Provider Search when a processing recipe is transferred.
4. Added: The Drive Card opens the network drive sidebar and a storage cell workbench drawer.
5. Added: The terminal starts in a compact layout and can be expanded to show batch processing and the pattern cache.
6. Added: The manual workspace supports stonecutting and has tabs for switching between its four modes.
7. Added: The terminal includes an interactive guide and a practice room that restores the player's inventory and position on exit.
8. Optimized: The pattern management panel caches layouts and search data, skips redundant provider snapshots, and applies updates after returning from a subscreen.
9. Changed: The terminal reports automatic upload results and warns when multiple crafting systems make the target ambiguous.
10. Fixed: Automatic upload can match a pattern provider when the client and dedicated server use different languages.
11. Fixed: The Wireless Universal Terminal can open the work terminal in the collapsed layout and still switch between terminals.
12. Fixed: Manual stonecutting recipe backgrounds stay within their slots.
13. Fixed: Players can take and place patterns in the pattern management panel again.

### 中文

1. 修复：稳定显示生态无限库存数量，优化：减少库存列表重排。
2. 修复：排除生态处理接口的合成样板上传误判。
3. 新增：拉取处理配方时可选自动填入供应器搜索词。
4. 新增：驱动器卡可打开网络驱动器侧栏和存储元件工作台抽屉。
5. 新增：终端默认折叠，可展开批处理区和样板缓存区。
6. 新增：手动工作区支持切石，并通过标签切换四种模式。
7. 新增：交互式指南和独立教学房间，退出练习时恢复背包和位置。
8. 优化：缓存样板管理布局和搜索数据，减少供应器列表重复同步，返回终端后应用子界面期间收到的更新。
9. 优化：提示自动上传结果，并在多个合成系统导致目标不明确时给出提示。
10. 修复：客户端与专用服务器语言不同时也能匹配供应器并自动上传。
11. 修复：无线通用终端打开折叠的综合工作终端时断开连接。
12. 修复：手动切石时配方槽贴图错位。
13. 修复：恢复样板管理区的样板取放。

## v26.1.2-0.0.1

### English

1. Changed: Migrated the mod to Minecraft 26.1.2 and NeoForge 26.1.2.129 on Java 25 and Gradle 9.2.1, updating GUI rendering, mixins, recipes, item model definitions, tests, and 26.1.2 dependencies (AE2, AE2WTLib, JEI, Curios, and optional integrations), while removing EMI support and safely stubbing optional mods without 26.1.2 releases.
2. Fixed: Clientbound pattern provider packets hand off to a client-only handler class instead of using `@OnlyIn`, so NeoForge 26.1.2 no longer reports a loading issue for the mod.
3. Changed: README, the publish workflow and AGENTS.md now describe Minecraft 26.1.2, NeoForge 26.1.2 and version 26.1.2-0.0.1.
4. Changed: Added .gitattributes so text files use LF line endings and Windows batch scripts use CRLF.
5. Fixed: GUI texture rendering now uses the correct blit overload with RenderPipelines.GUI_TEXTURED, restoring pattern encoding area backgrounds, manual workspace backgrounds, pattern management backgrounds, and panel textures that were missing due to the Minecraft 26.1.2 GuiGraphicsExtractor API change.
6. Fixed: WTLib magnet and trash button icons now load from the correct ae2wtlib_api namespace path (ae2wtlib_api:textures/guis/icons.png), fixing missing icons on the top bar.
7. Fixed: Pattern management search-mode and highlight buttons no longer depend on ExtendedAE's texture; replaced with our own wcwt_pattern_icons.png. Added missing lang keys (search_mode.output/input/input_output, highlight.tooltip, show_slots, hide_slots, curios.toggle) to all five lang files so tooltips now show translated text instead of raw keys.
8. Fixed: Advanced coding card recipes load only when their optional ingredients are registered.
9. Fixed: JEI waits for the terminal screen to initialize before it reads the screen dimensions.
10. Added: Brought in IUCE's development dependencies with updated coordinates and separate profiles for optional integrations.
11. Fixed: The key bindings screen shows the mod name for the terminal shortcuts.
12. Fixed: Installed expansion panels can be opened from their buttons.
13. Fixed: Pattern management slots show pattern icons and hidden-slot counts again and use the standard container slot highlight.
14. Fixed: The provider search uses the current query when switching between inputs, outputs, and both.
15. Added: The provider display button can filter to providers containing patterns.
16. Fixed: Mapping operations, pattern-return shortcuts, and optional panel shortcuts report missing mods.
17. Fixed: Opening the ExtendedAE Plus mapping screen from the terminal avoids duplicate background blur.
18. Changed: The default development runtime uses the CurseForge AE2WTLib build and includes ExtendedAE Plus, AdvancedAE, NeoEcoAE, and Mekanism Version Locked.
19. Fixed: Opening the pattern mapping screen directly from ExtendedAE Plus no longer crashes due to duplicate background blur.
20. Fixed: Switching to the work terminal from the wireless universal terminal no longer disconnects the client.
21. Fixed: The providers-with-patterns icon matches the size of the other provider filters.
22. Fixed: Restored the original work terminal icon in the wireless universal terminal switcher.
23. Fixed: Compatible crafting patterns go to the ECO subsystem before a meteorite pattern provider when both are on the same network.
24. Fixed: Swapping hands respects remembered toolkit slots and keeps a toolkit-card terminal accessible.
25. Fixed: Toolkit memory shows translucent item icons and restores the normal appearance of occupied slots when editing ends.
26. Fixed: A terminal without a toolkit card no longer prevents terminals in the extra hotbar from opening on right-click.
27. Fixed: The Curios slot for the wireless comprehensive work terminal displays its original icon.
28. Fixed: The last wireless comprehensive work terminal can stay in the extra hotbar with its upgrade cards active.
29. Fixed: A wireless universal terminal in the extra hotbar can switch terminals from its interface or with the cycle keybind.
30. Fixed: The Network Tool Slot Box Card provides nine upgrade slots without a network tool, including when the terminal is equipped as a curio or kept in an extra hotbar.
31. Updated: Synced the credits and texture license with the main branch and included both licenses in the mod jar.
32. Fixed: Cleaned up Java compiler warnings by removing unused imports, migrating deprecated APIs, and validating reflected provider types.
33. Updated: The release workflow builds the selected tag with its configured JDK and publishes the NeoForge jar to GitHub, CurseForge, and Modrinth.
34. Fixed: The required JEI transfer bridge compiles cleanly in both Eclipse and Gradle.

### 中文

1. 新增：将模组迁移至 Minecraft 26.1.2 与 NeoForge 26.1.2.129（Java 25 与 Gradle 9.2.1），完成界面渲染、混入、配方、物品模型定义、单元测试及核心依赖升级，移除暂未支持该版本的 EMI 集成并对尚未发布的其他可选模组做了安全兼容回退。
2. 修复：移除 `@OnlyIn`，样板供应器客户端包改由客户端处理类处理。
3. 优化：README、发布工作流和开发约定改为 26.1.2 版本描述。
4. 新增：添加 .gitattributes，文本文件统一为 LF 换行，.bat 脚本保持 CRLF。
5. 修复：界面贴图改用带渲染管线的 blit 重载，样板编码区、工作台区、样板管理区和面板背景不再缺失。
6. 修复：无线终端库磁铁和清空按钮图标改用正确的 ae2wtlib_api 命名空间路径，顶部栏图标不再缺失。
7. 修复：样板管理区搜索模式和高亮按钮贴图改用自有图集 wcwt_pattern_icons.png，不再依赖 ExtendedAE；为五个语言文件补充缺失的译名键（搜索模式、高亮、显示/隐藏槽位、饰品槽切换）。
8. 修复：高级编码卡配方仅在可选材料已注册时加载。
9. 修复：终端界面初始化前跳过配方查看器的尺寸查询。
10. 新增：同步工业升级社区版的开发运行依赖，并更新兼容坐标。
11. 修复：按键绑定分类显示模组名称。
12. 修复：已安装卡片的扩展界面可以点击打开。
13. 修复：恢复样板槽图标和隐藏槽位角标，并对齐原版悬停高亮。
14. 修复：切换样板搜索模式时按当前搜索词筛选。
15. 新增：仅显示含有样板的供应器。
16. 修复：可选功能操作时提示缺少的模组。
17. 修复：从终端打开映射管理界面时避免背景模糊崩溃。
18. 新增：将无线终端库、扩展模组和通用机械移植版纳入默认开发环境。
19. 修复：从扩展模组原生入口打开样板映射管理界面时崩溃。
20. 修复：无线通用终端切换到综合工作终端时断开连接。
21. 修复：统一样板供应器筛选图标大小。
22. 修复：恢复综合工作终端的切换图标。
23. 修复：合成样板优先上传至生态合成子系统。
24. 修复：扩展快捷栏换手时校验记忆槽位并保留可用终端。
25. 修复：工具包记忆槽使用半透明图标，退出编辑后恢复实物显示。
26. 修复：无卡终端遮蔽带卡终端时扩展快捷栏右键失效。
27. 修复：恢复饰品栏的综合工作终端槽位底图。
28. 修复：唯一的综合工作终端放入扩展快捷栏后仍可识别升级卡。
29. 修复：扩展快捷栏的无线通用终端可用界面按钮和快捷键切换终端。
30. 修复：安装网络工具卡槽包卡后，即使没有网络工具也可使用九个升级槽。
31. 优化：同步致谢与材质许可证，并将协议文件打包进模组。
32. 修复：清理未使用导入，迁移废弃接口并校验反射返回类型。
33. 优化：发布流程按标签读取构建版本，并分发至三平台。
34. 修复：消除配方转移兼容入口的编辑器警告。
