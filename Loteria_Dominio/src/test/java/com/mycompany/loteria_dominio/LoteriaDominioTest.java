package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.NombreTarjeta;
import dtos.CartaDTO;
import dtos.DominioDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.PartidaDisponibleDTO;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
        dominio.suscribir(e -> notificaciones.incrementAndGet());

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
        AtomicReference<IMensajeRed> ultimoEvento = new AtomicReference<>();
        dominio.suscribir(ultimoEvento::set);

        JugadorRegistradoDTO anfitrion = dominio.registrarJugador("Anfitrión", "https://ejemplo/a.png");
        JugadorRegistradoDTO invitado = dominio.registrarJugador("Invitado", "https://ejemplo/b.png");

        Map<NombreAccion, Integer> acciones = Map.of(
                NombreAccion.LLENA, 1000,
                NombreAccion.LINEA, 500,
                NombreAccion.CRUZ, 500,
                NombreAccion.CUATRO_ESQUINAS, 500,
                NombreAccion.CENTRO, 250
        );

        // Un jugador distinto al anfitrión recibe ErrorJugadorDTO
        dominio.configurarPartida(invitado.getIdJugador(), NombreDificultad.AVANZADO, 3, acciones);
        ErrorJugadorDTO error = assertInstanceOf(ErrorJugadorDTO.class, ultimoEvento.get());
        assertEquals(invitado.getIdJugador(), error.getIdJugador());
        assertEquals("NO_ES_ANFITRION", error.getCodigo());

        // Configuración válida por el anfitrión emite PartidaDisponibleDTO
        dominio.configurarPartida(anfitrion.getIdJugador(), NombreDificultad.AVANZADO, 3, acciones);
        PartidaDisponibleDTO disponible = assertInstanceOf(PartidaDisponibleDTO.class, ultimoEvento.get());
        assertTrue(disponible.isDisponible());
        assertEquals(NombreDificultad.AVANZADO, disponible.getDificultad());
        assertEquals(3, disponible.getMaxJugadores());
        assertEquals("Anfitrión", disponible.getAnfitrion());

        JugadorRegistradoDTO tercero = dominio.registrarJugador("Sofía", "https://ejemplo/c.png");
        assertTrue(tercero.isPartidaDisponible());
        assertFalse(tercero.isEsAnfitrion());
    }

    @Test
    void partidaSacarTarjetaSoloActuaEnCursoYPopulaEstadoYIdCarta() {
        Partida sinIniciar = new Partida();
        assertNull(sinIniciar.sacarTarjeta(), "No debe sacar tarjetas mientras no esté EN_CURSO");

        Partida partida = new Partida();
        AtomicReference<IMensajeRed> ultimoEvento = new AtomicReference<>();
        partida.suscribir(ultimoEvento::set);

        partida.agregarJugadorEnCursoParaPruebas(new JugadorDTO(10L, "Ana", "avatar_gallo"));
        EstadoActualizadoDTO estadoInicial = assertInstanceOf(EstadoActualizadoDTO.class, ultimoEvento.get());
        assertEquals(EstadoPartida.EN_CURSO, estadoInicial.getDominio().getEstado());
        CartaDTO carta = estadoInicial.getDominio().getPartida().getJugadores().get(0).getDetalle().getCarta();
        assertNotNull(carta.getId());

        Tarjeta sacada = partida.sacarTarjeta();
        assertNotNull(sacada);
        EstadoActualizadoDTO conTarjeta = assertInstanceOf(EstadoActualizadoDTO.class, ultimoEvento.get());
        assertEquals(sacada.getNumero(), conTarjeta.getDominio().getTarjetaActual().getNumero());

        for (int i = 0; i < 53; i++) {
            assertNotNull(partida.sacarTarjeta());
        }
        assertNull(partida.sacarTarjeta());
        EstadoActualizadoDTO fin = assertInstanceOf(EstadoActualizadoDTO.class, ultimoEvento.get());
        assertTrue(fin.getDominio().isPartidaTerminada());
        assertEquals(EstadoPartida.FINALIZADA, fin.getDominio().getEstado());
    }
}
