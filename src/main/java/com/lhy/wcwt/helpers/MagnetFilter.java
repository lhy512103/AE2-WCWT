package com.lhy.wcwt.helpers;

import appeng.api.config.IncludeExclude;
import appeng.api.stacks.AEKeyType;
import appeng.util.ConfigInventory;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;

/** What the magnet card picks up or sends to the network. AE2WTLib uses the same data on its terminals. */
public final class MagnetFilter {
    private static final int SIZE = 27;

    private final TerminalData data;
    private final HolderLookup.Provider registries;
    private final DataComponentType<CompoundTag> itemsType;
    private final DataComponentType<IncludeExclude> modeType;
    private final ConfigInventory items = ConfigInventory.configTypes(SIZE).changeListener(this::save)
            .supportedTypes(AEKeyType.items()).build();
    private boolean loading;

    MagnetFilter(TerminalData data, HolderLookup.Provider registries, DataComponentType<CompoundTag> itemsType,
                 DataComponentType<IncludeExclude> modeType) {
        this.data = data;
        this.registries = registries;
        this.itemsType = itemsType;
        this.modeType = modeType;
        loading = true;
        items.readFromChildTag(data.get(itemsType, new CompoundTag()), "", registries);
        loading = false;
    }

    public ConfigInventory items() {
        return items;
    }

    public IncludeExclude mode() {
        return data.get(modeType, IncludeExclude.BLACKLIST);
    }

    public void toggleMode() {
        data.set(modeType, mode() == IncludeExclude.WHITELIST ? IncludeExclude.BLACKLIST : IncludeExclude.WHITELIST);
    }

    public void copyItemsFrom(MagnetFilter other) {
        items.readFromChildTag(other.write(), "", registries);
    }

    public void swapItemsWith(MagnetFilter other) {
        var own = write();
        copyItemsFrom(other);
        other.items.readFromChildTag(own, "", registries);
    }

    private CompoundTag write() {
        var tag = new CompoundTag();
        items.writeToChildTag(tag, "", registries);
        return tag;
    }

    private void save() {
        if (!loading) {
            data.set(itemsType, write());
        }
    }
}
