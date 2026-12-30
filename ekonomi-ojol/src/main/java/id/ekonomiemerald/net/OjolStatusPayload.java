package id.ekonomiemerald.net;

import id.ekonomiemerald.EkonomiMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> client: keadaan order pengemudi. (x,y,z) = titik yang harus dituju. */
public record OjolStatusPayload(int tahap, String nama, int x, int y, int z,
                                int jarakAntar, boolean diklik, int upahTerakhir,
                                int asalX, int asalZ, int tujuanX, int tujuanZ) implements CustomPacketPayload {
    public static final int KOSONG = 0, MEMINDAI = 1, TAWARAN = 2, JEMPUT = 3, ANTAR = 4;

    public static final Type<OjolStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EkonomiMod.MOD_ID, "ojol_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OjolStatusPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.tahap());
                buf.writeUtf(p.nama());
                buf.writeInt(p.x());
                buf.writeInt(p.y());
                buf.writeInt(p.z());
                buf.writeVarInt(p.jarakAntar());
                buf.writeBoolean(p.diklik());
                buf.writeVarInt(p.upahTerakhir());
                buf.writeInt(p.asalX());
                buf.writeInt(p.asalZ());
                buf.writeInt(p.tujuanX());
                buf.writeInt(p.tujuanZ());
            },
            buf -> new OjolStatusPayload(buf.readVarInt(), buf.readUtf(), buf.readInt(), buf.readInt(),
                    buf.readInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(),
                    buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
