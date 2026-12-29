package com.tim2012boy.beyondthevoid;
import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import com.tim2012boy.beyondthevoid.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
@Mod(BeyondTheVoid.MOD_ID)
public class BeyondTheVoid {
    public static final String MOD_ID = "beyondthevoid";
    public BeyondTheVoid() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
    }
}
