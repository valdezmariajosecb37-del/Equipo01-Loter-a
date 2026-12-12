/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dispatcher;

import cola.ColaMensajes;
import cola.PaqueteRed;

/**
 * Despachador asíncrono de paquetes hacia la red mediante {@link ColaMensajes}.
 *
 * @author maria
 */
class Dispatcher implements IDispatcher {

    private final ColaMensajes cola;
    private final String hostPorDefecto;
    private final int puertoPorDefecto;

    public Dispatcher(ColaMensajes cola) {
        this.cola = cola;
        this.hostPorDefecto = null;
        this.puertoPorDefecto = -1;
    }

    public Dispatcher(String host, int puerto) {
        this.cola = new ColaMensajes();
        this.cola.suscribir(new ClienteTCP());
        this.hostPorDefecto = host;
        this.puertoPorDefecto = puerto;
    }

    @Override
    public void enviar(byte[] info, String ip, int puerto) {
        cola.agregar(new PaqueteRed(info, ip, puerto));
    }

    @Override
    public void enviar(byte[] info) {
        if (hostPorDefecto == null || hostPorDefecto.isBlank() || puertoPorDefecto <= 0) {
            throw new IllegalStateException("Este Dispatcher requiere especificar ip y puerto destino.");
        }
        enviar(info, hostPorDefecto, puertoPorDefecto);
    }
}
