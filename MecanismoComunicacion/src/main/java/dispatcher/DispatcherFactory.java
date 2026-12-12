/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dispatcher;

import cola.ColaMensajes;

/**
 * Fábrica pública para crear instancias de {@link IDispatcher}.
 *
 * @author maria
 */
public class DispatcherFactory {

    public static IDispatcher crear() {
        ColaMensajes cola = new ColaMensajes();
        cola.suscribir(new ClienteTCP());
        return new Dispatcher(cola);
    }

    public static IDispatcher crear(String host, int puerto) {
        return new Dispatcher(host, puerto);
    }
}
