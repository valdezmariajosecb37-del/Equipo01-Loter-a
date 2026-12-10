package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Contrato base para eventos heredados compatibles con {@link IMensajeRed}.
 */
public interface IEvento extends IMensajeRed {

    TipoMensaje getTipoMensaje();

    String getDetalleMensaje();

    @Override
    default String getTipo() {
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
