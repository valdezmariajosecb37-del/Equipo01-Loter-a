package comunicacion;

import cola.ColaMensajes;
import cola.PaqueteRed;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import receptor.Receptor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MecanismoComunicacionTest {

    @Test
    void dispatcherSinEstadoEnviaAMultiplesDestinosEnLocalhost() throws Exception {
        BlockingQueue<String> recibidosR1 = new LinkedBlockingQueue<>();
        BlockingQueue<String> recibidosR2 = new LinkedBlockingQueue<>();

        Receptor receptor1 = new Receptor(0, bytes -> recibidosR1.add(new String(bytes, StandardCharsets.UTF_8)));
        Receptor receptor2 = new Receptor(0, bytes -> recibidosR2.add(new String(bytes, StandardCharsets.UTF_8)));

        try {
            receptor1.iniciar();
            receptor2.iniciar();

            IDispatcher dispatcher = DispatcherFactory.crear();
            dispatcher.enviar("hola-receptor-1".getBytes(StandardCharsets.UTF_8), "127.0.0.1", receptor1.getPuertoLocal());
            dispatcher.enviar("hola-receptor-2".getBytes(StandardCharsets.UTF_8), "127.0.0.1", receptor2.getPuertoLocal());

            assertEquals("hola-receptor-1", recibidosR1.poll(5, TimeUnit.SECONDS));
            assertEquals("hola-receptor-2", recibidosR2.poll(5, TimeUnit.SECONDS));
            assertNull(recibidosR1.poll(150, TimeUnit.MILLISECONDS));
            assertNull(recibidosR2.poll(150, TimeUnit.MILLISECONDS));

            assertThrows(IllegalStateException.class,
                    () -> dispatcher.enviar("sin-destino".getBytes(StandardCharsets.UTF_8)));
        } finally {
            receptor1.detener();
            receptor2.detener();
        }
    }

    @Test
    void sobrecargaCompatibleEnviarConHostYPuertoFijos() throws Exception {
        BlockingQueue<String> recibidos = new LinkedBlockingQueue<>();
        Receptor receptor = new Receptor(0, bytes -> recibidos.add(new String(bytes, StandardCharsets.UTF_8)));

        try {
            receptor.iniciar();
            IDispatcher dispatcher = DispatcherFactory.crear("127.0.0.1", receptor.getPuertoLocal());
            dispatcher.enviar("mensaje-cu1-lotería".getBytes(StandardCharsets.UTF_8));

            assertEquals("mensaje-cu1-lotería", recibidos.poll(5, TimeUnit.SECONDS));
        } finally {
            receptor.detener();
        }
    }

    @Test
    void colaMensajesNotificaPaqueteRedConCamposIntactos() throws Exception {
        ColaMensajes cola = new ColaMensajes();
        BlockingQueue<PaqueteRed> entregados = new LinkedBlockingQueue<>();
        cola.suscribir(entregados::add);

        try {
            byte[] payload = "datos-prueba".getBytes(StandardCharsets.UTF_8);
            cola.agregar(new PaqueteRed(payload, "10.0.0.5", 9090));

            PaqueteRed recibido = entregados.poll(3, TimeUnit.SECONDS);
            assertNotNull(recibido);
            assertArrayEquals(payload, recibido.getDatos());
            assertEquals("10.0.0.5", recibido.getIp());
            assertEquals(9090, recibido.getPuerto());
        } finally {
            cola.cerrar();
        }
    }
}
