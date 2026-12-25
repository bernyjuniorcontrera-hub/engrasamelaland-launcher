package com.bejota.engrasacoins;

/** Lo que el cliente sabe de su cuenta del banco (lo manda el servidor). */
public final class SaldoCliente {
    private SaldoCliente() {}

    static volatile int cobre, plata, oro;
    static volatile boolean conocido;

    static void poner(int c, int p, int o) {
        cobre = c;
        plata = p;
        oro = o;
        conocido = true;
    }

    /** Valor total en cobre. */
    static long valor() {
        return cobre + plata * 9L + oro * 81L;
    }
}
