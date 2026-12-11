package com.loteria.mvc_registrar;

import com.loteria.mvc_registrar.IModeloRegistrarJugador;

/**
 * Contrato Observer para las vistas del componente MVC Registrar Jugador.
 */
public interface IObserverRegistrarJugador {

    /**
     * Notifica a la vista observadora un cambio en el estado del modelo de registro.
     */
    void update(IModeloRegistrarJugador modelo);
}
