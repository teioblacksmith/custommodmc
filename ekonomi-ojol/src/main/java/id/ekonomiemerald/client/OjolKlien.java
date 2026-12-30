package id.ekonomiemerald.client;

import id.ekonomiemerald.net.OjolAksiPayload;
import id.ekonomiemerald.net.OjolStatusPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Random;

/** Keadaan Ojol di sisi client. Mode Penumpang hanya simulasi, jadi seluruhnya ada di sini. */
public final class OjolKlien {
    public static final int DIAM = 0, MENCARI = 1, MENUJU = 2, SAMPAI = 3;
    private static final String[] DRIVER = {"Pak Slamet", "Mas Rudi", "Bang Ucok", "Mbak Ayu", "Pak Dedi"};
    private static final Random ACAK = new Random();

    public static int penumpang = DIAM;
    public static int sisa;
    public static String driver = "";
    public static String plat = "";

    public static OjolStatusPayload status = kosong();

    private OjolKlien() {}

    private static OjolStatusPayload kosong() {
        return new OjolStatusPayload(OjolStatusPayload.KOSONG, "", 0, 0, 0, 0, false, 0, 0, 0, 0, 0);
    }

    public static void reset() {
        penumpang = DIAM;
        status = kosong();
    }

    public static void kirim(int aksi) {
        PacketDistributor.sendToServer(new OjolAksiPayload(aksi));
    }

    public static void terima(OjolStatusPayload baru) {
        Minecraft mc = Minecraft.getInstance();
        if (baru.tahap() == OjolStatusPayload.TAWARAN && status.tahap() != OjolStatusPayload.TAWARAN && mc.player != null) {
            mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.8F);
        }
        status = baru;
    }

    public static void pesan() {
        penumpang = MENCARI;
        sisa = 100 + ACAK.nextInt(100);
    }

    public static void batalPesan() {
        penumpang = DIAM;
    }

    public static void tick() {
        if (penumpang == DIAM || --sisa > 0) return;
        Minecraft mc = Minecraft.getInstance();
        switch (penumpang) {
            case MENCARI -> {
                penumpang = MENUJU;
                sisa = 200;
                driver = DRIVER[ACAK.nextInt(DRIVER.length)];
                plat = "B " + (1000 + ACAK.nextInt(9000)) + " " + (char) ('A' + ACAK.nextInt(26))
                        + (char) ('A' + ACAK.nextInt(26));
                beritahu(mc, "Ojol: driver ditemukan, " + driver + " sedang menuju ke kamu.");
            }
            case MENUJU -> {
                penumpang = SAMPAI;
                sisa = 100;
                beritahu(mc, "Ojol: " + driver + " sudah sampai.");
            }
            default -> penumpang = DIAM;
        }
    }

    private static void beritahu(Minecraft mc, String teks) {
        if (mc.player == null) return;
        mc.player.displayClientMessage(Component.literal(teks), false);
        mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.2F);
    }
}
