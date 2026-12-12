package dev.real.climate.mixin;

import dev.real.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class VanillaWeatherMixin {
    @Inject(method = "advanceWeatherCycle", at = @At("HEAD"), cancellable = true)
    private void realClimate$ownWeather(CallbackInfo callback) {
        if (((ServerLevel) (Object) this).dimension() == Level.OVERWORLD) callback.cancel();
    }

    @Inject(method = "tickPrecipitation", at = @At("HEAD"), cancellable = true)
    private void realClimate$placeLocalPrecipitation(BlockPos pos, CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (level.dimension() == Level.OVERWORLD) {
            Climate.tickPrecipitation(level, pos);
            callback.cancel();
        }
    }
}
