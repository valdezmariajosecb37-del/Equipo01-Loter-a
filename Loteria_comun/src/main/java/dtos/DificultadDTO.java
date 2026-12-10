package dtos;

import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.io.Serializable;

/**
 * Objeto de transferencia de datos que representa la configuración de dificultad de una partida.
 */
public class DificultadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private NombreDificultad nombre;
    private long velocidad;

    public DificultadDTO() {
    }

    public DificultadDTO(NombreDificultad nombre, long velocidad) {
        this.nombre = nombre;
        this.velocidad = velocidad;
    }

    public static DificultadDTO desdeNivel(NombreDificultad nivel) {
        if (nivel == null) {
            return null;
        }
        return new DificultadDTO(nivel, nivel.getVelocidadSegundos());
    }

    public NombreDificultad getNombre() {
        return nombre;
    }

    public void setNombre(NombreDificultad nombre) {
        this.nombre = nombre;
    }

    public long getVelocidad() {
        return velocidad;
    }

    public void setVelocidad(long velocidad) {
        this.velocidad = velocidad;
    }
}
