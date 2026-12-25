package id.ekonomiemerald.mixin;

import id.ekonomiemerald.ojol.TinggiDuduk;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Immersive Vehicles hanya menurunkan posisi duduk untuk pemain, hewan, villager, dan CustomNPCs.
 * Easy NPC tidak termasuk, sehingga duduknya terlalu tinggi.
 */
@Pseudo
@Mixin(targets = "mcinterface1211.WrapperEntity", remap = false)
public abstract class KursiMtsMixin {
    @Shadow(remap = false) @Final protected Entity entity;

    @Inject(method = "getSeatOffset", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void ojol$turunkan(CallbackInfoReturnable<Double> cir) {
        ResourceLocation jenis = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (!jenis.getNamespace().equals("easy_npc") || !jenis.getPath().startsWith("humanoid")) return;
        if (ojol$kursiBerdiri()) return;
        cir.setReturnValue(TinggiDuduk.nilai());
    }

    private boolean ojol$kursiBerdiri() {
        try {
            Object kursi = getClass().getMethod("getEntityRiding").invoke(this);
            if (kursi == null) return true;
            Object definisi = kursi.getClass().getField("definition").get(kursi);
            Object seat = definisi.getClass().getField("seat").get(definisi);
            return (Boolean) seat.getClass().getField("standing").get(seat);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true; // bukan kursi yang dikenal: jangan diubah
        }
    }
}
