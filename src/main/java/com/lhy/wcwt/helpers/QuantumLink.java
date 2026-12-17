package com.lhy.wcwt.helpers;

import appeng.api.features.Locatables;
import appeng.api.ids.AEComponents;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.storage.ILinkStatus;
import appeng.me.cluster.implementations.QuantumCluster;
import de.mari_023.ae2wtlib.api.AE2wtlibAPI;
import de.mari_023.ae2wtlib.api.AE2wtlibComponents;
import de.mari_023.ae2wtlib.api.results.Status;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Server: the connection through a quantum ring that has the other half of the terminal's singularity. */
final class QuantumLink {
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private @Nullable IActionHost bridge;
    private ILinkStatus status = ILinkStatus.ofDisconnected();

    QuantumLink(WirelessComprehensiveWorkTerminalMenuHost host) {
        this.host = host;
    }

    ILinkStatus status() {
        return status;
    }

    /** The bridge is there, whether or not its network has power. */
    boolean hasBridge() {
        return status.connected() || Status.NotPowered.is(status);
    }

    /** The node of the bridge, or null if there is no connection through it. */
    @Nullable
    IGridNode node() {
        var node = status.connected() && bridge != null ? bridge.getActionableNode() : null;
        return node != null && node.getGrid() != null ? node : null;
    }

    /** @param inRange whether an access point can be used instead */
    void update(boolean inRange) {
        status = check(inRange).toILinkStatus();
    }

    private Status check(boolean inRange) {
        var singularity = host.getItemStack().getOrDefault(AE2wtlibComponents.SINGULARITY, ItemStack.EMPTY);
        var frequency = singularity.get(AEComponents.ENTANGLED_SINGULARITY_ID);
        if (!AE2wtlibAPI.hasQuantumBridgeCard(host::getUpgrades)) {
            return frequency == null ? Status.GenericInvalid : Status.NoUpgrade;
        }
        if (frequency == null) {
            return singularity.isEmpty() ? Status.NoSingularity : Status.GenericInvalid;
        }
        if (!(bridge instanceof QuantumCluster ring) || ring.getCenter() == null
                || Math.abs(ring.getCenter().getQEFrequency()) != Math.abs(frequency)) {
            var bridges = Locatables.quantumNetworkBridges();
            bridge = bridges.get(host.getPlayer().level(), frequency);
            if (bridge == null) {
                bridge = bridges.get(host.getPlayer().level(), -frequency);
            }
        }
        var node = bridge == null ? null : bridge.getActionableNode();
        if (node == null || node.getGrid() == null) {
            return Status.BridgeNotFound;
        }
        // Without an access point in range the two can only look like different networks, so let the bridge decide.
        if (inRange) {
            var linked = host.getItem().getLinkedGrid(host.getItemStack(), host.getPlayer().level(), null);
            if (linked != null && linked != node.getGrid()) {
                return Status.DifferentNetworks;
            }
        }
        return node.getGrid().getEnergyService().isNetworkPowered() ? Status.Valid : Status.NotPowered;
    }
}
