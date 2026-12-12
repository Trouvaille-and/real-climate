package dev.real.climate;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

enum Reading {
    CALENDAR("calendar"), WIND("wind_vane"), RAIN("rain_gauge"),
    TEMPERATURE("thermometer"), HUMIDITY("hygrometer");

    final String path;

    Reading(String path) { this.path = path; }

    Component message(Level level, BlockPos pos) {
        return switch (this) {
            case CALENDAR -> {
                var date = Climate.date(level);
                yield Component.translatable("real_climate.calendar", date.year(),
                        Component.translatable("real_climate.season." + date.season()), date.day());
            }
            case WIND -> {
                double speed = Climate.wind(level, pos);
                int azimuth = (int) Math.round(Math.toDegrees(Climate.angle(level, pos))) % 360;
                yield speed == 0 ? Component.translatable("real_climate.calm")
                        : Component.translatable("real_climate.wind", azimuth, decimal(speed));
            }
            case RAIN -> Component.translatable("real_climate.rain", decimal(Climate.rainfall(level, pos)),
                    decimal(Climate.rain(level, pos) * 100));
            case TEMPERATURE -> Component.translatable("real_climate.temperature", decimal(Climate.temperatureC(level, pos)));
            case HUMIDITY -> Component.translatable("real_climate.humidity", decimal(Climate.humidity(level, pos) * 100));
        };
    }

    private static String decimal(double value) { return String.format(Locale.ROOT, "%.1f", value); }
}
