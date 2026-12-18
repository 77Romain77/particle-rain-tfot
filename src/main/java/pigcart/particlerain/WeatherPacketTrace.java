//? if forge {
/*package pigcart.particlerain;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

// Bounded, client-thread-only diagnostic. Nothing is logged until the player requests a dump.
public final class WeatherPacketTrace {
    private static final int MAX_VISITS = 8;
    private static final int FIRST_PACKETS = 12;
    private static final int LAST_PACKETS = 12;
    private static final ArrayDeque<Visit> visits = new ArrayDeque<>();
    private static long sessionStart;

    private WeatherPacketTrace() {}

    public static void login(ClientLevel level) {
        visits.clear();
        sessionStart = System.nanoTime();
        visit("LOGIN", level);
    }

    public static void dimensionChanged(ClientLevel previous, ClientLevel next, boolean carried) {
        visit("DIMENSION from " + dimension(previous) + " [" + snapshot(previous)
                + "], carried=" + carried, next);
    }

    private static void visit(String reason, ClientLevel level) {
        if (visits.isEmpty()) sessionStart = System.nanoTime();
        if (visits.size() == MAX_VISITS) visits.removeFirst();
        visits.addLast(new Visit(reason, dimension(level), snapshot(level), elapsedMs()));
    }

    public static Observation incoming(ClientLevel level, ClientboundGameEventPacket packet) {
        Kind kind = kind(packet);
        if (kind == null) return null;
        Visit visit = visits.peekLast();
        if (visit == null || !visit.dimension.equals(dimension(level))) {
            visit("UNTRACKED WORLD", level);
            visit = visits.peekLast();
        }
        Observation observation = new Observation(++visit.total, elapsedMs(), kind,
                packet.getParam(), snapshot(level));
        visit.counts.merge(kind, 1, Integer::sum);
        visit.firstByKind.putIfAbsent(kind, observation);
        visit.lastByKind.put(kind, observation);
        if (visit.first.size() < FIRST_PACKETS) {
            visit.first.add(observation);
        } else {
            if (visit.last.size() == LAST_PACKETS) visit.last.removeFirst();
            visit.last.addLast(observation);
        }
        return observation;
    }

    public static void handled(Observation observation, ClientLevel level) {
        if (observation != null) observation.after = snapshot(level);
    }

    public static String summary() {
        Visit visit = visits.peekLast();
        return visit == null ? "Weather packets: no trace" : "Weather packets: " + visit.countsText();
    }

    public static void dump(ClientLevel level) {
        ParticleRain.LOGGER.info("--- Particle Rain weather packet trace ---");
        for (Visit visit : visits) {
            ParticleRain.LOGGER.info("+{}ms {} -> {} [{}]", visit.time, visit.reason, visit.dimension, visit.initial);
            ParticleRain.LOGGER.info("  Counts: {}", visit.countsText());
            for (Kind kind : Kind.values()) {
                Observation first = visit.firstByKind.get(kind);
                Observation last = visit.lastByKind.get(kind);
                if (first != null) {
                    ParticleRain.LOGGER.info("  First {}: {}", kind, first);
                    if (last != first) ParticleRain.LOGGER.info("  Last {}: {}", kind, last);
                }
            }
            visit.first.forEach(packet -> ParticleRain.LOGGER.info("  {}", packet));
            int omitted = visit.total - visit.first.size() - visit.last.size();
            if (omitted > 0) ParticleRain.LOGGER.info("  ... {} intermediate packets omitted ...", omitted);
            visit.last.forEach(packet -> ParticleRain.LOGGER.info("  {}", packet));
        }
        ParticleRain.LOGGER.info("LIVE {} [{}]", dimension(level), snapshot(level));
        ParticleRain.LOGGER.info("--- End Particle Rain weather packet trace ---");
    }

    private static long elapsedMs() {
        return (System.nanoTime() - sessionStart) / 1_000_000L;
    }

    private static String dimension(ClientLevel level) {
        return level == null ? "(none)" : level.dimension().location().toString();
    }

    private static String snapshot(ClientLevel level) {
        return level == null ? "(none)" : "flag=" + level.getLevelData().isRaining()
                + " rain=" + level.getRainLevel(1.0F) + " thunder=" + level.thunderLevel;
    }

    private static Kind kind(ClientboundGameEventPacket packet) {
        var event = packet.getEvent();
        if (event == ClientboundGameEventPacket.START_RAINING) return Kind.START;
        if (event == ClientboundGameEventPacket.STOP_RAINING) return Kind.STOP;
        if (event == ClientboundGameEventPacket.RAIN_LEVEL_CHANGE) return Kind.RAIN_LEVEL;
        if (event == ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE) return Kind.THUNDER_LEVEL;
        return null;
    }

    private enum Kind { START, STOP, RAIN_LEVEL, THUNDER_LEVEL }

    public static final class Observation {
        private final int index;
        private final long time;
        private final Kind kind;
        private final float parameter;
        private final String before;
        private String after = "(handler did not complete)";

        private Observation(int index, long time, Kind kind, float parameter, String before) {
            this.index = index;
            this.time = time;
            this.kind = kind;
            this.parameter = parameter;
            this.before = before;
        }

        @Override
        public String toString() {
            return "#" + index + " +" + time + "ms " + kind + "(" + parameter + ") "
                    + "[" + before + "] -> [" + after + "]";
        }
    }

    private static final class Visit {
        private final String reason;
        private final String dimension;
        private final String initial;
        private final long time;
        private int total;
        private final EnumMap<Kind, Integer> counts = new EnumMap<>(Kind.class);
        private final EnumMap<Kind, Observation> firstByKind = new EnumMap<>(Kind.class);
        private final EnumMap<Kind, Observation> lastByKind = new EnumMap<>(Kind.class);
        private final List<Observation> first = new ArrayList<>();
        private final ArrayDeque<Observation> last = new ArrayDeque<>();

        private Visit(String reason, String dimension, String initial, long time) {
            this.reason = reason;
            this.dimension = dimension;
            this.initial = initial;
            this.time = time;
        }

        private String countsText() {
            return "START=" + counts.getOrDefault(Kind.START, 0)
                    + " STOP=" + counts.getOrDefault(Kind.STOP, 0)
                    + " RAIN_LEVEL=" + counts.getOrDefault(Kind.RAIN_LEVEL, 0)
                    + " THUNDER_LEVEL=" + counts.getOrDefault(Kind.THUNDER_LEVEL, 0);
        }
    }
}
*///?}
