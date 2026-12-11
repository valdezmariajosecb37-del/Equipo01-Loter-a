package com.mycompany.loteria_dominio;

import dtos.DominioDTO;

/**
 * Contrato Observer mediante el cual el Blackboard notifica cambios de estado
 * hacia el controlador del Blackboard ({@code Control}).
 *
 * @author maria
 */
public interface IObserverDominio {

    void alCambiarEstado(DominioDTO dominio);
}
