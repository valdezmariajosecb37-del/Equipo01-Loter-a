package com.mycompany.loteria_dominio;

import dtos.IMensajeRed;

/**
 * Contrato Observer mediante el cual el Blackboard notifica eventos puntuales
 * {@link IMensajeRed} hacia el Control.
 *
 * @author maria
 */
public interface IObserverDominio {

    void alCambiarEstado(IMensajeRed evento);
}
