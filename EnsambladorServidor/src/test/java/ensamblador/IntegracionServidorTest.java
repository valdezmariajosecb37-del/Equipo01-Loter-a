package ensamblador;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.AvataresDisponiblesDTO;
import dtos.CasillaMarcadaDTO;
import dtos.CatalogoDevueltoDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.GetCatalogoDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaArrancadaDTO;
import dtos.PartidaDisponibleDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import dtos.TarjetaTiradaDTO;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.CartaDTO;
import dtos.CasillaDTO;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import receptor.Receptor;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntegracionServidorTest {

    private static int puertoLibre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static <T> T esperarCon(
            BlockingQueue<T> cola,
            java.util.function.Predicate<T> condicion) throws InterruptedException {
        long limite = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < limite) {
            T item = cola.poll(300, TimeUnit.MILLISECONDS);
            if (item != null && condicion.test(item)) {
                return item;
            }
        }
        return null;
    }

    @Test
    void flujoCompletoRegistrarJugadorYConfigurarPartidaConClienteRemoto() throws Exception {
        int puertoServidor = puertoLibre();
        int puertoCliente1 = puertoLibre();
        int puertoCliente2 = puertoLibre();

        ISerializadora serializadora = SerializadoraFactory.crearSerializadora();
        BlockingQueue<IMensajeRed> mensajesC1 = new LinkedBlockingQueue<>();
        BlockingQueue<IMensajeRed> mensajesC2 = new LinkedBlockingQueue<>();

        Ensamblador servidor = Ensamblador.crearServidor(puertoServidor);
        Receptor netC1 = new Receptor(puertoCliente1, bytes -> mensajesC1.add(serializadora.deserializar(bytes)));
        Receptor netC2 = new Receptor(puertoCliente2, bytes -> mensajesC2.add(serializadora.deserializar(bytes)));

        try {
            servidor.iniciar();
            netC1.iniciar();
            netC2.iniciar();

            IDispatcher disp = DispatcherFactory.crear();

            // 1. Cliente 1 solicita avatares de Galería (links de red)
            disp.enviar(serializadora.serializar(
                    new ObtenerAvataresDTO("localhost:" + puertoCliente1, "localhost", puertoCliente1)),
                    "localhost", puertoServidor);
            IMensajeRed respAvatares1 = esperarCon(mensajesC1, m -> m instanceof AvataresDisponiblesDTO);
            assertNotNull(respAvatares1);
            AvataresDisponiblesDTO avatares1 = (AvataresDisponiblesDTO) respAvatares1;
            assertFalse(avatares1.getAvatares().isEmpty());
            assertTrue(avatares1.getAvatares().get(0).startsWith("https://"));

            // 2. Cliente 1 se registra como anfitrión
            disp.enviar(serializadora.serializar(new RegistrarJugadorDTO(
                    "localhost:" + puertoCliente1, "Nahomi", avatares1.getAvatares().get(0),
                    "localhost", puertoCliente1)),
                    "localhost", puertoServidor);
            IMensajeRed respReg1 = esperarCon(mensajesC1, m -> m instanceof JugadorRegistradoDTO);
            assertNotNull(respReg1);
            JugadorRegistradoDTO reg1 = (JugadorRegistradoDTO) respReg1;
            assertNotNull(reg1.getIdJugador());
            assertTrue(reg1.isEsAnfitrion());
            assertFalse(reg1.isPartidaDisponible());

            assertNull(mensajesC2.poll(200, TimeUnit.MILLISECONDS));

            // 3. Cliente 1 configura la partida
            ConfigurarPartidaDTO config = new ConfigurarPartidaDTO(
                    "localhost:" + puertoCliente1,
                    reg1.getIdJugador(),
                    NombreDificultad.AVANZADO,
                    3,
                    Map.of(
                            NombreAccion.LLENA, 1000,
                            NombreAccion.LINEA, 500,
                            NombreAccion.CRUZ, 500,
                            NombreAccion.CUATRO_ESQUINAS, 500,
                            NombreAccion.CENTRO, 250
                    )
            );
            disp.enviar(serializadora.serializar(config), "localhost", puertoServidor);

            IMensajeRed respDisp = esperarCon(mensajesC1, m -> m instanceof PartidaDisponibleDTO);
            assertNotNull(respDisp);
            PartidaDisponibleDTO disponible = (PartidaDisponibleDTO) respDisp;
            assertTrue(disponible.isDisponible());
            assertEquals(3, disponible.getMaxJugadores());
            assertEquals(NombreDificultad.AVANZADO, disponible.getDificultad());
            assertEquals("Nahomi", disponible.getAnfitrion());

            // 4. Cliente 2 consulta avatares y se registra viendo la partida disponible
            disp.enviar(serializadora.serializar(
                    new ObtenerAvataresDTO("localhost:" + puertoCliente2, "localhost", puertoCliente2)),
                    "localhost", puertoServidor);
            assertNotNull(esperarCon(mensajesC2, m -> m instanceof AvataresDisponiblesDTO));

            disp.enviar(serializadora.serializar(new RegistrarJugadorDTO(
                    "localhost:" + puertoCliente2, "Carlos", avatares1.getAvatares().get(1),
                    "localhost", puertoCliente2)),
                    "localhost", puertoServidor);
            IMensajeRed respReg2 = esperarCon(mensajesC2, m -> m instanceof JugadorRegistradoDTO);
            assertNotNull(respReg2);
            JugadorRegistradoDTO reg2 = (JugadorRegistradoDTO) respReg2;
            assertNotNull(reg2.getIdJugador());
            assertFalse(reg2.isEsAnfitrion());
            assertTrue(reg2.isPartidaDisponible());
        } finally {
            netC1.detener();
            netC2.detener();
            servidor.detener();
        }
    }

    @Test
    void flujoIntegracionIniciarPartidaYJugarTurnoCompatiblesConServidor() throws Exception {
        int puertoServidor = puertoLibre();
        int puertoCliente1 = puertoLibre();

        ISerializadora serializadora = SerializadoraFactory.crearSerializadora();
        BlockingQueue<IMensajeRed> mensajesC1 = new LinkedBlockingQueue<>();

        JugadorDTO j1 = new JugadorDTO(101L, "Maria", "avatar_1");
        Ensamblador servidor = Ensamblador.EnsambladorClienteRemoto(
                puertoServidor, "localhost", puertoCliente1, j1, null);
        Receptor netC1 = new Receptor(puertoCliente1, bytes -> mensajesC1.add(serializadora.deserializar(bytes)));

        try {
            servidor.iniciar();
            netC1.iniciar();

            IDispatcher disp = DispatcherFactory.crear();
            disp.enviar(serializadora.serializar(new GetCatalogoDTO(
                    TipoMensaje.SOLICITAR_CATALOGO, "Catálogo", j1)), "localhost", puertoServidor);

            IMensajeRed catMsg = esperarCon(mensajesC1, m -> m instanceof CatalogoDevueltoDTO);
            assertNotNull(catMsg);
            CartaDTO cartaElegida = ((CatalogoDevueltoDTO) catMsg).getCatalogo().getCartas().get(0);

            disp.enviar(serializadora.serializar(new SeleccionarCartaDTO(
                    TipoMensaje.SELECCIONAR_CARTA, "Carta", cartaElegida, j1)), "localhost", puertoServidor);
            IMensajeRed arrancada = esperarCon(mensajesC1, m -> m instanceof PartidaArrancadaDTO);
            assertNotNull(arrancada);
            assertEquals(EstadoPartida.EN_CURSO, servidor.getDominio().obtenerEstadoActual().getEstado());

            CasillaDTO casillaObjetivo = cartaElegida.getCasillas().get(0);
            boolean tarjetaSalió = false;
            for (int intento = 0; intento < 54; intento++) {
                mensajesC1.clear();
                servidor.getDominio().sacarTarjeta();
                IMensajeRed msgTarjeta = esperarCon(mensajesC1, m -> m instanceof TarjetaTiradaDTO);
                assertNotNull(msgTarjeta);
                TarjetaTiradaDTO tt = (TarjetaTiradaDTO) msgTarjeta;
                if (casillaObjetivo.getNumero().equals(tt.getTarjeta().getNumero())) {
                    tarjetaSalió = true;
                    break;
                }
            }
            assertTrue(tarjetaSalió);

            disp.enviar(serializadora.serializar(new MarcarCasillaDTO(casillaObjetivo, j1)),
                    "localhost", puertoServidor);
            IMensajeRed marcada = esperarCon(mensajesC1, m -> m instanceof CasillaMarcadaDTO);
            assertNotNull(marcada);
        } finally {
            netC1.detener();
            servidor.detener();
        }
    }
}
