package id.ekonomiemerald.ojol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import id.ekonomiemerald.EkonomiMod;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Skin pemain asli untuk penumpang. Username dibaca dari config/ekonomiemerald-skin.txt,
 * lalu UUID dan bentuk lengannya ditanyakan ke server Mojang di thread terpisah.
 */
public final class SkinPemain {
    public record Skin(String nama, UUID id, boolean ramping) {}

    private static final List<String> BAWAAN = List.of(
            "Notch", "jeb_", "Dinnerbone", "Grumm", "Technoblade", "Dream", "Grian", "CaptainSparklez",
            "Mumbo", "xisumavoid", "TommyInnit", "Tubbo", "Ph1LzA", "GeorgeNotFound", "Sapnap", "BadBoyHalo");

    private static final List<Skin> SIAP = new CopyOnWriteArrayList<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final ExecutorService ANTREAN = Executors.newSingleThreadExecutor(tugas -> {
        Thread thread = new Thread(tugas, "ojol-skin");
        thread.setDaemon(true);
        return thread;
    });

    private SkinPemain() {}

    public static List<Skin> siap() {
        return List.copyOf(SIAP);
    }

    public static void muat() {
        SIAP.clear();
        for (String nama : bacaDaftar()) {
            ANTREAN.execute(() -> ambil(nama));
        }
    }

    /** Hasilnya (null kalau gagal) diberikan di thread lain. */
    public static void tambah(String nama, Consumer<Skin> selesai) {
        ANTREAN.execute(() -> {
            Skin skin = ambil(nama);
            if (skin != null && bacaDaftar().stream().noneMatch(n -> n.equalsIgnoreCase(skin.nama()))) {
                try {
                    Files.writeString(file(), skin.nama() + System.lineSeparator(), StandardOpenOption.APPEND);
                } catch (IOException e) {
                    EkonomiMod.LOG.warn("Gagal menyimpan daftar skin", e);
                }
            }
            selesai.accept(skin);
        });
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("ekonomiemerald-skin.txt");
    }

    private static List<String> bacaDaftar() {
        try {
            if (!Files.exists(file())) {
                Files.writeString(file(), "# Satu username Minecraft per baris. Skin akun itu dipakai penumpang ojol.\n"
                        + String.join("\n", BAWAAN) + "\n");
            }
            List<String> hasil = new ArrayList<>();
            for (String baris : Files.readAllLines(file())) {
                String nama = baris.trim();
                if (nama.matches("[A-Za-z0-9_]{1,16}")) hasil.add(nama);
            }
            return hasil;
        } catch (IOException e) {
            EkonomiMod.LOG.warn("Gagal membaca daftar skin", e);
            return BAWAAN;
        }
    }

    private static Skin ambil(String nama) {
        if (!nama.matches("[A-Za-z0-9_]{1,16}")) return null;
        try {
            JsonObject akun = json("https://api.mojang.com/users/profiles/minecraft/" + nama);
            if (akun == null) return null;
            String id = akun.get("id").getAsString();
            UUID uuid = UUID.fromString(id.replaceFirst(
                    "(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
            JsonObject profil = json("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
            Skin skin = new Skin(akun.get("name").getAsString(), uuid, profil != null && lenganRamping(profil));
            SIAP.removeIf(s -> s.id().equals(uuid));
            SIAP.add(skin);
            return skin;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | RuntimeException e) {
            EkonomiMod.LOG.warn("Skin '{}' tidak bisa diambil: {}", nama, e.toString());
            return null;
        }
    }

    private static JsonObject json(String alamat) throws IOException, InterruptedException {
        HttpRequest minta = HttpRequest.newBuilder(URI.create(alamat)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> jawab = HTTP.send(minta, HttpResponse.BodyHandlers.ofString());
        if (jawab.statusCode() != 200) return null;
        return JsonParser.parseString(jawab.body()).getAsJsonObject();
    }

    private static boolean lenganRamping(JsonObject profil) {
        for (JsonElement isi : profil.getAsJsonArray("properties")) {
            JsonObject properti = isi.getAsJsonObject();
            if (!properti.get("name").getAsString().equals("textures")) continue;
            String teks = new String(Base64.getDecoder().decode(properti.get("value").getAsString()),
                    StandardCharsets.UTF_8);
            JsonObject textures = JsonParser.parseString(teks).getAsJsonObject().getAsJsonObject("textures");
            JsonObject skin = textures.getAsJsonObject("SKIN");
            return skin != null && skin.has("metadata")
                    && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
        }
        return false;
    }
}
