package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Inventario del banco: solo acepta Engrasacoins. Lo que se mete en la ranura (o con Mayús+clic) va a la cuenta;
 * los botones depositan todo un tipo o retiran 1, 10 o 64.
 */
public class MenuBanco extends AbstractContainerMenu {
    /** Botones: tipo * 10 + acción (0 depositar todo, 1 retirar 1, 2 retirar 10, 3 retirar 64); 30 = depositar todas. */
    public static final int DEPOSITAR = 0, RETIRAR_1 = 1, RETIRAR_10 = 2, RETIRAR_64 = 3, DEPOSITAR_TODAS = 30;
    /** Cambio dentro de la cuenta (solo el banco cambia monedas): 50 + t sube 9 del tipo de abajo a 1 de t; 60 + t baja 1 de t a 9 del de abajo. */
    public static final int SUBIR = 50, BAJAR = 60;
    public static final int RANURA_X = 152, RANURA_Y = 108, INV_Y = 138;

    private final SimpleContainer ranura = new SimpleContainer(1);
    private final ContainerData datos;
    private final Player jugador;
    private final BlockPos pos;

    /** Cliente. */
    public MenuBanco(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(6), null);
    }

    /** Servidor. */
    public MenuBanco(int id, Inventory inv, ServerPlayer p, BlockPos pos) {
        this(id, inv, new ContainerData() {
            public int get(int i) {
                int v = p.getData(Registro.CUENTA).de(i / 2);
                return i % 2 == 0 ? v & 0x7FFF : (v >>> 15) & 0x7FFF;
            }
            public void set(int i, int v) { }
            public int getCount() { return 6; }
        }, pos);
    }

    private MenuBanco(int id, Inventory inv, ContainerData datos, BlockPos pos) {
        super(Registro.MENU_BANCO.get(), id);
        this.datos = datos;
        this.jugador = inv.player;
        this.pos = pos;
        ranura.addListener(this::alCambiar);
        addSlot(new Slot(ranura, 0, RANURA_X, RANURA_Y) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return Monedas.tipo(s) >= 0;
            }
        });
        for (int f = 0; f < 3; f++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + f * 9 + 9, 20 + c * 18, INV_Y + f * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 20 + c * 18, INV_Y + 58));
        addDataSlots(datos);
    }

    /** Saldo de un tipo (lo que ve el cliente). */
    public int saldo(int tipo) {
        return datos.get(tipo * 2) | (datos.get(tipo * 2 + 1) << 15);
    }

    private void alCambiar(Container c) {
        if (!(jugador instanceof ServerPlayer sp)) return;
        ItemStack s = ranura.getItem(0);
        int t = Monedas.tipo(s);
        if (t < 0) return;
        int n = s.getCount();
        ranura.setItem(0, ItemStack.EMPTY);
        sumar(sp, t, n);
    }

    private static void sumar(ServerPlayer p, int tipo, int n) {
        if (n <= 0) return;
        Cuenta c = p.getData(Registro.CUENTA);
        long nuevo = Math.min(Integer.MAX_VALUE >> 1, (long) c.de(tipo) + n);
        p.setData(Registro.CUENTA, c.con(tipo, (int) nuevo));
        sonido(p, 1.4f);
        Red.saldo(p);
        Servidor.registro(p.getServer(), "DEPOSITO " + p.getScoreboardName() + ": " + n + " " + Monedas.NOMBRES[tipo].toLowerCase());
    }

    private static void sonido(ServerPlayer p, float tono) {
        Sonidos.tocar(p, 0.8f);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp)) return true;
        if (id == DEPOSITAR_TODAS) {
            for (int t = 0; t < 3; t++) sumar(sp, t, Monedas.sacar(sp, t, Integer.MAX_VALUE));
            return true;
        }
        if (id >= SUBIR && id <= SUBIR + 2 || id >= BAJAR && id <= BAJAR + 2) {
            boolean subir = id < BAJAR;
            int tt = id % 10;
            if (tt < 1) return true;
            Cuenta c = sp.getData(Registro.CUENTA);
            if (subir && c.de(tt - 1) >= 9) c = c.con(tt - 1, c.de(tt - 1) - 9).con(tt, c.de(tt) + 1);
            else if (!subir && c.de(tt) >= 1) c = c.con(tt, c.de(tt) - 1).con(tt - 1, c.de(tt - 1) + 9);
            else return true;
            sp.setData(Registro.CUENTA, c);
            sonido(sp, 1.2f);
            Red.saldo(sp);
            Servidor.registro(sp.getServer(), "CAMBIO " + sp.getScoreboardName() + ": " + (subir ? "9 " + Monedas.NOMBRES[tt - 1] + " -> 1 " + Monedas.NOMBRES[tt] : "1 " + Monedas.NOMBRES[tt] + " -> 9 " + Monedas.NOMBRES[tt - 1]).toLowerCase());
            return true;
        }
        int t = id / 10, a = id % 10;
        if (t < 0 || t > 2) return false;
        if (a == DEPOSITAR) {
            sumar(sp, t, Monedas.sacar(sp, t, Integer.MAX_VALUE));
            return true;
        }
        int pedir = a == RETIRAR_1 ? 1 : a == RETIRAR_10 ? 10 : a == RETIRAR_64 ? 64 : 0;
        Cuenta c = sp.getData(Registro.CUENTA);
        int n = Math.min(Math.min(pedir, c.de(t)), Bolsa.espacio(sp, t));   // solo lo que quepa en la bolsa
        if (n <= 0) {
            if (c.de(t) > 0) Bolsa.aviso(sp, Bolsa.tieneBolsa(sp) ? "Tu bolsa no tiene sitio para más " + Monedas.NOMBRES[t].toLowerCase() : "Necesitas una bolsa para sacar monedas del banco");
            return true;
        }
        sp.setData(Registro.CUENTA, c.con(t, c.de(t) - n));
        Monedas.dar(sp, t, n);
        sonido(sp, 1.1f);
        Red.saldo(sp);
        Servidor.registro(sp.getServer(), "RETIRO " + sp.getScoreboardName() + ": " + n + " " + Monedas.NOMBRES[t].toLowerCase());
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index == 0 || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem();
        int t = Monedas.tipo(s);
        if (t < 0) return ItemStack.EMPTY;
        if (player instanceof ServerPlayer sp) {
            int n = s.getCount();
            slot.set(ItemStack.EMPTY);
            sumar(sp, t, n);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (pos == null) return true;
        return player.level().getBlockState(pos).is(Registro.BANCO.get()) && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, ranura);
    }
}
