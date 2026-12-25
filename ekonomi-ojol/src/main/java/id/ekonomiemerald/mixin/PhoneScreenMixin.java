package id.ekonomiemerald.mixin;

import id.ekonomiemerald.client.AplikasiOjol;
import id.ekonomiemerald.client.OjolScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Menambahkan ikon Ojol ke layar utama HP Mobile Networks, tanpa mengubah jar-nya. */
@Mixin(targets = "com.nathan.mobilenetworks.client.PhoneScreen", remap = false)
public abstract class PhoneScreenMixin {
    @Inject(method = "homeApps", at = @At("RETURN"), remap = false)
    private void ojol$tambah(CallbackInfoReturnable<List<Object>> cir) {
        AplikasiOjol.tambah(cir.getReturnValue());
    }

    @Inject(method = "openHomeApp", at = @At("HEAD"), cancellable = true, remap = false)
    private void ojol$buka(@Coerce Object app, CallbackInfo ci) {
        if (AplikasiOjol.milikOjol(app)) {
            Minecraft.getInstance().setScreen(new OjolScreen((Screen) (Object) this));
            ci.cancel();
        }
    }

    @Inject(method = "drawAppTile", at = @At("RETURN"), remap = false)
    private void ojol$ikon(GuiGraphics g, int x, int y, int ukuran, @Coerce Object ikon, String label, int warna,
                           CallbackInfo ci) {
        if (AplikasiOjol.LABEL.equals(label)) AplikasiOjol.gambarIkon(g, x, y, ukuran);
    }
}
