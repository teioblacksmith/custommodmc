package id.ekonomiemerald.client;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Set;

/** Gambar pixel buatan sendiri untuk aplikasi Ojol: motor, wajah, dan kotak bersudut tumpul. */
final class OjolGambar {
    private static final String[] MOTOR = {
            "......................kk........",
            ".....................kmmk.......",
            "......................kk........",
            ".....................kggkkk.....",
            ".....................kgGkyyk....",
            "....................kgGgkyyk....",
            "....................kgGgkkk.....",
            "...sssssssssss......kgGgk.......",
            "..ssssssssssss.....kgGggk.......",
            "..kkkkkkkkkkkkkk...kgGgk........",
            ".kgGGGGGGGGGggggk.kgGggk........",
            "kgGGggggggggggggk.kgGgk.kkkk....",
            "kgggggggggggggggkkkgggkkGGGgk...",
            "kgggkkkkkkgggggggggggkkgggggk...",
            ".kgkrrrrrrkkkkkkkkkkkkkkrrrrkk..",
            "...rrrhhrrr...........rrrhhrrr..",
            "...rrhhhhrr...........rrhhhhrr..",
            "...rrrhhrrr...........rrrhhrrr..",
            "....rrrrrr.............rrrrrr...",
    };
    private static final Set<String> RAMBUT_PANJANG = Set.of("Siti", "Dewi", "Rina", "Putri", "Sari", "Mbak Ayu");

    private OjolGambar() {}

    /** Lebar 64, tinggi 38. */
    static void motor(GuiGraphics g, int x, int y) {
        for (int baris = 0; baris < MOTOR.length; baris++) {
            String isi = MOTOR[baris];
            for (int kolom = 0; kolom < isi.length(); kolom++) {
                int warna = switch (isi.charAt(kolom)) {
                    case 'k' -> 0xFF0E3A1A;
                    case 'g' -> 0xFF58C46E;
                    case 'G' -> 0xFFA5EBB0;
                    case 's' -> 0xFF27432E;
                    case 'r' -> 0xFF18261C;
                    case 'h' -> 0xFFC4E3CA;
                    case 'y' -> 0xFFFFE27A;
                    case 'm' -> 0xFFD7F2DC;
                    default -> 0;
                };
                if (warna != 0) g.fill(x + kolom * 2, y + baris * 2, x + kolom * 2 + 2, y + baris * 2 + 2, warna);
            }
        }
    }

    /** Wajah 24x24 yang warnanya tetap untuk nama yang sama. */
    static void wajah(GuiGraphics g, int x, int y, String nama) {
        int acak = nama.hashCode() * 31 + 7;
        int[] kulit = {0xFFF2C9A0, 0xFFD9A273, 0xFFB97F52, 0xFFE8B68A};
        int[] rambut = {0xFF2B1B12, 0xFF151515, 0xFF5A3A1E, 0xFF7A4A22};
        int[] baju = {0xFF2F6FDB, 0xFFD9483B, 0xFF7B4FC9, 0xFFE09A1F};
        int warnaKulit = kulit[Math.floorMod(acak, 4)];
        int warnaRambut = rambut[Math.floorMod(acak >> 3, 4)];
        kotak(g, x, y, 0, 0, 8, 8, 0xFFDFF5E3);
        kotak(g, x, y, 1, 1, 7, 7, warnaKulit);
        kotak(g, x, y, 1, 0, 7, 2, warnaRambut);
        kotak(g, x, y, 1, 2, 2, 3, warnaRambut);
        kotak(g, x, y, 6, 2, 7, 3, warnaRambut);
        if (RAMBUT_PANJANG.contains(nama)) {
            kotak(g, x, y, 0, 1, 1, 7, warnaRambut);
            kotak(g, x, y, 7, 1, 8, 7, warnaRambut);
        }
        kotak(g, x, y, 2, 4, 3, 5, 0xFF231A14);
        kotak(g, x, y, 5, 4, 6, 5, 0xFF231A14);
        kotak(g, x, y, 3, 6, 5, 7, 0xFF9C4F44);
        kotak(g, x, y, 1, 7, 7, 8, baju[Math.floorMod(acak >> 6, 4)]);
    }

    private static void kotak(GuiGraphics g, int x, int y, int x1, int y1, int x2, int y2, int warna) {
        g.fill(x + x1 * 3, y + y1 * 3, x + x2 * 3, y + y2 * 3, warna);
    }

    /** Kotak dengan sudut tumpul 2 pixel. */
    static void tumpul(GuiGraphics g, int x, int y, int l, int t, int warna) {
        g.fill(x + 2, y, x + l - 2, y + 1, warna);
        g.fill(x + 1, y + 1, x + l - 1, y + 2, warna);
        g.fill(x, y + 2, x + l, y + t - 2, warna);
        g.fill(x + 1, y + t - 2, x + l - 1, y + t - 1, warna);
        g.fill(x + 2, y + t - 1, x + l - 2, y + t, warna);
    }
}
