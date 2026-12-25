package id.ekonomiemerald.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Pita saldo emerald. H = ganti mode, panah atas/bawah = geser, kanan/kiri = ukuran. */
public final class HudEmerald {
    private enum Mode { LENGKAP, RINGKAS, SEMBUNYI }

    private static final int TINGGI = 16;
    private static final int LEBAR_MIN = 62;
    private static final int TEKS_X = 27;
    private static final int GARIS = 0xFF3D1417;
    private static final int MERAH = 0xFFD33647;
    private static final int TERANG = 0xFFE8707F;
    private static final int GELAP = 0xFF8E2431;

    static final KeyMapping GANTI = tombol("hud", GLFW.GLFW_KEY_H);
    static final KeyMapping NAIK = tombol("naik", GLFW.GLFW_KEY_UP);
    static final KeyMapping TURUN = tombol("turun", GLFW.GLFW_KEY_DOWN);
    static final KeyMapping BESAR = tombol("besar", GLFW.GLFW_KEY_RIGHT);
    static final KeyMapping KECIL = tombol("kecil", GLFW.GLFW_KEY_LEFT);
    static final List<KeyMapping> TOMBOL = List.of(GANTI, NAIK, TURUN, BESAR, KECIL);

    static long saldoBank = -1;
    private static Mode mode = Mode.LENGKAP;
    private static int turun = 60;
    private static float skala = 1.5F;
    private static int sebelumnya = -1;
    private static int selisih = 0;
    private static int sisaTick = 0;

    static {
        muatPengaturan();
    }

    private HudEmerald() {}

    private static KeyMapping tombol(String nama, int kode) {
        return new KeyMapping("key.ekonomiemerald." + nama, InputConstants.Type.KEYSYM, kode, "category.ekonomiemerald");
    }

    static void reset() {
        saldoBank = -1;
        sebelumnya = -1;
        sisaTick = 0;
    }

    static void tick() {
        Minecraft client = Minecraft.getInstance();
        boolean berubah = false;
        while (GANTI.consumeClick()) mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        while (NAIK.consumeClick()) { turun = Math.max(0, turun - 10); berubah = true; }
        while (TURUN.consumeClick()) { turun = turun + 10; berubah = true; }
        while (BESAR.consumeClick()) { skala = Math.min(3.0F, skala + 0.25F); berubah = true; }
        while (KECIL.consumeClick()) { skala = Math.max(0.75F, skala - 0.25F); berubah = true; }
        if (berubah) simpanPengaturan();
        if (client.player == null) return;
        int sekarang = client.player.getInventory().countItem(Items.EMERALD);
        if (sebelumnya >= 0 && sekarang != sebelumnya && client.player.tickCount > 40) {
            selisih = (sisaTick > 0 ? selisih : 0) + sekarang - sebelumnya;
            sisaTick = 60;
        } else if (sisaTick > 0) {
            sisaTick--;
        }
        sebelumnya = sekarang;
    }

    private static Path filePengaturan() {
        return FMLPaths.CONFIGDIR.get().resolve("ekonomiemerald-hud.txt");
    }

    private static void muatPengaturan() {
        try {
            String[] isi = Files.readString(filePengaturan()).trim().split(" ");
            turun = Math.max(0, Integer.parseInt(isi[0]));
            skala = Math.max(0.75F, Math.min(3.0F, Float.parseFloat(isi[1])));
        } catch (Exception e) {
            // Belum ada file atau isinya rusak: pakai bawaan.
        }
    }

    private static void simpanPengaturan() {
        try {
            Files.writeString(filePengaturan(), turun + " " + skala);
        } catch (Exception e) {
            // Gagal menyimpan tidak boleh membuat game crash.
        }
    }

    static void gambar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == Mode.SEMBUNYI || mc.player == null || mc.options.hideGui
                || mc.getDebugOverlay().showDebugScreen()) return;

        int kantong = mc.player.getInventory().countItem(Items.EMERALD);
        int blok = mc.player.getInventory().countItem(Items.EMERALD_BLOCK);

        String teksKantong = String.valueOf(kantong);
        String teksBank = mode == Mode.LENGKAP && saldoBank >= 0 ? "Bank: " + saldoBank : null;
        String teksBlok = mode == Mode.LENGKAP && blok > 0 ? String.valueOf(blok) : null;

        // Semua pita dibuat sama panjang supaya rapi.
        int lebar = Math.max(LEBAR_MIN, TEKS_X + mc.font.width(teksKantong) + 8);
        if (teksBank != null) lebar = Math.max(lebar, 14 + mc.font.width(teksBank) + 8);
        if (teksBlok != null) lebar = Math.max(lebar, TEKS_X + mc.font.width(teksBlok) + 8);

        // Menempel di sisi kanan; tinggi dan ukurannya bisa diatur pemain.
        int tinggiTotal = TINGGI;
        if (teksBank != null) tinggiTotal += TINGGI + 2;
        if (teksBlok != null) tinggiTotal += TINGGI + 2;
        int batas = Math.max(0, g.guiHeight() - (int) (tinggiTotal * skala));
        if (turun > batas) turun = batas;
        int atas = mc.player.getActiveEffects().isEmpty() ? turun : Math.max(turun, 54);

        g.pose().pushPose();
        g.pose().scale(skala, skala, 1.0F);
        int x = (int) Math.ceil(g.guiWidth() / skala) - lebar;
        int y = (int) (atas / skala);

        pita(g, x, y, lebar);
        g.renderItem(new ItemStack(Items.EMERALD), x + 9, y);
        g.drawString(mc.font, teksKantong, x + TEKS_X, y + 4, 0xFFFFFFFF);
        if (sisaTick > 0 && selisih != 0) {
            String teks = selisih > 0 ? "+" + selisih : String.valueOf(selisih);
            g.drawString(mc.font, teks, x - mc.font.width(teks) - 4, y + 4,
                    selisih > 0 ? 0xFF55FF55 : 0xFFFF5555);
        }
        y += TINGGI + 2;

        if (teksBank != null) {
            pita(g, x, y, lebar);
            g.drawString(mc.font, teksBank, x + 14, y + 4, 0xFFFFFFFF);
            y += TINGGI + 2;
        }
        if (teksBlok != null) {
            pita(g, x, y, lebar);
            g.renderItem(new ItemStack(Items.EMERALD_BLOCK), x + 9, y);
            g.drawString(mc.font, teksBlok, x + TEKS_X, y + 4, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    /** Pita merah dengan takik di ujung kiri. */
    private static void pita(GuiGraphics g, int x, int y, int lebar) {
        int kanan = x + lebar;
        for (int baris = 0; baris < TINGGI; baris++) {
            int kiri = x + Math.min(baris, TINGGI - 1 - baris);
            int py = y + baris;
            if (baris == 0 || baris == TINGGI - 1) {
                g.fill(kiri, py, kanan, py + 1, GARIS);
                continue;
            }
            int warna = baris == 1 ? TERANG : baris == TINGGI - 2 ? GELAP : MERAH;
            g.fill(kiri, py, kiri + 1, py + 1, GARIS);
            g.fill(kiri + 1, py, kanan, py + 1, warna);
            if (baris < TINGGI / 2) g.fill(kiri + 1, py, kiri + 2, py + 1, TERANG);
        }
    }
}
