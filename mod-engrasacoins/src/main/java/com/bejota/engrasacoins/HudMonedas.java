package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Muestra en una esquina las monedas guardadas en las bolsas de Treasure2 que llevas en el inventario. */
public final class HudMonedas {
    private HudMonedas() {}

    private static final String[] TIPOS = {"gold_coin", "silver_coin", "copper_coin"};
    /** La bolsa de Treasure2 y el componente donde guarda lo que lleva. */
    private static final ResourceLocation BOLSA = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch");
    private static final ResourceLocation BOLSA_INVENTARIO = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch_inventory");
    private static ItemStack[] iconos;
    /** Sonido de oro elegido en el servidor (índice de Sonidos.ORO). */
    static volatile int sonido = 3;
    private static long valorAnterior = -1;
    private static long cambioEn = -100000;
    private static long saldoAnterior = -1;
    private static final long VISIBLE_MS = 5000, FUNDIDO_MS = 1200;

    /** Valor en cobre de todas las monedas que llevas (sueltas y en bolsas). */
    static long valorLlevado(Player player) {
        DataComponentType<?> tipoInv = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
        long v = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            v += valorMoneda(stack);
            if (BOLSA.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) && tipoInv != null && stack.get(tipoInv) instanceof ItemContainerContents c)
                for (ItemStack m : c.nonEmptyItems()) v += valorMoneda(m);
        }
        return v;
    }

    private static long valorMoneda(ItemStack s) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (!"treasure2".equals(id.getNamespace())) return 0;
        return switch (id.getPath()) {
            case "gold_coin" -> 81L * s.getCount();
            case "silver_coin" -> 9L * s.getCount();
            case "copper_coin" -> s.getCount();
            default -> 0;
        };
    }

    /** Cada tick: si subieron tus monedas, suena el oro; si cambiaron, el contador vuelve a verse un rato. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { valorAnterior = -1; saldoAnterior = -1; return; }
        long v = valorLlevado(mc.player);
        // el contador se ve un rato cuando ganas, gastas o mueves dinero en el banco
        long saldo = SaldoCliente.conocido ? SaldoCliente.valor() : -1;
        if (saldoAnterior >= 0 && saldo != saldoAnterior || valorAnterior >= 0 && v != valorAnterior) cambioEn = net.minecraft.Util.getMillis();
        saldoAnterior = saldo;
        if (valorAnterior >= 0 && v != valorAnterior) {
            org.slf4j.LoggerFactory.getLogger("engrasacoins").info("Monedas: {} -> {} (sonido {})", valorAnterior, v, sonido);
            {   // suena al recoger y al tirar
                var ev = Sonidos.ORO.get(Math.floorMod(sonido, Sonidos.ORO.size())).get();
                mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), ev, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.97f + mc.player.getRandom().nextFloat() * 0.06f, false);
            }
        }
        valorAnterior = v;
    }

    /** Opacidad del contador: entero al cambiar y se va apagando. */
    /** Enseña el contador un rato (como cuando cambian las monedas). */
    public static void mostrar() { cambioEn = net.minecraft.Util.getMillis(); }

    private static float opacidad() {
        long t = net.minecraft.Util.getMillis() - cambioEn;
        if (t < VISIBLE_MS) return 1f;
        return Math.max(0f, 1f - (t - VISIBLE_MS) / (float) FUNDIDO_MS);
    }

    private static ItemStack[] iconos() {
        if (iconos == null) {
            iconos = new ItemStack[TIPOS.length];
            for (int i = 0; i < TIPOS.length; i++) {
                iconos[i] = new ItemStack(BuiltInRegistries.ITEM.get(
                        ResourceLocation.fromNamespaceAndPath("treasure2", TIPOS[i])));
            }
        }
        return iconos;
    }

    public static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || ClienteCuentos.conCamara() || !Config.MOSTRAR.get() || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        float alfa = opacidad();
        if (alfa <= 0.02f) return;

        long[] cuenta = new long[TIPOS.length];
        boolean tieneMonedero = false;
        DataComponentType<?> tipoInv = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!BOLSA.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                continue;
            }
            tieneMonedero = true;
            if (tipoInv == null || !(stack.get(tipoInv) instanceof ItemContainerContents contenido)) {
                continue;
            }
            for (ItemStack moneda : contenido.nonEmptyItems()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(moneda.getItem());
                if (!"treasure2".equals(id.getNamespace())) {
                    continue;
                }
                for (int t = 0; t < TIPOS.length; t++) {
                    if (TIPOS[t].equals(id.getPath())) {
                        cuenta[t] += moneda.getCount();
                    }
                }
            }
        }
        boolean banco = SaldoCliente.conocido && SaldoCliente.valor() > 0;
        if (!tieneMonedero && !banco) {
            return;
        }
        // Solo para mostrar: se juntan a 9 por 1 (las monedas reales del monedero no cambian).
        long total = cuenta[0] * 81 + cuenta[1] * 9 + cuenta[2];
        cuenta[0] = total / 81;
        cuenta[1] = (total % 81) / 9;
        cuenta[2] = total % 9;

        var lugar = Config.ESQUINA.get();
        long saldo = SaldoCliente.conocido ? SaldoCliente.valor() : 0;
        float y = lugar == Config.Esquina.JUNTO_A_LA_BARRA ? g.guiHeight() - 60 : lugar == Config.Esquina.DEBAJO_DEL_MINIMAPA ? HudCuentos.monedasY() : 4;
        if (tieneMonedero) { fila(g, cuenta, null, lugar, y, alfa); y += 13; }
        // debajo, lo que tienes en el banco
        if (banco) fila(g, new long[] {saldo / 81, (saldo % 81) / 9, saldo % 9}, new ItemStack(Registro.BANCO_ITEM.get()), lugar, y, alfa);
    }

    /** Una placa con cobre, plata y oro (los que tengas); en el banco lleva su icono delante. */
    private static void fila(GuiGraphics g, long[] n, ItemStack delante, Config.Esquina lugar, float y, float alfa) {
        Font f = Minecraft.getInstance().font;
        List<Integer> ver = new ArrayList<>();
        for (int t = TIPOS.length - 1; t >= 0; t--) if (n[t] > 0) ver.add(t);
        if (ver.isEmpty()) ver.add(TIPOS.length - 1);
        int w = 16 - 5 + (delante != null ? 12 : 0);
        for (int t : ver) w += 15 + f.width(String.valueOf(n[t]));
        boolean mapa = lugar == Config.Esquina.DEBAJO_DEL_MINIMAPA;
        float e = HudCuentos.chica(w, mapa ? HudCuentos.anchoMapa() - 4 : 999);
        g.pose().pushPose();
        g.pose().translate(mapa ? HudCuentos.centroMapa(g) - w * e / 2 : lugar == Config.Esquina.ARRIBA_IZQUIERDA ? 4 : g.guiWidth() - 4 - w * e, y, 0);
        g.pose().scale(e, e, 1);
        Placa.pintar(g, 0, 0, w, 15, 5, alfa);
        int x = 8;
        boolean items = alfa > 0.45f;   // los objetos no se pueden apagar poco a poco
        if (delante != null) { if (items) Placa.icono(g, delante, x - 1, 3, 9); x += 12; }
        for (int t : ver) {
            if (items) Placa.icono(g, iconos()[t], x, 3, 9);
            String s = String.valueOf(n[t]);
            Placa.texto(g, s, x + 10, 4, Placa.CREMA, alfa);
            x += 15 + f.width(s);
        }
        g.pose().popPose();
    }
}
