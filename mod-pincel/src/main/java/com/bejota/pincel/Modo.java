package com.bejota.pincel;

/** Herramientas del pincel (como la barra de VoxelDreamer). El orden de los valores no se toca: se guarda en el ítem. */
public enum Modo {
    CASA("Edificio", "Clic en el suelo: casilla nueva · en el tejado: un piso más · R: girar · T: aplicar el tipo y el tejado a una casa"),
    PORCHE("Porche", "Clic junto a una casa: tarima con barandilla"),
    MARQUESINA("Marquesina", "Clic: tejado sobre postes"),
    CAMINO("Camino", "Clic: punto · Clic izquierdo o Retroceso: quitar el último · Enter: construir"),
    /** Borrar no es una ficha de la barra sino un botón que se enciende y se apaga (E en el modo construcción, X con la mira). */
    BORRADOR("Borrar", "En una casa: quita el piso de arriba · en un camino, pieza o muralla: la quita entera · en la naturaleza: quita la maleza y los árboles del círculo"),
    /** Cambiar el tipo y el tejado de una casa hecha: tampoco es ficha, es el botón «Estilo» (T). */
    TEJADO("Estilo", "Clic en una casa: le pone el tipo de edificio y el tejado elegidos · R: girar la puerta"),
    DECORAR("Decorar", "Clic en el suelo: poner la pieza · R: girarla"),
    TRAZADO("Muralla", "Clic: punto · Clic izquierdo o Retroceso: quitar el último · Enter: construir"),
    ALDEA("Aldea", "Clic en el suelo: una aldea entera alrededor (plaza, edificios con su entorno, calles y árboles)"),
    TERRENO("Allanar", "Clic: deja el círculo a la altura del bloque apuntado, con el borde suave"),
    BOSQUE("Bosque", "Clic: planta árboles variados y monte bajo en el círculo");

    public final String nombre, ayuda;

    private static final Modo[] FICHAS = {CASA, PORCHE, MARQUESINA, CAMINO, TRAZADO, DECORAR, ALDEA, TERRENO, BOSQUE};

    /** Las herramientas que salen como fichas (Borrar y Estilo van aparte, como botones). */
    public static Modo[] fichas() {
        return FICHAS.clone();
    }

    /** ¿Se marcan puntos (camino o muralla)? */
    public boolean porPuntos() {
        return this == CAMINO || this == TRAZADO;
    }

    Modo(String nombre, String ayuda) {
        this.nombre = nombre;
        this.ayuda = ayuda;
    }
}
