package com.loteria.mvc_registrar;

import com.loteria.mvc_registrar.adaptador.AdaptadorRed;
import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import com.loteria.mvc_registrar.modelo.ModeloRegistrarJugador;
import com.loteria.mvc_registrar.vista.PantallaConfigurarJugador;
import com.loteria.mvc_registrar.vista.PantallaConfigurarPartida;
import com.loteria.mvc_registrar.vista.PantallaInicio;
import com.loteria.mvc_registrar.vista.PantallaListaEspera;
import com.loteria.mvc_registrar.vista.SelectorImagen;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dispatcher.IDispatcher;
import dtos.AvataresDisponiblesDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.ErrorJugadorDTO;
import dtos.IMensajeRed;
import dtos.JugadorRegistradoDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaDisponibleDTO;
import dtos.RegistrarJugadorDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrarJugadorMVCTest {

    private static final String URL_AVATAR_1 = "https://api.dicebear.com/9.x/adventurer/png?seed=ElGallo&size=128";
    private static final String URL_AVATAR_2 = "https://api.dicebear.com/9.x/adventurer/png?seed=LaSirena&size=128";

    @Test
    void flujoCompletoAnfitrionDesdeInicioHastaListoParaUnirse() {
        ISerializadora serializador = SerializadoraFactory.crear();
        List<IMensajeRed> enviados = new ArrayList<>();
        IDispatcher dispatcherFalso = bytes -> enviados.add(serializador.deserializar(bytes));

        ModeloRegistrarJugador modelo = new ModeloRegistrarJugador();
        AdaptadorRed adaptador = new AdaptadorRed(
                "cli-1", "127.0.0.1", 7001, dispatcherFalso, serializador, modelo, Runnable::run);
        modelo.setAdaptadorRed(adaptador);

        AtomicInteger notificaciones = new AtomicInteger();
        AtomicBoolean callbackListoInvocado = new AtomicBoolean(false);
        modelo.suscribir(m -> notificaciones.incrementAndGet());
        modelo.setAlQuedarListo(m -> callbackListoInvocado.set(true));

        ControlRegistrarJugador control = new ControlRegistrarJugador(modelo);

        // 1. Iniciar juego solicita avatares de Galería en el Blackboard
        control.iniciarJuego();
        ObtenerAvataresDTO sol = assertInstanceOf(ObtenerAvataresDTO.class, enviados.get(0));
        assertEquals("cli-1", sol.getIdCliente());

        // 2. Servidor responde con enlaces de avatares en red
        adaptador.update(serializador.serializar(
                new AvataresDisponiblesDTO("cli-1", List.of(URL_AVATAR_1, URL_AVATAR_2))));
        assertEquals(List.of(URL_AVATAR_1, URL_AVATAR_2), modelo.getAvatares());

        // 3. Validación de nombre vacío antes de enviar por red
        control.guardarDatosJugador("   ", URL_AVATAR_1);
        assertFalse(modelo.getError().isBlank());
        assertEquals(1, enviados.size());

        // 4. Envía datos válidos de jugador
        control.guardarDatosJugador("Nahomi", URL_AVATAR_2);
        RegistrarJugadorDTO regEnviado = assertInstanceOf(RegistrarJugadorDTO.class, enviados.get(1));
        assertEquals("Nahomi", regEnviado.getNombre());
        assertEquals(URL_AVATAR_2, regEnviado.getImagen());

        // 5. Servidor responde indicando que es anfitrión y aún no existe partida
        adaptador.update(serializador.serializar(new JugadorRegistradoDTO(1L, false, true)));
        assertEquals(1L, modelo.getIdJugadorLocal());
        assertTrue(modelo.isEsAnfitrion());
        assertFalse(modelo.isPartidaDisponible());
        assertFalse(callbackListoInvocado.get());

        // 6. Anfitrión guarda configuración de partida
        Map<NombreAccion, Integer> acciones = Map.of(
                NombreAccion.LLENA, 1000,
                NombreAccion.LINEA, 500,
                NombreAccion.CRUZ, 500,
                NombreAccion.CUATRO_ESQUINAS, 500,
                NombreAccion.CENTRO, 250
        );
        control.guardarDatosPartida(NombreDificultad.AVANZADO, 4, acciones);
        ConfigurarPartidaDTO cfgEnviado = assertInstanceOf(ConfigurarPartidaDTO.class, enviados.get(2));
        assertEquals(4, cfgEnviado.getMaxJugadores());
        assertEquals(NombreDificultad.AVANZADO, cfgEnviado.getDificultad());
        assertEquals(500, cfgEnviado.getAcciones().get(NombreAccion.CRUZ));

        // 7. Servidor difunde PartidaDisponibleDTO y habilita transición al siguiente CU
        adaptador.update(serializador.serializar(
                new PartidaDisponibleDTO(true, NombreDificultad.AVANZADO, 4, "Nahomi")));
        assertTrue(modelo.isPartidaDisponible());
        assertTrue(modelo.isListoParaSolicitarUnirse());
        assertTrue(callbackListoInvocado.get());
        assertEquals(NombreDificultad.AVANZADO, modelo.getDificultadConfigurada());
        assertEquals(4, modelo.getMaxJugadoresConfigurado());
        assertTrue(notificaciones.get() >= 4);
    }

    @Test
    void jugadorSecundarioPasaDirectoAListoCuandoPartidaYaEstaDisponible() {
        ISerializadora serializador = SerializadoraFactory.crear();
        ModeloRegistrarJugador modelo = new ModeloRegistrarJugador();
        AdaptadorRed adaptador = new AdaptadorRed(
                "cli-2", "127.0.0.1", 7002, bytes -> {}, serializador, modelo, Runnable::run);
        modelo.setAdaptadorRed(adaptador);

        adaptador.update(serializador.serializar(
                new AvataresDisponiblesDTO("cli-2", List.of(URL_AVATAR_1))));
        adaptador.update(serializador.serializar(new JugadorRegistradoDTO(2L, true, false)));

        assertFalse(modelo.isEsAnfitrion());
        assertTrue(modelo.isPartidaDisponible());
        assertTrue(modelo.isListoParaSolicitarUnirse());
    }

    @Test
    void jugadorSecundarioEsperaSiAnfitrionAunNoConfiguraYRecibeError() {
        ISerializadora serializador = SerializadoraFactory.crear();
        ModeloRegistrarJugador modelo = new ModeloRegistrarJugador();
        AdaptadorRed adaptador = new AdaptadorRed(
                "cli-3", "127.0.0.1", 7003, bytes -> {}, serializador, modelo, Runnable::run);
        modelo.setAdaptadorRed(adaptador);

        adaptador.update(serializador.serializar(new JugadorRegistradoDTO(3L, false, false)));
        assertFalse(modelo.isListoParaSolicitarUnirse());

        adaptador.update(serializador.serializar(new ErrorJugadorDTO(3L, "TEST_ERR", "Error de prueba")));
        assertEquals("Error de prueba", modelo.getError());

        adaptador.update(serializador.serializar(
                new PartidaDisponibleDTO(true, NombreDificultad.INTERMEDIO, 3, "Anfitrión")));
        assertTrue(modelo.isListoParaSolicitarUnirse());
        assertEquals(NombreDificultad.INTERMEDIO, modelo.getDificultadConfigurada());
    }

    @Test
    void selectorImagenCargaYConservaSeleccionDeUrl() {
        SelectorImagen selector = new SelectorImagen(List.of(URL_AVATAR_1, URL_AVATAR_2));
        assertEquals(URL_AVATAR_1, selector.getImagenSeleccionada());

        selector.cargarAvatares(List.of(URL_AVATAR_1, URL_AVATAR_2));
        assertNotNull(selector.getImagenSeleccionada());
    }

    @Test
    void pantallasConfiguracionOperanContraControlYRestablecenValores() throws Exception {
        ISerializadora serializador = SerializadoraFactory.crear();
        List<IMensajeRed> enviados = new ArrayList<>();
        ModeloRegistrarJugador modelo = new ModeloRegistrarJugador();
        AdaptadorRed adaptador = new AdaptadorRed(
                "cli-4", "127.0.0.1", 7004,
                bytes -> enviados.add(serializador.deserializar(bytes)),
                serializador, modelo, Runnable::run);
        modelo.setAdaptadorRed(adaptador);
        ControlRegistrarJugador control = new ControlRegistrarJugador(modelo);

        javax.swing.SwingUtilities.invokeAndWait(() -> {
            PantallaInicio inicio = new PantallaInicio(control);
            PantallaConfigurarJugador perfil = new PantallaConfigurarJugador(modelo, control);
            PantallaConfigurarPartida partida = new PantallaConfigurarPartida(modelo, control);
            PantallaListaEspera espera = new PantallaListaEspera(modelo, control);
            control.setAccionAbrirConfigurarPartida(partida::mostrarPantallaConfigurarPartida);
            try {
                assertEquals(NombreDificultad.AVANZADO, partida.getDificultadSeleccionada());
                assertEquals(2, partida.getCantJugadoresSeleccionada());

                partida.getCmbDificultad().setSelectedItem(NombreDificultad.BASICO);
                partida.getSpnCantJugadores().setValue(4);
                assertEquals(NombreDificultad.BASICO, partida.getDificultadSeleccionada());
                assertEquals(4, partida.getCantJugadoresSeleccionada());

                partida.restablecerValoresPorDefecto();
                assertEquals(NombreDificultad.AVANZADO, partida.getDificultadSeleccionada());
                assertEquals(2, partida.getCantJugadoresSeleccionada());

                modelo.alRegistrarJugador(1L, false, true);
                partida.clickGuardarPartida();

                ConfigurarPartidaDTO cfg = assertInstanceOf(ConfigurarPartidaDTO.class, enviados.get(0));
                assertEquals(NombreDificultad.AVANZADO, cfg.getDificultad());
                assertEquals(2, cfg.getMaxJugadores());
                assertEquals(5, cfg.getAcciones().size());
            } finally {
                inicio.setVisible(false);
                inicio.dispose();
                perfil.setVisible(false);
                perfil.dispose();
                partida.setVisible(false);
                partida.dispose();
                espera.setVisible(false);
                espera.dispose();
            }
        });
    }
}
