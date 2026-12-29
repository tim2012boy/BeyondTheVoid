package com.tim2012boy.beyondthevoid.events;

import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import com.tim2012boy.beyondthevoid.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "beyondthevoid")
public final class PortalActivationHandler {
    private PortalActivationHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        if (!held.is(ModItems.POCKET_HEART.get())) return;

        Level level = event.getLevel();
        if (level.isClientSide) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        Frame frame = findFrame(level, event.getPos());
        if (frame == null) {
            player.displayClientMessage(Component.literal("Рядом нет полной рамки из пространственного камня 4×5."), true);
            return;
        }

        for (int width = 1; width <= 2; width++) {
            for (int height = 1; height <= 3; height++) {
                level.setBlock(frame.at(width, height), ModBlocks.VOID_PORTAL.get().defaultBlockState(), 3);
            }
        }

        if (!player.getAbilities().instabuild) held.shrink(1);
        player.displayClientMessage(Component.literal("Портал в пустоту активирован."), true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static Frame findFrame(Level level, BlockPos clicked) {
        Direction.Axis[] axes = {Direction.Axis.X, Direction.Axis.Z};
        for (Direction.Axis axis : axes) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -4; dy <= 1; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        Frame candidate = new Frame(clicked.offset(dx, dy, dz), axis);
                        if (isValidFrame(level, candidate)) return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isValidFrame(Level level, Frame frame) {
        for (int width = 0; width < 4; width++) {
            for (int height = 0; height < 5; height++) {
                boolean border = width == 0 || width == 3 || height == 0 || height == 4;
                BlockPos pos = frame.at(width, height);
                if (border) {
                    if (!level.getBlockState(pos).is(ModBlocks.SPATIAL_STONE.get())) return false;
                } else if (!level.isEmptyBlock(pos)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static final class Frame {
        private final BlockPos bottomLeft;
        private final Direction.Axis axis;

        private Frame(BlockPos bottomLeft, Direction.Axis axis) {
            this.bottomLeft = bottomLeft;
            this.axis = axis;
        }

        private BlockPos at(int width, int height) {
            return axis == Direction.Axis.X
                ? bottomLeft.offset(width, height, 0)
                : bottomLeft.offset(0, height, width);
        }
    }
}
