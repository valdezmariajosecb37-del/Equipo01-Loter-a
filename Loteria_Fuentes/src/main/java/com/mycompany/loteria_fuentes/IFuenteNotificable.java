package com.mycompany.loteria_fuentes;

import dtos.DominioDTO;

/**
 * Contrato Observer para fuentes que difunden cambios del Blackboard hacia clientes remotos.
 *
 * @author maria
 */
public interface IFuenteNotificable {

    void notificarCambio(DominioDTO dominio);
}
