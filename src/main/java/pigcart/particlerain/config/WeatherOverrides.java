package pigcart.particlerain.config;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import pigcart.particlerain.ParticleRain;
import pigcart.particlerain.VersionUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Client-side visual and audio rules. Empty lists preserve vanilla biome precipitation. */
public final class WeatherOverrides {
    //? if forge {
    /*public boolean preserveDimensionWeather = true;
    *///?}
    public ArrayList<String> forceRainBiomes = new ArrayList<>();
    public ArrayList<String> forceSnowBiomes = new ArrayList<>();
    public ArrayList<String> disabledBiomes = new ArrayList<>();
    public ArrayList<String> disabledDimensions = new ArrayList<>();

    private transient BiomeMatcher rain = BiomeMatcher.EMPTY;
    private transient BiomeMatcher snow = BiomeMatcher.EMPTY;
    private transient BiomeMatcher disabled = BiomeMatcher.EMPTY;
    private transient Set<ResourceLocation> dimensions = Set.of();
    private transient Object revision = new Object();

    public void populateInternalLists() {
        if (forceRainBiomes == null) forceRainBiomes = new ArrayList<>();
        if (forceSnowBiomes == null) forceSnowBiomes = new ArrayList<>();
        if (disabledBiomes == null) disabledBiomes = new ArrayList<>();
        if (disabledDimensions == null) disabledDimensions = new ArrayList<>();

        rain = BiomeMatcher.compile(forceRainBiomes, "forceRainBiomes");
        snow = BiomeMatcher.compile(forceSnowBiomes, "forceSnowBiomes");
        disabled = BiomeMatcher.compile(disabledBiomes, "disabledBiomes");
        Set<ResourceLocation> ids = new HashSet<>();
        for (String entry : disabledDimensions) {
            if (entry == null || entry.isBlank()) continue;
            ResourceLocation id = VersionUtil.parseId(entry.trim());
            if (id != null) ids.add(id);
            else ParticleRain.LOGGER.warn("Ignoring invalid weather rule in disabledDimensions: {}", entry);
        }
        dimensions = Set.copyOf(ids);
        revision = new Object();
    }

    /** Changes whenever the config is saved/reloaded so existing particles recheck exclusions. */
    public Object revision() {
        return revision;
    }

    public boolean hasPrecipitationOverrides() {
        return !rain.isEmpty() || !snow.isEmpty();
    }

    public boolean hasBiomeExclusions() {
        return !disabled.isEmpty();
    }

    public boolean hasExclusions() {
        return hasBiomeExclusions() || !dimensions.isEmpty();
    }

    public boolean isDimensionDisabled(ResourceLocation dimension) {
        return dimensions.contains(dimension);
    }

    public boolean isBiomeDisabled(Holder<Biome> biome) {
        return disabled.matches(biome);
    }

    public Biome.Precipitation forcedPrecipitation(Holder<Biome> biome) {
        if (rain.matches(biome)) return Biome.Precipitation.RAIN;
        if (snow.matches(biome)) return Biome.Precipitation.SNOW;
        return null;
    }

    private record BiomeMatcher(List<ResourceLocation> ids, List<TagKey<Biome>> tags) {
        static final BiomeMatcher EMPTY = new BiomeMatcher(List.of(), List.of());

        static BiomeMatcher compile(List<String> entries, String name) {
            if (entries.isEmpty()) return EMPTY;
            Set<ResourceLocation> ids = new HashSet<>();
            Set<TagKey<Biome>> tags = new HashSet<>();
            for (String entry : entries) {
                if (entry == null || entry.isBlank()) continue;
                String value = entry.trim();
                boolean tag = value.startsWith("#");
                ResourceLocation id = VersionUtil.parseId(tag ? value.substring(1) : value);
                if (id == null) {
                    ParticleRain.LOGGER.warn("Ignoring invalid weather rule in {}: {}", name, entry);
                } else if (tag) {
                    tags.add(TagKey.create(Registries.BIOME, id));
                } else {
                    ids.add(id);
                }
            }
            return new BiomeMatcher(List.copyOf(ids), List.copyOf(tags));
        }

        boolean isEmpty() {
            return ids.isEmpty() && tags.isEmpty();
        }

        boolean matches(Holder<Biome> biome) {
            for (int i = 0; i < ids.size(); ++i) {
                if (biome.is(ids.get(i))) return true;
            }
            for (int i = 0; i < tags.size(); ++i) {
                if (biome.is(tags.get(i))) return true;
            }
            return false;
        }
    }
}
