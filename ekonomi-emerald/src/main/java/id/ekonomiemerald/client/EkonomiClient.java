package id.ekonomiemerald.client;

import com.mojang.blaze3d.platform.InputConstants;
import id.ekonomiemerald.BankPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Tampilan emerald di layar. Tekan H untuk ganti: lengkap, ringkas, sembunyi. */
public class EkonomiClient implements ClientModInitializer {
    private enum Mode { LENGKAP, RINGKAS, SEMBUNYI }

    private static final ResourceLocation IKON = ResourceLocation.withDefaultNamespace("textures/item/emerald.png");
    private static final int PER_BARIS = 16;
    private static final int MAKS_IKON = 160;
    private static final int UKURAN = 8;
    private static final int JARAK = 9;

    private Mode mode = Mode.LENGKAP;
    private long saldoBank = -1;
    private int sebelumnya = -1;
    private int selisih = 0;
    private int sisaTick = 0;

    @Override
    public void onInitializeClient() {
        KeyMapping tombol = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.ekonomiemerald.hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.ekonomiemerald"));

        ClientPlayNetworking.registerGlobalReceiver(BankPayload.TYPE,
                (payload, context) -> saldoBank = payload.saldo());

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            saldoBank = -1;
            sebelumnya = -1;
            sisaTick = 0;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (tombol.consumeClick()) {
                mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
            }
            if (client.player == null) return;
            int sekarang = client.player.getInventory().countItem(Items.EMERALD);
            // 40 tick pertama diabaikan supaya inventory yang baru dimuat tidak muncul sebagai "+N".
            if (sebelumnya >= 0 && sekarang != sebelumnya && client.player.tickCount > 40) {
                selisih = (sisaTick > 0 ? selisih : 0) + sekarang - sebelumnya;
                sisaTick = 60;
            } else if (sisaTick > 0) {
                sisaTick--;
            }
            sebelumnya = sekarang;
        });

        HudRenderCallback.EVENT.register((g, delta) -> gambar(g));
    }

    private void gambar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == Mode.SEMBUNYI || mc.player == null || mc.options.hideGui
                || mc.getDebugOverlay().showDebugScreen()) return;

        int kantong = mc.player.getInventory().countItem(Items.EMERALD);
        int blok = mc.player.getInventory().countItem(Items.EMERALD_BLOCK);

        String judul = "Kantong: " + kantong;
        String bank = saldoBank >= 0 ? "Bank: " + saldoBank : null;
        String infoBlok = blok > 0 ? "Blok: " + blok + " (= " + blok * 9 + ")" : null;

        int ikon = mode == Mode.LENGKAP ? Math.min(kantong, MAKS_IKON) : 0;
        int barisIkon = (ikon + PER_BARIS - 1) / PER_BARIS;
        String lebih = mode == Mode.LENGKAP && kantong > MAKS_IKON ? "+" + (kantong - MAKS_IKON) + " lagi" : null;

        int lebar = 20 + mc.font.width(judul) + 30;
        if (bank != null) lebar = Math.max(lebar, mc.font.width(bank));
        if (infoBlok != null) lebar = Math.max(lebar, mc.font.width(infoBlok));
        if (ikon > 0) lebar = Math.max(lebar, Math.min(ikon, PER_BARIS) * JARAK);
        int tinggi = 18 + (bank != null ? 11 : 0) + (infoBlok != null ? 11 : 0)
                + barisIkon * JARAK + (lebih != null ? 11 : 0);

        int x = 6;
        int y = 6;
        g.fill(x - 3, y - 3, x + lebar + 3, y + tinggi + 3, 0x90000000);

        g.renderItem(new ItemStack(Items.EMERALD), x, y);
        g.drawString(mc.font, judul, x + 20, y + 4, 0xFF55FF55);
        if (sisaTick > 0 && selisih != 0) {
            String teks = (selisih > 0 ? "+" : "") + selisih;
            g.drawString(mc.font, teks, x + 24 + mc.font.width(judul), y + 4,
                    selisih > 0 ? 0xFFFFFF55 : 0xFFFF5555);
        }
        y += 18;

        if (bank != null) {
            g.drawString(mc.font, bank, x, y, 0xFFFFFFFF);
            y += 11;
        }
        if (infoBlok != null) {
            g.drawString(mc.font, infoBlok, x, y, 0xFFAAAAAA);
            y += 11;
        }
        // Satu ikon kecil untuk setiap emerald di kantong.
        for (int i = 0; i < ikon; i++) {
            int ix = x + (i % PER_BARIS) * JARAK;
            int iy = y + (i / PER_BARIS) * JARAK;
            g.blit(IKON, ix, iy, 0, 0, UKURAN, UKURAN, UKURAN, UKURAN);
        }
        y += barisIkon * JARAK;
        if (lebih != null) {
            g.drawString(mc.font, lebih, x, y + 1, 0xFF55FF55);
        }
    }
}
