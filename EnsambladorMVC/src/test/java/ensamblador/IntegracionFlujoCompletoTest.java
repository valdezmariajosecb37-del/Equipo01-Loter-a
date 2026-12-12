package ensamblador;

import com.loteria.mvc_registrar.AdaptadorRed;
import com.loteria.mvc_registrar.ModeloRegistrarJugador;
import com.mycompany.MVCJugarTurno.ModeloTablero;
import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.mvc_salaespera.control.ControlSalaEspera;
import com.mycompany.mvc_salaespera.modelo.ModeloSalaEspera;
import com.mycompany.mvc_unirsepartida.control.ControlUnirsePartida;
import com.mycompany.mvc_unirsepartida.modelo.ModeloUnirsePartida;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.CartaDTO;
import dtos.JugadorDTO;
import dtos.PartidaDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import mvc.IniciarPartida.ModeloInicio;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import receptor.Receptor;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración E2E sin ventanas Swing del flujo completo:
 * {@code CU 1 (Registrar Jugador) -> CU 2 (Unirse a Partida / Sala de Espera) -> CU 3 (Seleccionar Carta -> EN_CURSO)}
 * sobre sockets TCP reales compartiendo un único puerto local mediante {@link ReceptorDelegado}.
 */
class IntegracionFlujoCompletoTest {

    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_SEGUNDOS = 5L;

    private final List<Runnable> recursosPorCerrar = new ArrayList<>();

    @AfterEach
    void limpiar() {
        for (int i = recursosPorCerrar.size() - 1; i >= 0; i--) {
            try {
                recursosPorCerrar.get(i).run();
            } catch (RuntimeException ignored) {
            }
        }
        recursosPorCerrar.clear();
    }

    @Test
    void flujoCompletoCu1Cu2Cu3SobreMismoPuertoYReceptorDelegado() throws Exception {
        assertEquals("127.0.0.1", Ensamblador.resolverIpLocal("localhost", 7000, null));
        assertEquals("127.0.0.1", Ensamblador.resolverIpLocal("127.0.0.1", 7000, null));
        assertEquals("10.0.0.25", Ensamblador.resolverIpLocal("192.168.1.50", 7000, "10.0.0.25"));
        String ipLanDetectada = Ensamblador.resolverIpLocal("192.168.1.50", 7000, "localhost");
        assertNotNull(ipLanDetectada);
        assertFalse(ipLanDetectada.isBlank());
        assertFalse("localhost".equalsIgnoreCase(ipLanDetectada));

        EnsambladorServidorIntegrado servidor = EnsambladorServidorIntegrado.crearServidor(0);
        servidor.iniciar();
        recursosPorCerrar.add(servidor::detener);
        int puertoServidor = servidor.getPuertoLocal();

        ISerializadora serializadora = SerializadoraFactory.crearSerializadora();
        IDispatcher dispatcher = DispatcherFactory.crear();

        // Cliente 1 (Anfitrión)
        ReceptorDelegado delegado1 = new ReceptorDelegado();
        Receptor rec1 = new Receptor(0, delegado1);
        rec1.iniciar();
        recursosPorCerrar.add(rec1::detener);
        assertTrue(rec1.getPuertoLocal() > 0);

        ModeloRegistrarJugador regModel1 = new ModeloRegistrarJugador();
        AdaptadorRed red1 = new AdaptadorRed(
                HOST + ":0",
                HOST, 0,
                HOST, puertoServidor,
                dispatcher, serializadora, regModel1, Runnable::run);
        red1.actualizarOrigenLocal(HOST + ":" + rec1.getPuertoLocal(), HOST, rec1.getPuertoLocal());
        assertEquals(rec1.getPuertoLocal(), red1.getPuertoLocal());
        regModel1.setAdaptadorRed(red1);
        delegado1.cambiarDestino(red1);

        CompletableFuture<List<String>> futAvatares1 = new CompletableFuture<>();
        CompletableFuture<Long> futIdHost = new CompletableFuture<>();
        CompletableFuture<Boolean> futListoHost = new CompletableFuture<>();
        regModel1.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty()) {
                futAvatares1.complete(m.getAvatares());
            }
            if (m.getIdJugadorLocal() != null) {
                futIdHost.complete(m.getIdJugadorLocal());
            }
            if (m.isListoParaSolicitarUnirse()) {
                futListoHost.complete(true);
            }
        });

        regModel1.iniciarRegistro();
        List<String> avatares1 = futAvatares1.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        regModel1.registrarJugador("Nahomi", avatares1.get(0));
        Long idHost = futIdHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertTrue(regModel1.isEsAnfitrion());

        regModel1.configurarPartida(NombreDificultad.AVANZADO, 2, Map.of(
                NombreAccion.LLENA, 1000,
                NombreAccion.LINEA, 500,
                NombreAccion.CRUZ, 500,
                NombreAccion.CUATRO_ESQUINAS, 500,
                NombreAccion.CENTRO, 250
        ));
        assertTrue(futListoHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));

        JugadorDTO hostDto = new JugadorDTO(idHost, "Nahomi", avatares1.get(0), true);
        ModeloSalaEspera salaHost = new ModeloSalaEspera(
                dispatcher, serializadora, HOST, puertoServidor, hostDto);
        salaHost.setDireccionLocal(HOST, rec1.getPuertoLocal());
        assertEquals(rec1.getPuertoLocal(), salaHost.getPuertoLocal());
        ControlSalaEspera ctrlSalaHost = new ControlSalaEspera(salaHost);
        delegado1.cambiarDestino(salaHost);

        // Cliente 2 (Invitado en CU 1 -> CU 2)
        ReceptorDelegado delegado2 = new ReceptorDelegado();
        Receptor rec2 = new Receptor(0, delegado2);
        rec2.iniciar();
        recursosPorCerrar.add(rec2::detener);
        assertTrue(rec2.getPuertoLocal() > 0);
        assertNotEquals(rec1.getPuertoLocal(), rec2.getPuertoLocal());

        ModeloRegistrarJugador regModel2 = new ModeloRegistrarJugador();
        AdaptadorRed red2 = new AdaptadorRed(
                HOST + ":" + rec2.getPuertoLocal(),
                HOST, rec2.getPuertoLocal(),
                HOST, puertoServidor,
                dispatcher, serializadora, regModel2, Runnable::run);
        regModel2.setAdaptadorRed(red2);
        delegado2.cambiarDestino(red2);

        CompletableFuture<List<String>> futAvatares2 = new CompletableFuture<>();
        CompletableFuture<Boolean> futListoInvitado = new CompletableFuture<>();
        regModel2.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty()) {
                futAvatares2.complete(m.getAvatares());
            }
            if (m.isListoParaSolicitarUnirse()) {
                futListoInvitado.complete(true);
            }
        });

        regModel2.iniciarRegistro();
        List<String> avatares2 = futAvatares2.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        regModel2.registrarJugador("Carlos", avatares2.get(1));
        assertTrue(futListoInvitado.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertFalse(regModel2.isEsAnfitrion());
        Long idCarlos = regModel2.getIdJugadorLocal();
        assertNotNull(idCarlos);

        // Transición de Cliente 2 a ModeloUnirsePartida en el mismo puerto
        ModeloUnirsePartida unirseCarlos = new ModeloUnirsePartida(
                dispatcher, serializadora, HOST, puertoServidor, HOST, rec2.getPuertoLocal());
        unirseCarlos.setJugadorLocal(new JugadorDTO(idCarlos, "Carlos", avatares2.get(1), false));
        ControlUnirsePartida ctrlUnirse = new ControlUnirsePartida(unirseCarlos);
        delegado2.cambiarDestino(unirseCarlos);

        CompletableFuture<JugadorDTO> futSolicitudEnHost = new CompletableFuture<>();
        CompletableFuture<List<JugadorDTO>> futSalaHost2 = new CompletableFuture<>();
        salaHost.suscribir(m -> {
            if (m.getSolicitudPendiente() != null) {
                futSolicitudEnHost.complete(m.getSolicitudPendiente());
            }
            if (m.getJugadoresEnSala().size() == 2) {
                futSalaHost2.complete(m.getJugadoresEnSala());
            }
        });

        CompletableFuture<Boolean> futAprobadoCarlos = new CompletableFuture<>();
        unirseCarlos.suscribir(m -> {
            if (m.isSolicitudAprobada() && m.getJugadoresEnSala().size() == 2) {
                futAprobadoCarlos.complete(true);
            }
        });

        ctrlUnirse.solicitarUnirse("Carlos", "avatar_catrin");

        JugadorDTO pendiente = futSolicitudEnHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertEquals(idCarlos, pendiente.getId());

        ctrlSalaHost.aprobarSolicitud(pendiente.getId());
        assertTrue(futAprobadoCarlos.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertEquals(2, futSalaHost2.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS).size());

        // Carlos conmuta a ModeloSalaEspera sobre el mismo ReceptorDelegado
        ModeloSalaEspera salaCarlos = new ModeloSalaEspera(
                dispatcher, serializadora, HOST, puertoServidor, idCarlos, unirseCarlos.getJugadoresEnSala());
        salaCarlos.setDireccionLocal(HOST, rec2.getPuertoLocal());
        delegado2.cambiarDestino(salaCarlos);

        CompletableFuture<Boolean> futCarlosDespertado = new CompletableFuture<>();
        salaCarlos.suscribir(m -> {
            if (m.isPartidaIniciada()) {
                futCarlosDespertado.complete(true);
            }
        });

        // Anfitrión inicia partida -> bloquea nuevos ingresos y mueve estado a SELECCIONANDO_CARTAS (no EN_CURSO)
        ctrlSalaHost.iniciarPartida();
        assertTrue(futCarlosDespertado.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertEquals(EstadoPartida.SELECCIONANDO_CARTAS, servidor.getDominio().obtenerEstadoActual().getEstado());

        // Cliente 3 intenta unirse después de iniciar -> recibe NO_DISPONIBLE
        ReceptorDelegado delegado3 = new ReceptorDelegado();
        Receptor rec3 = new Receptor(0, delegado3);
        rec3.iniciar();
        recursosPorCerrar.add(rec3::detener);

        ModeloUnirsePartida unirseTarde = new ModeloUnirsePartida(
                dispatcher, serializadora, HOST, puertoServidor, HOST, rec3.getPuertoLocal());
        delegado3.cambiarDestino(unirseTarde);
        CompletableFuture<Boolean> futNoDisp = new CompletableFuture<>();
        unirseTarde.suscribir(m -> {
            if (!m.isPartidaDisponible()) {
                futNoDisp.complete(true);
            }
        });
        unirseTarde.solicitarUnirse("Tarde", "avatar_luna");
        assertTrue(futNoDisp.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));

        // Transición a CU 3 (ModeloInicio) para ambos jugadores en sala
        ModeloInicio inicioHost = new ModeloInicio(serializadora, dispatcher);
        inicioHost.setDestino(HOST, puertoServidor);
        inicioHost.setDireccionLocal(HOST, rec1.getPuertoLocal());
        delegado1.cambiarDestino(inicioHost);

        ModeloInicio inicioCarlos = new ModeloInicio(serializadora, dispatcher);
        inicioCarlos.setDestino(HOST, puertoServidor);
        inicioCarlos.setDireccionLocal(HOST, rec2.getPuertoLocal());
        delegado2.cambiarDestino(inicioCarlos);

        CompletableFuture<List<CartaDTO>> futCatHost = new CompletableFuture<>();
        CompletableFuture<Boolean> futCartaHost = new CompletableFuture<>();
        CompletableFuture<PartidaDTO> futArranqueHost = new CompletableFuture<>();
        inicioHost.suscribir(m -> {
            if (!m.getCatalogoCartas().isEmpty()) {
                futCatHost.complete(m.getCatalogoCartas());
            }
            if (m.getCartaSeleccionada() != null) {
                futCartaHost.complete(true);
            }
            if (m.getPartida() != null) {
                futArranqueHost.complete(m.getPartida());
            }
        });

        CompletableFuture<List<CartaDTO>> futCatCarlos = new CompletableFuture<>();
        CompletableFuture<PartidaDTO> futArranqueCarlos = new CompletableFuture<>();
        inicioCarlos.suscribir(m -> {
            if (!m.getCatalogoCartas().isEmpty()) {
                futCatCarlos.complete(m.getCatalogoCartas());
            }
            if (m.getPartida() != null) {
                futArranqueCarlos.complete(m.getPartida());
            }
        });

        inicioHost.mostrarVista(hostDto);
        inicioCarlos.mostrarVista(unirseCarlos.getJugadorLocal());

        List<CartaDTO> catHost = futCatHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        List<CartaDTO> catCarlos = futCatCarlos.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertFalse(catHost.isEmpty());
        assertFalse(catCarlos.isEmpty());

        inicioHost.seleccionarCarta(catHost.get(0).getId());
        assertTrue(futCartaHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertFalse(futArranqueHost.isDone(), "No debe arrancar hasta que todos seleccionen carta");

        inicioCarlos.seleccionarCarta(catCarlos.get(1).getId());
        PartidaDTO partidaFinalHost = futArranqueHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        PartidaDTO partidaFinalCarlos = futArranqueCarlos.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

        assertEquals(2, partidaFinalHost.getJugadores().size());
        assertEquals(2, partidaFinalCarlos.getJugadores().size());
        assertEquals(EstadoPartida.EN_CURSO, servidor.getDominio().obtenerEstadoActual().getEstado());

        // Transición a CU 4 (ModeloTablero) conservando el puerto efímero de cada cliente
        ModeloTablero tableroHost = new ModeloTablero("Nahomi", inicioHost.getJugador(), partidaFinalHost);
        tableroHost.setDestino(HOST, puertoServidor);
        tableroHost.setDireccionLocal(HOST, rec1.getPuertoLocal());
        tableroHost.setDispatcher(dispatcher);
        tableroHost.setSerializadora(serializadora);
        delegado1.cambiarDestino(tableroHost);

        ModeloTablero tableroCarlos = new ModeloTablero("Carlos", inicioCarlos.getJugador(), partidaFinalCarlos);
        tableroCarlos.setDestino(HOST, puertoServidor);
        tableroCarlos.setDireccionLocal(HOST, rec2.getPuertoLocal());
        tableroCarlos.setDispatcher(dispatcher);
        tableroCarlos.setSerializadora(serializadora);
        delegado2.cambiarDestino(tableroCarlos);

        assertEquals(HOST, tableroHost.getIpLocal());
        assertEquals(rec1.getPuertoLocal(), tableroHost.getPuertoLocal());
        assertEquals(HOST, tableroCarlos.getIpLocal());
        assertEquals(rec2.getPuertoLocal(), tableroCarlos.getPuertoLocal());

        // Verifica que dos instancias de Ensamblador sin puerto manual inicien con puertos efímeros distintos sin BindException
        Ensamblador clienteA = new Ensamblador();
        clienteA.ensamblarFlujoCompleto(HOST, puertoServidor, null, 0);
        int puertoA = clienteA.iniciarReceptorConFallback();
        recursosPorCerrar.add(clienteA::detener);

        Ensamblador clienteB = new Ensamblador();
        clienteB.ensamblarFlujoCompleto(HOST, puertoServidor, null, 0);
        int puertoB = clienteB.iniciarReceptorConFallback();
        recursosPorCerrar.add(clienteB::detener);

        assertTrue(puertoA > 0);
        assertTrue(puertoB > 0);
        assertNotEquals(puertoA, puertoB);
        assertEquals(puertoA, clienteA.getPuertoLocal());
        assertEquals(puertoB, clienteB.getPuertoLocal());

        // Fallback automático a puerto efímero si un puerto por defecto está ocupado
        Ensamblador clienteFallback = new Ensamblador();
        clienteFallback.ensamblarFlujoCompleto(HOST, puertoServidor, null, puertoA);
        int puertoRescatado = clienteFallback.iniciarReceptorConFallback();
        recursosPorCerrar.add(clienteFallback::detener);
        assertTrue(puertoRescatado > 0);
        assertNotEquals(puertoA, puertoRescatado);
        assertEquals(puertoRescatado, clienteFallback.getPuertoLocal());

        // Si el usuario fuerza explícitamente un puerto ocupado, se respeta y lanza BindException
        Ensamblador clienteForzado = new Ensamblador();
        clienteForzado.setPuertoLocalForzado(true);
        clienteForzado.ensamblarFlujoCompleto(HOST, puertoServidor, null, puertoA);
        assertThrows(java.net.BindException.class, clienteForzado::iniciarReceptorConFallback);
        clienteForzado.detener();
    }

    @Test
    void arranqueDirectoACu2CuandoPartidaYaEstaConfiguradaYContinuaHastaCu4() throws Exception {
        EnsambladorServidorIntegrado servidor = EnsambladorServidorIntegrado.crearServidor(0);
        servidor.iniciar();
        recursosPorCerrar.add(servidor::detener);
        int puertoServidor = servidor.getPuertoLocal();

        // 1. Antes de configurar la partida, la consulta inicial devuelve SIN_CONFIGURAR (arranca CU 1)
        Ensamblador sondaInicial = new Ensamblador();
        sondaInicial.ensamblarFlujoCompleto(HOST, puertoServidor, null, 0);
        sondaInicial.iniciarReceptorConFallback();
        recursosPorCerrar.add(sondaInicial::detener);
        assertEquals(EstadoPartida.SIN_CONFIGURAR, sondaInicial.consultarEstadoPartidaInicial(2000L));

        ISerializadora serializadora = SerializadoraFactory.crearSerializadora();
        IDispatcher dispatcher = DispatcherFactory.crear();

        // 2. El anfitrión completa CU 1 y configura la partida -> pasa a DISPONIBLE
        ReceptorDelegado delegadoHost = new ReceptorDelegado();
        Receptor recHost = new Receptor(0, delegadoHost);
        recHost.iniciar();
        recursosPorCerrar.add(recHost::detener);

        ModeloRegistrarJugador regHost = new ModeloRegistrarJugador();
        AdaptadorRed redHost = new AdaptadorRed(
                HOST + ":" + recHost.getPuertoLocal(),
                HOST, recHost.getPuertoLocal(),
                HOST, puertoServidor,
                dispatcher, serializadora, regHost, Runnable::run);
        regHost.setAdaptadorRed(redHost);
        delegadoHost.cambiarDestino(redHost);

        CompletableFuture<List<String>> futAvatares = new CompletableFuture<>();
        CompletableFuture<Long> futIdHost = new CompletableFuture<>();
        CompletableFuture<Boolean> futHostListo = new CompletableFuture<>();
        regHost.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty()) {
                futAvatares.complete(m.getAvatares());
            }
            if (m.getIdJugadorLocal() != null) {
                futIdHost.complete(m.getIdJugadorLocal());
            }
            if (m.isListoParaSolicitarUnirse()) {
                futHostListo.complete(true);
            }
        });

        regHost.iniciarRegistro();
        List<String> avatares = futAvatares.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        regHost.registrarJugador("Nahomi", avatares.get(0));
        Long idHost = futIdHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        regHost.configurarPartida(NombreDificultad.AVANZADO, 2, Map.of(
                NombreAccion.LLENA, 1000,
                NombreAccion.LINEA, 500,
                NombreAccion.CRUZ, 500,
                NombreAccion.CUATRO_ESQUINAS, 500,
                NombreAccion.CENTRO, 250
        ));
        assertTrue(futHostListo.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));

        JugadorDTO hostDto = new JugadorDTO(idHost, "Nahomi", avatares.get(0), true);
        ModeloSalaEspera salaHost = new ModeloSalaEspera(
                dispatcher, serializadora, HOST, puertoServidor, hostDto);
        salaHost.setDireccionLocal(HOST, recHost.getPuertoLocal());
        ControlSalaEspera ctrlSalaHost = new ControlSalaEspera(salaHost);
        delegadoHost.cambiarDestino(salaHost);

        // Con solo 1 jugador en sala, ni ModeloSalaEspera ni Partida deben permitir iniciar la partida
        ctrlSalaHost.iniciarPartida();
        assertFalse(salaHost.isPartidaIniciada(), "No debe iniciar la sala con solo 1 jugador");
        servidor.getDominio().iniciarPartida();
        assertEquals(EstadoPartida.DISPONIBLE, servidor.getDominio().obtenerEstadoActual().getEstado());

        // Verifica también que un cliente tardío enviando OBTENER_AVATARES en DISPONIBLE recibe avatares sin colgarse
        ReceptorDelegado delegadoAvatares = new ReceptorDelegado();
        Receptor recAvatares = new Receptor(0, delegadoAvatares);
        recAvatares.iniciar();
        recursosPorCerrar.add(recAvatares::detener);

        ModeloRegistrarJugador regTardio = new ModeloRegistrarJugador();
        AdaptadorRed redTardio = new AdaptadorRed(
                HOST + ":" + recAvatares.getPuertoLocal(),
                HOST, recAvatares.getPuertoLocal(),
                HOST, puertoServidor,
                dispatcher, serializadora, regTardio, Runnable::run);
        regTardio.setAdaptadorRed(redTardio);
        delegadoAvatares.cambiarDestino(redTardio);

        CompletableFuture<List<String>> futAvataresTardio = new CompletableFuture<>();
        regTardio.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty()) {
                futAvataresTardio.complete(m.getAvatares());
            }
        });
        regTardio.iniciarRegistro();
        assertFalse(futAvataresTardio.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS).isEmpty());

        // 3. Un nuevo invitado consulta el estado inicial -> recibe DISPONIBLE y omite CU 1
        Ensamblador clienteInvitado = new Ensamblador();
        clienteInvitado.ensamblarFlujoCompleto(HOST, puertoServidor, null, 0);
        int puertoInvitado = clienteInvitado.iniciarReceptorConFallback();
        recursosPorCerrar.add(clienteInvitado::detener);
        assertEquals(EstadoPartida.DISPONIBLE, clienteInvitado.consultarEstadoPartidaInicial(2000L));

        // 4. Invitado abre directamente CU 2 (ModeloUnirsePartida sin jugador previo de CU 1) sobre ReceptorDelegado
        ModeloUnirsePartida unirseInvitado = new ModeloUnirsePartida(
                dispatcher, serializadora, HOST, puertoServidor,
                clienteInvitado.getIpLocalCliente(), puertoInvitado);
        ControlUnirsePartida ctrlUnirse = new ControlUnirsePartida(unirseInvitado);
        clienteInvitado.getEnrutador().cambiarDestino(unirseInvitado);

        CompletableFuture<JugadorDTO> futSolicitud = new CompletableFuture<>();
        CompletableFuture<Integer> futSalaHostConDos = new CompletableFuture<>();
        salaHost.suscribir(m -> {
            if (m.getSolicitudPendiente() != null) {
                futSolicitud.complete(m.getSolicitudPendiente());
            }
            if (m.getJugadoresEnSala().size() == 2) {
                futSalaHostConDos.complete(m.getJugadoresEnSala().size());
            }
        });

        CompletableFuture<JugadorDTO> futInvitadoAprobado = new CompletableFuture<>();
        unirseInvitado.suscribir(m -> {
            if (m.isSolicitudAprobada() && m.getJugadorLocal() != null) {
                futInvitadoAprobado.complete(m.getJugadorLocal());
            }
        });

        ctrlUnirse.solicitarUnirse("Sofia", "avatar_dama");
        JugadorDTO pendiente = futSolicitud.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertNotNull(pendiente.getId());
        assertEquals("Sofia", pendiente.getNombre());

        ctrlSalaHost.aprobarSolicitud(pendiente.getId());
        JugadorDTO sofiaAprobada = futInvitadoAprobado.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertEquals(2, futSalaHostConDos.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertEquals(pendiente.getId(), sofiaAprobada.getId());
        assertEquals("Sofia", sofiaAprobada.getNombre());
        assertEquals("avatar_dama", sofiaAprobada.getImagen());

        // 5. Invitado continúa a SalaEspera -> CU 3 (ModeloInicio) -> CU 4 (ModeloTablero)
        ModeloSalaEspera salaSofia = new ModeloSalaEspera(
                dispatcher, serializadora, HOST, puertoServidor,
                sofiaAprobada.getId(), unirseInvitado.getJugadoresEnSala());
        salaSofia.setDireccionLocal(clienteInvitado.getIpLocalCliente(), puertoInvitado);
        clienteInvitado.getEnrutador().cambiarDestino(salaSofia);

        CompletableFuture<Boolean> futSofiaDespertada = new CompletableFuture<>();
        salaSofia.suscribir(m -> {
            if (m.isPartidaIniciada()) {
                futSofiaDespertada.complete(true);
            }
        });

        ctrlSalaHost.iniciarPartida();
        assertTrue(futSofiaDespertada.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        assertEquals(EstadoPartida.SELECCIONANDO_CARTAS, servidor.getDominio().obtenerEstadoActual().getEstado());

        ModeloInicio inicioHost = new ModeloInicio(serializadora, dispatcher);
        inicioHost.setDestino(HOST, puertoServidor);
        inicioHost.setDireccionLocal(HOST, recHost.getPuertoLocal());
        delegadoHost.cambiarDestino(inicioHost);

        ModeloInicio inicioSofia = new ModeloInicio(serializadora, dispatcher);
        inicioSofia.setDestino(HOST, puertoServidor);
        inicioSofia.setDireccionLocal(clienteInvitado.getIpLocalCliente(), puertoInvitado);
        clienteInvitado.getEnrutador().cambiarDestino(inicioSofia);

        CompletableFuture<List<CartaDTO>> futCatHost = new CompletableFuture<>();
        CompletableFuture<List<CartaDTO>> futCatSofia = new CompletableFuture<>();
        CompletableFuture<PartidaDTO> futArranqueSofia = new CompletableFuture<>();
        inicioHost.suscribir(m -> {
            if (!m.getCatalogoCartas().isEmpty()) {
                futCatHost.complete(m.getCatalogoCartas());
            }
        });
        inicioSofia.suscribir(m -> {
            if (!m.getCatalogoCartas().isEmpty()) {
                futCatSofia.complete(m.getCatalogoCartas());
            }
            if (m.getPartida() != null) {
                futArranqueSofia.complete(m.getPartida());
            }
        });

        inicioHost.mostrarVista(hostDto);
        inicioSofia.mostrarVista(sofiaAprobada);

        List<CartaDTO> catHost = futCatHost.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        List<CartaDTO> catSofia = futCatSofia.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        inicioHost.seleccionarCarta(catHost.get(0).getId());
        inicioSofia.seleccionarCarta(catSofia.get(1).getId());

        PartidaDTO partidaFinalSofia = futArranqueSofia.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertEquals(EstadoPartida.EN_CURSO, servidor.getDominio().obtenerEstadoActual().getEstado());
        assertEquals(2, partidaFinalSofia.getJugadores().size());

        ModeloTablero tableroSofia = new ModeloTablero("Sofia", inicioSofia.getJugador(), partidaFinalSofia);
        tableroSofia.setDestino(HOST, puertoServidor);
        tableroSofia.setDireccionLocal(clienteInvitado.getIpLocalCliente(), puertoInvitado);
        tableroSofia.setDispatcher(dispatcher);
        tableroSofia.setSerializadora(serializadora);
        clienteInvitado.getEnrutador().cambiarDestino(tableroSofia);

        assertEquals("Sofia", tableroSofia.getNombreJugadorLocal());
        assertEquals(puertoInvitado, tableroSofia.getPuertoLocal());
        assertNotNull(tableroSofia.getCartaJugador());
    }
}
