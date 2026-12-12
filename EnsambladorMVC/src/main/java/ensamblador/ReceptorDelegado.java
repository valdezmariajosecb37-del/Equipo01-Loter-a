package ensamblador;

import java.util.concurrent.atomic.AtomicReference;
import receptor.IReceptorExterno;

/**
 * Delegado thread-safe de {@link IReceptorExterno} que permite conmutar en caliente
 * el modelo receptor de mensajes entrantes sin reiniciar el socket {@link receptor.Receptor}.
 */
public class ReceptorDelegado implements IReceptorExterno {

    private final AtomicReference<IReceptorExterno> destinoActual;

    public ReceptorDelegado() {
        this(null);
    }

    public ReceptorDelegado(IReceptorExterno destinoInicial) {
        this.destinoActual = new AtomicReference<>(destinoInicial);
    }

    public void cambiarDestino(IReceptorExterno nuevoDestino) {
        this.destinoActual.set(nuevoDestino);
    }

    public IReceptorExterno getDestinoActual() {
        return destinoActual.get();
    }

    @Override
    public void update(byte[] mensaje) {
        IReceptorExterno destino = destinoActual.get();
        if (destino != null) {
            destino.update(mensaje);
        }
    }
}
