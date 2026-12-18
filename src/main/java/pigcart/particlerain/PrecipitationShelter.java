package pigcart.particlerain;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import pigcart.particlerain.config.ParticleData;

/** Tick-only shelter guard for falling rain and snow. No per-frame or vertical scans of its own. */
public final class PrecipitationShelter {
    private long revision = Long.MIN_VALUE;
    private int x;
    private int z;
    private int surfaceHeight;
    private boolean loaded;

    private PrecipitationShelter() {}

    public static PrecipitationShelter forParticle(ClientLevel level, ParticleData data, BlockPos spawnPos) {
        if (level == null || data.spawnPos != ParticleData.SpawnPos.SKY) return null;
        if (!data.precipitation.contains(Biome.Precipitation.RAIN)
                && !data.precipitation.contains(Biome.Precipitation.SNOW)) return null;
        // A custom particle configured for both dry and wet biomes should not
        // lose its dry-weather dust behavior.
        if (data.precipitation.contains(Biome.Precipitation.NONE)
                && WeatherRules.precipitationAt(level, level.getBiome(spawnPos), spawnPos) == Biome.Precipitation.NONE) {
            return null;
        }
        return new PrecipitationShelter();
    }

    public boolean isSheltered(ClientLevel level, BlockPos pos) {
        if (revision != ParticleSpawner.heightCacheRevision() || x != pos.getX() || z != pos.getZ()) {
            x = pos.getX();
            z = pos.getZ();
            loaded = level.isLoaded(pos);
            if (loaded) surfaceHeight = ParticleSpawner.getHeight(level, x, z);
            // getHeight can invalidate the shared cache while refreshing it.
            revision = ParticleSpawner.heightCacheRevision();
        }
        // The surface is the first air block. Let rain touch the surface block
        // (including slabs) and use normal contact animations there, but do not
        // let its center travel below that block into the space under the roof.
        return !loaded || pos.getY() < surfaceHeight - 1;
    }
}
