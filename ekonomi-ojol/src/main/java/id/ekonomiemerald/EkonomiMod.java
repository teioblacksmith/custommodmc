package id.ekonomiemerald;

import id.ekonomiemerald.client.KlienPaket;
import id.ekonomiemerald.client.KlienSetup;
import id.ekonomiemerald.net.BankPayload;
import id.ekonomiemerald.net.OjolAksiPayload;
import id.ekonomiemerald.net.OjolStatusPayload;
import id.ekonomiemerald.ojol.OjolServer;
import id.ekonomiemerald.ojol.SkinPemain;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(EkonomiMod.MOD_ID)
public class EkonomiMod {
    public static final String MOD_ID = "ekonomiemerald";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    public EkonomiMod(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            PayloadRegistrar r = e.registrar("1");
            r.playToClient(BankPayload.TYPE, BankPayload.CODEC, (paket, ctx) -> KlienPaket.bank(paket));
            r.playToClient(OjolStatusPayload.TYPE, OjolStatusPayload.CODEC, (paket, ctx) -> KlienPaket.ojol(paket));
            r.playToServer(OjolAksiPayload.TYPE, OjolAksiPayload.CODEC, (paket, ctx) -> {
                if (ctx.player() instanceof ServerPlayer p) OjolServer.aksi(p, paket.aksi());
            });
        });

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Perintah.daftar(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent e) -> {
            TokoConfig.muat();
            OjolServer.reset();
            SkinPemain.muat();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> OjolServer.berhenti(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) Bank.sinkron(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) OjolServer.batalkan(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> OjolServer.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (e.getEntity() instanceof ServerPlayer p && OjolServer.penumpangOjol(e.getTarget())) {
                e.setCanceled(true);
                OjolServer.klik(p, e.getTarget());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific e) -> {
            if (e.getEntity() instanceof ServerPlayer p && OjolServer.penumpangOjol(e.getTarget())) {
                e.setCanceled(true);
                OjolServer.klik(p, e.getTarget());
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && OjolServer.sisaLama(e.getEntity())) e.setCanceled(true);
        });

        if (FMLEnvironment.dist.isClient()) KlienSetup.pasang(modBus);
    }
}
