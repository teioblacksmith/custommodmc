package id.ekonomiemerald;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import id.ekonomiemerald.ojol.SkinPemain;
import id.ekonomiemerald.ojol.TinggiDuduk;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

public final class Perintah {
    private static final int MAKS_TARIK = 2304; // 36 stack

    private Perintah() {}

    public static void daftar(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("saldo")
                .executes(c -> saldo(c.getSource().getPlayerOrException())));

        dispatcher.register(Commands.literal("bank")
                .executes(c -> saldo(c.getSource().getPlayerOrException()))
                .then(Commands.literal("setor")
                        .then(Commands.literal("semua")
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    return setor(p, Dompet.hitung(p, Items.EMERALD));
                                }))
                        .then(Commands.argument("jumlah", IntegerArgumentType.integer(1))
                                .executes(c -> setor(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "jumlah")))))
                .then(Commands.literal("tarik")
                        .then(Commands.argument("jumlah", IntegerArgumentType.integer(1, MAKS_TARIK))
                                .executes(c -> tarik(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "jumlah"))))));

        dispatcher.register(Commands.literal("bayar")
                .then(Commands.argument("pemain", EntityArgument.player())
                        .then(Commands.argument("jumlah", IntegerArgumentType.integer(1))
                                .executes(c -> bayar(c.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(c, "pemain"),
                                        IntegerArgumentType.getInteger(c, "jumlah"))))));

        // Mengatur tinggi duduk penumpang ojol; makin kecil angkanya makin rendah.
        dispatcher.register(Commands.literal("ojol")
                .then(Commands.literal("duduk")
                        .executes(c -> infoDuduk(c.getSource()))
                        .then(Commands.argument("tinggi", DoubleArgumentType.doubleArg(-1.5, 0.5))
                                .executes(c -> {
                                    TinggiDuduk.atur(DoubleArgumentType.getDouble(c, "tinggi"));
                                    return infoDuduk(c.getSource());
                                }))));

        dispatcher.register(Commands.literal("ojol")
                .then(Commands.literal("skin")
                        .executes(c -> daftarSkin(c.getSource()))
                        .then(Commands.literal("muatulang")
                                .executes(c -> {
                                    SkinPemain.muat();
                                    c.getSource().sendSuccess(() -> Component.literal("Memuat ulang skin..."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("tambah")
                                .then(Commands.argument("username", StringArgumentType.word())
                                        .executes(c -> tambahSkin(c.getSource(),
                                                StringArgumentType.getString(c, "username")))))));

        dispatcher.register(Commands.literal("toko")
                .executes(c -> {
                    TokoMenu.buka(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("muatulang")
                        .requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            TokoConfig.muat();
                            c.getSource().sendSuccess(() -> Component.literal(
                                    "Toko dimuat ulang: " + TokoConfig.daftar().size() + " barang."), true);
                            return 1;
                        })));
    }

    private static int daftarSkin(CommandSourceStack sumber) {
        var skin = SkinPemain.siap();
        String nama = String.join(", ", skin.stream().map(SkinPemain.Skin::nama).toList());
        sumber.sendSuccess(() -> Component.literal("Skin pemain siap (" + skin.size() + "): " + nama), false);
        return 1;
    }

    private static int tambahSkin(CommandSourceStack sumber, String username) {
        sumber.sendSuccess(() -> Component.literal("Mencari skin " + username + "..."), false);
        SkinPemain.tambah(username, hasil -> sumber.getServer().execute(() -> sumber.sendSuccess(
                () -> Component.literal(hasil == null
                        ? "Skin " + username + " tidak bisa diambil. Cek ejaan username dan internet."
                        : "Skin " + hasil.nama() + " ditambahkan."), false)));
        return 1;
    }

    private static int infoDuduk(CommandSourceStack sumber) {
        sumber.sendSuccess(() -> Component.literal("Tinggi duduk penumpang: " + TinggiDuduk.nilai()
                + " (bawaan " + TinggiDuduk.BAWAAN + ")"), false);
        return 1;
    }

    private static int saldo(ServerPlayer p) {
        long bank = Bank.ambil(p.server).saldo(p.getUUID());
        int kantong = Dompet.hitung(p, Items.EMERALD);
        pesan(p, "Kantong: " + kantong + " emerald | Bank: " + bank + " emerald");
        Bank.sinkron(p);
        return 1;
    }

    private static int setor(ServerPlayer p, int jumlah) {
        if (jumlah <= 0 || Dompet.hitung(p, Items.EMERALD) < jumlah) {
            pesan(p, "Emerald di kantong tidak cukup.");
            return 0;
        }
        Dompet.ambil(p, Items.EMERALD, jumlah);
        Bank.ambil(p.server).ubah(p.getUUID(), jumlah);
        Bank.sinkron(p);
        pesan(p, "Menyetor " + jumlah + " emerald ke bank.");
        return 1;
    }

    private static int tarik(ServerPlayer p, int jumlah) {
        Bank bank = Bank.ambil(p.server);
        if (bank.saldo(p.getUUID()) < jumlah) {
            pesan(p, "Saldo bank tidak cukup.");
            return 0;
        }
        bank.ubah(p.getUUID(), -jumlah);
        Dompet.beri(p, Items.EMERALD, jumlah);
        Bank.sinkron(p);
        pesan(p, "Menarik " + jumlah + " emerald dari bank.");
        return 1;
    }

    private static int bayar(ServerPlayer dari, ServerPlayer ke, int jumlah) {
        if (dari == ke) {
            pesan(dari, "Kamu tidak bisa membayar diri sendiri.");
            return 0;
        }
        if (Dompet.hitung(dari, Items.EMERALD) < jumlah) {
            pesan(dari, "Emerald di kantong tidak cukup.");
            return 0;
        }
        Dompet.ambil(dari, Items.EMERALD, jumlah);
        Dompet.beri(ke, Items.EMERALD, jumlah);
        pesan(dari, "Kamu membayar " + jumlah + " emerald ke " + ke.getScoreboardName() + ".");
        pesan(ke, "Kamu menerima " + jumlah + " emerald dari " + dari.getScoreboardName() + ".");
        return 1;
    }

    private static void pesan(ServerPlayer p, String teks) {
        p.sendSystemMessage(Component.literal(teks));
    }
}
