package com.lhy.wcwt.network;

import appeng.api.inventories.InternalInventory;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.util.inv.FilteredInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.PatternDiskUploadCompat;
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.helpers.WcwtRemoteMenuAccess;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.util.PatternUploadMetadata;
import com.lhy.wcwt.util.PatternProviderIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record PatternManagementActionPacket(Action action,
                                            long providerId,
                                            int cacheSlot,
                                            String searchText,
                                            String mappingText,
                                            boolean shiftQuickEnabled,
                                            boolean hasProviderLocation,
                                            long providerPosLong,
                                            String providerDimensionId,
                                            int providerFaceOrdinal) implements CustomPacketPayload {
    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");
    private static final boolean DEBUG_PROVIDER_UI = Boolean.getBoolean("wcwt.debug.providerUi");
    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
            WcwtPacketLimits.enumCodec(Action.values(), "pattern management action");
    private static final StreamCodec<ByteBuf, String> SEARCH_TEXT_CODEC =
            ByteBufCodecs.stringUtf8(WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH);
    private static final StreamCodec<ByteBuf, String> MAPPING_TEXT_CODEC =
            ByteBufCodecs.stringUtf8(WcwtPacketLimits.MAX_MAPPING_TEXT_LENGTH);

    public PatternManagementActionPacket {
        searchText = WcwtPacketLimits.truncate(searchText, WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH);
        mappingText = WcwtPacketLimits.truncate(mappingText, WcwtPacketLimits.MAX_MAPPING_TEXT_LENGTH);
        providerDimensionId = WcwtPacketLimits.truncate(providerDimensionId, WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH);
    }

    public static final Type<PatternManagementActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "pattern_management_action"));

    public static final StreamCodec<ByteBuf, PatternManagementActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                ACTION_CODEC.encode(buf, packet.action());
                ByteBufCodecs.VAR_LONG.encode(buf, packet.providerId());
                ByteBufCodecs.VAR_INT.encode(buf, packet.cacheSlot());
                SEARCH_TEXT_CODEC.encode(buf, packet.searchText());
                MAPPING_TEXT_CODEC.encode(buf, packet.mappingText());
                ByteBufCodecs.BOOL.encode(buf, packet.shiftQuickEnabled());
                ByteBufCodecs.BOOL.encode(buf, packet.hasProviderLocation());
                ByteBufCodecs.VAR_LONG.encode(buf, packet.providerPosLong());
                SEARCH_TEXT_CODEC.encode(buf, packet.providerDimensionId());
                ByteBufCodecs.VAR_INT.encode(buf, packet.providerFaceOrdinal());
            },
            buf -> new PatternManagementActionPacket(
                    ACTION_CODEC.decode(buf),
                    ByteBufCodecs.VAR_LONG.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    SEARCH_TEXT_CODEC.decode(buf),
                    MAPPING_TEXT_CODEC.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_LONG.decode(buf),
                    SEARCH_TEXT_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PatternManagementActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
                // Every action may walk the provider list; a hand-paced client sends far fewer than this.
                if (!WcwtPacketThrottle.tryAcquire(player, "pattern_management_action", 4)) {
                    return;
                }
                menu.requestPatternProviderSyncSubscription();
                boolean refreshProviderList = true;
                switch (packet.action) {
                    case UPLOAD_CACHE_SLOT -> uploadCachePatterns(player, menu, packet.providerId);
                    case OPEN_PROVIDER_UI -> openProviderUi(player, packet);
                    case EXCHANGE_PROVIDER_SLOT -> {
                        exchangeProviderSlot(player, packet.providerId, packet.cacheSlot);
                        refreshProviderList = false;
                    }
                    case QUICK_EXTRACT_PROVIDER_SLOT -> {
                        quickExtractProviderSlot(player, packet.providerId, packet.cacheSlot);
                        refreshProviderList = false;
                    }
                    case QUICK_INSERT_FIRST_PROVIDER -> {
                        if (packet.shiftQuickEnabled()) {
                            quickInsertEncodedPattern(player, packet.providerId, packet.cacheSlot, packet.searchText);
                        }
                    }
                    case UNDO_LAST_UPLOAD -> {
                        if (!menu.undoDiskPatternUpload(player)) {
                            com.lhy.wcwt.compat.plus.PlusEncodingUpload.handleReturnLastPattern(context);
                        }
                    }
                    case ADD_MAPPING, RELOAD_MAPPING, DELETE_MAPPING -> {
                        return;
                    }
                }
                if (refreshProviderList) {
                    menu.markPatternProvidersDirty(packet.searchText);
                }
            }
        });
    }

    private static String normalizeSearchText(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void exchangeProviderSlot(ServerPlayer player, long providerId, int providerSlot) {
        if (providerSlot < 0) {
            return;
        }
        var provider = getProviderById(player, providerId);
        if (provider == null) {
            return;
        }
        var inv = provider.getTerminalPatternInventory();
        if (inv == null || providerSlot >= inv.size()) {
            return;
        }

        ItemStack carried = player.containerMenu.getCarried();
        ItemStack slotStack = inv.getStackInSlot(providerSlot);
        if (carried.isEmpty()) {
            if (!slotStack.isEmpty()) {
                player.containerMenu.setCarried(inv.extractItem(providerSlot, slotStack.getCount(), false));
            }
            return;
        }
        if (!appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(carried)) {
            return;
        }

        ItemStack toPlace = carried.copy();
        toPlace.setCount(1);
        if (PatternDiskUploadCompat.isDiskRow(inv, providerSlot)) {
            if (slotStack.isEmpty() && PatternDiskUploadCompat.insert(inv, toPlace).isEmpty()) {
                player.containerMenu.setCarried(carried.copyWithCount(carried.getCount() - 1));
            }
            return;
        }
        if (slotStack.isEmpty()) {
            inv.setItemDirect(providerSlot, toPlace);
            carried.shrink(1);
            player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
        } else if (carried.getCount() == 1) {
            inv.setItemDirect(providerSlot, carried.copy());
            player.containerMenu.setCarried(slotStack.copy());
        }
    }

    private static void quickExtractProviderSlot(ServerPlayer player, long providerId, int providerSlot) {
        if (providerSlot < 0) {
            return;
        }
        var provider = getProviderById(player, providerId);
        if (provider == null) {
            return;
        }
        var inv = provider.getTerminalPatternInventory();
        if (inv == null || providerSlot >= inv.size()) {
            return;
        }
        var slotStack = inv.getStackInSlot(providerSlot);
        if (slotStack.isEmpty()) {
            return;
        }
        var extracted = inv.extractItem(providerSlot, slotStack.getCount(), false);
        if (!extracted.isEmpty()) {
            player.getInventory().placeItemBackInInventory(extracted, false);
        }
    }

    /**
     * Shift 从背包快捷塞入编码样板；{@code preferredProviderId} 为客户端当前选中的供应器（与列表 1-based id 一致），
     * 无效时回退为排序后的第一个供应器。
     */
    private static void quickInsertEncodedPattern(ServerPlayer player, long preferredProviderId, int playerSlotIndex,
                                                  String clientResolvedSearchText) {
        if (playerSlotIndex < 0 || playerSlotIndex >= player.containerMenu.slots.size()) {
            return;
        }
        var menuSlot = player.containerMenu.slots.get(playerSlotIndex);
        if (menuSlot.container != player.getInventory()) {
            return;
        }
        var providers = listProviders(player);
        if (providers.isEmpty()) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.provider_missing"), true);
            return;
        }

        var sourceStack = menuSlot.getItem();
        if (sourceStack.isEmpty() || !appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(sourceStack)) {
            return;
        }

        PatternContainer provider = null;
        if (preferredProviderId > 0) {
            provider = getProviderById(providers, preferredProviderId);
        }
        String patternSearchText = normalizeSearchText(clientResolvedSearchText);
        if (patternSearchText == null) {
            patternSearchText = normalizeSearchText(PatternUploadMetadata.getProviderSearchText(sourceStack));
        }
        if (provider == null && patternSearchText != null) {
            provider = findMatchingProviderBySearchText(providers, patternSearchText);
        }
        if (provider == null) {
            provider = providers.get(0);
        }
        logDebug("quick insert target preferredProviderId={}, resolvedPatternSearchText={}, targetName={}, sourceStack={}",
                preferredProviderId, patternSearchText, getProviderDisplayName(provider), sourceStack);
        InsertResult result = insertPatternIntoProviderGroup(buildSameNameTryList(providers, provider), sourceStack);
        int inserted = result.inserted();
        if (inserted <= 0) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.upload_failed"), true);
            return;
        }

        var updatedSource = sourceStack.copy();
        updatedSource.shrink(inserted);
        menuSlot.setByPlayer(updatedSource);
        menuSlot.setChanged();
    }

    private static void uploadCachePatterns(ServerPlayer player, WirelessComprehensiveWorkTerminalMenu menu, long providerId) {
        var host = menu.getMenuHost();
        if (host == null) {
            return;
        }
        var providers = listProviders(player);
        var provider = getProviderById(providers, providerId);
        if (provider == null) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.provider_missing"), true);
            return;
        }
        // Same target for every cached pattern, so the same-name provider list is resolved once.
        List<PatternContainer> tryList = buildSameNameTryList(providers, provider);

        if (menu.isTerminalCollapsed()) {
            var encodedSlot = menu.getEncodedPatternSlot();
            if (encodedSlot == null) {
                player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.no_pattern"), true);
                return;
            }
            var pattern = encodedSlot.getItem();
            if (pattern.isEmpty() || !appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(pattern)) {
                player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.no_pattern"), true);
                return;
            }
            InsertResult result = insertPatternIntoProviderGroup(tryList, pattern);
            int inserted = result.inserted();
            if (inserted > 0) {
                ItemStack remaining = pattern.copy();
                remaining.shrink(inserted);
                encodedSlot.set(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
                menu.broadcastChanges();
                player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.uploaded"), true);
            } else {
                player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.upload_failed"), true);
            }
            return;
        }

        var patternCache = host.getPatternCacheInventory();
        if (patternCache == null) {
            return;
        }
        logDebug("upload cache target providerId={}, targetName={}, cacheSize={}",
                providerId, getProviderDisplayName(provider), patternCache.size());
        int insertedTotal = 0;
        boolean foundPattern = false;
        for (int cacheSlot = 0; cacheSlot < patternCache.size(); cacheSlot++) {
            var pattern = patternCache.getStackInSlot(cacheSlot);
            if (pattern.isEmpty() || !appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(pattern)) {
                continue;
            }

            foundPattern = true;
            InsertResult result = insertPatternIntoProviderGroup(tryList, pattern);
            int inserted = result.inserted();
            logDebug("upload cache slot={}, metadata={}, inserted={}, remaining={}, targetName={}",
                    cacheSlot, PatternUploadMetadata.getProviderSearchText(pattern), inserted,
                    result.remaining().getCount(), getProviderDisplayName(provider));
            if (inserted > 0) {
                pattern.shrink(inserted);
                patternCache.setItemDirect(cacheSlot, pattern.isEmpty() ? ItemStack.EMPTY : pattern);
                insertedTotal += inserted;
            }
            if (!result.remaining().isEmpty()) {
                break;
            }
        }

        if (!foundPattern) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.no_pattern"), true);
        } else if (insertedTotal > 0) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.uploaded"), true);
        } else {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.upload_failed"), true);
        }
    }

    private static void openProviderUi(ServerPlayer player, PatternManagementActionPacket packet) {
        ResolvedProvider resolved = resolveProvider(player, packet);
        if (resolved == null) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.provider_missing"), true);
            return;
        }

        Location location = resolved.location;
        logProviderUi(
                "WCWT provider ui: player={}, providerId={}, providerClass={}, level={}, pos={}, face={}",
                player.getScoreboardName(),
                packet.providerId(),
                resolved.provider.getClass().getName(),
                location.level != null ? location.level.dimension().location() : "null",
                location.pos,
                location.face);
        if (location.pos == null || location.level == null) {
            player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.provider_location_missing"), true);
            return;
        }

        if (tryOpenTarget(player, resolved.provider, location.level, location.pos, location.face)) {
            return;
        }
        player.displayClientMessage(Component.translatable("gui.wcwt.pattern_management.open_ui_failed"), true);
    }

    private static ResolvedProvider resolveProvider(ServerPlayer player, PatternManagementActionPacket packet) {
        var providers = listProviders(player);
        PatternContainer idProvider = getProviderById(providers, packet.providerId);
        if (!packet.hasProviderLocation) {
            return idProvider != null
                    ? new ResolvedProvider(idProvider, getLocation(idProvider))
                    : null;
        }
        RequestedLocation requested = getRequestedLocation(player, packet);
        if (requested == null) {
            return null;
        }

        if (idProvider != null) {
            Location location = getLocation(idProvider);
            if (matches(location, requested)) {
                return new ResolvedProvider(idProvider, location);
            }
        }
        for (PatternContainer provider : providers) {
            Location location = getLocation(provider);
            if (matches(location, requested)) {
                return new ResolvedProvider(provider, location);
            }
        }
        return null;
    }

    private static RequestedLocation getRequestedLocation(ServerPlayer player, PatternManagementActionPacket packet) {
        if (!packet.hasProviderLocation) {
            return null;
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse(packet.providerDimensionId);
        if (dimensionId == null) {
            return null;
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        ServerLevel level = player.server.getLevel(dimension);
        if (level == null) {
            return null;
        }
        Direction face = packet.providerFaceOrdinal >= 0 && packet.providerFaceOrdinal < Direction.values().length
                ? Direction.values()[packet.providerFaceOrdinal]
                : null;
        return new RequestedLocation(level, BlockPos.of(packet.providerPosLong), face);
    }

    private static boolean matches(Location location, RequestedLocation requested) {
        if (location.level == null || location.pos == null
                || location.level != requested.level || !location.pos.equals(requested.pos)) {
            return false;
        }
        return location.face == null || requested.face == null || location.face == requested.face;
    }

    private static boolean tryOpenTarget(ServerPlayer player, PatternContainer patternProvider,
                                         ServerLevel level, BlockPos pos, Direction face) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        if (patternProvider instanceof PatternProviderLogicHost logicHost) {
            var targets = logicHost.getTargets();
            if (targets != null) {
                for (Direction direction : targets) {
                    BlockPos targetPos = pos.relative(direction);
                    if (tryUseTargetBlock(player, level, targetPos, direction)
                            || tryOpenAt(player, level, targetPos)) {
                        return true;
                    }
                }
            }
            return false;
        }
        if (face != null) {
            BlockPos targetPos = pos.relative(face);
            return tryUseTargetBlock(player, level, targetPos, face)
                    || tryOpenAt(player, level, targetPos);
        }
        for (Direction direction : Direction.values()) {
            BlockPos targetPos = pos.relative(direction);
            if (tryUseTargetBlock(player, level, targetPos, direction)
                    || tryOpenAt(player, level, targetPos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean tryOpenAt(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider menuProvider) {
            return WcwtRemoteMenuAccess.open(player, menuProvider, level, pos);
        }
        var provider = level.getBlockState(pos).getMenuProvider(level, pos);
        if (provider != null) {
            return WcwtRemoteMenuAccess.open(player, provider, level, pos);
        }
        return false;
    }

    private static boolean tryUseTargetBlock(ServerPlayer player, ServerLevel level, BlockPos targetPos,
                                             Direction providerToTarget) {
        if (!level.isLoaded(targetPos)) {
            return false;
        }
        var state = level.getBlockState(targetPos);
        if (state.isAir()) {
            return false;
        }
        var previousMenu = player.containerMenu;
        var hit = new BlockHitResult(Vec3.atCenterOf(targetPos), providerToTarget.getOpposite(), targetPos, false);
        var result = state.useWithoutItem(level, player, hit);
        boolean opened = WcwtRemoteMenuAccess.trackOpenedMenu(player, previousMenu, level, targetPos);
        logProviderUi(
                "WCWT provider ui: used target level={}, pos={}, block={}, result={}, opened={}",
                level.dimension().location(),
                targetPos,
                state.getBlock().getDescriptionId(),
                result,
                opened);
        return opened;
    }

    private static void logProviderUi(String message, Object... args) {
        if (DEBUG_PROVIDER_UI) {
            WcwtMod.LOGGER.info(message, args);
        }
    }

    private static PatternContainer getProviderById(ServerPlayer player, long providerId) {
        if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
            return menu.findPatternProvider(providerId);
        }
        return null;
    }

    private static PatternContainer getProviderById(List<PatternContainer> providers, long providerId) {
        return PatternProviderIds.find(providers, providerId);
    }

    private static InsertResult insertPatternIntoProviderGroup(List<PatternContainer> tryList, ItemStack pattern) {
        if (tryList.isEmpty() || pattern.isEmpty()
                || !appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(pattern)) {
            return new InsertResult(0, pattern);
        }

        ItemStack remaining = PatternUploadMetadata.copyWithoutUploadData(pattern);
        int insertedTotal = 0;
        for (PatternContainer provider : tryList) {
            ItemStack beforeInsert = remaining.copy();
            ItemStack afterInsert = insertPatternIntoProvider(provider, beforeInsert);
            insertedTotal += remaining.getCount() - afterInsert.getCount();
            remaining = afterInsert;
            if (remaining.isEmpty()) {
                break;
            }
        }
        return new InsertResult(insertedTotal, remaining);
    }

    private static ItemStack insertPatternIntoProvider(PatternContainer provider, ItemStack pattern) {
        var inv = provider.getTerminalPatternInventory();
        if (inv == null || pattern.isEmpty()) {
            return pattern;
        }
        if (PatternDiskUploadCompat.supports(inv)) {
            return PatternDiskUploadCompat.insert(inv, pattern);
        }
        var filtered = new FilteredInternalInventory(inv, new EncodedPatternFilter());
        return filtered.addItems(pattern.copy());
    }

    private static List<PatternContainer> buildSameNameTryList(List<PatternContainer> providers,
                                                               PatternContainer targetProvider) {
        String targetName = getProviderDisplayName(targetProvider);
        var tryList = new ArrayList<PatternContainer>();
        tryList.add(targetProvider);
        for (var provider : providers) {
            if (provider == targetProvider) {
                continue;
            }
            String providerName = getProviderDisplayName(provider);
            if (targetName.equals(providerName)) {
                tryList.add(provider);
            }
        }
        return tryList;
    }

    private static List<PatternContainer> listProviders(ServerPlayer player) {
        if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
            return menu.getPatternProviders();
        }
        return List.of();
    }

    private static PatternContainer findMatchingProviderBySearchText(List<PatternContainer> providers, String searchText) {
        String resolvedSearchText = normalizeSearchText(searchText);
        logDebug("find matching provider searchText={}, resolvedSearchText={}", searchText, resolvedSearchText);
        if (resolvedSearchText == null || resolvedSearchText.isBlank()) {
            return null;
        }
        var matches = providers.stream()
                .filter(provider -> {
                    String displayName = getProviderDisplayName(provider);
                    return JecSearchCompat.contains(displayName, resolvedSearchText);
                })
                .map(PatternManagementActionPacket::getProviderDisplayName)
                .distinct()
                .toList();
        if (matches.size() != 1) {
            logDebug("find matching provider ambiguous matches={}", matches);
            return null;
        }
        String targetName = matches.get(0);
        for (var provider : providers) {
            if (targetName.equals(getProviderDisplayName(provider))) {
                return provider;
            }
        }
        return null;
    }

    private static void logDebug(String message, Object... args) {
        if (DEBUG_PATTERN_UPLOAD) {
            WcwtMod.LOGGER.info("WCWT pattern upload debug: " + message, args);
        }
    }

    private static String getProviderDisplayName(PatternContainer provider) {
        return provider.getTerminalGroup().name().getString();
    }

    private static Location getLocation(PatternContainer provider) {
        if (provider instanceof PatternProviderLogicHost host) {
            BlockEntity be = host.getBlockEntity();
            if (be != null && be.getLevel() instanceof ServerLevel level) {
                return new Location(level, be.getBlockPos(), getSingleTarget(host));
            }
        }
        if (provider instanceof BlockEntity be && be.getLevel() instanceof ServerLevel level) {
            return new Location(level, be.getBlockPos(), null);
        }
        if (provider instanceof appeng.parts.AEBasePart part && part.getLevel() instanceof ServerLevel level) {
            return new Location(level, part.getBlockEntity().getBlockPos(), part.getSide());
        }
        return new Location(null, null, null);
    }

    private static Direction getSingleTarget(PatternProviderLogicHost host) {
        var targets = host.getTargets();
        return targets != null && targets.size() == 1 ? targets.iterator().next() : null;
    }

    private record Location(ServerLevel level, BlockPos pos, Direction face) {
    }

    private record RequestedLocation(ServerLevel level, BlockPos pos, Direction face) {
    }

    private record ResolvedProvider(PatternContainer provider, Location location) {
    }

    private record InsertResult(int inserted, ItemStack remaining) {
    }

    public enum Action {
        UPLOAD_CACHE_SLOT,
        OPEN_PROVIDER_UI,
        EXCHANGE_PROVIDER_SLOT,
        QUICK_EXTRACT_PROVIDER_SLOT,
        QUICK_INSERT_FIRST_PROVIDER,
        ADD_MAPPING,
        RELOAD_MAPPING,
        DELETE_MAPPING,
        UNDO_LAST_UPLOAD
    }

    private static class EncodedPatternFilter implements IAEItemFilter {
        @Override
        public boolean allowExtract(InternalInventory inv, int slot, int amount) {
            return true;
        }

        @Override
        public boolean allowInsert(InternalInventory inv, int slot, ItemStack stack) {
            return !stack.isEmpty() && appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(stack);
        }
    }

}
