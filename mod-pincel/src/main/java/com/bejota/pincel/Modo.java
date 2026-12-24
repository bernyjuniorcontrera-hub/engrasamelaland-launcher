package com.bejota.pincel;

/** Herramientas del pincel (como la barra de VoxelDreamer). */
public enum Modo {
    CASA("Edificio", "Clic en el suelo: casilla nueva · en el tejado: un piso más · R: girar"),
    PORCHE("Porche", "Clic junto a una casa: tarima con barandilla"),
    MARQUESINA("Marquesina", "Clic: tejado sobre postes"),
    CAMINO("Camino", "Clic: punto · Clic izquierdo o Retroceso: quitar el último · Enter: construir"),
    LIMPIAR("Limpiar", "Clic: quita la maleza y los árboles del círculo (el tamaño se elige en las fichas)"),
    BORRADOR("Borrar", "Clic en una casilla: quita su piso de arriba · en un camino: lo quita entero"),
    TEJADO("Estilo", "Clic en una casa: le pone el tipo de edificio y el tejado elegidos · R: girar la puerta");

    public final String nombre, ayuda;

    Modo(String nombre, String ayuda) {
        this.nombre = nombre;
        this.ayuda = ayuda;
    }
}
