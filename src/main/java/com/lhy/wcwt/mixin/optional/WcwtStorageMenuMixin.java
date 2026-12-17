package com.lhy.wcwt.mixin.optional;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.menu.me.common.MEStorageMenu;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.lhy.wcwt.helpers.TerminalStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

/**
 * AE2 copies and compares the whole network inventory and all craftable keys every tick. The comprehensive terminal
 * already knows what changed, see {@link TerminalStorage}, so these hooks only skip work whose outcome is known.
 * <p>
 * Every hook falls back to AE2's own operation, and none is required: if another mod replaces part of
 * {@code broadcastChanges}, the terminal is merely as slow as AE2's. The method itself always runs to its end, because
 * other mods append their own synchronization to it.
 */
@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class WcwtStorageMenuMixin {
    /** Sharing the snapshot is only safe once both hooks that keep AE2 from modifying it have been seen at work. */
    @Unique private boolean wcwt$diffHooked;
    @Unique private boolean wcwt$changesHooked;
    /** The outcome of the current comparison if AE2 did not do it itself. */
    @Unique @Nullable private Set<AEKey> wcwt$changes;

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/common/MEStorageMenu;getCraftablesFromGrid()Ljava/util/Set;"))
    private Set<AEKey> wcwt$reuseCraftables(MEStorageMenu menu, Operation<Set<AEKey>> original) {
        return menu.getHost().getInventory() instanceof TerminalStorage terminal
                ? terminal.craftables(() -> original.call(menu))
                : original.call(menu);
    }

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/Sets;difference(Ljava/util/Set;Ljava/util/Set;)Lcom/google/common/collect/Sets$SetView;"))
    private Sets.SetView<AEKey> wcwt$skipEqualCraftables(Set<AEKey> left, Set<?> right,
            Operation<Sets.SetView<AEKey>> original) {
        return left == right ? original.call(ImmutableSet.of(), ImmutableSet.of()) : original.call(left, right);
    }

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;getAvailableStacks()Lappeng/api/stacks/KeyCounter;"))
    private KeyCounter wcwt$shareSnapshot(MEStorage storage, Operation<KeyCounter> original) {
        return wcwt$diffHooked && wcwt$changesHooked && storage instanceof TerminalStorage terminal
                ? terminal.liveStacks()
                : original.call(storage);
    }

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/KeyCounter;removeAll(Lappeng/api/stacks/KeyCounter;)V"))
    private void wcwt$compareSnapshots(KeyCounter previous, KeyCounter current, Operation<Void> original) {
        wcwt$diffHooked = true;
        wcwt$changes = null;
        if (!(((MEStorageMenu) (Object) this).getHost().getInventory() instanceof TerminalStorage terminal)) {
            original.call(previous, current);
            return;
        }
        var changes = terminal.takeChanges();
        if (previous == current) {
            wcwt$changes = changes;
        } else if (terminal.isSnapshot(previous)) {
            // Another mod substituted the new amounts. AE2 would subtract them from our snapshot.
            var difference = new KeyCounter();
            difference.addAll(previous);
            original.call(difference, current);
            difference.removeZeros();
            wcwt$changes = difference.keySet();
        } else {
            original.call(previous, current);
        }
    }

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/KeyCounter;removeZeros()V"))
    private void wcwt$skipZeroRemoval(KeyCounter difference, Operation<Void> original) {
        if (wcwt$changes == null) {
            original.call(difference);
        }
    }

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/KeyCounter;keySet()Ljava/util/Set;"))
    private Set<AEKey> wcwt$reuseChanges(KeyCounter difference, Operation<Set<AEKey>> original) {
        wcwt$changesHooked = true;
        return wcwt$changes != null ? wcwt$changes : original.call(difference);
    }
}
