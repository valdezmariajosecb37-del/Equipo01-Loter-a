package com.loteria.mvc_registrar.modelo;

import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.List;

/**
 * Interfaz segregada de solo lectura y suscripción expuesta exclusivamente para las vistas
 * del subsistema MVC Registrar Jugador (ISP).
 */
public interface IModeloRegistrarJugador {

    void suscribir(IObserverRegistrarJugador sub);

    List<String> getAvatares();

    Long getIdJugadorLocal();

    String getNombreJugadorLocal();

    boolean isPartidaDisponible();

    boolean isEsAnfitrion();

    boolean isListoParaSolicitarUnirse();

    String getError();

    default String getImagenLocal() {
        return null;
    }

    default NombreDificultad getDificultadConfigurada() {
        return null;
    }

    default int getMaxJugadoresConfigurado() {
        return 0;
    }

    default String getAnfitrionPartida() {
        return null;
    }
}
