package dev.real.climate.mixin;

import dev.real.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelRainMixin {
    @Inject(method = "isRainingAt", at = @At("HEAD"), cancellable = true)
    private void realClimate$localRain(BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof ServerLevel level && level.dimension() == Level.OVERWORLD)
            callback.setReturnValue(Climate.isRain(level, pos));
    }
}
