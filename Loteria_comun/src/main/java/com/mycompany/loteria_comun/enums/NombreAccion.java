package com.mycompany.loteria_comun.enums;

/**
 * Enumeración de jugadas/acciones válidas configurables en una partida de lotería.
 *
 * @author nafbr
 */
public enum NombreAccion {
    /** Una fila o una columna completa de 4 casillas. */
    LINEA("Chorro"),
    /** Las dos diagonales principales de la carta de 4x4. */
    CRUZ("Cruz"),
    /** Las 4 esquinas de la carta. */
    CUATRO_ESQUINAS("4 Esquinas"),
    /** Los 4 cuadros centrales de la carta. */
    CENTRO("Centro"),
    /** Tabla completa marcada (16 casillas). */
    LLENA("Llena");

    private final String etiqueta;

    NombreAccion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
