/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dispatcher;

import cola.IObserverCola;
import cola.PaqueteRed;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Emisor TCP sin estado que envía cada paquete al host y puerto indicados en {@link PaqueteRed}.
 *
 * @author maria
 */
class ClienteTCP implements IObserverCola {

    private static final int TIMEOUT_CONEXION_MS = 3000;

    public ClienteTCP() {
    }

    public void enviar(byte[] info, String ip, int puerto) {
        if (info == null || info.length == 0 || ip == null || ip.isBlank() || puerto <= 0) {
            return;
        }
        try (Socket socketClienteTCP = new Socket()) {
            socketClienteTCP.connect(new InetSocketAddress(ip, puerto), TIMEOUT_CONEXION_MS);
            try (OutputStream out = socketClienteTCP.getOutputStream()) {
                out.write(info);
                out.flush();
            }
        } catch (IOException e) {
            // El destinatario no se encuentra accesible o cerró la conexión.
        }
    }

    @Override
    public void update(PaqueteRed paquete) {
        if (paquete == null) {
            return;
        }
        enviar(paquete.getDatos(), paquete.getIp(), paquete.getPuerto());
    }
}
