package id.ekonomiemerald.client;

import id.ekonomiemerald.net.OjolAksiPayload;
import id.ekonomiemerald.net.OjolStatusPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class OjolScreen extends Screen {
    private static final int LEBAR = 190, TINGGI = 320;
    private static final int TEKS = 0xFF1C1C1C, ABU = 0xFF6B7280, MERAH = 0xFFD33647;

    private record Tombol(int x, int y, int l, int t, Runnable aksi) {}

    private final Screen induk;
    private final List<Tombol> tombol = new ArrayList<>();
    private boolean pengemudi = false; // bawaan: mode Penumpang

    public OjolScreen(Screen induk) {
        super(Component.literal("Ojol"));
        this.induk = induk;
    }

    @Override
    protected void init() {
        OjolKlien.kirim(OjolAksiPayload.STATUS);
    }

    /** Ukuran sebanding dengan HP Mobile Networks, tapi selalu muat di layar. */
    private float skala() {
        double fisik = 2.0 / minecraft.getWindow().getGuiScale();
        return (float) Math.min(fisik, Math.min(height / (TINGGI + 8.0), width / (LEBAR + 8.0)));
    }

    private int kiri() {
        return (int) ((width / skala() - LEBAR) / 2);
    }

    private int atas() {
        return (int) ((height / skala() - TINGGI) / 2);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parsial) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parsial) {
        renderBackground(g, mouseX, mouseY, parsial);
        tombol.clear();
        float s = skala();
        g.pose().pushPose();
        g.pose().scale(s, s, 1.0F);
        int x = kiri(), y = atas();

        g.fill(x - 5, y - 5, x + LEBAR + 5, y + TINGGI + 5, 0xFF11151A);
        g.fill(x, y, x + LEBAR, y + TINGGI, 0xFFF4F6F5);
        g.fill(x, y, x + LEBAR, y + 34, AplikasiOjol.HIJAU);
        g.drawString(font, "<", x + 10, y + 13, 0xFFFFFFFF, false);
        tombol.add(new Tombol(x, y, 30, 34, this::onClose));
        g.drawCenteredString(font, "Ojol", x + LEBAR / 2, y + 13, 0xFFFFFFFF);

        tab(g, x, y + 34, "Penumpang", !pengemudi, () -> pengemudi = false);
        tab(g, x + LEBAR / 2, y + 34, "Pengemudi", pengemudi, () -> pengemudi = true);

        if (pengemudi) gambarPengemudi(g, x, y + 58);
        else gambarPenumpang(g, x, y + 58);
        g.pose().popPose();
    }

    private void tab(GuiGraphics g, int x, int y, String teks, boolean aktif, Runnable aksi) {
        g.fill(x, y, x + LEBAR / 2, y + 24, 0xFFFFFFFF);
        if (aktif) g.fill(x, y + 22, x + LEBAR / 2, y + 24, AplikasiOjol.HIJAU);
        tengah(g, teks, x + LEBAR / 4, y + 8, aktif ? AplikasiOjol.HIJAU : ABU);
        tombol.add(new Tombol(x, y, LEBAR / 2, 24, aksi));
    }

    private void gambarPenumpang(GuiGraphics g, int x, int y) {
        int cx = x + LEBAR / 2;
        lingkaranIkon(g, cx, y + 16);
        switch (OjolKlien.penumpang) {
            case OjolKlien.DIAM -> {
                tengah(g, "Mau ke mana hari ini?", cx, y + 90, TEKS);
                tengah(g, "Driver terdekat siap jemput", cx, y + 104, ABU);
                tombolBesar(g, x, y + 215, "Pesan Ojol", AplikasiOjol.HIJAU, OjolKlien::pesan);
            }
            case OjolKlien.MENCARI -> {
                tengah(g, "Mencari driver" + titik(), cx, y + 90, TEKS);
                radar(g, cx, y + 155);
                tombolBesar(g, x, y + 215, "Batalkan", MERAH, OjolKlien::batalPesan);
            }
            case OjolKlien.MENUJU -> {
                tengah(g, "Driver ditemukan!", cx, y + 90, AplikasiOjol.HIJAU);
                kartu(g, x, y + 105, OjolKlien.driver, "Plat " + OjolKlien.plat,
                        "Tiba dalam " + (OjolKlien.sisa / 20 + 1) + " detik");
                tombolBesar(g, x, y + 215, "Batalkan", MERAH, OjolKlien::batalPesan);
            }
            default -> {
                tengah(g, "Driver sudah sampai!", cx, y + 90, AplikasiOjol.HIJAU);
                tengah(g, "Selamat jalan.", cx, y + 104, ABU);
            }
        }
    }

    private void gambarPengemudi(GuiGraphics g, int x, int y) {
        OjolStatusPayload s = OjolKlien.status;
        int cx = x + LEBAR / 2;
        lingkaranIkon(g, cx, y + 16);
        switch (s.tahap()) {
            case OjolStatusPayload.KOSONG -> {
                tengah(g, "Siap cari penumpang?", cx, y + 90, TEKS);
                if (s.upahTerakhir() > 0) {
                    tengah(g, "Order terakhir: +" + s.upahTerakhir() + " emerald", cx, y + 104, AplikasiOjol.HIJAU);
                }
                tombolBesar(g, x, y + 215, "Mulai Cari Order", AplikasiOjol.HIJAU, () -> OjolKlien.kirim(OjolAksiPayload.CARI));
            }
            case OjolStatusPayload.MEMINDAI -> {
                tengah(g, "Memindai permintaan" + titik(), cx, y + 90, TEKS);
                radar(g, cx, y + 155);
                tombolBesar(g, x, y + 215, "Berhenti", MERAH, () -> OjolKlien.kirim(OjolAksiPayload.BATAL));
            }
            case OjolStatusPayload.TAWARAN -> {
                tengah(g, "Order masuk!", cx, y + 90, AplikasiOjol.HIJAU);
                kartu(g, x, y + 105, s.nama(), "Jemput: " + jarakKe(s) + " m", "Antar: " + s.jarakAntar() + " m");
                tombolBesar(g, x, y + 185, "Terima", AplikasiOjol.HIJAU, () -> OjolKlien.kirim(OjolAksiPayload.TERIMA));
                tombolBesar(g, x, y + 215, "Tolak", MERAH, () -> OjolKlien.kirim(OjolAksiPayload.TOLAK));
            }
            default -> {
                boolean antar = s.tahap() == OjolStatusPayload.ANTAR;
                tengah(g, antar ? "Sedang mengantar" : "Jemput penumpang", cx, y + 90, AplikasiOjol.HIJAU);
                String petunjuk = antar ? "Berhenti di titik tujuan"
                        : s.diklik() ? "Naik kendaraan di dekatnya" : "Klik kanan penumpang";
                kartu(g, x, y + 105, s.nama(), "Jarak: " + jarakKe(s) + " m", petunjuk);
                tombolBesar(g, x, y + 185, "Tutup HP", AplikasiOjol.HIJAU, () -> minecraft.setScreen(null));
                tombolBesar(g, x, y + 215, "Batalkan Order", MERAH, () -> OjolKlien.kirim(OjolAksiPayload.BATAL));
            }
        }
    }

    private int jarakKe(OjolStatusPayload s) {
        if (minecraft.player == null) return 0;
        return (int) Math.hypot(s.x() + 0.5 - minecraft.player.getX(), s.z() + 0.5 - minecraft.player.getZ());
    }

    private void lingkaranIkon(GuiGraphics g, int cx, int y) {
        AplikasiOjol.gambarIkon(g, cx - 28, y, 56);
    }

    private void kartu(GuiGraphics g, int x, int y, String judul, String baris1, String baris2) {
        g.fill(x + 12, y, x + LEBAR - 12, y + 60, 0xFFFFFFFF);
        g.fill(x + 12, y, x + 15, y + 60, AplikasiOjol.HIJAU);
        g.drawString(font, judul, x + 22, y + 8, TEKS, false);
        g.drawString(font, baris1, x + 22, y + 26, ABU, false);
        g.drawString(font, baris2, x + 22, y + 42, ABU, false);
    }

    private void tombolBesar(GuiGraphics g, int x, int y, String teks, int warna, Runnable aksi) {
        g.fill(x + 12, y, x + LEBAR - 12, y + 24, warna);
        g.drawCenteredString(font, teks, x + LEBAR / 2, y + 8, 0xFFFFFFFF);
        tombol.add(new Tombol(x + 12, y, LEBAR - 24, 24, aksi));
    }

    private void tengah(GuiGraphics g, String teks, int cx, int y, int warna) {
        g.drawString(font, teks, cx - font.width(teks) / 2, y, warna, false);
    }

    private static String titik() {
        return ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
    }

    private static void radar(GuiGraphics g, int cx, int cy) {
        for (int r = 14; r <= 42; r += 14) {
            for (int d = 0; d < 360; d += 6) {
                double a = Math.toRadians(d);
                int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
                g.fill(px, py, px + 1, py + 1, 0xFF9CD8A4);
            }
        }
        double a = Math.toRadians(System.currentTimeMillis() / 5 % 360);
        for (int r = 0; r <= 42; r += 2) {
            int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px - 1, py - 1, px + 1, py + 1, AplikasiOjol.HIJAU);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        double mx = mouseX / skala(), my = mouseY / skala();
        for (Tombol t : tombol) {
            if (mx >= t.x() && mx < t.x() + t.l() && my >= t.y() && my < t.y() + t.t()) {
                t.aksi().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(induk);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
