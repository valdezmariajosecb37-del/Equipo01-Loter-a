package com.mycompany.loteria_comun.enums;

/**
 * Niveles de dificultad predefinidos para una partida de Lotería.
 */
public enum NombreDificultad {
    BASICO("Básico", 10L),
    INTERMEDIO("Intermedio", 6L),
    AVANZADO("Avanzado", 3L);

    private final String etiqueta;
    private final long velocidadSegundos;

    NombreDificultad(String etiqueta, long velocidadSegundos) {
        this.etiqueta = etiqueta;
        this.velocidadSegundos = velocidadSegundos;
    }

    /**
     * Obtiene el nombre legible del nivel de dificultad para mostrar en la interfaz.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene la velocidad predeterminada en segundos entre tarjetas cantadas.
     */
    public long getVelocidadSegundos() {
        return velocidadSegundos;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
