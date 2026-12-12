/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package receptor;

import cola.ColaMensajes;
import cola.PaqueteRed;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servidor TCP receptor que encola los bytes recibidos como {@link PaqueteRed}.
 *
 * @author maria
 */
class ServidorTCP implements Runnable {

    private final int puerto;
    private final ColaMensajes colaDestino;
    private final ExecutorService clientes = Executors.newCachedThreadPool();
    private ServerSocket socketServerTCP;
    private volatile boolean activo;

    public ServidorTCP(int puerto, ColaMensajes colaDestino) {
        this.puerto = puerto;
        this.colaDestino = colaDestino;
    }

    public void abrir() throws IOException {
        this.socketServerTCP = new ServerSocket(puerto);
        this.activo = true;
    }

    public int getPuertoLocal() {
        return socketServerTCP != null ? socketServerTCP.getLocalPort() : puerto;
    }

    @Override
    public void run() {
        while (activo) {
            try {
                Socket s = socketServerTCP.accept();
                clientes.submit(() -> atender(s));
            } catch (IOException e) {
                if (activo) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void atender(Socket s) {
        try (Socket socket = s) {
            byte[] mensaje = socket.getInputStream().readAllBytes();
            if (mensaje.length > 0) {
                String ipRemota = socket.getInetAddress() != null
                        ? socket.getInetAddress().getHostAddress()
                        : null;
                colaDestino.agregar(new PaqueteRed(mensaje, ipRemota, socket.getPort()));
            }
        } catch (IOException e) {
            // Conexión cerrada por el cliente remoto.
        }
    }

    public void cerrar() {
        activo = false;
        try {
            if (socketServerTCP != null) {
                socketServerTCP.close();
            }
        } catch (IOException e) {
        }
        clientes.shutdownNow();
    }
}
