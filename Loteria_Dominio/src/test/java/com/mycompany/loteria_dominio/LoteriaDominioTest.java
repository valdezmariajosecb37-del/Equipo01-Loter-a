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
import java.util.List;
import java.util.Map;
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
}
