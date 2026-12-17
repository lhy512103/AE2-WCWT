package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import appeng.menu.SlotSemantic;
import appeng.menu.slot.AppEngSlot;
import com.lhy.wcwt.compat.CosmeticArmorReworkedBridge;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/** Slots for what the player wears: armor, offhand, cosmetic armor and curios. */
final class EquipmentSlots {
    /** From top to bottom. */
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<ResourceLocation> ARMOR_ICONS = List.of(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS);
    private static final List<SlotSemantic> ARMOR_SEMANTICS = List.of(WcwtSlotSemantics.AE2WTLIB_HELMET,
            WcwtSlotSemantics.AE2WTLIB_CHESTPLATE, WcwtSlotSemantics.AE2WTLIB_LEGGINGS,
            WcwtSlotSemantics.AE2WTLIB_BOOTS);
    private static final List<SlotSemantic> COSMETIC_SEMANTICS = List.of(WcwtSlotSemantics.DECORATIVE_HELMET,
            WcwtSlotSemantics.DECORATIVE_ARMOR, WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS,
            WcwtSlotSemantics.DECORATIVE_BOOTS);
    private static final Set<SlotSemantic> OTHER_SEMANTICS =
            Set.of(WcwtSlotSemantics.AE2WTLIB_OFFHAND, WcwtSlotSemantics.AE_CURIOS);

    private EquipmentSlots() {
    }

    static boolean contains(@Nullable SlotSemantic semantic) {
        return semantic != null && (OTHER_SEMANTICS.contains(semantic) || ARMOR_SEMANTICS.contains(semantic)
                || COSMETIC_SEMANTICS.contains(semantic));
    }

    static void addTo(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host) {
        var player = menu.getPlayer();
        for (int i = 0; i < ARMOR.size(); i++) {
            menu.addWorkspaceSlot(new ArmorSlot(player.getInventory(), 39 - i, i, player), ARMOR_SEMANTICS.get(i));
        }
        menu.addWorkspaceSlot(new OffhandSlot(player.getInventory(), host), WcwtSlotSemantics.AE2WTLIB_OFFHAND);
        addCosmeticArmor(menu, host, player);
        for (var spec : CuriosBridge.getVisibleSlots(player)) {
            menu.addWorkspaceSlot(new CurioSlot(spec, host), WcwtSlotSemantics.AE_CURIOS);
        }
    }

    private static void addCosmeticArmor(WirelessComprehensiveWorkTerminalMenu menu,
                                         WirelessComprehensiveWorkTerminalMenuHost host, Player player) {
        var cosmeticArmor = CosmeticArmorReworkedBridge.getCosmeticArmorInventory(player);
        if (cosmeticArmor == null) {
            // Without Cosmetic Armor Reworked the terminal keeps what earlier versions stored in it.
            var stored = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_DECORATIVE_ARMOR);
            for (int i = 0; i < ARMOR.size(); i++) {
                menu.addWorkspaceSlot(new AppEngSlot(stored, i), COSMETIC_SEMANTICS.get(i));
            }
            return;
        }
        for (int i = 0; i < ARMOR.size(); i++) {
            CosmeticArmorReworkedBridge.syncSlotToClient(player, i);
        }
        for (int i = 0; i < ARMOR.size(); i++) {
            menu.addWorkspaceSlot(new CosmeticArmorSlot(cosmeticArmor, 3 - i, i, player), COSMETIC_SEMANTICS.get(i));
        }
    }

    private static class CosmeticArmorSlot extends Slot implements WcwtActivatableSlot {
        final EquipmentSlot equipmentSlot;
        final Player player;
        private final ResourceLocation icon;
        private boolean active = true;

        CosmeticArmorSlot(Container inventory, int slot, int row, Player player) {
            super(inventory, slot, 0, 0);
            this.equipmentSlot = ARMOR.get(row);
            this.icon = ARMOR_ICONS.get(row);
            this.player = player;
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, icon);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.canEquip(equipmentSlot, player);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private static final class ArmorSlot extends CosmeticArmorSlot {
        ArmorSlot(Container inventory, int slot, int row, Player player) {
            super(inventory, slot, row, player);
        }

        @Override
        public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
            player.onEquipItem(equipmentSlot, oldStack, newStack);
            super.setByPlayer(newStack, oldStack);
        }

        @Override
        public boolean mayPickup(Player player) {
            var stack = getItem();
            return (stack.isEmpty() || player.isCreative()
                    || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                    && super.mayPickup(player);
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    private static final class OffhandSlot extends AppEngSlot implements WcwtActivatableSlot {
        private final WirelessComprehensiveWorkTerminalMenuHost host;

        OffhandSlot(Inventory inventory, WirelessComprehensiveWorkTerminalMenuHost host) {
            super(new Offhand(inventory), 0);
            this.host = host;
        }

        /** The terminal has to stay where it is while it is open. */
        @Override
        public boolean mayPickup(Player player) {
            return getItem() != host.getItemStack() && super.mayPickup(player);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
        }

        @Override
        public void setWcwtActive(boolean active) {
            setActive(active);
        }
    }

    private record Offhand(Inventory inventory) implements InternalInventory {
        @Override
        public int size() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getItem(Inventory.SLOT_OFFHAND);
        }

        @Override
        public void setItemDirect(int slot, ItemStack stack) {
            inventory.setItem(Inventory.SLOT_OFFHAND, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getMaxStackSize();
        }
    }
}
