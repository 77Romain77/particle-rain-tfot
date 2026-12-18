package pigcart.particlerain;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import pigcart.particlerain.config.WeatherOverrides;

import static pigcart.particlerain.config.ConfigManager.getConfig;

/** Single source of truth for Particle Rain's local weather effects. Never changes server weather. */
public final class WeatherRules {
    private static boolean cameraWasDisabled;
    private static final String[] WEATHER_SOUNDS = {
            "weather.rain", "weather.rain.above", "weather.snow", "weather.snow.above",
            "weather.sandstorm", "weather.sandstorm.above"
    };

    private WeatherRules() {}

    public static void onLevelChanged() {
        cameraWasDisabled = false;
        stopWeatherSounds();
    }

    public static void updateCamera(Level level, BlockPos pos) {
        boolean disabled = isDisabled(level, pos);
        if (disabled && !cameraWasDisabled) stopWeatherSounds();
        cameraWasDisabled = disabled;
    }

    private static void stopWeatherSounds() {
        // Only these weather events; never stop the entire WEATHER category or other mods' sounds.
        Minecraft client = Minecraft.getInstance();
        client.getSoundManager().stop(VersionUtil.getMcId(WEATHER_SOUNDS[0]), SoundSource.WEATHER);
        client.getSoundManager().stop(VersionUtil.getMcId(WEATHER_SOUNDS[1]), SoundSource.WEATHER);
        for (int i = 2; i < WEATHER_SOUNDS.length; ++i) {
            client.getSoundManager().stop(VersionUtil.getId(WEATHER_SOUNDS[i]), SoundSource.WEATHER);
        }
    }

    public static WeatherOverrides options() {
        return getConfig().weatherOverrides;
    }

    public static boolean isDimensionDisabled(Level level) {
        return options().isDimensionDisabled(VersionUtil.getKeyId(level.dimension()));
    }

    public static boolean isBiomeDisabled(Holder<Biome> biome) {
        return options().isBiomeDisabled(biome);
    }

    public static boolean isDisabled(Level level, BlockPos pos) {
        WeatherOverrides rules = options();
        return rules.isDimensionDisabled(VersionUtil.getKeyId(level.dimension()))
                || (rules.hasBiomeExclusions() && rules.isBiomeDisabled(level.getBiome(pos)));
    }

    /**
     * Precipitation type only; callers still depend on the actual world rain/thunder level.
     * Disabled locations must be skipped entirely, not treated as dry biomes (dust/wind).
     */
    public static Biome.Precipitation precipitationAt(Level level, Holder<Biome> biome, BlockPos pos) {
        Biome.Precipitation forced = options().forcedPrecipitation(biome);
        return forced != null ? forced : VersionUtil.getPrecipitationAt(level, biome, pos);
    }
}
