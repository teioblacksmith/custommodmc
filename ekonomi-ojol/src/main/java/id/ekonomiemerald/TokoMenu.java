package id.ekonomiemerald;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** Toko berbentuk peti. Barang di etalase tidak bisa diambil, hanya dibeli/dijual lewat klik. */
public class TokoMenu extends ChestMenu {
    private final SimpleContainer etalase;
    private final List<TokoConfig.Barang> daftar;

    private TokoMenu(int id, Inventory inv, SimpleContainer etalase, int baris, List<TokoConfig.Barang> daftar) {
        super(tipe(baris), id, inv, etalase, baris);
        this.etalase = etalase;
        this.daftar = daftar;
    }

    public static void buka(ServerPlayer pemain) {
        List<TokoConfig.Barang> daftar = TokoConfig.daftar();
        int baris = Math.max(1, (daftar.size() + 8) / 9);
        SimpleContainer etalase = new SimpleContainer(baris * 9);
        for (int i = 0; i < daftar.size(); i++) {
            etalase.setItem(i, pajangan(daftar.get(i)));
        }
        pemain.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new TokoMenu(id, inv, etalase, baris, daftar),
                Component.literal("Toko Emerald")));
    }

    private static ItemStack pajangan(TokoConfig.Barang b) {
        ItemStack stack = new ItemStack(b.item(), b.jumlah());
        List<Component> info = new ArrayList<>();
        if (b.beli() > 0) {
            info.add(baris("Klik kiri: beli " + b.jumlah() + " = " + b.beli() + " emerald", ChatFormatting.GREEN));
            info.add(baris("Shift + kiri: beli sampai 8 paket", ChatFormatting.GRAY));
        }
        if (b.jual() > 0) {
            info.add(baris("Klik kanan: jual " + b.jumlah() + " = " + b.jual() + " emerald", ChatFormatting.GOLD));
            info.add(baris("Shift + kanan: jual semua paket", ChatFormatting.GRAY));
        }
        stack.set(DataComponents.LORE, new ItemLore(info));
        return stack;
    }

    private static Component baris(String teks, ChatFormatting warna) {
        return Component.literal(teks).withStyle(s -> s.withItalic(false).withColor(warna));
    }

    private static MenuType<?> tipe(int baris) {
        return switch (baris) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    @Override
    public void clicked(int slot, int tombol, ClickType jenis, Player player) {
        // Klik ganda bisa menyedot item etalase, jadi dimatikan.
        if (jenis == ClickType.PICKUP_ALL) return;
        if (jenis != ClickType.QUICK_CRAFT && slot >= 0 && slot < etalase.getContainerSize()) {
            boolean klik = jenis == ClickType.PICKUP || jenis == ClickType.QUICK_MOVE;
            if (klik && (tombol == 0 || tombol == 1) && slot < daftar.size() && player instanceof ServerPlayer p) {
                boolean shift = jenis == ClickType.QUICK_MOVE;
                if (tombol == 0) beli(p, daftar.get(slot), shift);
                else jual(p, daftar.get(slot), shift);
            }
            sendAllDataToRemote();
            return;
        }
        super.clicked(slot, tombol, jenis, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != etalase;
    }

    private static void beli(ServerPlayer p, TokoConfig.Barang b, boolean shift) {
        if (b.beli() <= 0) return;
        int paket = Math.min(shift ? 8 : 1, Dompet.hitung(p, Items.EMERALD) / b.beli());
        if (paket <= 0) {
            p.sendSystemMessage(Component.literal("Emerald tidak cukup."));
            return;
        }
        Dompet.ambil(p, Items.EMERALD, paket * b.beli());
        Dompet.beri(p, b.item(), paket * b.jumlah());
        berhasil(p, "Membeli " + paket * b.jumlah() + "x ", b, " seharga " + paket * b.beli() + " emerald.");
    }

    private static void jual(ServerPlayer p, TokoConfig.Barang b, boolean shift) {
        if (b.jual() <= 0) return;
        int tersedia = Dompet.hitung(p, b.item()) / b.jumlah();
        int paket = shift ? tersedia : Math.min(1, tersedia);
        if (paket <= 0) {
            p.sendSystemMessage(Component.literal("Barangmu kurang, butuh minimal " + b.jumlah() + "."));
            return;
        }
        Dompet.ambil(p, b.item(), paket * b.jumlah());
        Dompet.beri(p, Items.EMERALD, paket * b.jual());
        berhasil(p, "Menjual " + paket * b.jumlah() + "x ", b, " dan dapat " + paket * b.jual() + " emerald.");
    }

    private static void berhasil(ServerPlayer p, String awal, TokoConfig.Barang b, String akhir) {
        p.sendSystemMessage(Component.literal(awal)
                .append(new ItemStack(b.item()).getHoverName())
                .append(akhir));
        p.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
