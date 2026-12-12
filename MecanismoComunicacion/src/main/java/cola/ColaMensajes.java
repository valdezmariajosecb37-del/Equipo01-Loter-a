/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cola;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

/**
 *
 * @author maria
 */
public class ColaMensajes {

    private final BlockingQueue<PaqueteRed> cola;
    private final Thread hiloEnvio;
    private final List<IObserverCola> suscriptores;

    public ColaMensajes() {
        cola = new LinkedBlockingQueue<>();
        suscriptores = new CopyOnWriteArrayList<>();
        hiloEnvio = new Thread(this::despachar, "hilo-envio-cola");
        hiloEnvio.setDaemon(true);
        hiloEnvio.start();
    }

    public void suscribir(IObserverCola s) {
        if (s != null) {
            suscriptores.add(s);
        }
    }

    public void notificar(PaqueteRed paquete) {
        for (IObserverCola s : suscriptores) {
            try {
                s.update(paquete);
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
    }

    public void agregar(PaqueteRed paquete) {
        if (paquete != null) {
            cola.add(paquete);
        }
    }

    private void despachar() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                PaqueteRed paquete = cola.take();
                notificar(paquete);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void cerrar() {
        hiloEnvio.interrupt();
    }
}
