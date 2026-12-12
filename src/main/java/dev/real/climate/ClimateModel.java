package dev.real.climate;

final class ClimateModel {
    static final long DAY = 24_000;
    static final double TURN = 2 * Math.PI;
    private static final int REGION = 256;
    private static final double[] SEASON_TEMPERATURE = {0, 12, 0, -12};
    private static final double[] SEASON_RAIN = {1.12, 0.85, 1.15, 0.75};

    record Date(int year, int season, int day, int dayOfYear) {}

    private ClimateModel() {}

    static Date date(long tick, int seasonDays) {
        long days = Math.max(0, tick) / DAY;
        int yearLength = seasonDays * 4;
        int dayOfYear = (int) (days % yearLength);
        return new Date((int) Math.min(Integer.MAX_VALUE, 1 + days / yearLength),
                dayOfYear / seasonDays, dayOfYear % seasonDays + 1, dayOfYear + 1);
    }

    static double windAngle(long seed, int cx, int cz, long tick) {
        double prevailing = TURN * random(seed, 0, 0, 0);
        double local = (random(seed + 77, cx, cz, 0) - 0.5) * Math.toRadians(12);
        return (prevailing + local + noise(seed + 17, cx, cz, tick) * Math.toRadians(24) + TURN) % TURN;
    }

    static double windSpeed(long seed, int cx, int cz, long tick) {
        return 1.5 + 7 * noise(seed + 12, cx, cz, tick);
    }

    static double clouds(long seed, int x, int z, long tick) {
        return noise(seed + 701, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION), tick);
    }

    static double rain(long seed, int x, int z, long tick, double downfall, int seasonDays) {
        if (downfall <= 0) return 0;
        long interval = Math.floorDiv(tick, 3 * DAY);
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int ix = rx + dx, iz = rz + dz;
                long start = interval * 3 * DAY;
                int days = 1 + (int) (3 * random(seed + 301, ix, iz, interval));
                double progress = (tick - start) / (double) (days * DAY);
                if (progress < 0 || progress >= 1) continue;
                if (random(seed + 701, ix, iz, interval) <= 0.6
                        || random(seed + 901, ix, iz, interval) > downfall
                        * SEASON_RAIN[date(start, seasonDays).season()]) continue;
                double radius = 64 + 192 * random(seed + 191, ix, iz, interval);
                double angle = windAngle(seed, ix, iz, start);
                double cx = (ix + 0.5) * REGION + 36 * progress * Math.cos(angle);
                double cz = (iz + 0.5) * REGION + 36 * progress * Math.sin(angle);
                double dxp = x - cx, dzp = z - cz;
                double strength = Math.max(0, 1 - Math.sqrt(dxp * dxp + dzp * dzp) / radius);
                double fade = Math.clamp(Math.min(progress, 1 - progress) * 96, 0.08, 1);
                best = Math.max(best, strength * fade);
            }
        }
        return best;
    }

    static double temperatureC(double biome, int height, int seaLevel, long tick, int days, double clouds) {
        double noon = Math.cos((Math.floorMod(tick, DAY) - 6000) * TURN / DAY);
        return biome * 30 - 5 - (height - seaLevel) * 0.0065
                + SEASON_TEMPERATURE[date(tick, days).season()] + noon * (7 - 3 * clouds);
    }

    private static double noise(long seed, int x, int z, long tick) {
        long day = Math.floorDiv(tick, DAY);
        double fraction = Math.floorMod(tick, DAY) / (double) DAY;
        double t = fraction * fraction * (3 - 2 * fraction);
        double a = random(seed, x, z, day), b = random(seed, x, z, day + 1);
        return a + (b - a) * t;
    }

    private static double random(long seed, int x, int z, long time) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L) ^ (time * 0x94D049BB133111EBL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
