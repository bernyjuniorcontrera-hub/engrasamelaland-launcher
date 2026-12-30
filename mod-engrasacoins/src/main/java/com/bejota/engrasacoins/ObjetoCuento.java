package com.bejota.engrasacoins;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Objeto que se gana al terminar un cuento y abre el atril del siguiente (Cripta → Bosque → Barco → Volcán). */
public class ObjetoCuento extends Item {
    private final String deCuento, abreCuento;

    public ObjetoCuento(Properties p, String deCuento, String abreCuento) {
        super(p);
        this.deCuento = deCuento;
        this.abreCuento = abreCuento;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        CatalogoCuentos.Cuento de = CatalogoCuentos.porId(deCuento), abre = CatalogoCuentos.porId(abreCuento);
        if (de != null) l.add(Component.literal("Recuerdo de " + de.titulo()).withStyle(ChatFormatting.GRAY));
        if (abre != null) l.add(Component.literal("Abre el atril de " + abre.titulo()).withStyle(ChatFormatting.GOLD));
    }
}
