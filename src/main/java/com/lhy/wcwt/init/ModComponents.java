package com.lhy.wcwt.init;

import com.lhy.wcwt.WcwtMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

public class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = 
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, WcwtMod.MOD_ID);
    
    /**
     * 合成综合终端时暂存无法合并的升级卡，合成完成事件会将其转入玩家物品栏。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>>
            CRAFTING_UPGRADE_LEFTOVERS = register("crafting_upgrade_leftovers", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));


    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> AE2WTLIB_ARMOR_INV = 
            register("ae2wtlib_armor_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));
    
    /**
     * 装饰性装备槽库存 (头盔, 胸甲, 护腿, 靴子)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> DECORATIVE_ARMOR_INV = 
            register("decorative_armor_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));
    
    /**
     * Curios槽位库存
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CURIOS_INV = 
            register("curios_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));
    
    /**
     * 高级样板编码槽库存 (复制样板, 替换输入, 替换输出)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> ADVANCED_PATTERN_INV = 
            register("advanced_pattern_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));
    
    /**
     * 样板缓存区库存 (36个槽位)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> PATTERN_CACHE_INV = 
            register("pattern_cache_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 网络工具卡槽包模拟的 3×3 升级卡库存。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> NETWORK_TOOL_INV =
            register("network_tool_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 工具包库存
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> TOOLKIT_INV =
            register("toolkit_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 工具包记忆槽位过滤模板。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> TOOLKIT_MEMORY =
            register("toolkit_memory", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * AE2 原版显示元件槽库存 (5个槽位)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> VIEW_CELL_INV =
            register("view_cell_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 元件工作台 - 存储元件槽位 (1个槽位)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> STORAGE_CELL_INV =
            register("storage_cell_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 谐振样板缓存区库存 (21个槽位，3行×7列)
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> RESONATING_PATTERN_CACHE_INV =
            register("resonating_pattern_cache_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 手动锻造台工作区库存 (3个槽位)。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MANUAL_SMITHING_INV =
            register("manual_smithing_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 手动铁砧工作区库存 (2个槽位)。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MANUAL_ANVIL_INV =
            register("manual_anvil_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 手动切石机工作区库存 (1个输入槽位)。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MANUAL_STONECUTTER_INV =
            register("manual_stonecutter_inv", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /**
     * 终端界面是否处于折叠模式。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TERMINAL_COLLAPSED =
            register("terminal_collapsed", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 左上手动工作区当前模式。0 = 工作台，1 = 锻造台，2 = 铁砧，3 = 切石机。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MANUAL_WORKSPACE_MODE =
            register("manual_workspace_mode", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    /**
     * 铁砧工作区当前重命名文本。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MANUAL_ANVIL_NAME =
            register("manual_anvil_name", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /**
     * 手动合成区物品替换开关。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> MANUAL_CRAFTING_ITEM_SUBSTITUTION =
            register("manual_crafting_item_substitution", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 手动合成区流体替换开关。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> MANUAL_CRAFTING_FLUID_SUBSTITUTION =
            register("manual_crafting_fluid_substitution", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 样板编码区处理样板合并材料开关。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PROCESSING_MATERIALS_MERGE =
            register("processing_materials_merge", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 样板管理区“启用上传样板功能”开关。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PATTERN_MANAGEMENT_UPLOAD_ENABLED =
            register("pattern_management_upload_enabled", builder -> builder
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 样板管理区显示模式。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PATTERN_MANAGEMENT_DISPLAY_MODE =
            register("pattern_management_display_mode", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    /**
     * 样板管理区是否显示样板槽。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PATTERN_MANAGEMENT_SHOW_SLOTS =
            register("pattern_management_show_slots", builder -> builder
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /**
     * 样板管理区搜索模式。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PATTERN_MANAGEMENT_SEARCH_MODE =
            register("pattern_management_search_mode", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    /**
     * 编码样板的 WCWT 上传元数据。
     * 用于在样板离开当前编码上下文后，仍能恢复其自动上传目标信息。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PATTERN_UPLOAD_DATA =
            register("pattern_upload_data", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> register(
            String name, Consumer<DataComponentType.Builder<T>> customizer) {
        return DATA_COMPONENTS.register(name, () -> {
            var builder = DataComponentType.<T>builder();
            customizer.accept(builder);
            return builder.build();
        });
    }
}
