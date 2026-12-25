package id.ekonomiemerald;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Hitung, ambil, dan beri item dari inventory. Item yang diberi nama/enchant tidak ikut dihitung. */
public final class Dompet {
    private Dompet() {}

    public static int hitung(ServerPlayer pemain, Item item) {
        Inventory inv = pemain.getInventory();
        ItemStack contoh = new ItemStack(item);
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, contoh)) total += stack.getCount();
        }
        return total;
    }

    /** Panggil hanya setelah memastikan hitung() mencukupi. */
    public static void ambil(ServerPlayer pemain, Item item, int jumlah) {
        Inventory inv = pemain.getInventory();
        ItemStack contoh = new ItemStack(item);
        for (int i = 0; i < inv.getContainerSize() && jumlah > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!ItemStack.isSameItemSameComponents(stack, contoh)) continue;
            int dipakai = Math.min(jumlah, stack.getCount());
            stack.shrink(dipakai);
            jumlah -= dipakai;
        }
        inv.setChanged();
    }

    /** Kalau inventory penuh, sisanya dijatuhkan di kaki pemain. */
    public static void beri(ServerPlayer pemain, Item item, int jumlah) {
        int maks = new ItemStack(item).getMaxStackSize();
        while (jumlah > 0) {
            ItemStack stack = new ItemStack(item, Math.min(jumlah, maks));
            jumlah -= stack.getCount();
            pemain.getInventory().add(stack);
            if (!stack.isEmpty()) pemain.drop(stack, false);
        }
    }
}
