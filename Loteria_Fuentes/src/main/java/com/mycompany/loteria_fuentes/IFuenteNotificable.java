package com.mycompany.loteria_fuentes;

import dtos.IMensajeRed;

/**
 * Contrato para fuentes de conocimiento notificables ante eventos emitidos por el Control Blackboard.
 *
 * @author maria
 */
public interface IFuenteNotificable {

    void notificarCambio(IMensajeRed evento);
}
