package com.bejota.engrasacoins;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * El Monedero Engrasacoins (la bolsa de Treasure2): solo 3 huecos, uno por moneda (cobre, plata, oro),
 * y como mucho 64 de cada una. Lo que no cabe, al banco.
 */
public class MenuMonedero extends AbstractContainerMenu {
    public static final int INV_Y = 75;   // los huecos de las monedas llevan debajo su cuenta y su nombre
    private final Player jugador;
    private final InteractionHand mano;
    private final int huecoMonedero;   // hueco del inventario donde está el monedero (bloqueado mientras está abierto)
    private final SimpleContainer monedas = new SimpleContainer(3) {
        @Override
        public void setChanged() {
            super.setChanged();
            guardar();
        }
    };

    public MenuMonedero(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(InteractionHand.class));
    }

    public MenuMonedero(int id, Inventory inv, InteractionHand mano) {
        super(Registro.MENU_MONEDERO.get(), id);
        this.jugador = inv.player;
        this.mano = mano;
        this.huecoMonedero = mano == InteractionHand.MAIN_HAND ? inv.selected : Inventory.SLOT_OFFHAND;
        if (jugador instanceof ServerPlayer) cargar();
        for (int t = 0; t < 3; t++) {
            final int tipo = t;
            addSlot(new Slot(monedas, t, 36 + t * 44, 20) {
                @Override public boolean mayPlace(ItemStack s) { return Monedas.tipo(s) == tipo; }
                @Override public int getMaxStackSize() { return Bolsa.LIMITE; }
                @Override public int getMaxStackSize(ItemStack s) { return Bolsa.LIMITE; }
            });
        }
        for (int f = 0; f < 3; f++) for (int c = 0; c < 9; c++) addSlot(bloqueable(inv, c + f * 9 + 9, 8 + c * 18, INV_Y + f * 18));
        for (int c = 0; c < 9; c++) addSlot(bloqueable(inv, c, 8 + c * 18, INV_Y + 58));
    }

    private Slot bloqueable(Inventory inv, int i, int x, int y) {
        return new Slot(inv, i, x, y) {
            @Override public boolean mayPickup(Player p) { return i != huecoMonedero && super.mayPickup(p); }
            @Override public boolean mayPlace(ItemStack s) { return i != huecoMonedero && super.mayPlace(s); }
        };
    }

    private ItemStack monedero() {
        return jugador.getItemInHand(mano);
    }

    /** Lee las monedas del monedero; lo que no sea moneda o pase de 64 se devuelve al jugador. */
    private void cargar() {
        ItemStack m = monedero();
        if (!Bolsa.esBolsa(m)) return;
        NonNullList<ItemStack> todo = Bolsa.contenidoCompleto(m);
        int[] n = new int[3];
        for (ItemStack s : todo) {
            int t = Monedas.tipo(s);
            if (t >= 0) n[t] += s.getCount();
            else if (!s.isEmpty()) jugador.getInventory().placeItemBackInInventory(s.copy());
        }
        for (int t = 0; t < 3; t++) {
            int dentro = Math.min(n[t], Bolsa.LIMITE);
            monedas.setItem(t, dentro > 0 ? new ItemStack(Monedas.item(t), dentro) : ItemStack.EMPTY);
            if (n[t] > dentro) jugador.getInventory().placeItemBackInInventory(new ItemStack(Monedas.item(t), n[t] - dentro));
        }
        guardar();
    }

    private void guardar() {
        if (!(jugador instanceof ServerPlayer)) return;
        ItemStack m = monedero();
        if (!Bolsa.esBolsa(m)) return;
        NonNullList<ItemStack> l = NonNullList.withSize(Bolsa.HUECOS, ItemStack.EMPTY);
        for (int t = 0; t < 3; t++) l.set(t, monedas.getItem(t).copy());
        Bolsa.guardarLista(m, l);
    }

    @Override
    public void clicked(int slot, int boton, ClickType tipo, Player p) {
        // no dejar mover el monedero con las teclas numéricas mientras está abierto
        if (tipo == ClickType.SWAP && (boton == huecoMonedero || (mano == InteractionHand.OFF_HAND && boton == 40))) return;
        super.clicked(slot, boton, tipo, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem();
        ItemStack copia = s.copy();
        if (index < 3) {
            if (!moveItemStackTo(s, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int t = Monedas.tipo(s);
            if (t < 0 || !moveItemStackTo(s, t, t + 1, false)) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copia;
    }

    @Override
    public boolean stillValid(Player p) {
        return Bolsa.esBolsa(monedero());
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        guardar();
    }

    public Container monedas() {
        return monedas;
    }
}
