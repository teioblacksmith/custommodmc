package id.ekonomiemerald.client;

import id.ekonomiemerald.net.BankPayload;
import id.ekonomiemerald.net.OjolStatusPayload;

/** Penerima paket dari server. */
public final class KlienPaket {
    private KlienPaket() {}

    public static void bank(BankPayload paket) {
        HudEmerald.saldoBank = paket.saldo();
    }

    public static void ojol(OjolStatusPayload paket) {
        OjolKlien.terima(paket);
    }
}
