package com.bejota.engrasacoins;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Los cuentos de la hoguera. Cada uno tiene su grimorio (el mismo objeto, con su título y su tapa recoloreada)
 * y su mazmorra. Un admin elige cuál está "en cartelera" con /cuento cartel, como los banners de los juegos gacha.
 */
public final class CatalogoCuentos {
    private CatalogoCuentos() {}

    /** indice: el color de la tapa y del fuego (0 = azul de la Cripta). niebla: el color de la niebla dentro del cuento.
     *  luz1 y luz2: los dos tonos de las luces del cuento (anillos del suelo, auroras). */
    public record Cuento(String id, String titulo, String gancho, String[] narracion, String epilogo, int indice, int niebla, int luz1, int luz2) {}

    public static final List<Cuento> TODOS = List.of(
            new Cuento("cripta", "La Cripta de los Olvidados",
                    "Un rey enterrado bajo la colina que nunca quiso morir.",
                    new String[]{"Hace mucho tiempo, enterraron a un rey...", "Dicen que nunca quiso morir.", "Sus soldados de hueso aún vigilan la cripta.", "Cierras los ojos..."},
                    "...y el rey, por fin, descansó.", 0, 0x2C4260, 0x5FD6EC, 0xB9C8F5)
    );

    public static Cuento porId(String id) {
        for (Cuento c : TODOS) if (c.id.equals(id)) return c;
        return null;
    }

    /** El cuento de un grimorio (los viejos sin dato son la Cripta). */
    public static Cuento de(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        Cuento c = d == null ? null : porId(d.copyTag().getString("cuento"));
        return c != null ? c : TODOS.get(0);
    }

    public static ItemStack grimorio(Cuento c) {
        ItemStack s = new ItemStack(Registro.LIBRO.get());
        CompoundTag t = new CompoundTag();
        t.putString("cuento", c.id);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }
}
