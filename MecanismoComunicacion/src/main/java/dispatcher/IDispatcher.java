package dispatcher;

/**
 * Contrato para el envío de mensajes de red hacia destinos específicos o configurados.
 *
 * @author maria
 */
public interface IDispatcher {

    void enviar(byte[] info, String ip, int puerto);

    /**
     * Sobrecarga compatible con clientes de destino único configurados vía {@code DispatcherFactory.crear(host, puerto)}.
     */
    default void enviar(byte[] info) {
        throw new IllegalStateException("Este Dispatcher requiere especificar ip y puerto destino.");
    }
}
