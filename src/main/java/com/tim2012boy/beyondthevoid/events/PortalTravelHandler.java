package com.tim2012boy.beyondthevoid.events;

import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import com.tim2012boy.beyondthevoid.data.PocketIslandData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;
import java.util.Random;

@Mod.EventBusSubscriber(modid = "beyondthevoid")
public final class PortalTravelHandler {
    private static final String TAG = "BeyondTheVoid";
    private static final String POCKET_DIMENSION = "beyondthevoid:pocket";
    private static final int ISLAND_Y = 100;
    private static final int ISLAND_SPACING = 256;

    private PortalTravelHandler() {}

    @SubscribeEvent
    public static void onPortalClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(ModBlocks.VOID_PORTAL.get())) return;
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) return;

        MinecraftServer server = player.server;
        CompoundTag rootData = player.getPersistentData();
        CompoundTag data = rootData.getCompound(TAG);
        rootData.put(TAG, data);
        ResourceLocation pocketLocation = ResourceLocation.tryParse(POCKET_DIMENSION);
        ResourceKey<Level> pocketKey = ResourceKey.create(Registries.DIMENSION, pocketLocation);
        ServerLevel pocket = server.getLevel(pocketKey);
        if (pocket == null) {
            player.displayClientMessage(Component.literal("Измерение подпространства не найдено."), true);
            event.setCanceled(true);
            return;
        }

        if (player.level().dimension().equals(pocketKey)) {
            returnToSavedPosition(player, server, data);
        } else {
            enterPocket(player, pocket, data);
        }
        event.setCanceled(true);
    }

    private static void enterPocket(net.minecraft.server.level.ServerPlayer player, ServerLevel pocket, CompoundTag data) {
        UUID ownerId = player.getUUID();
        String selectedOwner = data.getString("visit_owner");
        if (!selectedOwner.isEmpty()) {
            try { ownerId = UUID.fromString(selectedOwner); }
            catch (IllegalArgumentException ignored) { data.remove("visit_owner"); ownerId = player.getUUID(); }
        }

        net.minecraft.server.level.ServerPlayer islandOwner = player.server.getPlayerList().getPlayer(ownerId);
        if (islandOwner == null) {
            if (!ownerId.equals(player.getUUID())) {
                player.displayClientMessage(Component.literal("Владелец острова должен быть в сети, чтобы ты мог посетить его."), true);
                return;
            }
            islandOwner = player;
        }

        CompoundTag ownerRoot = islandOwner.getPersistentData();
        CompoundTag ownerData = ownerRoot.getCompound(TAG);
        ownerRoot.put(TAG, ownerData);
        if (!ownerId.equals(player.getUUID())) {
            net.minecraft.nbt.ListTag invites = ownerData.getList("invited_players", 8);
            boolean allowed = false;
            for (int i = 0; i < invites.size(); i++) {
                if (invites.getString(i).equals(player.getUUID().toString())) { allowed = true; break; }
            }
            if (!allowed) {
                data.remove("visit_owner");
                player.displayClientMessage(Component.literal("Твоё приглашение больше не действует."), true);
                return;
            }
        }

        ServerLevel source = player.serverLevel();
        data.putString("return_dimension", source.dimension().location().toString());
        data.putDouble("return_x", player.getX());
        data.putDouble("return_y", player.getY());
        data.putDouble("return_z", player.getZ());
        data.putFloat("return_yaw", player.getYRot());
        data.putFloat("return_pitch", player.getXRot());

        // Island ownership and generation state are stored in the pocket dimension's SavedData.
        // Old player data is used to keep already-created islands at their existing coordinates.
        BlockPos legacyOrigin = ownerData.getBoolean("island_generated")
            ? new BlockPos(ownerData.getInt("island_x"), ISLAND_Y, ownerData.getInt("island_z"))
            : null;
        PocketIslandData islandData = PocketIslandData.get(pocket);
        BlockPos island = islandData.getOrCreate(ownerId, legacyOrigin);
        if (!islandData.isGenerated(ownerId)) {
            generateIsland(pocket, island);
            islandData.markGenerated(ownerId);
        }
        ownerData.putBoolean("island_generated", true);
        ownerData.putInt("island_x", island.getX());
        ownerData.putInt("island_z", island.getZ());
        ownerRoot.put(TAG, ownerData);

        data.putString("island_owner", ownerId.toString());
        player.getPersistentData().put(TAG, data);

        Entity changed = player.changeDimension(pocket);
        if (changed != null) {
            changed.teleportTo(island.getX() + 0.5D, ISLAND_Y + 2.0D, island.getZ() + 0.5D);
            changed.setYRot(0.0F);
            changed.setXRot(0.0F);
        }
        String ownerName = islandOwner.getGameProfile().getName();
        player.displayClientMessage(Component.literal(ownerId.equals(player.getUUID())
            ? "Добро пожаловать в своё подпространство."
            : "Ты прибыл на остров игрока " + ownerName + "."), true);
    }

    private static void returnToSavedPosition(net.minecraft.server.level.ServerPlayer player, MinecraftServer server, CompoundTag data) {
        if (!data.contains("return_dimension")) {
            player.displayClientMessage(Component.literal("Точка возвращения не найдена."), true);
            return;
        }
        ResourceLocation location = ResourceLocation.tryParse(data.getString("return_dimension"));
        if (location == null) {
            player.displayClientMessage(Component.literal("Не удалось определить измерение возвращения."), true);
            return;
        }
        ServerLevel destination = server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
        if (destination == null) {
            player.displayClientMessage(Component.literal("Измерение возвращения недоступно."), true);
            return;
        }
        data.remove("island_owner");
        data.remove("visit_owner");
        player.getPersistentData().put(TAG, data);
        Entity changed = player.changeDimension(destination);
        if (changed != null) {
            changed.teleportTo(data.getDouble("return_x"), data.getDouble("return_y"), data.getDouble("return_z"));
            changed.setYRot(data.getFloat("return_yaw"));
            changed.setXRot(data.getFloat("return_pitch"));
        }
    }

    private static void generateIsland(ServerLevel level, BlockPos origin) {
        // Each player gets a reproducible layout: random details differ, but the island footprint stays 64x64.
        for (int x = -32; x <= 32; x++) {
            for (int z = -32; z <= 32; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > 30.0D) continue;
                int edge = (int) Math.floor((30.0D - distance) / 5.0D);
                int depth = Math.max(4, Math.min(9, 4 + edge));
                BlockPos top = origin.offset(x, 0, z);
                level.setBlock(top, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int d = 1; d <= depth; d++) {
                    BlockState state = d <= 3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    level.setBlock(top.below(d), state, 3);
                }
            }
        }

        // A visible landmark near the center, leaving the spawn point clear.
        BlockPos heart = origin.offset(0, 0, 5);
        level.setBlock(heart.below(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
        level.setBlock(heart, Blocks.AMETHYST_BLOCK.defaultBlockState(), 3);
        level.setBlock(heart.above(), Blocks.SEA_LANTERN.defaultBlockState(), 3);

        Random random = new Random(level.getSeed() ^ origin.getX() * 341873128712L ^ origin.getZ() * 132897987541L);
        int trees = 3 + random.nextInt(4);
        for (int i = 0; i < trees; i++) {
            int x = random.nextInt(41) - 20;
            int z = random.nextInt(41) - 20;
            if (x * x + z * z < 100 || (x >= 5 && x <= 12 && Math.abs(z) <= 3)) continue;
            BlockPos base = origin.offset(x, 1, z);
            int trunkHeight = 3 + random.nextInt(3);
            for (int h = 0; h < trunkHeight; h++) {
                level.setBlock(base.above(h), Blocks.OAK_LOG.defaultBlockState(), 3);
            }
            BlockPos crown = base.above(trunkHeight - 1);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy) > 4) continue;
                        BlockPos leaf = crown.offset(dx, dy, dz);
                        if (level.isEmptyBlock(leaf)) {
                            level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }

        // Scatter small, deterministic patches of flowers and amethyst to make islands distinct.
        for (int i = 0; i < 28; i++) {
            int x = random.nextInt(49) - 24;
            int z = random.nextInt(49) - 24;
            if (x * x + z * z > 26 * 26 || x * x + z * z < 90) continue;
            if (x >= 5 && x <= 12 && Math.abs(z) <= 3) continue;
            BlockPos spot = origin.offset(x, 1, z);
            if (!level.isEmptyBlock(spot)) continue;
            BlockState decoration = switch (random.nextInt(5)) {
                case 0 -> Blocks.POPPY.defaultBlockState();
                case 1 -> Blocks.DANDELION.defaultBlockState();
                case 2 -> Blocks.AZURE_BLUET.defaultBlockState();
                case 3 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                default -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            };
            level.setBlock(spot, decoration, 3);
        }

        // The return gate is built into the island so the player can leave at any time.
        BlockPos gate = origin.offset(8, 0, 0);
        for (int width = 0; width < 4; width++) {
            for (int height = 0; height < 5; height++) {
                boolean border = width == 0 || width == 3 || height == 0 || height == 4;
                BlockPos pos = gate.offset(width, height, 0);
                level.setBlock(pos, border ? ModBlocks.SPATIAL_STONE.get().defaultBlockState()
                    : ModBlocks.VOID_PORTAL.get().defaultBlockState(), 3);
            }
        }
    }
}
