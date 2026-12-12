package com.mycompany.mvc_unirsepartida.interfaces;

import dtos.JugadorDTO;
import java.util.List;

/**
 * Contrato de lectura y suscripción expuesto hacia la vista de unirse a partida.
 */
public interface IModeloUnirsePartida {

    List<JugadorDTO> getJugadoresEnSala();

    JugadorDTO getSolicitudPendiente();

    JugadorDTO getJugadorLocal();

    String getMensajeError();

    boolean isPartidaDisponible();

    boolean isSolicitudAprobada();

    void suscribir(IObserverUnirsePartida o);
}
