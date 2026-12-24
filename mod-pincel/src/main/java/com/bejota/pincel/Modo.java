package com.bejota.pincel;

/** Herramientas del pincel, que se eligen en su menú. */
public enum Modo {
    CASA("Casa", "Clic: pintar casilla / subir piso · Agachado: quitar piso"),
    BORRADOR("Borrador", "Clic: borrar la casilla entera"),
    TEJADO("Tejado", "Clic en una casa: ponerle el tejado elegido · Al azar: rehacerla con otro estilo"),
    CAMINO("Camino", "Clic: marcar punto · Agachado + clic: construir");

    public final String nombre, ayuda;

    Modo(String nombre, String ayuda) {
        this.nombre = nombre;
        this.ayuda = ayuda;
    }
}
