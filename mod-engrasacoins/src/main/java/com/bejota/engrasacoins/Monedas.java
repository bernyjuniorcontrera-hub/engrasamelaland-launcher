package com.bejota.engrasacoins;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** Las monedas de Treasure2 (Engrasacoins) y la bolsa donde se llevan. */
public final class Monedas {
    private Monedas() {}

    /** 0 cobre, 1 plata, 2 oro. */
    public static final String[] TIPOS = {"copper_coin", "silver_coin", "gold_coin"};
    public static final String[] NOMBRES = {"Cobre", "Plata", "Oro"};
    private static final ResourceLocation BOLSA = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch");
    private static final ResourceLocation BOLSA_INVENTARIO = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch_inventory");

    public static Item item(int tipo) {
        Item i = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("treasure2", TIPOS[tipo]));
        return i == null ? Items.AIR : i;
    }

    /** Tipo de moneda de la pila, o -1 si no es una Engrasacoin. */
    public static int tipo(ItemStack s) {
        if (s.isEmpty()) return -1;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (!"treasure2".equals(id.getNamespace())) return -1;
        for (int t = 0; t < TIPOS.length; t++) if (TIPOS[t].equals(id.getPath())) return t;
        return -1;
    }

    @SuppressWarnings("unchecked")
    private static DataComponentType<ItemContainerContents> tipoBolsa() {
        return (DataComponentType<ItemContainerContents>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
    }

    /** Saca hasta 'max' monedas del tipo del inventario y de las bolsas. Devuelve cuántas sacó. */
    public static int sacar(Player p, int tipo, int max) {
        int sacadas = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && sacadas < max; i++) {
            ItemStack s = inv.getItem(i);
            if (tipo(s) == tipo) {
                int n = Math.min(s.getCount(), max - sacadas);
                s.shrink(n);
                sacadas += n;
            }
        }
        DataComponentType<ItemContainerContents> tb = tipoBolsa();
        if (tb == null) return sacadas;
        for (int i = 0; i < inv.getContainerSize() && sacadas < max; i++) {
            ItemStack bolsa = inv.getItem(i);
            if (!BOLSA.equals(BuiltInRegistries.ITEM.getKey(bolsa.getItem()))) continue;
            ItemContainerContents contenido = bolsa.get(tb);
            if (contenido == null) continue;
            NonNullList<ItemStack> lista = NonNullList.withSize(256, ItemStack.EMPTY);
            contenido.copyInto(lista);
            boolean cambio = false;
            for (ItemStack s : lista) {
                if (sacadas >= max) break;
                if (tipo(s) == tipo) {
                    int n = Math.min(s.getCount(), max - sacadas);
                    s.shrink(n);
                    sacadas += n;
                    cambio = true;
                }
            }
            if (cambio) bolsa.set(tb, ItemContainerContents.fromItems(lista));
        }
        inv.setChanged();
        return sacadas;
    }

    /** Da 'n' monedas del tipo al jugador: primero a su bolsa; lo que no quepa cae al suelo a sus pies. */
    public static void dar(Player p, int tipo, int n) {
        Item item = item(tipo);
        if (item == Items.AIR) return;
        n -= Bolsa.meter(p, tipo, n);
        while (n > 0) {
            int k = Math.min(n, item.getDefaultMaxStackSize());
            ItemStack s = new ItemStack(item, k);
            n -= k;
            p.drop(s, false);
        }
    }
}
