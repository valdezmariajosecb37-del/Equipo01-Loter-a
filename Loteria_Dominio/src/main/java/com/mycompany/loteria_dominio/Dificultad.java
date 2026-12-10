package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.Objects;

/**
 * Entidad de dominio que representa la dificultad configurada para una partida,
 * definiendo su nivel y la velocidad en segundos entre tarjetas cantadas.
 */
class Dificultad {

    private final NombreDificultad nombre;
    private final long velocidad;

    Dificultad(NombreDificultad nombre, long velocidad) {
        this.nombre = Objects.requireNonNull(nombre, "El nivel de dificultad es obligatorio.");
        this.velocidad = velocidad > 0 ? velocidad : nombre.getVelocidadSegundos();
    }

    public NombreDificultad getNombre() {
        return nombre;
    }

    public long getVelocidad() {
        return velocidad;
    }
}
