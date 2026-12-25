package id.ekonomiemerald.ojol;

import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tinggi duduk penumpang Easy NPC di kursi Immersive Vehicles, dalam satuan blok.
 * Immersive Vehicles memakai -0.35 untuk pemain. NPC sedikit lebih besar dari pemain, jadi -0.40.
 */
public final class TinggiDuduk {
    public static final double BAWAAN = -0.40;
    private static volatile double nilai = muat();

    private TinggiDuduk() {}

    public static double nilai() {
        return nilai;
    }

    public static void atur(double baru) {
        nilai = baru;
        try {
            Files.writeString(file(), String.valueOf(baru));
        } catch (Exception e) {
            // Gagal menyimpan tidak boleh membuat game crash.
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("ekonomiemerald-duduk.txt");
    }

    private static double muat() {
        try {
            return Double.parseDouble(Files.readString(file()).trim());
        } catch (Exception e) {
            return BAWAAN;
        }
    }
}
