package pigcart.particlerain;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import org.joml.Vector3f;
import pigcart.particlerain.compat.WindLinkCompat;
import pigcart.particlerain.config.ParticleData;
import pigcart.particlerain.mixin.access.ParticleAccessor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class WindManager {

    private static final int MAX_TICKS = 6000;

    private static final List<Tracked> TRACKED = new ArrayList<>();
    private static final BlockPos.MutableBlockPos CHECK_POS = new BlockPos.MutableBlockPos();

    private static class Tracked {
        final Particle particle;
        final ParticleData data;
        final boolean externalWind;
        final PrecipitationShelter shelter;
        int ticks;
        long lastBlockPos;
        Object lastCheckedWeatherRules;

        Tracked(Particle particle, ParticleData data, boolean externalWind, PrecipitationShelter shelter) {
            this.particle = particle;
            this.data = data;
            this.externalWind = externalWind;
            this.shelter = shelter;
        }
    }

    private WindManager() {}

    public static void track(Particle particle, ParticleData data) {
        boolean externalWind = WindLinkCompat.alreadyDrives(particle);
        if (!externalWind) applySpawnWind(particle, data, Minecraft.getInstance().level);
        // Keep ownership of registered particles even when WindLink drives their movement.
        // This lets us remove only Particle Rain's effects upon entering an excluded biome.
        ParticleAccessor position = (ParticleAccessor) particle;
        CHECK_POS.set(position.getX(), position.getY(), position.getZ());
        var shelter = PrecipitationShelter.forParticle(Minecraft.getInstance().level, data, CHECK_POS);
        TRACKED.add(new Tracked(particle, data, externalWind, shelter));
    }

    public static void tick(ClientLevel level) {
        if (TRACKED.isEmpty()) return;
        var rules = WeatherRules.options();
        boolean checkExclusions = rules.hasExclusions();
        Iterator<Tracked> iterator = TRACKED.iterator();
        while (iterator.hasNext()) {
            Tracked tracked = iterator.next();
            if (!tracked.particle.isAlive() || ++tracked.ticks > MAX_TICKS) {
                iterator.remove();
                continue;
            }
            if (checkExclusions || tracked.shelter != null) {
                ParticleAccessor position = (ParticleAccessor) tracked.particle;
                CHECK_POS.set(position.getX(), position.getY(), position.getZ());
            }
            if (tracked.shelter != null && tracked.shelter.isSheltered(level, CHECK_POS)) {
                tracked.particle.remove();
                iterator.remove();
                continue;
            }
            if (checkExclusions) {
                long blockPos = CHECK_POS.asLong();
                if (tracked.lastCheckedWeatherRules != rules.revision() || tracked.lastBlockPos != blockPos) {
                    if (WeatherRules.isDisabled(level, CHECK_POS)) {
                        tracked.particle.remove();
                        iterator.remove();
                        continue;
                    }
                    tracked.lastCheckedWeatherRules = rules.revision();
                    tracked.lastBlockPos = blockPos;
                }
            }
            if (!tracked.externalWind) applyWind(tracked.particle, tracked.data, level);
        }
    }

    public static void clear() {
        TRACKED.clear();
    }

    public static float windMultiplier(ClientLevel level, ParticleData data) {
        return level != null && level.isThundering() ? data.stormWindStrength : data.windStrength;
    }

    public static void applyWind(Particle particle, ParticleData data, ClientLevel level) {
        ParticleAccessor p = (ParticleAccessor) particle;
        Vector3f target = windLinkTarget(level, data, p.getX(), p.getY(), p.getZ());
        if (target != null) {
            float couple = WindLinkCompat.couple(data.id);
            if (couple > 0) {
                p.setXd(p.getXd() + (target.x - p.getXd()) * couple);
                p.setZd(p.getZd() + (target.z - p.getZd()) * couple);
                return;
            }
        }
        float multiplier = windMultiplier(level, data);
        if (multiplier == 0) return;
        Vector3f wind = ParticleRain.getWind(p.getX(), p.getY(), p.getZ()).mul(multiplier);
        p.setXd(p.getXd() + wind.x);
        p.setZd(p.getZd() + wind.z);
    }

    public static void applySpawnWind(Particle particle, ParticleData data, ClientLevel level) {
        ParticleAccessor p = (ParticleAccessor) particle;
        Vector3f target = windLinkTarget(level, data, p.getX(), p.getY(), p.getZ());
        if (target != null) {
            p.setXd(p.getXd() + target.x);
            p.setZd(p.getZd() + target.z);
            return;
        }
        float multiplier = windMultiplier(level, data);
        if (multiplier == 0) return;
        Vector3f wind = ParticleRain.getWind(p.getX(), p.getY(), p.getZ()).mul(multiplier * 10);
        p.setXd(p.getXd() + wind.x);
        p.setZd(p.getZd() + wind.z);
    }

    private static Vector3f windLinkTarget(ClientLevel level, ParticleData data, double x, double y, double z) {
        if (!WindLinkCompat.isDriving()) return null;
        if (windMultiplier(level, data) == 0) return null;
        return WindLinkCompat.target(level, x, y, z, data.id);
    }
}
