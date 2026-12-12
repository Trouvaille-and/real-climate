package dev.real.climate.api;

import dev.real.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** World climate queries. Live weather and the world seed are authoritative on the server. */
public final class ClimateApi {
    private ClimateApi() {}

    public static int dayOfYear(Level level) { return Climate.dayOfYear(level); }
    public static int year(Level level) { return Climate.year(level); }
    public static Season season(Level level) { return Climate.season(level); }
    public static double windSpeed(Level level, BlockPos pos) { return Climate.wind(level, pos); }
    public static double windAngle(Level level, BlockPos pos) { return Climate.angle(level, pos); }
    public static double cloudCover(Level level, BlockPos pos) { return Climate.clouds(level, pos); }
    public static double cloudCover(Level level) { return cloudCover(level, level.getSharedSpawnPos()); }
    public static double rainIntensity(Level level, BlockPos pos) { return Climate.rain(level, pos); }
    public static double baseTemperatureK(Level level, BlockPos pos) { return Climate.temperatureC(level, pos) + 273.15; }
    public static boolean isRainingAt(Level level, BlockPos pos) { return Climate.isRain(level, pos); }
    public static boolean isSnowingAt(Level level, BlockPos pos) { return Climate.isSnow(level, pos); }
    public static double precipitationLastDayMm(Level level, BlockPos pos) { return Climate.rainfall(level, pos); }
    public static double relativeHumidity01(Level level, BlockPos pos) { return Climate.humidity(level, pos); }
    public static void registerWeatherEvent(ResourceLocation id, WeatherEvent event) { Climate.register(id, event); }
}
