package dev.real.climate;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("real_climate")
public final class RealClimate {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("real_climate");
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("real_climate");
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue DAYS;

    static {
        var config = new ModConfigSpec.Builder();
        DAYS = config.comment("Days in each of the four seasons").defineInRange("seasonDays", 28, 2, 365);
        SPEC = config.build();
    }

    static int seasonDays() { return SPEC.isLoaded() ? DAYS.get() : 28; }

    public RealClimate(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
        for (Reading reading : Reading.values()) {
            if (reading == Reading.WIND || reading == Reading.RAIN) {
                var block = BLOCKS.registerBlock(reading.path, properties -> new WeatherStation(properties, reading),
                        BlockBehaviour.Properties.of().strength(1).noOcclusion());
                ITEMS.registerSimpleBlockItem(reading.path, block);
            } else {
                ITEMS.registerItem(reading.path, properties -> new WeatherInstrument(properties, reading),
                        new Item.Properties().stacksTo(1));
            }
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
                ITEMS.getEntries().forEach(entry -> event.accept(entry.get()));
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) Climate.tick(level);
        });
    }
}
