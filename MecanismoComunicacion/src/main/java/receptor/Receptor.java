/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package receptor;

import cola.ColaMensajes;
import cola.IObserverCola;
import cola.PaqueteRed;
import java.io.IOException;

/**
 * Componente receptor TCP asíncrono que entrega los bytes recibidos a {@link IReceptorExterno}.
 *
 * @author maria
 */
public class Receptor implements IObserverCola {

    private final ColaMensajes cola;
    private final ServidorTCP servidor;
    private Thread hiloServidor;
    private final IReceptorExterno receptor;

    public Receptor(int puerto, IReceptorExterno receptor) {
        this.receptor = receptor;
        cola = new ColaMensajes();
        servidor = new ServidorTCP(puerto, cola);
        cola.suscribir(this);
    }

    public void iniciar() throws IOException {
        servidor.abrir();
        hiloServidor = new Thread(servidor, "servidor-tcp");
        hiloServidor.start();
    }

    public void detener() {
        servidor.cerrar();
        cola.cerrar();
    }

    public int getPuertoLocal() {
        return servidor.getPuertoLocal();
    }

    @Override
    public void update(PaqueteRed paquete) {
        if (receptor != null && paquete != null) {
            receptor.update(paquete.getDatos());
        }
    }
}
