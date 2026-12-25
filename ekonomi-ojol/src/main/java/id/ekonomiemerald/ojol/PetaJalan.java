package id.ekonomiemerald.ojol;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Catatan letak trotoar dan jalan. Hanya chunk yang sedang dimuat yang dibaca (tidak pernah
 * membuat dunia baru); hasilnya diingat selama dunia terbuka.
 */
final class PetaJalan {
    static final Block TROTOAR = Blocks.SMOOTH_STONE_SLAB;
    static final Block JALAN = Blocks.STONE_BRICKS;
    private static final int PER_CHUNK = 8;
    private static final int BEDA_TINGGI = 8; // supaya atap dan jembatan tidak ikut terpilih

    private record Isi(List<BlockPos> trotoar, List<BlockPos> jalan) {}

    private static final Map<Long, Isi> PETA = new HashMap<>();

    private PetaJalan() {}

    static void lupakan() {
        PETA.clear();
    }

    static void pindai(ServerLevel level, ChunkPos pos, RandomSource acak) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) return;
        List<BlockPos> trotoar = new ArrayList<>();
        List<BlockPos> jalan = new ArrayList<>();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos lantai = new BlockPos(pos.getMinBlockX() + x, y, pos.getMinBlockZ() + z);
                BlockState state = chunk.getBlockState(lantai);
                if (!state.is(TROTOAR) && !state.is(JALAN)) continue;
                if (!lega(level, lantai)) continue;
                (state.is(TROTOAR) ? trotoar : jalan).add(lantai);
            }
        }
        sisakan(trotoar, acak);
        sisakan(jalan, acak);
        if (trotoar.isEmpty() && jalan.isEmpty()) {
            PETA.remove(pos.toLong());
        } else {
            PETA.put(pos.toLong(), new Isi(trotoar, jalan));
        }
    }

    private static void sisakan(List<BlockPos> daftar, RandomSource acak) {
        while (daftar.size() > PER_CHUNK) daftar.remove(acak.nextInt(daftar.size()));
    }

    /** Ada ruang dua blok di atas lantai untuk berdiri. */
    static boolean lega(ServerLevel level, BlockPos lantai) {
        return OjolServer.kosong(level, lantai.above()) && OjolServer.kosong(level, lantai.above(2));
    }

    static boolean cocok(ServerLevel level, BlockPos lantai, Block jenis) {
        return level.getBlockState(lantai).is(jenis) && lega(level, lantai);
    }

    /** Tinggi permukaan blok, misalnya +0.5 untuk slab bawah. */
    static double permukaan(ServerLevel level, BlockPos lantai) {
        return lantai.getY() + level.getBlockState(lantai).getCollisionShape(level, lantai).max(Direction.Axis.Y);
    }

    /**
     * Titik acak dengan jarak idealMin..idealMaks dari (x, z). Kalau tidak ada, pakai jarak
     * paksaMin..400 yang paling dekat ke rentang ideal.
     *
     * @return null kalau tidak ada sama sekali
     */
    static BlockPos pilih(boolean trotoar, double x, double z, int acuanY, double idealMin, double idealMaks,
                          double paksaMin, RandomSource acak) {
        List<BlockPos> ideal = new ArrayList<>();
        BlockPos cadangan = null;
        double selisih = Double.MAX_VALUE;
        for (Isi isi : PETA.values()) {
            for (BlockPos pos : trotoar ? isi.trotoar() : isi.jalan()) {
                if (Math.abs(pos.getY() - acuanY) > BEDA_TINGGI) continue;
                double jarak = Math.hypot(pos.getX() + 0.5 - x, pos.getZ() + 0.5 - z);
                if (jarak >= idealMin && jarak <= idealMaks) {
                    ideal.add(pos);
                } else if (jarak >= paksaMin && jarak <= 400) {
                    double beda = jarak < idealMin ? idealMin - jarak : jarak - idealMaks;
                    if (beda < selisih) {
                        selisih = beda;
                        cadangan = pos;
                    }
                }
            }
        }
        return ideal.isEmpty() ? cadangan : ideal.get(acak.nextInt(ideal.size()));
    }
}
