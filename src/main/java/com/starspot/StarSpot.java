package com.starspot;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(StarSpot.MODID)
public class StarSpot {
    public static final String MODID = "starspot";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredBlock<InstrumentBlock> RADIO = BLOCKS.register("radio_receiver",
            () -> new InstrumentBlock(BlockBehaviour.Properties.of().strength(1.5F), true));
    public static final DeferredBlock<InstrumentBlock> OPTICAL = BLOCKS.register("optical_telescope",
            () -> new InstrumentBlock(BlockBehaviour.Properties.of().strength(1.5F), false));
    public static final DeferredItem<?> RADIO_ITEM = ITEMS.registerSimpleBlockItem("radio_receiver", RADIO);
    public static final DeferredItem<?> OPTICAL_ITEM = ITEMS.registerSimpleBlockItem("optical_telescope", OPTICAL);
    public static final DeferredItem<Item> PROBE = ITEMS.registerSimpleItem("space_probe");

    public StarSpot(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Net::register);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(RADIO_ITEM.get());
                e.accept(OPTICAL_ITEM.get());
                e.accept(PROBE.get());
            }
        });
    }
}
