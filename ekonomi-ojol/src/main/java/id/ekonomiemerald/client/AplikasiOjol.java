package id.ekonomiemerald.client;

import id.ekonomiemerald.EkonomiMod;
import net.minecraft.client.gui.GuiGraphics;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

public final class AplikasiOjol {
    public static final String LABEL = "Ojol";
    public static final int HIJAU = 0xFF00A513;

    private AplikasiOjol() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void tambah(List<Object> daftar) {
        if (daftar.isEmpty()) return;
        try {
            Class<?> app = daftar.get(0).getClass();
            ClassLoader loader = app.getClassLoader();
            Class page = Class.forName("com.nathan.mobilenetworks.client.PhoneScreen$Page", true, loader);
            Class ikon = Class.forName("com.nathan.mobilenetworks.client.PhoneScreen$AppIcon", true, loader);
            Constructor<?> buat = app.getDeclaredConstructor(page, ikon, String.class, int.class);
            buat.setAccessible(true);
            daftar.add(buat.newInstance(Enum.valueOf(page, "MAPS"), Enum.valueOf(ikon, "MAPS"), LABEL, HIJAU));
        } catch (ReflectiveOperationException | RuntimeException e) {
            EkonomiMod.LOG.error("Gagal menambahkan aplikasi Ojol ke HP", e);
        }
    }

    public static boolean milikOjol(Object app) {
        try {
            Method label = app.getClass().getDeclaredMethod("label");
            label.setAccessible(true);
            return LABEL.equals(label.invoke(app));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** Ikon motor 16x16 yang diregangkan seukuran kotak. */
    public static void gambarIkon(GuiGraphics g, int x, int y, int ukuran) {
        g.fill(x, y, x + ukuran, y + ukuran, HIJAU);
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(ukuran / 16.0F, ukuran / 16.0F, 1.0F);
        motor(g);
        g.pose().popPose();
    }

    static void motor(GuiGraphics g) {
        int putih = 0xFFFFFFFF;
        for (int roda : new int[] {2, 10}) {
            g.fill(roda + 1, 9, roda + 3, 10, putih);
            g.fill(roda, 10, roda + 4, 12, putih);
            g.fill(roda + 1, 12, roda + 3, 13, putih);
            g.fill(roda + 1, 10, roda + 3, 12, HIJAU);
        }
        g.fill(5, 8, 11, 10, putih);
        g.fill(3, 7, 8, 8, putih);
        g.fill(10, 5, 12, 9, putih);
        g.fill(9, 4, 12, 5, putih);
        g.fill(6, 3, 8, 7, putih); // pengendara
        g.fill(6, 1, 9, 3, putih); // helm
    }
}
