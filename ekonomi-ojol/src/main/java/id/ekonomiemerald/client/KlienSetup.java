package id.ekonomiemerald.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class KlienSetup {
    private KlienSetup() {}

    public static void pasang(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> HudEmerald.TOMBOL.forEach(e::register));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            HudEmerald.tick();
            OjolKlien.tick();
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
            HudEmerald.gambar(e.getGuiGraphics());
            HudOjol.gambar(e.getGuiGraphics());
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            HudEmerald.reset();
            OjolKlien.reset();
        });
    }
}
