package com.tim2012boy.beyondthevoid.registry;
import com.tim2012boy.beyondthevoid.BeyondTheVoid;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BeyondTheVoid.MOD_ID);
    public static final RegistryObject<Item> SPATIAL_STONE = ITEMS.register("spatial_stone", () -> new BlockItem(ModBlocks.SPATIAL_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ETHER_DUST = item("ether_dust");
    public static final RegistryObject<Item> VOID_SHARD = item("void_shard");
    public static final RegistryObject<Item> SPACE_CORE = item("space_core");
    public static final RegistryObject<Item> ANCIENT_RUNE = item("ancient_rune");
    public static final RegistryObject<Item> POCKET_HEART = item("pocket_heart");
    private static RegistryObject<Item> item(String name) { return ITEMS.register(name, () -> new Item(new Item.Properties())); }
    private ModItems() {}
}
