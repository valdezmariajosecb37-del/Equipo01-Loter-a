package com.mycompany.loteria_interceptorared;

/**
 * Contrato para procesar mensajes entrantes de clientes que aún no cuentan
 * con una fuente entregable registrada (solicitudes de galería y registro inicial).
 */
public interface IFuenteIngreso {

    /**
     * Procesa un paquete de red recibido para un cliente aún no registrado.
     *
     * @param mensaje arreglo de bytes serializado recibido desde la red
     */
    void notificarIngreso(byte[] mensaje);
}
