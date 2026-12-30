package id.ekonomiemerald.mixin;

import id.ekonomiemerald.EkonomiMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Immersive Vehicles 24.0.0: saat penumpang yang bukan pemain turun, tanda "kendaraan mode
 * creative" ikut terhapus walau pengemudinya masih creative. Akibatnya kendaraan tanpa bensin
 * langsung mati sampai pengemudi turun lalu naik lagi. Nilainya disimpan lalu dikembalikan.
 */
@Pseudo
@Mixin(targets = "minecrafttransportsimulator.entities.instances.PartSeat", remap = false)
public abstract class KursiLepasMixin {
    @Unique private Object ojol$mobil;

    @Inject(method = "removeRider", at = @At("HEAD"), remap = false, require = 0)
    private void ojol$ingat(CallbackInfo ci) {
        ojol$mobil = null;
        try {
            Object penumpang = getClass().getField("rider").get(this);
            // Pemain memakai WrapperPlayer; hanya penumpang bukan pemain yang ditangani.
            if (penumpang == null || !penumpang.getClass().getName().equals("mcinterface1211.WrapperEntity")) return;
            Object mobil = getClass().getField("vehicleOn").get(this);
            if (mobil != null && mobil.getClass().getField("isCreative").getBoolean(mobil)) ojol$mobil = mobil;
        } catch (ReflectiveOperationException e) {
            EkonomiMod.LOG.warn("Tidak bisa membaca kursi Immersive Vehicles", e);
        }
    }

    @Inject(method = "removeRider", at = @At("RETURN"), remap = false, require = 0)
    private void ojol$kembalikan(CallbackInfo ci) {
        if (ojol$mobil == null) return;
        try {
            ojol$mobil.getClass().getField("isCreative").setBoolean(ojol$mobil, true);
        } catch (ReflectiveOperationException e) {
            EkonomiMod.LOG.warn("Tidak bisa memulihkan mode creative kendaraan", e);
        }
        ojol$mobil = null;
    }
}
