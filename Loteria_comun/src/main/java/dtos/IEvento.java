package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Contrato base para eventos intercambiados entre cliente y servidor.
 */
public interface IEvento extends IMensajeRed {

    TipoMensaje getTipoMensaje();

    String getDetalleMensaje();

    @Override
    default String getTipoRed() {
        return getTipoMensaje() != null ? getTipoMensaje().name() : null;
    }

    @Override
    default String getIdCliente() {
        return null;
    }

    @Override
    default String getIdClienteDestino() {
        return null;
    }
}
