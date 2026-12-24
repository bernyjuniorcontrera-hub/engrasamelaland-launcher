package com.bejota.pincel;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Solo se usa en el cliente: abre el menú del pincel. */
public final class AccesoCliente {
    private AccesoCliente() {}

    public static void abrirMenu(ItemStack stack) {
        Minecraft.getInstance().setScreen(new MenuPincel(ItemPincel.modo(stack).ordinal(),
                ItemPincel.tejado(stack).ordinal(), ItemPincel.estilo(stack).ordinal()));
    }
}
