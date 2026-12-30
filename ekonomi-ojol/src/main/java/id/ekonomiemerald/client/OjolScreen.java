package id.ekonomiemerald.client;

import id.ekonomiemerald.net.OjolAksiPayload;
import id.ekonomiemerald.net.OjolStatusPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Aplikasi Ojol: kartu pesanan di kiri, obrolan di kanan. */
public class OjolScreen extends Screen {
    private static final int LEBAR = 300, TINGGI = 184;
    private static final int PUTIH = 0xFFFFFFFF, TEKS = 0xFF17331F, ABU = 0xFF5F7D67;
    private static final int TEPI = 0xFF0E3A1A, BINGKAI = 0xFF2EAD4B, KARTU = 0xFF23913D, CHAT = 0xFFDDF6E2;
    private static final int GELAP = 0xFF12451F, KUNING = 0xFFFFD84A, MERAH = 0xFFD8434F;
    private static final int CHAT_X = 114, CHAT_L = 178;

    private record Tombol(int x, int y, int l, int t, Runnable aksi) {}

    private final Screen induk;
    private final List<Tombol> tombol = new ArrayList<>();
    private boolean pengemudi = false; // bawaan: mode Penumpang
    private int tikusX, tikusY;
    private String adegan = "";
    private long mulaiAdegan;
    private boolean mengetik;

    public OjolScreen(Screen induk) {
        super(Component.literal("Ojol"));
        this.induk = induk;
    }

    @Override
    protected void init() {
        OjolKlien.kirim(OjolAksiPayload.STATUS);
    }

    /** Sekitar 3 pixel layar per satuan, tapi selalu muat. */
    private float skala() {
        double fisik = 3.0 / minecraft.getWindow().getGuiScale();
        return (float) Math.min(fisik, Math.min(height / (TINGGI + 12.0), width / (LEBAR + 12.0)));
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
        mengetik = false;
        float s = skala();
        tikusX = (int) (mouseX / s) - kiri();
        tikusY = (int) (mouseY / s) - atas();

        String sekarang = pengemudi ? "D" + OjolKlien.status.tahap() + OjolKlien.status.diklik()
                : "P" + OjolKlien.penumpang;
        if (!sekarang.equals(adegan)) {
            adegan = sekarang;
            mulaiAdegan = System.currentTimeMillis();
        }

        g.pose().pushPose();
        g.pose().scale(s, s, 1.0F);
        g.pose().translate(kiri(), atas(), 0.0F);

        OjolGambar.tumpul(g, -3, -3, LEBAR + 6, TINGGI + 6, TEPI);
        OjolGambar.tumpul(g, 0, 0, LEBAR, TINGGI, BINGKAI);
        kepala(g);
        OjolGambar.tumpul(g, 8, 28, 100, 148, KARTU);
        latarChat(g);

        if (pengemudi) gambarPengemudi(g);
        else gambarPenumpang(g);
        g.pose().popPose();
    }

    private void kepala(GuiGraphics g) {
        boolean sorot = diAtas(6, 6, 14, 14);
        OjolGambar.tumpul(g, 6, 6, 14, 14, sorot ? GELAP : KARTU);
        g.drawString(font, "<", 11, 9, PUTIH, false);
        tombol.add(new Tombol(6, 6, 14, 14, this::onClose));
        g.drawString(font, "Ojol", 26, 9, PUTIH, false);
        tab(g, 152, "Penumpang", !pengemudi, () -> pengemudi = false);
        tab(g, 223, "Pengemudi", pengemudi, () -> pengemudi = true);
    }

    private void tab(GuiGraphics g, int x, String teks, boolean aktif, Runnable aksi) {
        OjolGambar.tumpul(g, x, 6, 69, 15, aktif ? PUTIH : diAtas(x, 6, 69, 15) ? GELAP : KARTU);
        g.drawString(font, teks, x + (69 - font.width(teks)) / 2, 10, aktif ? KARTU : PUTIH, false);
        tombol.add(new Tombol(x, 6, 69, 15, aksi));
    }

    private void latarChat(GuiGraphics g) {
        OjolGambar.tumpul(g, CHAT_X, 28, CHAT_L, 148, CHAT);
        for (int x = CHAT_X + 8; x < CHAT_X + CHAT_L - 4; x += 12) {
            for (int y = 36; y < 172; y += 12) {
                g.fill(x, y, x + 1, y + 1, 0xFFB9E5C3);
            }
        }
    }

    // ---- Mode Penumpang ----

    private void gambarPenumpang(GuiGraphics g) {
        switch (OjolKlien.penumpang) {
            case OjolKlien.DIAM -> {
                profilSaya(g, "Penumpang");
                info(g, 0, "Jemput: di sini");
                info(g, 1, "Driver sekitar siap");
                int y = gelembung(g, "Halo! Mau diantar hari ini?", false, 36, 0);
                gelembung(g, "Tekan Pesan Ojol, driver terdekat langsung dicarikan.", false, y, 1);
                tombolKartu(g, "Pesan Ojol", OjolKlien::pesan);
            }
            case OjolKlien.MENCARI -> {
                profilSaya(g, "Penumpang");
                info(g, 0, "Jemput: di sini");
                info(g, 1, "Status: mencari");
                radar(g, CHAT_X + CHAT_L / 2, 92);
                tengah(g, "Mencari driver" + titik(), CHAT_X + CHAT_L / 2, 140, TEKS);
                tombolKartu(g, "Menunggu" + titik(), null);
                tombolChat(g, "Batalkan", OjolKlien::batalPesan);
            }
            case OjolKlien.MENUJU -> {
                profil(g, OjolKlien.driver, "Driver");
                info(g, 0, OjolKlien.plat);
                info(g, 1, "Menuju kamu");
                int y = gelembung(g, "Halo kak, saya " + OjolKlien.driver + ". Saya OTW ya.", false, 36, 0);
                y = gelembung(g, "Oke, saya tunggu di sini.", true, y, 1);
                gelembung(g, "Siap, jangan ke mana-mana.", false, y, 2);
                chip(g, "Tiba " + (OjolKlien.sisa / 20 + 1) + " dtk");
                tombolKartu(g, "Menunggu" + titik(), null);
                tombolChat(g, "Batalkan", OjolKlien::batalPesan);
            }
            default -> {
                profil(g, OjolKlien.driver, "Driver");
                info(g, 0, OjolKlien.plat);
                info(g, 1, "Sudah sampai");
                int y = gelembung(g, "Saya sudah di depan, kak.", false, 36, 0);
                gelembung(g, "Siap, makasih Pak!", true, y, 1);
                tombolKartu(g, "Selamat jalan", null);
            }
        }
        OjolGambar.motor(g, 26, 108);
    }

    // ---- Mode Pengemudi ----

    private void gambarPengemudi(GuiGraphics g) {
        OjolStatusPayload s = OjolKlien.status;
        boolean adaOrder = s.tahap() >= OjolStatusPayload.TAWARAN;
        if (adaOrder) {
            profil(g, s.nama(), "Customer");
            info(g, 0, "Dari: " + s.asalX() + ", " + s.asalZ());
            info(g, 1, "Ke: " + s.tujuanX() + ", " + s.tujuanZ());
            g.drawString(font, "Ongkir: 5-15", 13, 84, KUNING, false);
            g.pose().pushPose();
            g.pose().translate(87.0F, 80.0F, 0.0F);
            g.pose().scale(0.9F, 0.9F, 1.0F);
            g.renderItem(new ItemStack(Items.EMERALD), 0, 0);
            g.pose().popPose();
        } else {
            profilSaya(g, "Driver");
            info(g, 0, s.tahap() == OjolStatusPayload.MEMINDAI ? "Status: memindai" : "Status: siap");
            info(g, 1, s.upahTerakhir() > 0 ? "Terakhir: +" + s.upahTerakhir() : "Belum ada order");
        }
        OjolGambar.motor(g, 26, 108);

        switch (s.tahap()) {
            case OjolStatusPayload.KOSONG -> {
                if (s.upahTerakhir() > 0) {
                    int y = gelembung(g, "Makasih ya, Bang! Sampai jumpa.", false, 36, 0);
                    gelembung(g, "Order selesai, +" + s.upahTerakhir() + " emerald.", true, y, 1);
                } else {
                    int y = gelembung(g, "Belum ada order masuk.", false, 36, 0);
                    gelembung(g, "Tekan Cari Order untuk memindai penumpang di sekitar.", false, y, 1);
                }
                tombolKartu(g, "Cari Order", () -> OjolKlien.kirim(OjolAksiPayload.CARI));
            }
            case OjolStatusPayload.MEMINDAI -> {
                radar(g, CHAT_X + CHAT_L / 2, 92);
                tengah(g, "Memindai permintaan" + titik(), CHAT_X + CHAT_L / 2, 140, TEKS);
                tombolKartu(g, "Mencari" + titik(), null);
                tombolChat(g, "Berhenti", () -> OjolKlien.kirim(OjolAksiPayload.BATAL));
            }
            case OjolStatusPayload.TAWARAN -> {
                int y = gelembung(g, "Halo, bisa antar saya ke lokasi ini?", false, 36, 0);
                gelembung(g, "Jaraknya sekitar " + s.jarakAntar() + " m, Bang.", false, y, 1);
                chip(g, "Jemput " + jarakKe(s) + " m");
                tombolKartu(g, "Terima", () -> OjolKlien.kirim(OjolAksiPayload.TERIMA));
                tombolChat(g, "Tolak", () -> OjolKlien.kirim(OjolAksiPayload.TOLAK));
            }
            default -> {
                boolean antar = s.tahap() == OjolStatusPayload.ANTAR;
                int y = gelembung(g, "Halo, bisa antar saya ke lokasi ini?", false, 36, 0);
                y = gelembung(g, "Siap, saya OTW!", true, y, 0);
                if (antar) {
                    y = gelembung(g, "Gas, Bang! Sesuai aplikasi ya.", false, y, 1);
                    gelembung(g, "Berhenti di titik tujuan, ya.", false, y, 2);
                } else if (s.diklik()) {
                    gelembung(g, "Naik dulu ke kendaraannya, saya nyusul.", false, y, 1);
                } else {
                    gelembung(g, "Saya di trotoar. Klik kanan saya ya.", false, y, 1);
                }
                chip(g, (antar ? "Tujuan " : "Jemput ") + jarakKe(s) + " m");
                tombolKartu(g, "Jalan!", () -> minecraft.setScreen(null));
                tombolChat(g, "Batalkan", () -> OjolKlien.kirim(OjolAksiPayload.BATAL));
            }
        }
    }

    private int jarakKe(OjolStatusPayload s) {
        if (minecraft.player == null) return 0;
        return (int) Math.hypot(s.x() + 0.5 - minecraft.player.getX(), s.z() + 0.5 - minecraft.player.getZ());
    }

    // ---- Bagian-bagian tampilan ----

    private void profil(GuiGraphics g, String nama, String peran) {
        OjolGambar.tumpul(g, 12, 32, 28, 28, GELAP);
        OjolGambar.wajah(g, 14, 34, nama);
        namaPeran(g, nama, peran);
    }

    private void profilSaya(GuiGraphics g, String peran) {
        OjolGambar.tumpul(g, 12, 32, 28, 28, GELAP);
        String nama = "Kamu";
        if (minecraft.player != null) {
            PlayerFaceRenderer.draw(g, minecraft.player.getSkin(), 14, 34, 24);
            nama = minecraft.player.getGameProfile().getName();
        }
        namaPeran(g, nama, peran);
    }

    private void namaPeran(GuiGraphics g, String nama, String peran) {
        g.drawString(font, font.plainSubstrByWidth(nama, 60), 44, 36, PUTIH, false);
        g.drawString(font, peran, 44, 48, KUNING, false);
    }

    private void info(GuiGraphics g, int baris, String teks) {
        g.drawString(font, font.plainSubstrByWidth(teks, 92), 13, 64 + baris * 10, PUTIH, false);
    }

    /** Satu gelembung obrolan. Muncul bergantian; mengembalikan y untuk gelembung berikutnya. */
    private int gelembung(GuiGraphics g, String teks, boolean saya, int y, int urutan) {
        if (System.currentTimeMillis() - mulaiAdegan < urutan * 700L) {
            if (!mengetik) {
                mengetik = true;
                OjolGambar.tumpul(g, saya ? CHAT_X + CHAT_L - 34 : CHAT_X + 6, y, 28, 13, PUTIH);
                g.drawString(font, titik(), (saya ? CHAT_X + CHAT_L - 34 : CHAT_X + 6) + 8, y + 2, ABU, false);
            }
            return y;
        }
        List<FormattedCharSequence> baris = font.split(Component.literal(teks), 138);
        int lebar = 0;
        for (FormattedCharSequence b : baris) lebar = Math.max(lebar, font.width(b));
        lebar += 12;
        int tinggi = baris.size() * 10 + 7;
        int x = saya ? CHAT_X + CHAT_L - 6 - lebar : CHAT_X + 6;
        int warna = saya ? KARTU : PUTIH;
        OjolGambar.tumpul(g, x, y, lebar, tinggi, warna);
        int ekor = saya ? x + lebar : x - 3;
        g.fill(ekor, y + 3, ekor + 3, y + 4, warna);
        g.fill(saya ? ekor : ekor + 1, y + 4, saya ? ekor + 2 : ekor + 3, y + 5, warna);
        g.fill(saya ? ekor : ekor + 2, y + 5, saya ? ekor + 1 : ekor + 3, y + 6, warna);
        for (int i = 0; i < baris.size(); i++) {
            g.drawString(font, baris.get(i), x + 6, y + 4 + i * 10, saya ? PUTIH : TEKS, false);
        }
        return y + tinggi + 4;
    }

    /** Tombol utama di bawah kartu. Aksi null berarti tidak bisa ditekan. */
    private void tombolKartu(GuiGraphics g, String teks, Runnable aksi) {
        boolean sorot = aksi != null && diAtas(12, 153, 92, 19);
        OjolGambar.tumpul(g, 12, 153, 92, 19, sorot ? 0xFF1C6B31 : GELAP);
        if (aksi != null) g.fill(15, 169, 101, 170, KUNING);
        g.drawString(font, teks, 12 + (92 - font.width(teks)) / 2, 158, aksi == null ? 0xFF9CC9A6 : PUTIH, false);
        if (aksi != null) tombol.add(new Tombol(12, 153, 92, 19, aksi));
    }

    /** Tombol kedua (batal/tolak) di pojok kanan bawah obrolan. */
    private void tombolChat(GuiGraphics g, String teks, Runnable aksi) {
        int l = font.width(teks) + 16;
        int x = CHAT_X + CHAT_L - 6 - l;
        OjolGambar.tumpul(g, x, 155, l, 16, diAtas(x, 155, l, 16) ? 0xFFB52F3B : MERAH);
        g.drawString(font, teks, x + 8, 159, PUTIH, false);
        tombol.add(new Tombol(x, 155, l, 16, aksi));
    }

    private void chip(GuiGraphics g, String teks) {
        OjolGambar.tumpul(g, CHAT_X + 6, 155, font.width(teks) + 14, 16, PUTIH);
        g.drawString(font, teks, CHAT_X + 13, 159, KARTU, false);
    }

    private void tengah(GuiGraphics g, String teks, int cx, int y, int warna) {
        g.drawString(font, teks, cx - font.width(teks) / 2, y, warna, false);
    }

    private boolean diAtas(int x, int y, int l, int t) {
        return tikusX >= x && tikusX < x + l && tikusY >= y && tikusY < y + t;
    }

    private static String titik() {
        return ".".repeat(1 + (int) (System.currentTimeMillis() / 400 % 3));
    }

    private static void radar(GuiGraphics g, int cx, int cy) {
        for (int r = 14; r <= 42; r += 14) {
            for (int d = 0; d < 360; d += 6) {
                double a = Math.toRadians(d);
                int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
                g.fill(px, py, px + 1, py + 1, 0xFF6FC283);
            }
        }
        double a = Math.toRadians(System.currentTimeMillis() / 5 % 360);
        for (int r = 0; r <= 42; r += 2) {
            int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px - 1, py - 1, px + 1, py + 1, KARTU);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        double mx = mouseX / skala() - kiri(), my = mouseY / skala() - atas();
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
