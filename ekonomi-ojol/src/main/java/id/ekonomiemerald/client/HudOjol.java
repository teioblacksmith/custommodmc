package id.ekonomiemerald.client;

import com.mojang.math.Axis;
import id.ekonomiemerald.net.OjolStatusPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Panah penunjuk arah dan jarak di tengah atas layar. */
public final class HudOjol {
    private HudOjol() {}

    public static void gambar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        OjolStatusPayload s = OjolKlien.status;
        String teks = switch (s.tahap()) {
            case OjolStatusPayload.MEMINDAI -> "Ojol: mencari order...";
            case OjolStatusPayload.TAWARAN -> "Ojol: order masuk! Buka HP";
            case OjolStatusPayload.JEMPUT -> "Jemput " + s.nama();
            case OjolStatusPayload.ANTAR -> "Antar " + s.nama();
            default -> null;
        };
        if (teks == null) return;
        boolean arah = s.tahap() == OjolStatusPayload.JEMPUT || s.tahap() == OjolStatusPayload.ANTAR;
        double dx = s.x() + 0.5 - mc.player.getX();
        double dz = s.z() + 0.5 - mc.player.getZ();
        if (arah) teks += " - " + (int) Math.hypot(dx, dz) + " m";

        int cx = g.guiWidth() / 2;
        int lebar = mc.font.width(teks) / 2 + 6;
        g.fill(cx - lebar, 4, cx + lebar, 17, 0xC000A513);
        g.drawCenteredString(mc.font, teks, cx, 7, 0xFFFFFFFF);
        if (!arah) return;

        // 0 derajat = lurus ke depan, positif = belok kanan.
        float tujuan = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float relatif = Mth.wrapDegrees(tujuan - mc.gameRenderer.getMainCamera().getYRot());
        g.pose().pushPose();
        g.pose().translate(cx, 31.0F, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(relatif));
        for (int i = 0; i < 8; i++) {
            g.fill(-i - 1, -10 + i, i + 1, -9 + i, 0xFFFFD83D);
        }
        g.fill(-3, -2, 3, 9, 0xFFFFD83D);
        g.pose().popPose();
    }
}
