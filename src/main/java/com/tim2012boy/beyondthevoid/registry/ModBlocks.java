package com.tim2012boy.beyondthevoid.registry;

import com.tim2012boy.beyondthevoid.BeyondTheVoid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, BeyondTheVoid.MOD_ID);

    public static final RegistryObject<Block> SPATIAL_STONE = BLOCKS.register("spatial_stone",
        () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .strength(5.0F, 1200.0F)
            .sound(SoundType.DEEPSLATE_BRICKS)));

    public static final RegistryObject<Block> VOID_PORTAL = BLOCKS.register("void_portal",
        () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .strength(-1.0F, 3600000.0F)
            .noCollission()
            .noOcclusion()
            .lightLevel(state -> 12)
            .sound(SoundType.GLASS)));

    private ModBlocks() {}
}
