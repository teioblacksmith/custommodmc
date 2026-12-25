package id.ekonomiemerald.ojol;

import id.ekonomiemerald.EkonomiMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * Mendudukkan penumpang di kendaraan pemain. Immersive Vehicles diakses lewat reflection
 * supaya mod ini tidak butuh jar-nya saat di-build. Diuji hanya terhadap struktur versi 24.0.0.
 */
public final class Kendaraan {
    private static final String KURSI_BUILDER = "mcinterface1211.BuilderEntityLinkedSeat";
    private static final String KURSI_PART = "minecrafttransportsimulator.entities.instances.PartSeat";

    /** kursiMts = null kalau kendaraan biasa (perahu, unta, dll). */
    public record Duduk(Object kursiMts) {}

    private Kendaraan() {}

    /** @return null kalau tidak ada kursi penumpang kosong. */
    public static Duduk dudukkan(ServerPlayer pengemudi, Entity penumpang) {
        Entity kendaraan = pengemudi.getVehicle();
        if (kendaraan == null) return null;
        if (!kendaraan.getClass().getName().equals(KURSI_BUILDER)) {
            return penumpang.startRiding(kendaraan) ? new Duduk(null) : null;
        }
        try {
            Object kursiSaya = isi(kendaraan, "entity");
            if (kursiSaya == null || !kursiSaya.getClass().getName().equals(KURSI_PART)) return null;
            Object mobil = isi(kursiSaya, "vehicleOn");
            if (mobil == null) return null;

            Object kosong = null;
            for (Object part : (List<?>) isi(mobil, "allParts")) {
                if (part == kursiSaya || !part.getClass().getName().equals(KURSI_PART)) continue;
                if (isi(part, "rider") != null) continue;
                Object definisi = isi(part, "placementDefinition");
                boolean kemudi = (Boolean) isi(definisi, "isController");
                if (!kemudi) {
                    kosong = part;
                    break;
                }
            }
            if (kosong == null) return null;

            ClassLoader loader = kendaraan.getClass().getClassLoader();
            Object bungkus = Class.forName("mcinterface1211.WrapperEntity", true, loader)
                    .getMethod("getWrapperFor", Entity.class).invoke(null, penumpang);
            Class<?> tipe = Class.forName("minecrafttransportsimulator.mcinterface.IWrapperEntity", true, loader);
            kosong.getClass().getMethod("setRider", tipe, boolean.class).invoke(kosong, bungkus, true);
            return penumpang.isPassenger() ? new Duduk(kosong) : null;
        } catch (ReflectiveOperationException | ClassCastException | NullPointerException e) {
            EkonomiMod.LOG.error("Gagal mendudukkan penumpang di Immersive Vehicles", e);
            return null;
        }
    }

    public static void turunkan(Duduk duduk, Entity penumpang) {
        if (duduk != null && duduk.kursiMts() != null) {
            try {
                if (isi(duduk.kursiMts(), "rider") != null) {
                    duduk.kursiMts().getClass().getMethod("removeRider").invoke(duduk.kursiMts());
                }
            } catch (ReflectiveOperationException e) {
                EkonomiMod.LOG.error("Gagal menurunkan penumpang", e);
            }
        }
        penumpang.stopRiding();
    }

    private static Object isi(Object objek, String nama) throws ReflectiveOperationException {
        return objek.getClass().getField(nama).get(objek);
    }
}
