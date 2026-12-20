package com.neonstrip;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import com.neonstrip.network.NetworkHandler;

@Mod(NeonStripMod.MODID)
public class NeonStripMod {
    public static final String MODID = "neonstrip";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);

    public static final RegistryObject<Block> NEON_STRIP = BLOCKS.register("neon_strip", NeonStripBlock::new);

    public static final RegistryObject<Item> NEON_STRIP_ITEM = ITEMS.register("neon_strip",
            () -> new NeonStripItem(NEON_STRIP.get(), new Item.Properties()));

    public static final RegistryObject<Item> REMOTE = ITEMS.register("neon_remote",
            () -> new RemoteItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<NeonStripBlockEntity>> NEON_STRIP_BE =
            BLOCK_ENTITIES.register("neon_strip",
                    () -> BlockEntityType.Builder.of(NeonStripBlockEntity::new, NEON_STRIP.get()).build(null));

    public NeonStripMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::addCreative);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(NEON_STRIP_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(REMOTE);
        }
    }
}
