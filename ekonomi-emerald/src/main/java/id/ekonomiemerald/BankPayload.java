package id.ekonomiemerald;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Paket server -> client berisi saldo bank, untuk ditampilkan di layar. */
public record BankPayload(long saldo) implements CustomPacketPayload {
    public static final Type<BankPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EkonomiMod.MOD_ID, "saldo_bank"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BankPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarLong(payload.saldo()),
            buf -> new BankPayload(buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
