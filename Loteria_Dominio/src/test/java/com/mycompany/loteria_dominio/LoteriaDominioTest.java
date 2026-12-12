package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.NombreTarjeta;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.CartaDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoteriaDominioTest {

    @Test
    void casillaMarcarValidaTarjetaYEvitaDobleMarcado() {
        Tarjeta gallo = new Tarjeta(NombreTarjeta.EL_GALLO);
        Tarjeta dama = new Tarjeta(NombreTarjeta.LA_DAMA);
        Casilla casilla = new Casilla(gallo, 0, 0);

        assertFalse(casilla.marcar(dama));
        assertFalse(casilla.isMarcada());

        assertTrue(casilla.marcar(gallo));
        assertTrue(casilla.isMarcada());

        assertFalse(casilla.marcar(gallo));
    }

    @Test
    void galeriaEntregaEnlacesWebYRegistroDeJugadorNoNotificaGlobalmente() {
        IDominio dominio = DominioFactory.crear();
        AtomicInteger notificaciones = new AtomicInteger();
        dominio.suscribir(d -> notificaciones.incrementAndGet());

        List<String> avatares = dominio.obtenerAvatares();
        assertFalse(avatares.isEmpty());
        assertTrue(avatares.stream().allMatch(url -> url.startsWith("https://")));
        assertEquals(EstadoPartida.SIN_CONFIGURAR, dominio.obtenerEstadoActual().getEstado());

        JugadorRegistradoDTO anfitrion = dominio.registrarJugador("Nahomi", avatares.get(1));
        assertNotNull(anfitrion.getIdJugador());
        assertFalse(anfitrion.isPartidaDisponible());
        assertTrue(anfitrion.isEsAnfitrion());
        assertEquals(0, notificaciones.get(), "Registrar un perfil no debe notificar globalmente.");

        JugadorRegistradoDTO segundo = dominio.registrarJugador("Carlos", avatares.get(2));
        assertNotNull(segundo.getIdJugador());
        assertFalse(segundo.isEsAnfitrion());
        assertFalse(segundo.isPartidaDisponible());
        assertEquals(0, notificaciones.get());

        DominioDTO estado = dominio.obtenerEstadoActual();
        assertEquals(2, estado.getPartida().getJugadoresRegistrados().size());
        assertEquals(0, estado.getPartida().getJugadores().size());
        assertNull(estado.getPartida().getJugadoresRegistrados().get(0).getDetalle(),
                "En Registrar Jugador aún no se asigna carta.");
    }

    @Test
    void configurarPartidaUsaCatalogoDificultadesYNotificaPartidaDisponibleOError() {
        IDominio dominio = DominioFactory.crear();
        AtomicReference<DominioDTO> ultimoEstado = new AtomicReference<>();
        dominio.suscribir(ultimoEstado::set);

        JugadorRegistradoDTO anfitrion = dominio.registrarJugador("Anfitrión", "https://ejemplo/a.png");
        JugadorRegistradoDTO invitado = dominio.registrarJugador("Invitado", "https://ejemplo/b.png");

        Map<NombreAccion, Integer> acciones = Map.of(
                NombreAccion.LLENA, 1000,
                NombreAccion.LINEA, 500,
                NombreAccion.CRUZ, 500,
                NombreAccion.CUATRO_ESQUINAS, 500,
                NombreAccion.CENTRO, 250
        );

        dominio.configurarPartida(invitado.getIdJugador(), NombreDificultad.AVANZADO, 3, acciones);
        assertEquals(TipoMensaje.ERROR_JUGADOR, ultimoEstado.get().getTipoEvento());
        assertEquals(invitado.getIdJugador(), ultimoEstado.get().getIdJugadorError());
        assertEquals("NO_ES_ANFITRION", ultimoEstado.get().getCodigoError());

        dominio.configurarPartida(anfitrion.getIdJugador(), NombreDificultad.AVANZADO, 3, acciones);
        assertEquals(TipoMensaje.PARTIDA_DISPONIBLE, ultimoEstado.get().getTipoEvento());
        assertEquals(EstadoPartida.DISPONIBLE, ultimoEstado.get().getEstado());
        assertEquals(NombreDificultad.AVANZADO, ultimoEstado.get().getPartida().getDificultad().getNombre());
        assertEquals(3, ultimoEstado.get().getPartida().getMaxJugadores());
        assertEquals("Anfitrión", ultimoEstado.get().getPartida().getAnfitrion().getNombre());

        JugadorRegistradoDTO tercero = dominio.registrarJugador("Sofía", "https://ejemplo/c.png");
        assertTrue(tercero.isPartidaDisponible());
        assertFalse(tercero.isEsAnfitrion());
    }

    @Test
    void partidaSeleccionarCartaYSacarTarjetaCompatiblesConIntegracion() {
        Partida sinIniciar = new Partida();
        assertNull(sinIniciar.sacarTarjeta(), "No debe sacar tarjetas mientras esté SIN_CONFIGURAR");

        Partida partida = new Partida();
        AtomicReference<DominioDTO> ultimoEstado = new AtomicReference<>();
        partida.suscribir(ultimoEstado::set);

        JugadorDTO maria = new JugadorDTO(10L, "Maria", "avatar_1");
        partida.registrarJugador(maria);
        assertEquals(EstadoPartida.SELECCIONANDO_CARTAS, ultimoEstado.get().getEstado());

        partida.getCatalogo(10L);
        assertEquals(TipoMensaje.CATALOGO_DEVUELTO, ultimoEstado.get().getTipoEvento());
        assertFalse(ultimoEstado.get().getCatalogoCartas().getCartas().isEmpty());

        CartaDTO cartaElegida = ultimoEstado.get().getCatalogoCartas().getCartas().get(0);
        partida.seleccionarCarta(cartaElegida.getId(), 10L);
        assertEquals(EstadoPartida.EN_CURSO, ultimoEstado.get().getEstado());
        assertEquals(TipoMensaje.PARTIDA_ARRANCADA, ultimoEstado.get().getTipoEvento());

        Tarjeta sacada = partida.sacarTarjeta();
        assertNotNull(sacada);
        assertEquals(sacada.getNumero(), ultimoEstado.get().getTarjetaActual().getNumero());

        for (int i = 0; i < 53; i++) {
            assertNotNull(partida.sacarTarjeta());
        }
        assertNull(partida.sacarTarjeta());
        assertTrue(ultimoEstado.get().isPartidaTerminada());
        assertEquals(EstadoPartida.TERMINADA, ultimoEstado.get().getEstado());
    }

    @Test
    void flujoSolicitarUnirseYAprobarIngresoMueveJugadorASalaConUnaNotificacion() {
        IDominio partida = DominioFactory.crear(new JugadorDTO(1L, "Ash", "avatar_1"), 4);
        AtomicInteger notificaciones = new AtomicInteger(0);
        AtomicReference<DominioDTO> ultimoEstado = new AtomicReference<>();
        partida.suscribir(dom -> {
            notificaciones.incrementAndGet();
            ultimoEstado.set(dom);
        });

        partida.registrarJugador(new JugadorDTO(1L, "Ash", "avatar_1"));
        assertEquals(1, notificaciones.get());
        assertEquals(1, ultimoEstado.get().getPartida().getAnfitrion().getId());

        JugadorDTO candidato = new JugadorDTO(2L, "Eji", "avatar_2");
        partida.solicitarUnirse(candidato);
        assertEquals(2, notificaciones.get());
        var dtoPendiente = ultimoEstado.get().getPartida();
        assertEquals(1, dtoPendiente.getJugadores().size());
        assertEquals(1, dtoPendiente.getSolicitudesPendientes().size());
        assertFalse(dtoPendiente.getSolicitudesPendientes().get(0).isActivo());

        notificaciones.set(0);
        partida.aprobarIngreso(2L);
        assertEquals(1, notificaciones.get(), "Aprobar ingreso debe emitir exactamente una notificación");
        var dtoAprobado = ultimoEstado.get().getPartida();
        assertEquals(0, dtoAprobado.getSolicitudesPendientes().size());
        assertEquals(2, dtoAprobado.getJugadores().size());
        JugadorDTO jugadorAprobado = dtoAprobado.getJugadores().get(1);
        assertEquals(2L, jugadorAprobado.getId());
        assertTrue(jugadorAprobado.isActivo());
    }

    @Test
    void rechazarIngresoEliminaSolicitudPendienteSinAgregarASala() {
        IDominio dominio = DominioFactory.crear(new JugadorDTO(1L, "Ash", "avatar_1"), 4);
        AtomicInteger notificaciones = new AtomicInteger(0);
        AtomicReference<DominioDTO> ultimoEstado = new AtomicReference<>();
        dominio.suscribir(dom -> {
            notificaciones.incrementAndGet();
            ultimoEstado.set(dom);
        });

        dominio.solicitarUnirse(new JugadorDTO(2L, "Eji", "avatar_2"));
        assertEquals(1, ultimoEstado.get().getPartida().getSolicitudesPendientes().size());

        dominio.rechazarIngreso(2L);
        assertEquals(2, notificaciones.get());
        assertEquals(0, ultimoEstado.get().getPartida().getSolicitudesPendientes().size());
        assertEquals(1, ultimoEstado.get().getPartida().getJugadores().size());
    }

    @Test
    void partidaNoDisponiblePorCupoOIniciadaNoRegistraPeroNotifica() {
        Partida partidaLlena = new Partida(1);
        AtomicInteger notificaciones = new AtomicInteger(0);
        AtomicReference<DominioDTO> ultimoEstado = new AtomicReference<>();
        partidaLlena.suscribir(dom -> {
            notificaciones.incrementAndGet();
            ultimoEstado.set(dom);
        });

        partidaLlena.registrarJugador(new JugadorDTO(1L, "Ash", "avatar_1"));
        assertFalse(partidaLlena.validarPartidaDisponible());

        notificaciones.set(0);
        partidaLlena.solicitarUnirse(new JugadorDTO(2L, "Eji", "avatar_2"));
        assertEquals(1, notificaciones.get());
        assertEquals(0, ultimoEstado.get().getPartida().getSolicitudesPendientes().size());
        assertEquals(1, ultimoEstado.get().getPartida().getJugadores().size());

        IDominio dominioIniciado = DominioFactory.crear(new JugadorDTO(1L, "Ash", "avatar_1"), 4);
        dominioIniciado.iniciarPartida();
        assertEquals(EstadoPartida.DISPONIBLE, dominioIniciado.obtenerEstadoActual().getEstado(),
                "No debe iniciar la partida con menos de 2 jugadores");

        dominioIniciado.registrarJugador(new JugadorDTO(2L, "Eji", "avatar_2"));
        AtomicInteger notifsIniciado = new AtomicInteger(0);
        AtomicReference<DominioDTO> estadoIniciado = new AtomicReference<>();
        dominioIniciado.suscribir(dom -> {
            notifsIniciado.incrementAndGet();
            estadoIniciado.set(dom);
        });
        dominioIniciado.iniciarPartida();
        dominioIniciado.solicitarUnirse(new JugadorDTO(3L, "Shorter", "avatar_3"));

        assertEquals(1, notifsIniciado.get());
        assertEquals(0, estadoIniciado.get().getPartida().getSolicitudesPendientes().size());
        assertEquals(2, estadoIniciado.get().getPartida().getJugadores().size());
    }

    @Test
    void concurrenciaMultiHiloEnFachadaPartidaRespetaMaxJugadores() throws Exception {
        IDominio dominio = DominioFactory.crear(new JugadorDTO(1L, "Anfitrion", "avatar_1"), 3);
        AtomicReference<DominioDTO> ultimo = new AtomicReference<>();
        dominio.suscribir(ultimo::set);

        int totalHilos = 8;
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(totalHilos);
        List<Future<?>> tareas = new ArrayList<>();
        try {
            for (int i = 0; i < totalHilos; i++) {
                final long id = 10L + i;
                tareas.add(pool.submit(() -> {
                    inicio.await();
                    dominio.solicitarUnirse(new JugadorDTO(id, "J-" + id, "av"));
                    dominio.aprobarIngreso(id);
                    return null;
                }));
            }
            inicio.countDown();
            for (Future<?> f : tareas) {
                f.get(5, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertNotNull(ultimo.get());
        assertTrue(ultimo.get().getPartida().getJugadores().size() <= 3,
                "Nunca debe exceder maxJugadores");
        assertEquals(3, ultimo.get().getPartida().getJugadores().size());
    }
}
