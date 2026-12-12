package com.mycompany.mvc_salaespera.interfaces;

import dtos.JugadorDTO;
import java.util.List;

/**
 * Contrato de consulta y suscripción del modelo de sala de espera para la vista.
 */
public interface IModeloSalaEspera {

    List<JugadorDTO> getJugadoresEnSala();

    JugadorDTO getSolicitudPendiente();

    default boolean isPartidaIniciada() {
        return false;
    }

    void suscribir(IObserverSalaEspera o);
}
