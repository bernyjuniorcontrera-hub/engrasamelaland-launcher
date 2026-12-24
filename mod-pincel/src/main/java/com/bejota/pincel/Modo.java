package com.bejota.pincel;

/** Herramientas del pincel (como la barra de VoxelDreamer). */
public enum Modo {
    CASA("Edificio", "Clic derecho en el suelo: casilla nueva · en el tejado: un piso más"),
    PORCHE("Porche", "Clic derecho junto a una casa: tarima con barandilla"),
    MARQUESINA("Marquesina", "Clic derecho: tejado sobre postes"),
    BORRADOR("Borrar", "Clic derecho en una casilla: quita su piso de arriba"),
    TEJADO("Tejado", "Clic derecho en una casa: le pone el tejado elegido (Al azar: otro estilo) · R: girar la puerta"),
    CAMINO("Camino", "Clic derecho: punto · Clic izquierdo: quitar el último · Enter: construir");

    public final String nombre, ayuda;

    Modo(String nombre, String ayuda) {
        this.nombre = nombre;
        this.ayuda = ayuda;
    }
}
