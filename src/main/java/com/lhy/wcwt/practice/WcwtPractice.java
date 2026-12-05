package com.lhy.wcwt.practice;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantics;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.plus.PlusEncodingUpload;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.WcwtPracticePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ItemStackWithSlot;
import com.mojang.serialization.Codec;
import java.util.Set;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Server-owned lesson state. Inventory and its recovery snapshot are saved in the same player file. */
@EventBusSubscriber(modid = WcwtMod.MOD_ID)
public final class WcwtPractice {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(WcwtMod.MOD_ID, "practice"));
    public static final String SECOND_PROVIDER = "WCWT Furnace B";
    public static final String SMELTING_KEY = "minecraft:smelting";
    private static final String SESSION = "wcwtPractice";
    private static final String ROOM = "wcwtPracticeRoom";
    private static final String PERSISTED = "PlayerPersisted";

    private WcwtPractice() {
    }

    public static boolean start(ServerPlayer player, boolean recipeViewer, WcwtPracticeChapter chapter) {
        ServerLevel level = player.level().getServer().getLevel(DIMENSION);
        if (!WcwtServerConfig.PRACTICE_ENABLED.get() || level == null) {
            say(player, "unavailable");
            return false;
        }
        if (session(player) != null || player.level().dimension().equals(DIMENSION)
                || player.isPassenger() || player.isSleeping() || !player.isAlive()) {
            return false;
        }
        boolean autoUpload = recipeViewer && PlusPresence.available();
        if (!chapter.isAvailable(autoUpload)) {
            say(player, "chapter_requires_mods");
            return false;
        }
        CompoundTag persisted = persisted(player);
        if (!persisted.contains(ROOM)) {
            var rooms = level.getDataStorage().computeIfAbsent(Rooms.TYPE);
            int index = rooms.allocate();
            level.getDataStorage().saveAndJoin();
            persisted.putInt(ROOM, index);
        }
        WcwtPracticeRoom room = room(player, level);
        player.closeContainer();
        CompoundTag session = rememberPlayer(player);
        session.putBoolean("AutoUploadLesson", autoUpload);
        persisted.put(SESSION, session);
        try {
            prepare(player, room, session, chapter);
            return true;
        } catch (RuntimeException failure) {
            WcwtMod.LOGGER.error("Could not prepare the WCWT practice room for {}", player.getGameProfile().name(), failure);
            exit(player);
            say(player, "unavailable");
            return false;
        }
    }

    public static void reset(ServerPlayer player) {
        selectChapter(player, WcwtPracticeChapter.STORAGE);
    }

    public static void selectChapter(ServerPlayer player, WcwtPracticeChapter chapter) {
        CompoundTag session = session(player);
        if (session == null || !player.level().dimension().equals(DIMENSION)) {
            return;
        }
        if (!chapter.isAvailable(session.getBooleanOr("AutoUploadLesson", false))) {
            say(player, "chapter_requires_mods");
            return;
        }
        player.closeContainer();
        try {
            prepare(player, room(player, player.level()), session, chapter);
        } catch (RuntimeException failure) {
            WcwtMod.LOGGER.error("Could not reset the WCWT practice room", failure);
            exit(player);
        }
    }

    private static void prepare(ServerPlayer player, WcwtPracticeRoom room, CompoundTag session, WcwtPracticeChapter chapter) {
        room.build();
        player.setGameMode(GameType.ADVENTURE);
        room.provision(player, chapter == WcwtPracticeChapter.MAPPING);
        room.teleportHere(player);
        session.remove("Mapped");
        next(player, session, chapter.firstStep());
        say(player, "entered");
    }

    public static boolean exit(ServerPlayer player) {
        CompoundTag session = session(player);
        if (session == null || !player.isAlive()) {
            return false;
        }
        player.closeContainer();
        var practiceLevel = player.level().getServer().getLevel(DIMENSION);
        if (practiceLevel != null) {
            try {
                room(player, practiceLevel).clear();
            } catch (RuntimeException failure) {
                WcwtMod.LOGGER.error("Could not clean up the WCWT practice room", failure);
            }
        }
        var input = TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), session);
        player.getInventory().load(input.listOrEmpty("Inventory", ItemStackWithSlot.CODEC));
        player.getInventory().setSelectedSlot(session.getIntOr("Hotbar", 0));
        player.getInventory().setChanged();
        player.setGameMode(GameType.byName(session.getStringOr("GameMode", ""), GameType.SURVIVAL));
        player.getFoodData().readAdditionalSaveData(input);
        player.setExperienceLevels(session.getIntOr("XpLevel", 0));
        player.experienceProgress = session.getFloatOr("XpProgress", 0);
        player.totalExperience = session.getIntOr("XpTotal", 0);

        var id = Identifier.tryParse(session.getStringOr("Dimension", ""));
        ServerLevel destination = id == null ? null : player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (destination != null && !destination.dimension().equals(DIMENSION)) {
            player.teleportTo(destination, session.getDoubleOr("X", 0), session.getDoubleOr("Y", 0), session.getDoubleOr("Z", 0), Set.of(),
                    session.getFloatOr("Yaw", 0), session.getFloatOr("Pitch", 0), true);
        } else {
            var overworld = player.level().getServer().overworld();
            var spawn = overworld.getRespawnData().pos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), 0, 0, true);
        }
        persisted(player).remove(SESSION);
        PacketDistributor.sendToPlayer(player, new WcwtPracticePacket.State(WcwtPracticeStep.INACTIVE, "", ""));
        say(player, "exited");
        return true;
    }

    public static WcwtPracticeStep step(ServerPlayer player) {
        CompoundTag session = session(player);
        return session == null ? WcwtPracticeStep.INACTIVE : readStep(session);
    }

    public static void onRecipeTransfer(ServerPlayer player, List<GenericStack> inputs, List<GenericStack> outputs,
                                        boolean toCraftingGrid, EncodingMode mode) {
        CompoundTag session = session(player);
        if (session == null || !player.level().dimension().equals(DIMENSION) || toCraftingGrid || mode != EncodingMode.PROCESSING) {
            return;
        }
        var step = readStep(session);
        if (step == WcwtPracticeStep.TRANSFER_IRON && recipeMatches(inputs, outputs, Items.RAW_IRON, Items.IRON_INGOT)) {
            next(player, session, WcwtPracticeStep.ENCODE_IRON);
        } else if (recipeMatches(inputs, outputs, Items.RAW_GOLD, Items.GOLD_INGOT)) {
            if (step == WcwtPracticeStep.TRANSFER_GOLD) {
                room(player, player.level()).renameProvider(SECOND_PROVIDER);
                next(player, session, WcwtPracticeStep.SAVE_MAPPING);
                if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
                    PacketDistributor.sendToPlayer(player, PatternProviderListPacket.buildForPlayer(
                            player, SMELTING_KEY, menu.getPatternProviders()));
                }
            } else if (step == WcwtPracticeStep.TRANSFER_AGAIN) {
                next(player, session, WcwtPracticeStep.ENCODE_GOLD);
            }
        }
    }

    public static void saveMapping(ServerPlayer player, String source, String target) {
        CompoundTag session = session(player);
        if (session == null || !player.level().dimension().equals(DIMENSION) || readStep(session) != WcwtPracticeStep.SAVE_MAPPING
                || !(player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu)) {
            return;
        }
        if (!source.strip().equals(SMELTING_KEY) || !target.strip().equals(SECOND_PROVIDER)) {
            say(player, "mapping_invalid");
            return;
        }
        session.putBoolean("Mapped", true);
        next(player, session, WcwtPracticeStep.TRANSFER_AGAIN);
        say(player, "mapping_saved");
    }

    /** Uses the normal name-group inserter without applying the player's mappings or undo history. */
    public static boolean upload(ServerPlayer player, ItemStack pattern, EncodingMode mode, String query,
                                 List<GenericStack> inputs, List<GenericStack> outputs) {
        CompoundTag session = session(player);
        if (session == null || mode != EncodingMode.PROCESSING || !player.level().dimension().equals(DIMENSION)) {
            return false;
        }
        var step = readStep(session);
        boolean first = step == WcwtPracticeStep.ENCODE_IRON
                && recipeMatches(inputs, outputs, Items.RAW_IRON, Items.IRON_INGOT);
        boolean second = step == WcwtPracticeStep.ENCODE_GOLD && session.getBooleanOr("Mapped", false)
                && recipeMatches(inputs, outputs, Items.RAW_GOLD, Items.GOLD_INGOT);
        if (!first && !second) {
            return false;
        }
        var room = room(player, player.level());
        var grid = room.provider().getMainNode().getGrid();
        String target = first ? WcwtPracticeRoom.FIRST_PROVIDER : SECOND_PROVIDER;
        if (!target.equals(query)) {
            return false;
        }
        var result = PlusEncodingUpload.uploadToNameGroup(player, grid, pattern, target, false);
        if (!result.uploaded()) {
            say(player, "upload_retry");
            return false;
        }
        say(player, "uploaded");
        next(player, session, first ? WcwtPracticeStep.LOAD_MAPPING_BLANK : WcwtPracticeStep.FINISHED);
        return true;
    }

    private static boolean recipeMatches(List<GenericStack> inputs, List<GenericStack> outputs, Item input, Item output) {
        return onlyItem(inputs, input) && onlyItem(outputs, output);
    }

    private static boolean onlyItem(List<GenericStack> stacks, Item item) {
        var used = stacks.stream().filter(java.util.Objects::nonNull).toList();
        return used.size() == 1 && used.getFirst().amount() == 1 && used.getFirst().what().equals(AEItemKey.of(item));
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        CompoundTag session = session(player);
        if (session == null) {
            return;
        }
        if (!player.level().dimension().equals(DIMENSION)) {
            exit(player);
            return;
        }
        var room = room(player, player.level());
        if (!room.bounds().contains(player.position())) {
            player.closeContainer();
            room.teleportHere(player);
        }
        if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
            checkProgress(player, session, room, menu);
        }
    }

    private static void checkProgress(ServerPlayer player, CompoundTag session, WcwtPracticeRoom room,
                                      WirelessComprehensiveWorkTerminalMenu menu) {
        var step = readStep(session);
        var advance = switch (step) {
            case TAKE_LOG -> player.getInventory().contains(new ItemStack(Items.OAK_LOG)) ? WcwtPracticeStep.RETURN_LOG : step;
            case RETURN_LOG -> !player.getInventory().contains(new ItemStack(Items.OAK_LOG))
                    && menu.getCarried().isEmpty() && menu.practiceStoredLogs() == WcwtPracticeRoom.LOG_COUNT
                    ? WcwtPracticeStep.FILL_INPUT : step;
            case FILL_INPUT -> menu.getCarried().isEmpty() && onlyItem(menu.practiceEncodingInputs(), Items.RAW_COPPER)
                    ? WcwtPracticeStep.FILL_OUTPUT : step;
            case FILL_OUTPUT -> menu.getCarried().isEmpty() && onlyItem(menu.practiceEncodingOutputs(), Items.COPPER_INGOT)
                    ? WcwtPracticeStep.ENCODE_MANUAL : step;
            case ENCODE_MANUAL -> menu.practiceHasEncodedPattern() ? WcwtPracticeStep.UPLOAD_MANUAL : step;
            case UPLOAD_MANUAL -> hasPattern(room) ? session.getBooleanOr("AutoUploadLesson", false)
                    ? WcwtPracticeStep.LOAD_AUTO_BLANK : WcwtPracticeStep.FINISHED_BASIC : step;
            case ENABLE_UPLOAD -> menu.isPatternManagementUploadEnabled() ? WcwtPracticeStep.TRANSFER_IRON : step;
            case LOAD_AUTO_BLANK, LOAD_MAPPING_BLANK -> {
                if (AEItems.BLANK_PATTERN.is(menu.getSlots(SlotSemantics.BLANK_PATTERN).getFirst().getItem())) {
                    yield step == WcwtPracticeStep.LOAD_AUTO_BLANK ? WcwtPracticeStep.ENABLE_UPLOAD : WcwtPracticeStep.TRANSFER_GOLD;
                }
                yield step;
            }
            default -> step;
        };
        if (advance != step) {
            next(player, session, advance);
        }
    }

    private static boolean hasPattern(WcwtPracticeRoom room) {
        var patterns = room.provider().getLogic().getPatternInv();
        for (int slot = 0; slot < patterns.size(); slot++) {
            if (PatternDetailsHelper.isEncodedPattern(patterns.getStackInSlot(slot))) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && session(player) != null) {
            exit(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && session(player) != null) {
            exit(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && session(player) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPracticeDrop(EntityJoinLevelEvent event) {
        if (event.getLevel().dimension().equals(DIMENSION)
                && !event.loadedFromDisk() && event.getEntity() instanceof ItemEntity
                && !event.getLevel().isClientSide()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && session(player) != null) {
            event.setCanceled(true);
            player.getInventory().add(event.getEntity().getItem());
        }
    }

    private static CompoundTag rememberPlayer(ServerPlayer player) {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
        var tag = new CompoundTag();
        tag.putString("Dimension", player.level().dimension().identifier().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        tag.putFloat("Yaw", player.getYRot());
        tag.putFloat("Pitch", player.getXRot());
        tag.putString("GameMode", player.gameMode.getGameModeForPlayer().getName());
        player.getInventory().save(output.list("Inventory", ItemStackWithSlot.CODEC));
        tag.putInt("Hotbar", player.getInventory().getSelectedSlot());
        tag.putInt("XpLevel", player.experienceLevel);
        tag.putFloat("XpProgress", player.experienceProgress);
        tag.putInt("XpTotal", player.totalExperience);
        player.getFoodData().addAdditionalSaveData(output);
        return tag.merge(output.buildResult());
    }

    private static CompoundTag persisted(ServerPlayer player) {
        var root = player.getPersistentData();
        return root.getCompound(PERSISTED).orElseGet(() -> {
            var data = new CompoundTag();
            root.put(PERSISTED, data);
            return data;
        });
    }

    @Nullable
    private static CompoundTag session(ServerPlayer player) {
        return player.getPersistentData().getCompound(PERSISTED)
                .flatMap(data -> data.getCompound(SESSION)).orElse(null);
    }

    private static WcwtPracticeStep readStep(CompoundTag session) {
        return WcwtPracticeStep.values()[session.getIntOr("Step", 0)];
    }

    private static void next(ServerPlayer player, CompoundTag session, WcwtPracticeStep step) {
        session.putInt("Step", step.ordinal());
        String search = switch (step) {
            case ENCODE_IRON, SAVE_MAPPING, TRANSFER_AGAIN, ENCODE_GOLD -> SMELTING_KEY;
            default -> "";
        };
        String target = switch (step) {
            case ENCODE_IRON -> WcwtPracticeRoom.FIRST_PROVIDER;
            case TRANSFER_AGAIN, ENCODE_GOLD -> SECOND_PROVIDER;
            default -> "";
        };
        PacketDistributor.sendToPlayer(player, new WcwtPracticePacket.State(step, search, target));
    }

    private static void say(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("message.wcwt.practice." + key));
    }

    private static WcwtPracticeRoom room(ServerPlayer player, ServerLevel level) {
        int index = persisted(player).getIntOr(ROOM, 0);
        return new WcwtPracticeRoom(level, new BlockPos((index % 512) * 128, 80, (index / 512) * 128));
    }

    private static final class Rooms extends SavedData {
        private static final SavedDataType<Rooms> TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(WcwtMod.MOD_ID, "practice_rooms"), () -> new Rooms(0),
                Codec.INT.fieldOf("Next").codec().xmap(Rooms::new, rooms -> rooms.next));

        private int next;

        private Rooms(int next) {
            this.next = next;
        }

        int allocate() {
            setDirty();
            return next++;
        }
    }
}
