package pigcart.particlerain;

import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Locates the first air coordinate above the actual weather-blocking surface.
 * Server heightmaps can miss thin/custom roof blocks or carry stale heights;
 * inspect loaded section palettes instead. The caller caches each X/Z column.
 */
public final class WeatherSurface {
    private WeatherSurface() {}

    public static int find(ClientLevel level, int x, int z, Predicate<BlockState> ignored) {
        if (!level.hasChunk(x >> 4, z >> 4)) return VersionUtil.getMaxY(level) + 1;
        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        LevelChunkSection[] sections = chunk.getSections();
        int localX = x & 15;
        int localZ = z & 15;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);

        // Skip empty vertical sections in one operation. Read directly from the
        // loaded chunk palette, avoiding world/chunk lookups for each air block.
        for (int sectionIndex = sections.length - 1; sectionIndex >= 0; sectionIndex--) {
            LevelChunkSection section = sections[sectionIndex];
            if (section == null || section.hasOnlyAir()) continue;
            int baseY = level.getSectionYFromSectionIndex(sectionIndex) << 4;
            for (int localY = 15; localY >= 0; localY--) {
                BlockState state = section.getBlockState(localX, localY, localZ);
                if (state.isAir()) continue;
                int y = baseY + localY;
                if (!state.getFluidState().isEmpty()) return y + 1;
                if (ignored.test(state)) continue;

                // Match vanilla solid blocks, but also protect thin roofs with
                // real collision shapes that vanilla excludes from its heightmap.
                // Full visual occluders also shelter rain if their collision is disabled.
                if (state.blocksMotion()) return y + 1;
                pos.setY(y);
                if (!state.getCollisionShape(level, pos).isEmpty() || state.isSolidRender(level, pos)) {
                    return y + 1;
                }
            }
        }
        return VersionUtil.getMinY(level);
    }
}
