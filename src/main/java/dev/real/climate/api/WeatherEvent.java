package dev.real.climate.api;

import net.minecraft.server.level.ServerLevel;

@FunctionalInterface
public interface WeatherEvent {
    void onClimateTick(ServerLevel level);
}
