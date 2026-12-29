package com.tim2012boy.beyondthevoid.events;

import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Protects another player's island from visitor modifications. */
@Mod.EventBusSubscriber(modid = "beyondthevoid")
public final class IslandProtectionHandler {
    private static final String ROOT = "BeyondTheVoid";
    private static final String POCKET_DIMENSION = "beyondthevoid:pocket";

    private IslandProtectionHandler() {}

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!isPocket(player.level())) return;
        if (!mayBuild(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof ServerPlayer player)) return;
        if (!isPocket(player.level())) return;
        if (!mayBuild(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isPocket(player.level())) return;
        // Visitors must always be able to use the return portal.
        if (event.getLevel().getBlockState(event.getPos()).is(ModBlocks.VOID_PORTAL.get())) return;
        if (!mayBuild(player)) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    private static boolean isPocket(Level level) {
        return level.dimension().location().toString().equals(POCKET_DIMENSION);
    }

    private static boolean mayBuild(ServerPlayer player) {
        CompoundTag data = player.getPersistentData().getCompound(ROOT);
        String ownerId = data.getString("island_owner");
        // Fail closed: no ownership marker means no building privileges here.
        return !ownerId.isEmpty() && ownerId.equals(player.getUUID().toString());
    }
}
