package id.ekonomiemerald.net;

import id.ekonomiemerald.EkonomiMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: tombol yang ditekan di aplikasi Ojol. */
public record OjolAksiPayload(int aksi) implements CustomPacketPayload {
    public static final int CARI = 0, TERIMA = 1, TOLAK = 2, BATAL = 3, STATUS = 4;

    public static final Type<OjolAksiPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EkonomiMod.MOD_ID, "ojol_aksi"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OjolAksiPayload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.aksi()),
            buf -> new OjolAksiPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
