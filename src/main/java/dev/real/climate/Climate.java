package dev.real.climate;

import dev.real.climate.api.Season;
import dev.real.climate.api.WeatherEvent;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Climate {
    private static final Season[] SEASONS = Season.values();
    private static final Map<ResourceLocation, WeatherEvent> EVENTS = new TreeMap<>();
    private static final int PERIOD = 100;

    private Climate() {}

    static ClimateModel.Date date(Level level) {
        return ClimateModel.date(level.getDayTime(), RealClimate.seasonDays());
    }

    public static int year(Level level) { return date(level).year(); }
    public static int dayOfYear(Level level) { return date(level).dayOfYear(); }
    public static Season season(Level level) { return SEASONS[date(level).season()]; }

    private static long seed(Level level) {
        return level instanceof ServerLevel server ? server.getSeed() : 0;
    }

    private static boolean outdoor(Level level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.canSeeSky(pos)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
    }

    public static double angle(Level level, BlockPos pos) {
        return ClimateModel.windAngle(seed(level), pos.getX() >> 4, pos.getZ() >> 4, level.getDayTime());
    }

    public static double wind(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || !outdoor(level, pos)) return 0;
        return ClimateModel.windSpeed(seed(level), pos.getX() >> 4, pos.getZ() >> 4, level.getDayTime())
                * Math.max(0.25, 1 + pos.getY() / 256.0);
    }

    public static double clouds(Level level, BlockPos pos) {
        double cloud = ClimateModel.clouds(seed(level), pos.getX(), pos.getZ(), level.getDayTime());
        return rain(level, pos) > 0 ? Math.max(0.61, cloud) : cloud;
    }

    public static double temperatureC(Level level, BlockPos pos) {
        return ClimateModel.temperatureC(level.getBiome(pos).value().getBaseTemperature(),
                pos.getY(), level.getSeaLevel(), level.getDayTime(), RealClimate.seasonDays(), clouds(level, pos));
    }

    private static double downfall(Level level, BlockPos pos) {
        var biome = level.getBiome(pos).value().getModifiedClimateSettings();
        return biome.hasPrecipitation() ? biome.downfall() : 0;
    }

    public static double rain(Level level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return 0;
        if (!(level instanceof ServerLevel)) return level.getRainLevel(1);
        return ClimateModel.rain(seed(level), pos.getX(), pos.getZ(), level.getDayTime(),
                downfall(level, pos), RealClimate.seasonDays());
    }

    public static boolean isRain(Level level, BlockPos pos) {
        return outdoor(level, pos) && rain(level, pos) > 0 && temperatureC(level, pos) >= 0;
    }

    public static boolean isSnow(Level level, BlockPos pos) {
        return outdoor(level, pos) && rain(level, pos) > 0 && temperatureC(level, pos) < 0;
    }

    public static double rainfall(Level level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !outdoor(level, pos)) return 0;
        return recentRain(level, pos, 1) * 24;
    }

    public static double humidity(Level level, BlockPos pos) {
        double recent = recentRain(level, pos, 5);
        return Math.clamp(0.15 + 0.47 * downfall(level, pos) + 0.4 * recent + 0.25 * rain(level, pos), 0, 1);
    }

    private static double recentRain(Level level, BlockPos pos, int days) {
        if (level.dimension() != Level.OVERWORLD) return 0;
        long time = level.getDayTime(), seed = seed(level);
        double downfall = downfall(level, pos), accumulated = 0;
        int seasonDays = RealClimate.seasonDays(), samples = 24 * days;
        for (int i = 0; i < samples; i++) {
            long sample = time - (i * 1000L + 500);
            if (sample >= 0) accumulated += ClimateModel.rain(seed, pos.getX(), pos.getZ(), sample, downfall, seasonDays);
        }
        return accumulated / samples;
    }

    static void tick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % PERIOD != 0) return;
        double strength = 0;
        for (var player : level.players()) {
            float local = (float) rain(level, player.blockPosition());
            strength = Math.max(strength, local);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, local));
        }
        level.setRainLevel((float) strength);
        level.setThunderLevel(0);
        for (WeatherEvent event : weatherEvents()) event.onClimateTick(level);
    }

    public static void tickPrecipitation(ServerLevel level, BlockPos column) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (rain(level, top) <= 0 || level.isOutsideBuildHeight(top)) return;
        boolean snowing = temperatureC(level, top) < 0;
        BlockPos below = top.below();
        var surface = level.getBlockState(below);
        surface.getBlock().handlePrecipitation(surface, level, below,
                snowing ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN);
        if (!snowing || level.getBrightness(LightLayer.BLOCK, top) >= 10) return;
        int limit = Math.min(8, level.getGameRules().getInt(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT));
        if (limit <= 0) return;
        var state = level.getBlockState(top);
        if (state.is(Blocks.SNOW)) {
            int layers = state.getValue(SnowLayerBlock.LAYERS);
            if (layers < limit) {
                var next = state.setValue(SnowLayerBlock.LAYERS, layers + 1);
                Block.pushEntitiesUp(state, next, level, top);
                level.setBlockAndUpdate(top, next);
            }
        } else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, top)) {
            level.setBlockAndUpdate(top, Blocks.SNOW.defaultBlockState());
        }
    }

    private static synchronized java.util.List<WeatherEvent> weatherEvents() {
        return java.util.List.copyOf(EVENTS.values());
    }

    public static synchronized void register(ResourceLocation id, WeatherEvent event) {
        EVENTS.put(Objects.requireNonNull(id), Objects.requireNonNull(event));
    }
}
