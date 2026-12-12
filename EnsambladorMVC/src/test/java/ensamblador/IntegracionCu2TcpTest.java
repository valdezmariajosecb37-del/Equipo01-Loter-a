package ensamblador;

import dtos.JugadorDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integración End-to-End del Caso de Uso 2 sobre sockets TCP reales en 127.0.0.1.
 */
class IntegracionCu2TcpTest {

    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_SEGUNDOS = 5L;

    private final List<Runnable> recursosPorCerrar = new ArrayList<>();

    @AfterEach
    void cerrarRecursos() {
        for (int i = recursosPorCerrar.size() - 1; i >= 0; i--) {
            try {
                recursosPorCerrar.get(i).run();
            } catch (RuntimeException ignored) {
            }
        }
        recursosPorCerrar.clear();
    }

    private EnsambladorAnfitrionCU2 iniciarAnfitrion(
            int puertoServidor,
            JugadorDTO anfitrionDto) throws Exception {
        EnsambladorAnfitrionCU2 anfitrion = EnsambladorAnfitrionCU2.ensamblarSinVista(
                HOST, puertoServidor, 0, anfitrionDto);
        anfitrion.iniciarRed();
        recursosPorCerrar.add(anfitrion::detener);
        return anfitrion;
    }

    private EnsambladorServidorCU2 iniciarServidor(
            int puertoAnfitrion,
            JugadorDTO anfitrionDto,
            int maxJugadores) throws Exception {
        EnsambladorServidorCU2 servidor = EnsambladorServidorCU2.ensamblar(
                0, HOST, puertoAnfitrion, anfitrionDto, maxJugadores);
        servidor.iniciar();
        recursosPorCerrar.add(servidor::detener);
        return servidor;
    }

    private EnsambladorSolicitanteCU2 iniciarSolicitante(int puertoServidor) throws Exception {
        EnsambladorSolicitanteCU2 solicitante = EnsambladorSolicitanteCU2.ensamblarSinVista(
                HOST, puertoServidor, HOST, 0);
        solicitante.iniciarRed();
        recursosPorCerrar.add(solicitante::detener);
        return solicitante;
    }

    @Test
    void flujoAprobacion52PasosYTransicionReceptorDelegadoConSegundoSolicitante() throws Exception {
        JugadorDTO anfitrionDto = new JugadorDTO(1L, "Ash Lynx", "avatar_gallo", true);

        // El servidor abre puerto efímero primero y luego vincula el puerto real del anfitrión.
        EnsambladorServidorCU2 servidor = iniciarServidor(1, anfitrionDto, 4);
        EnsambladorAnfitrionCU2 anfitrion = iniciarAnfitrion(servidor.getPuertoLocal(), anfitrionDto);
        servidor.getClienteAnfitrion().setDestinoRed(HOST, anfitrion.getPuertoLocal());

        EnsambladorSolicitanteCU2 solicitante1 = iniciarSolicitante(servidor.getPuertoLocal());

        CompletableFuture<JugadorDTO> futSolicitud1 = new CompletableFuture<>();
        CompletableFuture<List<JugadorDTO>> futSalaEnAnfitrion1 = new CompletableFuture<>();
        CompletableFuture<List<JugadorDTO>> futSalaEnSolicitante1 = new CompletableFuture<>();

        CompletableFuture<JugadorDTO> futSolicitud2 = new CompletableFuture<>();
        CompletableFuture<List<JugadorDTO>> futSalaEnAnfitrion2 = new CompletableFuture<>();

        anfitrion.getModelo().suscribir(m -> {
            JugadorDTO pendiente = m.getSolicitudPendiente();
            if (pendiente != null && "Eji".equals(pendiente.getNombre())) {
                futSolicitud1.complete(pendiente);
            }
            if (pendiente != null && "Shorter".equals(pendiente.getNombre())) {
                futSolicitud2.complete(pendiente);
            }
            if (m.getJugadoresEnSala().size() == 2) {
                futSalaEnAnfitrion1.complete(m.getJugadoresEnSala());
            }
            if (m.getJugadoresEnSala().size() == 3) {
                futSalaEnAnfitrion2.complete(m.getJugadoresEnSala());
            }
        });

        solicitante1.getModeloUnirse().suscribir(m -> {
            if (m.isSolicitudAprobada() && m.getJugadoresEnSala().size() == 2) {
                futSalaEnSolicitante1.complete(m.getJugadoresEnSala());
            }
        });

        solicitante1.getControlUnirse().solicitarUnirse("Eji", "avatar_luna");

        JugadorDTO pendienteEji = futSolicitud1.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertNotNull(pendienteEji);
        assertNotNull(pendienteEji.getId());
        assertEquals("Eji", pendienteEji.getNombre());

        anfitrion.getControl().aprobarSolicitud(pendienteEji.getId());

        List<JugadorDTO> salaS1 = futSalaEnSolicitante1.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        List<JugadorDTO> salaAnf1 = futSalaEnAnfitrion1.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

        assertTrue(solicitante1.getModeloUnirse().isSolicitudAprobada());
        assertNotNull(solicitante1.getModeloUnirse().getJugadorLocal());
        assertEquals(pendienteEji.getId(), solicitante1.getModeloUnirse().getJugadorLocal().getId());
        assertEquals(2, salaS1.size());
        assertEquals(2, salaAnf1.size());
        assertTrue(salaS1.stream().anyMatch(j -> "Eji".equals(j.getNombre()) && j.isActivo()));
        assertNotNull(solicitante1.getModeloSala());
        assertSame(solicitante1.getModeloSala(), solicitante1.getReceptorDelegado().getDestinoActual());

        // Tras conmutar ReceptorDelegado hacia ModeloSalaEspera en el mismo puerto TCP,
        // aprobamos un segundo solicitante y verificamos que los 3 reciben SALA_ACTUALIZADA.
        CompletableFuture<List<JugadorDTO>> futSala3EnSolicitante1 = new CompletableFuture<>();
        CompletableFuture<List<JugadorDTO>> futSala3EnSolicitante2 = new CompletableFuture<>();
        solicitante1.getModeloSala().suscribir(m -> {
            if (m.getJugadoresEnSala().size() == 3) {
                futSala3EnSolicitante1.complete(m.getJugadoresEnSala());
            }
        });

        EnsambladorSolicitanteCU2 solicitante2 = iniciarSolicitante(servidor.getPuertoLocal());
        solicitante2.getModeloUnirse().suscribir(m -> {
            if (m.isSolicitudAprobada() && m.getJugadoresEnSala().size() == 3) {
                futSala3EnSolicitante2.complete(m.getJugadoresEnSala());
            }
        });

        solicitante2.getControlUnirse().solicitarUnirse("Shorter", "avatar_catrin");

        JugadorDTO pendienteShorter = futSolicitud2.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertNotNull(pendienteShorter);
        anfitrion.getControl().aprobarSolicitud(pendienteShorter.getId());

        List<JugadorDTO> sala3Anf = futSalaEnAnfitrion2.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        List<JugadorDTO> sala3S1 = futSala3EnSolicitante1.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        List<JugadorDTO> sala3S2 = futSala3EnSolicitante2.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

        assertEquals(3, sala3Anf.size());
        assertEquals(3, sala3S1.size());
        assertEquals(3, sala3S2.size());
        assertTrue(sala3S1.stream().anyMatch(j -> "Shorter".equals(j.getNombre()) && j.isActivo()));
    }

    @Test
    void flujoRechazoNotificaSolicitudRechazadaAlSolicitante() throws Exception {
        JugadorDTO anfitrionDto = new JugadorDTO(1L, "Ash Lynx", "avatar_gallo", true);
        EnsambladorServidorCU2 servidor = iniciarServidor(1, anfitrionDto, 4);
        EnsambladorAnfitrionCU2 anfitrion = iniciarAnfitrion(servidor.getPuertoLocal(), anfitrionDto);
        servidor.getClienteAnfitrion().setDestinoRed(HOST, anfitrion.getPuertoLocal());

        EnsambladorSolicitanteCU2 solicitante = iniciarSolicitante(servidor.getPuertoLocal());

        CompletableFuture<JugadorDTO> futSolicitud = new CompletableFuture<>();
        CompletableFuture<String> futRechazo = new CompletableFuture<>();

        anfitrion.getModelo().suscribir(m -> {
            if (m.getSolicitudPendiente() != null) {
                futSolicitud.complete(m.getSolicitudPendiente());
            }
        });
        solicitante.getModeloUnirse().suscribir(m -> {
            if (!m.isSolicitudAprobada()
                    && m.isPartidaDisponible()
                    && m.getMensajeError() != null
                    && !m.getMensajeError().isBlank()) {
                futRechazo.complete(m.getMensajeError());
            }
        });

        solicitante.getControlUnirse().solicitarUnirse("Yut-Lung", "avatar_dama");

        JugadorDTO pendiente = futSolicitud.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertEquals("Yut-Lung", pendiente.getNombre());

        anfitrion.getControl().rechazarSolicitud(pendiente.getId());

        String motivoRechazo = futRechazo.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertFalse(motivoRechazo.isBlank());
        assertFalse(solicitante.getModeloUnirse().isSolicitudAprobada());
        assertTrue(solicitante.getModeloUnirse().isPartidaDisponible());
        assertNull(solicitante.getModeloSala());
        assertEquals(1, anfitrion.getModelo().getJugadoresEnSala().size());
    }

    @Test
    void flujoPartidaNoDisponiblePorCupoLlenoOPartidaIniciada() throws Exception {
        // Caso 1: Cupo lleno (maxJugadores = 1 con el anfitrión ya en sala)
        JugadorDTO anfitrionDto = new JugadorDTO(1L, "Ash Lynx", "avatar_gallo", true);
        EnsambladorServidorCU2 servidorLleno = iniciarServidor(1, anfitrionDto, 1);
        EnsambladorAnfitrionCU2 anfitrionLleno = iniciarAnfitrion(servidorLleno.getPuertoLocal(), anfitrionDto);
        servidorLleno.getClienteAnfitrion().setDestinoRed(HOST, anfitrionLleno.getPuertoLocal());

        AtomicInteger solicitudesRecibidasLleno = new AtomicInteger(0);
        anfitrionLleno.getModelo().suscribir(m -> {
            if (m.getSolicitudPendiente() != null) {
                solicitudesRecibidasLleno.incrementAndGet();
            }
        });

        EnsambladorSolicitanteCU2 solicitanteLleno = iniciarSolicitante(servidorLleno.getPuertoLocal());
        CompletableFuture<String> futNoDisponibleLleno = new CompletableFuture<>();
        solicitanteLleno.getModeloUnirse().suscribir(m -> {
            if (!m.isPartidaDisponible() && m.getMensajeError() != null && !m.getMensajeError().isBlank()) {
                futNoDisponibleLleno.complete(m.getMensajeError());
            }
        });

        solicitanteLleno.getControlUnirse().solicitarUnirse("Max", "avatar_gallo");

        String errorLleno = futNoDisponibleLleno.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertFalse(errorLleno.isBlank());
        assertFalse(solicitanteLleno.getModeloUnirse().isPartidaDisponible());
        assertFalse(solicitanteLleno.getModeloUnirse().isSolicitudAprobada());
        assertEquals(0, solicitudesRecibidasLleno.get());
        assertNull(anfitrionLleno.getModelo().getSolicitudPendiente());

        // Caso 2: Partida iniciada aunque haya cupo (maxJugadores = 4)
        EnsambladorServidorCU2 servidorIniciado = iniciarServidor(1, anfitrionDto, 4);
        EnsambladorAnfitrionCU2 anfitrionIniciado = iniciarAnfitrion(servidorIniciado.getPuertoLocal(), anfitrionDto);
        servidorIniciado.getClienteAnfitrion().setDestinoRed(HOST, anfitrionIniciado.getPuertoLocal());
        servidorIniciado.getDominio().registrarJugador(new JugadorDTO(2L, "Eji", "avatar_dama", true));
        servidorIniciado.getDominio().iniciarPartida();

        AtomicInteger solicitudesRecibidasIniciado = new AtomicInteger(0);
        anfitrionIniciado.getModelo().suscribir(m -> {
            if (m.getSolicitudPendiente() != null) {
                solicitudesRecibidasIniciado.incrementAndGet();
            }
        });

        EnsambladorSolicitanteCU2 solicitanteIniciado = iniciarSolicitante(servidorIniciado.getPuertoLocal());
        CompletableFuture<String> futNoDisponibleIniciado = new CompletableFuture<>();
        solicitanteIniciado.getModeloUnirse().suscribir(m -> {
            if (!m.isPartidaDisponible() && m.getMensajeError() != null && !m.getMensajeError().isBlank()) {
                futNoDisponibleIniciado.complete(m.getMensajeError());
            }
        });

        solicitanteIniciado.getControlUnirse().solicitarUnirse("Skip", "avatar_catrin");

        String errorIniciado = futNoDisponibleIniciado.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        assertFalse(errorIniciado.isBlank());
        assertFalse(solicitanteIniciado.getModeloUnirse().isPartidaDisponible());
        assertFalse(solicitanteIniciado.getModeloUnirse().isSolicitudAprobada());
        assertEquals(0, solicitudesRecibidasIniciado.get());
        assertNull(anfitrionIniciado.getModelo().getSolicitudPendiente());
    }
}
