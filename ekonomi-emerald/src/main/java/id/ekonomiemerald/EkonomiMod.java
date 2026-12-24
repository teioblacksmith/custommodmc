package id.ekonomiemerald;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EkonomiMod implements ModInitializer {
    public static final String MOD_ID = "ekonomiemerald";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(BankPayload.TYPE, BankPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> TokoConfig.muat());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> Perintah.daftar(dispatcher));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Bank.sinkron(handler.player));
    }
}
