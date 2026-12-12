package dev.real.climate;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class WeatherInstrument extends Item {
    private final Reading reading;

    WeatherInstrument(Properties properties, Reading reading) {
        super(properties);
        this.reading = reading;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) player.displayClientMessage(reading.message(level, player.blockPosition()), true);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
