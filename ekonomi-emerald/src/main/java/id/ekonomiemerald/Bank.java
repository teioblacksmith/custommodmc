package id.ekonomiemerald;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saldo bank setiap pemain, tersimpan bersama data dunia. */
public class Bank extends SavedData {
    private static final SavedData.Factory<Bank> FACTORY = new SavedData.Factory<>(Bank::new, Bank::muat, null);

    private final Map<UUID, Long> saldo = new HashMap<>();

    public static Bank ambil(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ekonomiemerald_bank");
    }

    public long saldo(UUID pemain) {
        return saldo.getOrDefault(pemain, 0L);
    }

    public void ubah(UUID pemain, long selisih) {
        saldo.put(pemain, Math.max(0L, saldo(pemain) + selisih));
        setDirty();
    }

    public static void sinkron(ServerPlayer pemain) {
        if (ServerPlayNetworking.canSend(pemain, BankPayload.TYPE)) {
            long nilai = ambil(pemain.server).saldo(pemain.getUUID());
            ServerPlayNetworking.send(pemain, new BankPayload(nilai));
        }
    }

    private static Bank muat(CompoundTag tag, HolderLookup.Provider registries) {
        Bank bank = new Bank();
        CompoundTag data = tag.getCompound("saldo");
        for (String kunci : data.getAllKeys()) {
            bank.saldo.put(UUID.fromString(kunci), data.getLong(kunci));
        }
        return bank;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag data = new CompoundTag();
        saldo.forEach((pemain, nilai) -> data.putLong(pemain.toString(), nilai));
        tag.put("saldo", data);
        return tag;
    }
}
