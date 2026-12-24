package com.bejota.pincel.nucleo;

/** Un bloque que hay que poner: posición en el mundo y estado escrito como en /setblock. */
public record Bloque(int x, int y, int z, String estado) {
}
