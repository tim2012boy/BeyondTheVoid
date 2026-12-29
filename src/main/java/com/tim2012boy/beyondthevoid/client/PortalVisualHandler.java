package com.tim2012boy.beyondthevoid.client;

import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Adds lightweight purple particles around nearby portal blocks on the client. */
@Mod.EventBusSubscriber(modid = "beyondthevoid", value = Dist.CLIENT)
public final class PortalVisualHandler {
    private static int tickCounter;
    private PortalVisualHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++tickCounter % 4 != 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player player = minecraft.player;
        if (level == null || player == null) return;

        BlockPos center = player.blockPosition();
        for (int x = -8; x <= 8; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -8; z <= 8; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    if (!level.getBlockState(pos).is(ModBlocks.VOID_PORTAL.get())) continue;
                    if (level.random.nextInt(5) != 0) continue;
                    double px = pos.getX() + 0.2D + level.random.nextDouble() * 0.6D;
                    double py = pos.getY() + 0.2D + level.random.nextDouble() * 0.6D;
                    double pz = pos.getZ() + 0.2D + level.random.nextDouble() * 0.6D;
                    double vx = (level.random.nextDouble() - 0.5D) * 0.025D;
                    double vy = level.random.nextDouble() * 0.035D;
                    double vz = (level.random.nextDouble() - 0.5D) * 0.025D;
                    level.addParticle(ParticleTypes.PORTAL, px, py, pz, vx, vy, vz);
                }
            }
        }
    }
}
