package id.ekonomiemerald.ojol;

import id.ekonomiemerald.Dompet;
import id.ekonomiemerald.net.OjolAksiPayload;
import id.ekonomiemerald.net.OjolStatusPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Seluruh alur mode Pengemudi dijalankan di server. */
public final class OjolServer {
    private static final String TANDA = "ojol_pemilik";
    private static final String[] NAMA = {"Budi", "Siti", "Agus", "Dewi", "Joko", "Rina", "Bayu", "Putri", "Andi", "Sari"};
    private static final double RADIUS_TUJUAN = 8.0;

    /** Model Easy NPC (lengan lebar atau ramping) beserta skin bawaannya. */
    private record Rupa(String model, String skin) {}

    private static final Rupa[] RUPA = daftarRupa();
    private static int rupaTerakhir;

    private static Rupa[] daftarRupa() {
        List<Rupa> daftar = new ArrayList<>();
        for (String skin : new String[] {"STEVE", "ALEX", "ARI", "EFE", "KAI", "MAKENA", "NOOR", "SUNNY", "ZURI"}) {
            daftar.add(new Rupa("humanoid", skin));
            daftar.add(new Rupa("humanoid_slim", skin));
        }
        for (String skin : new String[] {"JAYJASONBO", "PROFESSOR_01", "SECURITY_01", "FARMER_01"}) {
            daftar.add(new Rupa("humanoid", skin));
        }
        for (String skin : new String[] {"KAWORRU", "BLACKSMITH_01"}) {
            daftar.add(new Rupa("humanoid_slim", skin));
        }
        return daftar.toArray(new Rupa[0]);
    }

    /** Acak, tapi tidak pernah sama dengan penumpang sebelumnya. */
    private static Rupa rupaBaru(RandomSource acak) {
        int pilih = acak.nextInt(RUPA.length - 1);
        if (pilih >= rupaTerakhir) pilih++;
        rupaTerakhir = pilih;
        return RUPA[pilih];
    }

    private static final class Order {
        int tahap = OjolStatusPayload.MEMINDAI;
        int sisa;
        String nama = "";
        Rupa rupa;
        int jemputX, jemputY, jemputZ;
        int tujuanX, tujuanY, tujuanZ;
        UUID npc;
        boolean diklik;
        Kendaraan.Duduk duduk;
        double laluX, laluZ;
        int diam;
        int hilang;
        long klikTerakhir;
        long pesanTerakhir;
    }

    /** NPC yang sudah diantar, menunggu dihilangkan. */
    private static final class Pergi {
        final ServerLevel level;
        final BlockPos tempat;
        int sisa = 100;

        Pergi(ServerLevel level, BlockPos tempat) {
            this.level = level;
            this.tempat = tempat;
        }
    }

    private static final Map<UUID, Order> ORDER = new HashMap<>();
    private static final Map<UUID, Pergi> PERGI = new HashMap<>();
    private static final Set<UUID> AKTIF = new HashSet<>();
    private static final Map<UUID, Integer> UPAH = new HashMap<>();
    private static long waktu;

    private OjolServer() {}

    public static void reset() {
        ORDER.clear();
        PERGI.clear();
        AKTIF.clear();
        UPAH.clear();
    }

    public static void berhenti(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) batalkan(p);
        PERGI.forEach((id, pergi) -> {
            Entity npc = pergi.level.getEntity(id);
            if (npc != null) npc.discard();
        });
        reset();
    }

    public static boolean penumpangOjol(Entity e) {
        return e.getPersistentData().contains(TANDA);
    }

    /** NPC ojol dari sesi lama (misalnya setelah crash) tidak boleh dimuat lagi. */
    public static boolean sisaLama(Entity e) {
        return penumpangOjol(e) && !AKTIF.contains(e.getUUID());
    }

    public static void aksi(ServerPlayer p, int aksi) {
        Order o = ORDER.get(p.getUUID());
        switch (aksi) {
            case OjolAksiPayload.CARI -> {
                if (o != null) break;
                if (p.level().dimension() != Level.OVERWORLD) {
                    pesan(p, "Ojol hanya beroperasi di Overworld.");
                    break;
                }
                Order baru = new Order();
                baru.sisa = 100 + p.getRandom().nextInt(100);
                ORDER.put(p.getUUID(), baru);
            }
            case OjolAksiPayload.TERIMA -> {
                if (o != null && o.tahap == OjolStatusPayload.TAWARAN) o.tahap = OjolStatusPayload.JEMPUT;
            }
            case OjolAksiPayload.TOLAK -> {
                if (o != null && o.tahap == OjolStatusPayload.TAWARAN) {
                    o.tahap = OjolStatusPayload.MEMINDAI;
                    o.sisa = 60 + p.getRandom().nextInt(80);
                }
            }
            case OjolAksiPayload.BATAL -> batalkan(p);
            default -> { }
        }
        kirim(p);
    }

    public static void batalkan(ServerPlayer p) {
        Order o = ORDER.remove(p.getUUID());
        if (o == null) return;
        if (o.npc != null) {
            Entity npc = p.server.overworld().getEntity(o.npc);
            if (npc != null) {
                Kendaraan.turunkan(o.duduk, npc);
                npc.discard();
            }
            AKTIF.remove(o.npc);
        }
    }

    public static void klik(ServerPlayer p, Entity target) {
        Order o = ORDER.get(p.getUUID());
        if (o == null || o.tahap != OjolStatusPayload.JEMPUT || !target.getUUID().equals(o.npc)) return;
        if (waktu - o.klikTerakhir < 10) return;
        o.klikTerakhir = waktu;
        o.diklik = true;
        if (p.getVehicle() == null) {
            pesan(p, o.nama + ": Siap, Bang! Naik dulu ke kendaraannya, saya nyusul.");
        }
        kirim(p);
    }

    public static void tick(MinecraftServer server) {
        waktu++;
        Iterator<Map.Entry<UUID, Pergi>> it = PERGI.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pergi> e = it.next();
            Pergi pergi = e.getValue();
            Entity npc = pergi.level.getEntity(e.getKey());
            pergi.sisa--;
            // Ulangi pemindahan sekali, karena kendaraan bisa menggeser penumpang saat turun.
            if (npc != null && pergi.sisa == 90) {
                npc.teleportTo(pergi.tempat.getX() + 0.5, pergi.tempat.getY(), pergi.tempat.getZ() + 0.5);
            }
            if (pergi.sisa <= 0) {
                if (npc != null) npc.discard();
                AKTIF.remove(e.getKey());
                it.remove();
            }
        }

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Order o = ORDER.get(p.getUUID());
            if (o == null) continue;
            ServerLevel level = server.overworld();
            switch (o.tahap) {
                case OjolStatusPayload.MEMINDAI -> memindai(p, level, o);
                case OjolStatusPayload.TAWARAN -> {
                    if (--o.sisa <= 0) {
                        o.tahap = OjolStatusPayload.MEMINDAI;
                        o.sisa = 100;
                    }
                }
                case OjolStatusPayload.JEMPUT -> jemput(p, level, o);
                case OjolStatusPayload.ANTAR -> antar(p, level, o);
                default -> { }
            }
            if (waktu % 10 == 0 && ORDER.containsKey(p.getUUID())) {
                kirim(p);
                penanda(p, level, o);
            }
        }
    }

    private static void memindai(ServerPlayer p, ServerLevel level, Order o) {
        if (p.level() != level || --o.sisa > 0) return;
        RandomSource acak = p.getRandom();
        BlockPos jemput = titikAcak(level, acak, p.getX(), p.getZ(), 60, 140);
        BlockPos tujuan = titikAcak(level, acak, jemput.getX(), jemput.getZ(), 150, 350);
        o.jemputX = jemput.getX();
        o.jemputY = p.getBlockY();
        o.jemputZ = jemput.getZ();
        o.tujuanX = tujuan.getX();
        o.tujuanY = p.getBlockY();
        o.tujuanZ = tujuan.getZ();
        o.nama = NAMA[acak.nextInt(NAMA.length)];
        o.rupa = rupaBaru(acak);
        o.tahap = OjolStatusPayload.TAWARAN;
        o.sisa = 600; // 30 detik untuk menjawab
        o.diklik = false;
        o.npc = null;
        kirim(p);
    }

    /** Titik acak yang bukan laut atau sungai, di dalam world border. */
    private static BlockPos titikAcak(ServerLevel level, RandomSource acak, double x, double z, int min, int maks) {
        BlockPos hasil = BlockPos.containing(x + min, 64, z);
        for (int i = 0; i < 40; i++) {
            double sudut = acak.nextDouble() * Math.PI * 2;
            double jarak = min + acak.nextDouble() * (maks - min);
            BlockPos calon = BlockPos.containing(x + Math.cos(sudut) * jarak, 64, z + Math.sin(sudut) * jarak);
            if (!level.getWorldBorder().isWithinBounds(calon)) continue;
            hasil = calon;
            var bioma = level.getBiome(calon);
            if (!bioma.is(BiomeTags.IS_OCEAN) && !bioma.is(BiomeTags.IS_RIVER)) break;
        }
        return hasil;
    }

    /** Tempat berdiri terdekat yang tingginya paling mirip acuanY (supaya tidak di atap). */
    private static BlockPos pijakan(ServerLevel level, int x, int z, int acuanY) {
        BlockPos terbaik = null;
        double nilaiTerbaik = Double.MAX_VALUE;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (!level.isLoaded(new BlockPos(x + dx, acuanY, z + dz))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                BlockPos kaki = new BlockPos(x + dx, y, z + dz);
                BlockState lantai = level.getBlockState(kaki.below());
                if (!lantai.getFluidState().isEmpty() || lantai.getCollisionShape(level, kaki.below()).isEmpty()) continue;
                if (!kosong(level, kaki) || !kosong(level, kaki.above())) continue;
                double nilai = Math.abs(y - acuanY) + (Math.abs(dx) + Math.abs(dz)) * 0.2;
                if (nilai < nilaiTerbaik) {
                    nilaiTerbaik = nilai;
                    terbaik = kaki;
                }
            }
        }
        return terbaik;
    }

    private static boolean kosong(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    private static void jemput(ServerPlayer p, ServerLevel level, Order o) {
        if (p.level() != level) return;
        Entity npc = o.npc == null ? null : level.getEntity(o.npc);
        if (npc == null || npc.isRemoved()) {
            BlockPos titik = new BlockPos(o.jemputX, o.jemputY, o.jemputZ);
            if (jarakDatar(p.getX(), p.getZ(), o.jemputX, o.jemputZ) > 56 || !level.isPositionEntityTicking(titik)) return;
            // Kalau NPC pernah ada, tunggu sebentar: mungkin chunk-nya masih memuat entity.
            if (o.npc != null && ++o.hilang < 60) return;
            munculkan(p, level, o);
            return;
        }
        o.hilang = 0;
        o.jemputX = npc.getBlockX();
        o.jemputY = npc.getBlockY();
        o.jemputZ = npc.getBlockZ();
        if (!npc.isPassenger() && waktu % 5 == 0) {
            float arah = (float) Math.toDegrees(Math.atan2(-(p.getX() - npc.getX()), p.getZ() - npc.getZ()));
            npc.setYRot(arah);
            npc.setYHeadRot(arah);
            npc.setYBodyRot(arah);
        }
        if (p.getVehicle() == null || p.distanceTo(npc) > 8) return;
        if (!o.diklik) {
            ingatkan(p, o, "Klik kanan " + o.nama + " untuk menaikkannya.");
            return;
        }
        Kendaraan.Duduk duduk = Kendaraan.dudukkan(p, npc);
        if (duduk == null) {
            ingatkan(p, o, "Tidak ada kursi penumpang kosong di kendaraan ini.");
            return;
        }
        o.duduk = duduk;
        o.tahap = OjolStatusPayload.ANTAR;
        o.diam = 0;
        o.hilang = 0;
        o.laluX = npc.getX();
        o.laluZ = npc.getZ();
        pesan(p, o.nama + ": Gas, Bang! Sesuai aplikasi ya.");
        kirim(p);
    }

    private static void munculkan(ServerPlayer p, ServerLevel level, Order o) {
        BlockPos tempat = pijakan(level, o.jemputX, o.jemputZ, p.getBlockY());
        if (tempat == null) {
            // Tidak ada daratan: geser titik jemput.
            BlockPos baru = titikAcak(level, p.getRandom(), o.jemputX, o.jemputZ, 16, 40);
            o.jemputX = baru.getX();
            o.jemputZ = baru.getZ();
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("easy_npc", o.rupa.model());
        EntityType<?> jenis = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (jenis == null) jenis = EntityType.VILLAGER;
        Entity npc = jenis.create(level);
        if (npc == null) return;
        npc.moveTo(tempat.getX() + 0.5, tempat.getY(), tempat.getZ() + 0.5, 0.0F, 0.0F);
        if (jenis != EntityType.VILLAGER) {
            // Easy NPC menyimpan pilihan skin di tag "VariantType".
            CompoundTag data = npc.saveWithoutId(new CompoundTag());
            data.putString("VariantType", o.rupa.skin());
            npc.load(data);
        }
        npc.setCustomName(Component.literal(o.nama + " (Penumpang)"));
        npc.setCustomNameVisible(true);
        npc.setInvulnerable(true);
        if (npc instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        npc.getPersistentData().putUUID(TANDA, p.getUUID());
        if (o.npc != null) AKTIF.remove(o.npc);
        AKTIF.add(npc.getUUID());
        if (level.addFreshEntity(npc)) {
            o.npc = npc.getUUID();
            o.jemputY = tempat.getY();
            o.hilang = 0;
        } else {
            AKTIF.remove(npc.getUUID());
        }
    }

    private static void antar(ServerPlayer p, ServerLevel level, Order o) {
        Entity npc = level.getEntity(o.npc);
        if (npc == null || npc.isRemoved() || !npc.isPassenger()) {
            if (++o.hilang < 40) return;
            // Kendaraan rusak atau penumpang terlepas: kembali ke tahap jemput.
            o.tahap = OjolStatusPayload.JEMPUT;
            o.duduk = null;
            o.hilang = 0;
            if (npc != null) {
                o.jemputX = npc.getBlockX();
                o.jemputY = npc.getBlockY();
                o.jemputZ = npc.getBlockZ();
            }
            pesan(p, o.nama + " turun dari kendaraan. Dekati lagi untuk melanjutkan.");
            return;
        }
        o.hilang = 0;
        o.jemputX = npc.getBlockX();
        o.jemputY = npc.getBlockY();
        o.jemputZ = npc.getBlockZ();
        double laju = jarakDatar(npc.getX(), npc.getZ(), o.laluX, o.laluZ);
        o.laluX = npc.getX();
        o.laluZ = npc.getZ();
        if (jarakDatar(npc.getX(), npc.getZ(), o.tujuanX + 0.5, o.tujuanZ + 0.5) > RADIUS_TUJUAN
                || p.distanceTo(npc) > 16) {
            o.diam = 0;
            return;
        }
        if (laju > 0.12) {
            o.diam = 0;
            ingatkan(p, o, "Sudah sampai. Berhenti dulu untuk menurunkan " + o.nama + ".");
            return;
        }
        if (++o.diam >= 20) selesai(p, level, o, npc);
    }

    private static void selesai(ServerPlayer p, ServerLevel level, Order o, Entity npc) {
        Kendaraan.turunkan(o.duduk, npc);
        BlockPos turun = pijakan(level, npc.getBlockX() + 3, npc.getBlockZ(), npc.getBlockY());
        if (turun == null) turun = npc.blockPosition();
        npc.teleportTo(turun.getX() + 0.5, turun.getY(), turun.getZ() + 0.5);
        PERGI.put(npc.getUUID(), new Pergi(level, turun));

        int upah = upahAcak(p.getRandom());
        Dompet.beri(p, Items.EMERALD, upah);
        UPAH.put(p.getUUID(), upah);
        ORDER.remove(p.getUUID());
        pesan(p, o.nama + ": Makasih ya, Bang! Order selesai, kamu dapat " + upah + " emerald.");
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
        kirim(p);
    }

    /** 5..15 emerald. Bobot 11 untuk 5, turun satu per angka sampai 1 untuk 15. */
    static int upahAcak(RandomSource acak) {
        int undi = acak.nextInt(66);
        for (int n = 5; n < 15; n++) {
            undi -= 16 - n;
            if (undi < 0) return n;
        }
        return 15;
    }

    /** Tiang partikel di titik tujuan, hanya terlihat oleh pengemudinya. */
    private static void penanda(ServerPlayer p, ServerLevel level, Order o) {
        if (p.level() != level || (o.tahap != OjolStatusPayload.JEMPUT && o.tahap != OjolStatusPayload.ANTAR)) return;
        boolean antar = o.tahap == OjolStatusPayload.ANTAR;
        int x = antar ? o.tujuanX : o.jemputX;
        int z = antar ? o.tujuanZ : o.jemputZ;
        if (jarakDatar(p.getX(), p.getZ(), x, z) > 160) return;
        int y = antar ? p.getBlockY() : o.jemputY;
        for (int i = 2; i < 16; i++) {
            level.sendParticles(p, ParticleTypes.END_ROD, true, x + 0.5, y + i, z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static void kirim(ServerPlayer p) {
        Order o = ORDER.get(p.getUUID());
        int upah = UPAH.getOrDefault(p.getUUID(), 0);
        if (o == null) {
            PacketDistributor.sendToPlayer(p, new OjolStatusPayload(OjolStatusPayload.KOSONG, "", 0, 0, 0, 0, false, upah));
            return;
        }
        boolean antar = o.tahap == OjolStatusPayload.ANTAR;
        int jarakAntar = (int) jarakDatar(o.jemputX, o.jemputZ, o.tujuanX, o.tujuanZ);
        PacketDistributor.sendToPlayer(p, new OjolStatusPayload(o.tahap, o.nama,
                antar ? o.tujuanX : o.jemputX, antar ? o.tujuanY : o.jemputY, antar ? o.tujuanZ : o.jemputZ,
                jarakAntar, o.diklik, upah));
    }

    private static double jarakDatar(double x1, double z1, double x2, double z2) {
        return Math.hypot(x2 - x1, z2 - z1);
    }

    private static void ingatkan(ServerPlayer p, Order o, String teks) {
        if (waktu - o.pesanTerakhir < 60) return;
        o.pesanTerakhir = waktu;
        p.displayClientMessage(Component.literal(teks), true);
    }

    private static void pesan(ServerPlayer p, String teks) {
        p.sendSystemMessage(Component.literal(teks));
    }
}
