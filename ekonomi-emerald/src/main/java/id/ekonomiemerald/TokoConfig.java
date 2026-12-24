package id.ekonomiemerald;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Daftar harga toko, dibaca dari config/ekonomiemerald-toko.json. */
public final class TokoConfig {
    /** jumlah = isi satu paket; beli/jual = harga emerald per paket (0 = tidak tersedia). */
    public record Barang(Item item, int jumlah, int beli, int jual) {}

    private record Mentah(String item, int jumlah, int beli, int jual) {}

    private static final int MAKS_BARANG = 54;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static List<Barang> daftar = List.of();

    private TokoConfig() {}

    public static List<Barang> daftar() {
        return daftar;
    }

    public static void muat() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("ekonomiemerald-toko.json");
        Mentah[] data = bawaan();
        try {
            if (Files.exists(file)) {
                Mentah[] dibaca = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Mentah[].class);
                if (dibaca != null) data = dibaca;
            } else {
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(data), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            EkonomiMod.LOG.error("Gagal membaca {}, memakai harga bawaan", file, e);
        }

        List<Barang> hasil = new ArrayList<>();
        for (Mentah m : data) {
            if (hasil.size() >= MAKS_BARANG) break;
            if (m == null || m.item() == null) continue;
            ResourceLocation id = ResourceLocation.tryParse(m.item());
            Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null || item == Items.AIR || item == Items.EMERALD
                    || m.jumlah() < 1 || m.beli() < 0 || m.jual() < 0 || (m.beli() == 0 && m.jual() == 0)) {
                EkonomiMod.LOG.warn("Barang toko dilewati: {}", m);
                continue;
            }
            int jumlah = Math.min(m.jumlah(), new ItemStack(item).getMaxStackSize());
            int jual = m.jual();
            if (m.beli() > 0 && jual > m.beli()) {
                EkonomiMod.LOG.warn("Harga jual {} lebih tinggi dari harga beli, penjualan dimatikan", m.item());
                jual = 0;
            }
            hasil.add(new Barang(item, jumlah, m.beli(), jual));
        }
        daftar = List.copyOf(hasil);
    }

    private static Mentah[] bawaan() {
        return new Mentah[] {
                new Mentah("minecraft:bread", 6, 1, 0),
                new Mentah("minecraft:cooked_beef", 4, 2, 0),
                new Mentah("minecraft:torch", 16, 1, 0),
                new Mentah("minecraft:arrow", 16, 1, 0),
                new Mentah("minecraft:oak_log", 8, 1, 0),
                new Mentah("minecraft:ender_pearl", 1, 5, 0),
                new Mentah("minecraft:golden_apple", 1, 12, 0),
                new Mentah("minecraft:iron_ingot", 1, 4, 1),
                new Mentah("minecraft:gold_ingot", 1, 6, 2),
                new Mentah("minecraft:diamond", 1, 24, 8),
                new Mentah("minecraft:wheat", 20, 0, 1),
                new Mentah("minecraft:carrot", 22, 0, 1),
                new Mentah("minecraft:potato", 26, 0, 1),
                new Mentah("minecraft:coal", 15, 0, 1),
                new Mentah("minecraft:string", 20, 0, 1),
                new Mentah("minecraft:rotten_flesh", 32, 0, 1),
                new Mentah("minecraft:bone", 16, 0, 1),
        };
    }
}
