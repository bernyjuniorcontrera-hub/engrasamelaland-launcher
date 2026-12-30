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
                    "...y el rey, por fin, descansó.", 0, 0x2C4260, 0x5FD6EC, 0xB9C8F5),
            new Cuento("bosque", "El Bosque que Susurra",
                    "Un bosque cuyos árboles recuerdan a todos los que se perdieron.",
                    new String[]{"Más allá del río hay un bosque que nunca duerme...", "Sus árboles susurran los nombres de los perdidos.", "Quien escucha el suyo ya no encuentra la salida.", "Cierras los ojos..."},
                    "...y el bosque, por fin, guardó silencio.", 1, 0x1E3A24, 0x7BE38A, 0xC8F5C0),
            new Cuento("barco", "El Barco de las Velas Negras",
                    "Un barco sin tripulación que navega sobre la niebla.",
                    new String[]{"Los pescadores hablan de un barco sin nadie a bordo...", "Sus velas negras aparecen cuando baja la niebla.", "Dicen que su capitán aún busca su tesoro.", "Cierras los ojos..."},
                    "...y el barco encontró, al fin, su puerto.", 2, 0x232042, 0xA88BFF, 0xD9CCFF),
            new Cuento("volcan", "El Corazón del Volcán",
                    "Algo muy antiguo duerme bajo la montaña de fuego.",
                    new String[]{"Dentro de la montaña duerme algo muy antiguo...", "Su corazón de fuego late bajo la piedra.", "Si despierta, la montaña entera arderá.", "Cierras los ojos..."},
                    "...y el dragón volvió a su sueño de mil años.", 3, 0x3A1A10, 0xFF8A3D, 0xFFD0A0)
    );

    /** Cada cuento da un artefacto (mod Artefactos de la Hoguera) que hace falta para el puzzle del siguiente:
     *  Cripta → Escudo (rompe roca agrietada en el Bosque) → Guantelete (escalar en el Barco) → Botas (saltar en el Volcán) → Capa. */
    public static String premio(String id) {
        return switch (id == null ? "" : id) {
            case "cripta" -> "artefactos:escudo_brasas";
            case "bosque" -> "artefactos:guantelete_tizon";
            case "barco" -> "artefactos:botas_chispa";
            case "volcan" -> "artefactos:capa_ceniza";
            default -> null;
        };
    }

    /** El artefacto que pide el puzzle de cada cuento (el que dio el anterior). */
    public static String necesita(String id) {
        return switch (id == null ? "" : id) {
            case "bosque" -> "artefactos:escudo_brasas";
            case "barco" -> "artefactos:guantelete_tizon";
            case "volcan" -> "artefactos:botas_chispa";
            default -> null;
        };
    }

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
