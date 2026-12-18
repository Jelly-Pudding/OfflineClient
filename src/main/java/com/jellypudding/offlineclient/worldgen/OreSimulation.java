package com.jellypudding.offlineclient.worldgen;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.AbstractOreFeature;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;

import java.util.Arrays;
import java.util.function.Function;

// Replays the ore features of one chunk the way ChunkGenerator.applyBiomeDecoration places
// them. Every random draw matches the server in number and order. Where an ore lands still
// depends on the ground each feature met. The simulation keeps the ores it places and later
// features see them.
public final class OreSimulation {

    public interface Ground {

        BlockState block(int x, int y, int z);

        // One above the highest block that blocks motion. This is what WorldGenRegion answers
        // for the OCEAN_FLOOR_WG heightmap.
        int floor(int x, int z);

        Holder<Biome> biome(int x, int y, int z);
    }

    @FunctionalInterface
    public interface Sink {
        void place(PlacedOre ore, int x, int y, int z);
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    // InSquarePlacement spreads the spots across one chunk.
    private static final int CHUNK_WIDTH = 16;
    // ScatteredOreFeature spreads its tries no further than this from the spot.
    private static final int SCATTER_REACH = 7;

    private final OreTables.Table table;
    private final long seed;

    public OreSimulation(OreTables.Table table, long seed) {
        this.table = table;
        this.seed = seed;
    }

    public OreTables.Table table() {
        return table;
    }

    public void run(int chunkX, int chunkZ, Ground ground, Sink sink) {
        Replay replay = new Replay(chunkX, chunkZ, ground, sink);
        for (PlacedOre ore : table.ores()) {
            replay.place(ore);
        }
    }

    private final class Replay {

        private final int originX;
        private final int originZ;
        private final Ground ground;
        private final Sink sink;
        private final WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0));
        private final long decorationSeed;
        private final Long2ObjectOpenHashMap<BlockState> written = new Long2ObjectOpenHashMap<>();
        private final Function<BlockPos, BlockState> reader = pos -> read(pos.getX(), pos.getY(), pos.getZ());

        private Replay(int chunkX, int chunkZ, Ground ground, Sink sink) {
            this.originX = chunkX << 4;
            this.originZ = chunkZ << 4;
            this.ground = ground;
            this.sink = sink;
            this.decorationSeed = random.setDecorationSeed(seed, originX, originZ);
        }

        // FeaturePlacer works depth first. Each spot is placed before the next is drawn.
        private void place(PlacedOre ore) {
            random.setFeatureSeed(decorationSeed, ore.index(), ore.step());
            int tries = ore.attempts().roll(random);
            for (int i = 0; i < tries; i++) {
                int x = random.nextInt(CHUNK_WIDTH) + originX;
                int z = random.nextInt(CHUNK_WIDTH) + originZ;
                int y = ore.height().sample(random);
                if (!ground.biome(x, y, z).unwrapKey().map(ore.biomes()::test).orElse(false)) {
                    continue;
                }
                // SequenceFeature stops at the first part that places nothing.
                if (ore.scattered()) {
                    scatter(ore, x, y, z);
                } else if (ore.shell() == null || blob(ore, ore.shell(), x, y, z)) {
                    blob(ore, ore.feature(), x, y, z);
                }
            }
        }

        // OreFeature.place. The vein is skipped when its box sits wholly above the ground.
        private boolean blob(PlacedOre ore, AbstractOreFeature feature, int x, int y, int z) {
            int size = feature.size();
            float angle = random.nextFloat() * (float) Math.PI;
            float spread = size / 8.0F;
            int pad = Mth.ceil((size / 16.0F * 2.0F + 1.0F) / 2.0F);
            double x1 = x + Math.sin(angle) * spread;
            double x2 = x - Math.sin(angle) * spread;
            double z1 = z + Math.cos(angle) * spread;
            double z2 = z - Math.cos(angle) * spread;
            double y1 = y + random.nextInt(3) - 2;
            double y2 = y + random.nextInt(3) - 2;
            int minX = x - Mth.ceil(spread) - pad;
            int minY = y - 2 - pad;
            int minZ = z - Mth.ceil(spread) - pad;
            int width = 2 * (Mth.ceil(spread) + pad);
            for (int columnX = minX; columnX < minX + width; columnX++) {
                for (int columnZ = minZ; columnZ < minZ + width; columnZ++) {
                    if (minY <= ground.floor(columnX, columnZ)) {
                        return fill(ore, feature, x1, x2, z1, z2, y1, y2, minX, minZ, width);
                    }
                }
            }
            return false;
        }

        // OreFeature.doPlace. A chain of spheres from one end of the vein to the other.
        private boolean fill(PlacedOre ore, AbstractOreFeature feature, double x1, double x2, double z1, double z2,
                             double y1, double y2, int minX, int minZ, int width) {
            int size = feature.size();
            double[] spheres = new double[size * 4];
            double widest = 0.0;
            for (int k = 0; k < size; k++) {
                float step = (float) k / (float) size;
                double cx = Mth.lerp(step, x1, x2);
                double cy = Mth.lerp(step, y1, y2);
                double cz = Mth.lerp(step, z1, z2);
                double scale = random.nextDouble() * size / 16.0;
                double radius = ((Mth.sin((float) Math.PI * step) + 1.0F) * scale + 1.0) / 2.0;
                spheres[k * 4] = cx;
                spheres[k * 4 + 1] = cy;
                spheres[k * 4 + 2] = cz;
                spheres[k * 4 + 3] = radius;
                widest = Math.max(widest, radius);
            }
            // A sphere wholly inside a bigger one is dropped.
            double stride = Mth.length(x2 - x1, y2 - y1, z2 - z1) / size;
            for (int a = 0; a < size - 1; a++) {
                if (spheres[a * 4 + 3] <= 0.0) {
                    continue;
                }
                double radius = spheres[a * 4 + 3];
                for (int b = a + 1; b < size; b++) {
                    double other = spheres[b * 4 + 3];
                    if (other <= 0.0) {
                        continue;
                    }
                    double apart = (b - a) * stride;
                    double dr = radius - other;
                    if (dr * dr > apart * apart) {
                        if (!(dr > 0.0)) {
                            spheres[a * 4 + 3] = -1.0;
                            break;
                        }
                        spheres[b * 4 + 3] = -1.0;
                    }
                    if (apart > widest) {
                        break;
                    }
                }
            }
            // Each column runs from its lowest block inside a sphere to its highest.
            int lowest = table.minBuildY();
            int highest = table.maxBuildY() - 1;
            int maxX = minX + width - 1;
            int maxZ = minZ + width - 1;
            int[] bottoms = new int[width * width];
            int[] tops = new int[width * width];
            Arrays.fill(bottoms, Integer.MAX_VALUE);
            Arrays.fill(tops, Integer.MIN_VALUE);
            int firstX = width;
            int lastX = -1;
            int firstZ = width;
            int lastZ = -1;
            for (int k = 0; k < size; k++) {
                double radius = spheres[k * 4 + 3];
                if (radius < 0.0) {
                    continue;
                }
                double cx = spheres[k * 4];
                double cy = spheres[k * 4 + 1];
                double cz = spheres[k * 4 + 2];
                int fromX = Math.max(Mth.floor(cx - radius), minX);
                int fromZ = Math.max(Mth.floor(cz - radius), minZ);
                int toX = Math.clamp(Mth.floor(cx + radius), fromX, maxX);
                int toZ = Math.clamp(Mth.floor(cz + radius), fromZ, maxZ);
                firstX = Math.min(firstX, fromX - minX);
                lastX = Math.max(lastX, toX - minX);
                firstZ = Math.min(firstZ, fromZ - minZ);
                lastZ = Math.max(lastZ, toZ - minZ);
                for (int bx = fromX; bx <= toX; bx++) {
                    double dx = bx + 0.5 - cx;
                    double pastX = radius * radius - dx * dx;
                    if (pastX <= 0.0) {
                        continue;
                    }
                    for (int bz = fromZ; bz <= toZ; bz++) {
                        double dz = bz + 0.5 - cz;
                        double pastZ = pastX - dz * dz;
                        if (pastZ <= 0.0) {
                            continue;
                        }
                        double half = Math.sqrt(pastZ);
                        int bottom = Math.max(Mth.floor(cy - 0.5 - half) + 1, lowest);
                        int top = Math.min(Mth.ceil(cy - 0.5 + half) - 1, highest);
                        if (bottom <= top) {
                            int column = (bx - minX) * width + bz - minZ;
                            bottoms[column] = Math.min(bottoms[column], bottom);
                            tops[column] = Math.max(tops[column], top);
                        }
                    }
                }
            }
            boolean placed = false;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int gridX = firstX; gridX <= lastX; gridX++) {
                for (int gridZ = firstZ; gridZ <= lastZ; gridZ++) {
                    int column = gridX * width + gridZ;
                    if (bottoms[column] == Integer.MAX_VALUE) {
                        continue;
                    }
                    for (int by = bottoms[column]; by <= tops[column]; by++) {
                        pos.set(minX + gridX, by, minZ + gridZ);
                        placed |= tryPlace(ore, feature, pos);
                    }
                }
            }
            return placed;
        }

        // ScatteredOreFeature.place. Single blocks strewn around the spot.
        private void scatter(PlacedOre ore, int x, int y, int z) {
            int tries = random.nextInt(ore.feature().size() + 1);
            BlockPos origin = new BlockPos(x, y, z);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < tries; i++) {
                int reach = Math.min(i, SCATTER_REACH);
                int dx = offset(reach);
                int dy = offset(reach);
                int dz = offset(reach);
                pos.setWithOffset(origin, dx, dy, dz);
                tryPlace(ore, ore.feature(), pos);
            }
        }

        private int offset(int reach) {
            return Math.round((random.nextFloat() - random.nextFloat()) * reach);
        }

        // The first target that takes the block wins. The vanilla test also draws the
        // random for the air check. A shell only changes the ground.
        private boolean tryPlace(PlacedOre ore, AbstractOreFeature feature, BlockPos.MutableBlockPos pos) {
            BlockState state = read(pos.getX(), pos.getY(), pos.getZ());
            for (BlockReplacement target : feature.targetStates()) {
                if (target.target().test(state, pos, random)) {
                    if (!feature.checkAirExposure(reader, random, pos)) {
                        return false;
                    }
                    written.put(pos.asLong(), target.state());
                    if (feature == ore.feature()) {
                        sink.place(ore, pos.getX(), pos.getY(), pos.getZ());
                    }
                    return true;
                }
            }
            return false;
        }

        // BulkSectionAccess reads air outside the build height.
        private BlockState read(int x, int y, int z) {
            if (table.outsideBuildHeight(y)) {
                return AIR;
            }
            BlockState mine = written.get(BlockPos.asLong(x, y, z));
            return mine != null ? mine : ground.block(x, y, z);
        }
    }
}
