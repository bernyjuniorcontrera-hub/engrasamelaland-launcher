package com.bejota.pincel;

/** Herramientas del pincel (como la barra de VoxelDreamer). */
public enum Modo {
    CASA("Edificio", "Clic en el suelo: casilla nueva · en el tejado: un piso más · R: girar"),
    PORCHE("Porche", "Clic junto a una casa: tarima con barandilla"),
    MARQUESINA("Marquesina", "Clic: tejado sobre postes"),
    CAMINO("Camino", "Clic: punto · Clic izquierdo o Retroceso: quitar el último · Enter: construir"),
    /** Borrar no es una ficha de la barra sino un botón que se enciende y se apaga (E en el modo construcción, X con la mira). */
    BORRADOR("Borrar", "En una casa: quita el piso de arriba · en un camino: lo quita entero · en la naturaleza: quita la maleza y los árboles del círculo"),
    TEJADO("Estilo", "Clic en una casa: le pone el tipo de edificio y el tejado elegidos · R: girar la puerta");

    public final String nombre, ayuda;

    /** Las herramientas que salen como fichas (Borrar va aparte, como botón). */
    public static Modo[] fichas() {
        return java.util.Arrays.stream(values()).filter(m -> m != BORRADOR).toArray(Modo[]::new);
    }

    Modo(String nombre, String ayuda) {
        this.nombre = nombre;
        this.ayuda = ayuda;
    }
}
