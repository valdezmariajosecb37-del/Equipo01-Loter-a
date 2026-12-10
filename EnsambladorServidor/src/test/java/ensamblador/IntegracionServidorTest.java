package ensamblador;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_dominio.DominioFactory;
import com.mycompany.loteria_dominio.IDominio;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.AvataresDisponiblesDTO;
import dtos.CasillaDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaDisponibleDTO;
import dtos.RegistrarJugadorDTO;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import receptor.IReceptorExterno;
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

    private static IReceptorExterno crearReceptorEstado(
            ISerializadora serializadora,
            BlockingQueue<DominioDTO> estados) {
        return bytes -> {
            IMensajeRed m = serializadora.deserializar(bytes);
            if (m instanceof EstadoActualizadoDTO estado && estado.getDominio() != null) {
                estados.add(estado.getDominio());
            }
        };
    }

    @Test
    void flujoCompletoRegistrarJugadorYConfigurarPartidaConClienteRemoto() throws Exception {
        int puertoServidor = puertoLibre();
        int puertoCliente1 = puertoLibre();
        int puertoCliente2 = puertoLibre();

        ISerializadora serializadora = SerializadoraFactory.crear();
        BlockingQueue<IMensajeRed> mensajesC1 = new LinkedBlockingQueue<>();
        BlockingQueue<IMensajeRed> mensajesC2 = new LinkedBlockingQueue<>();

        Ensamblador servidor = Ensamblador.crearServidor(puertoServidor);
        Receptor netC1 = new Receptor(puertoCliente1, bytes -> mensajesC1.add(serializadora.deserializar(bytes)));
        Receptor netC2 = new Receptor(puertoCliente2, bytes -> mensajesC2.add(serializadora.deserializar(bytes)));

        try {
            servidor.iniciar();
            netC1.iniciar();
            netC2.iniciar();

            IDispatcher dispC1 = DispatcherFactory.crear("localhost", puertoServidor);
            IDispatcher dispC2 = DispatcherFactory.crear("localhost", puertoServidor);

            // 1. Cliente 1 solicita avatares de la entidad Galería (links de red)
            dispC1.enviar(serializadora.serializar(
                    new ObtenerAvataresDTO("cli-1", "localhost", puertoCliente1)));
            IMensajeRed respAvatares1 = esperarCon(mensajesC1, m -> m instanceof AvataresDisponiblesDTO);
            assertNotNull(respAvatares1);
            AvataresDisponiblesDTO avatares1 = (AvataresDisponiblesDTO) respAvatares1;
            assertFalse(avatares1.getAvatares().isEmpty());
            assertTrue(avatares1.getAvatares().get(0).startsWith("https://"));

            // 2. Cliente 1 se registra como primer jugador (anfitrión)
            dispC1.enviar(serializadora.serializar(new RegistrarJugadorDTO(
                    "cli-1", "Nahomi", avatares1.getAvatares().get(0), "localhost", puertoCliente1)));
            IMensajeRed respReg1 = esperarCon(mensajesC1, m -> m instanceof JugadorRegistradoDTO);
            assertNotNull(respReg1);
            JugadorRegistradoDTO reg1 = (JugadorRegistradoDTO) respReg1;
            assertNotNull(reg1.getIdJugador());
            assertTrue(reg1.isEsAnfitrion());
            assertFalse(reg1.isPartidaDisponible());

            // Sin notificación prematura hacia Cliente 2
            assertNull(mensajesC2.poll(200, TimeUnit.MILLISECONDS));

            // 3. Cliente 1 configura la partida y Control difunde PartidaDisponibleDTO
            ConfigurarPartidaDTO config = new ConfigurarPartidaDTO(
                    "cli-1",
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
            dispC1.enviar(serializadora.serializar(config));

            IMensajeRed respDisp = esperarCon(mensajesC1, m -> m instanceof PartidaDisponibleDTO);
            assertNotNull(respDisp);
            PartidaDisponibleDTO disponible = (PartidaDisponibleDTO) respDisp;
            assertTrue(disponible.isDisponible());
            assertEquals(3, disponible.getMaxJugadores());
            assertEquals(NombreDificultad.AVANZADO, disponible.getDificultad());
            assertEquals("Nahomi", disponible.getAnfitrion());

            // 4. Cliente 2 consulta avatares y se registra viendo la partida ya disponible
            dispC2.enviar(serializadora.serializar(
                    new ObtenerAvataresDTO("cli-2", "localhost", puertoCliente2)));
            assertNotNull(esperarCon(mensajesC2, m -> m instanceof AvataresDisponiblesDTO));

            dispC2.enviar(serializadora.serializar(new RegistrarJugadorDTO(
                    "cli-2", "Carlos", avatares1.getAvatares().get(1), "localhost", puertoCliente2)));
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
    void flujoCompletoJugarTurnoYMarcarCasillaConReceptoraYControl() throws Exception {
        int puertoServidor = puertoLibre();
        int puertoCliente1 = puertoLibre();
        int puertoCliente2 = puertoLibre();

        ISerializadora serializadora = SerializadoraFactory.crear();
        BlockingQueue<DominioDTO> estadosC1 = new LinkedBlockingQueue<>();
        BlockingQueue<DominioDTO> estadosC2 = new LinkedBlockingQueue<>();

        IReceptorExterno receptorC1 = crearReceptorEstado(serializadora, estadosC1);
        IReceptorExterno receptorC2 = crearReceptorEstado(serializadora, estadosC2);

        JugadorDTO j1 = new JugadorDTO(101L, "Maria", "avatar_gallo");
        JugadorDTO j2 = new JugadorDTO(202L, "Nafi", "avatar_sirena");
        IDominio dominioEnCurso = DominioFactory.crearPartidaEnCursoParaPruebas(List.of(j1, j2));

        Ensamblador servidor = Ensamblador.EnsambladorClienteRemoto(
                puertoServidor, "localhost", puertoCliente1, j1, dominioEnCurso);
        servidor.agregarClienteRemoto(j2, "localhost", puertoCliente2);

        Receptor netC1 = new Receptor(puertoCliente1, receptorC1);
        Receptor netC2 = new Receptor(puertoCliente2, receptorC2);

        try {
            servidor.iniciar();
            netC1.iniciar();
            netC2.iniciar();

            IDispatcher dispC1 = DispatcherFactory.crear("localhost", puertoServidor);

            DominioDTO estadoInicial = servidor.getDominio().obtenerEstadoActual();
            assertEquals(EstadoPartida.EN_CURSO, estadoInicial.getEstado());

            CasillaDTO casillaObjetivo = estadoInicial.getPartida().getJugadores().stream()
                    .filter(j -> Long.valueOf(101L).equals(j.getId()))
                    .findFirst().orElseThrow()
                    .getDetalle().getCarta().getCasillas().get(0);

            DominioDTO estadoConTarjeta = null;
            for (int intento = 0; intento < 54; intento++) {
                estadosC1.clear();
                servidor.getDominio().sacarTarjeta();
                DominioDTO recibido = esperarCon(estadosC1, d -> d.getTarjetaActual() != null);
                assertNotNull(recibido, "El cliente debe recibir el estado de la tarjeta cantada");
                if (casillaObjetivo.getNumero().equals(recibido.getTarjetaActual().getNumero())) {
                    estadoConTarjeta = recibido;
                    break;
                }
            }
            assertNotNull(estadoConTarjeta, "Debe salir la tarjeta de la casilla objetivo");

            dispC1.enviar(serializadora.serializar(new MarcarCasillaDTO(casillaObjetivo, j1)));

            DominioDTO estadoMarcado = esperarCon(estadosC2, d -> d.getPartida().getJugadores().stream()
                    .filter(j -> Long.valueOf(101L).equals(j.getId()))
                    .flatMap(j -> j.getDetalle().getCarta().getCasillas().stream())
                    .anyMatch(c -> c.getId().equals(casillaObjetivo.getId()) && c.isMarcada()));
            assertNotNull(estadoMarcado);
        } finally {
            netC1.detener();
            netC2.detener();
            servidor.detener();
        }
    }
}
