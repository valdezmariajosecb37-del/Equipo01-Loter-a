package com.mycompany.mvc_unirsepartida;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.mvc_unirsepartida.interfaces.IModeloUnirsePartida;
import com.mycompany.mvc_unirsepartida.interfaces.IObserverUnirsePartida;
import com.mycompany.mvc_unirsepartida.modelo.ModeloUnirsePartida;
import dispatcher.IDispatcher;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.SolicitudIngresoDTO;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias headless de {@link ModeloUnirsePartida}.
 */
class ModeloUnirsePartidaTest {

    private static final class EnvioRegistrado {
        final byte[] datos;
        final String ip;
        final int puerto;

        EnvioRegistrado(byte[] datos, String ip, int puerto) {
            this.datos = datos;
            this.ip = ip;
            this.puerto = puerto;
        }
    }

    private static final class DispatcherEspia implements IDispatcher {
        final List<EnvioRegistrado> envios = new ArrayList<>();

        @Override
        public void enviar(byte[] info, String ip, int puerto) {
            envios.add(new EnvioRegistrado(info, ip, puerto));
        }

        @Override
        public void enviar(byte[] info) {
            envios.add(new EnvioRegistrado(info, null, -1));
        }
    }

    private static final class ObservadorEspia implements IObserverUnirsePartida {
        int notificaciones = 0;
        IModeloUnirsePartida ultimoModelo;

        @Override
        public void update(IModeloUnirsePartida modelo) {
            notificaciones++;
            ultimoModelo = modelo;
        }
    }

    private final ISerializadora serializadora = SerializadoraFactory.crearSerializadora();

    @Test
    void constructorPorDefectoConfiguraEndpointsYSoportes() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);

        assertEquals("127.0.0.1", modelo.getIpServidor());
        assertEquals(7000, modelo.getPuertoServidor());
        assertEquals("127.0.0.1", modelo.getIpLocal());
        assertEquals(0, modelo.getPuertoLocal());
        assertTrue(modelo.isPartidaDisponible());
        assertFalse(modelo.isSolicitudAprobada());
        assertTrue(modelo.getJugadoresEnSala().isEmpty());

        modelo.setPuertoLocal(9055);
        assertEquals(9055, modelo.getPuertoLocal());
    }

    @Test
    void solicitarUnirseEnviaSolicitudConIpPuertoLocalHaciaServidor() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(
                dispatcher, serializadora, "10.0.0.5", 7100, "10.0.0.22", 8201);

        modelo.solicitarUnirse("  Lucia  ", "avatar_luna");

        assertEquals(1, dispatcher.envios.size());
        EnvioRegistrado envio = dispatcher.envios.get(0);
        assertEquals("10.0.0.5", envio.ip);
        assertEquals(7100, envio.puerto);

        MensajeDTO deserializado = serializadora.deserializar(envio.datos);
        assertTrue(deserializado instanceof SolicitudIngresoDTO);
        SolicitudIngresoDTO dto = (SolicitudIngresoDTO) deserializado;
        assertEquals(TipoMensaje.SOLICITAR_UNIRSE, dto.getTipoMensaje());
        assertEquals("10.0.0.22", dto.getIp());
        assertEquals(8201, dto.getPuerto());
        assertNotNull(dto.getSolicitante());
        assertEquals("Lucia", dto.getSolicitante().getNombre());
        assertEquals("avatar_luna", dto.getSolicitante().getImagen());
        assertFalse(dto.getSolicitante().isActivo());

        assertNotNull(modelo.getJugadorLocal());
        assertEquals("Lucia", modelo.getJugadorLocal().getNombre());
        assertNotNull(modelo.getSolicitudPendiente());
        assertTrue(modelo.isPartidaDisponible());
        assertFalse(modelo.isSolicitudAprobada());
        assertNull(modelo.getMensajeError());
    }

    @Test
    void solicitarUnirseNormalizaNombreEImagenVacios() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);

        modelo.solicitarUnirse("   ", null);

        SolicitudIngresoDTO dto = (SolicitudIngresoDTO) serializadora.deserializar(dispatcher.envios.get(0).datos);
        assertEquals("Jugador", dto.getSolicitante().getNombre());
        assertEquals("avatar_gallo", dto.getSolicitante().getImagen());
    }

    @Test
    void updateNoDisponibleMarcaNoDisponibleYNotificaObservadores() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);
        ObservadorEspia observador = new ObservadorEspia();
        modelo.suscribir(observador);
        modelo.suscribir(observador);
        modelo.suscribir(null);

        modelo.solicitarUnirse("Carlos", "avatar_catrin");

        List<JugadorDTO> salaActual = List.of(
                new JugadorDTO(1L, "Anfitrion", "avatar_gallo", true),
                new JugadorDTO(2L, "Rival", "avatar_dama", true)
        );
        SolicitudIngresoDTO respuesta = new SolicitudIngresoDTO(
                TipoMensaje.NO_DISPONIBLE,
                "La mesa ya alcanzó su máximo de jugadores.",
                null,
                modelo.getSolicitudPendiente(),
                salaActual,
                "127.0.0.1",
                0
        );

        modelo.update(serializadora.serializar(respuesta));

        assertEquals(1, observador.notificaciones);
        assertFalse(modelo.isPartidaDisponible());
        assertFalse(modelo.isSolicitudAprobada());
        assertNull(modelo.getSolicitudPendiente());
        assertEquals("La mesa ya alcanzó su máximo de jugadores.", modelo.getMensajeError());
        assertEquals(2, modelo.getJugadoresEnSala().size());
    }

    @Test
    void updateSolicitudRechazadaMantieneDisponibleGuardaErrorYNotifica() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);
        ObservadorEspia observador = new ObservadorEspia();
        modelo.suscribir(observador);

        modelo.solicitarUnirse("Mateo", "avatar_dama");

        SolicitudIngresoDTO respuesta = new SolicitudIngresoDTO(
                TipoMensaje.SOLICITUD_RECHAZADA,
                "",
                null,
                modelo.getSolicitudPendiente(),
                List.of(new JugadorDTO(1L, "Anfitrion", "avatar_gallo", true)),
                "127.0.0.1",
                0
        );

        modelo.update(serializadora.serializar(respuesta));

        assertEquals(1, observador.notificaciones);
        assertTrue(modelo.isPartidaDisponible());
        assertFalse(modelo.isSolicitudAprobada());
        assertNull(modelo.getSolicitudPendiente());
        assertEquals("El anfitrión rechazó tu solicitud de ingreso.", modelo.getMensajeError());
        assertEquals(1, modelo.getJugadoresEnSala().size());
    }

    @Test
    void updateSalaActualizadaSincronizaIdJugadorLocalApruebaYNotifica() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);
        ObservadorEspia observador = new ObservadorEspia();
        modelo.suscribir(observador);

        modelo.solicitarUnirse("Sofia", "avatar_dama");
        assertNull(modelo.getJugadorLocal().getId());

        JugadorDTO anfitrion = new JugadorDTO(1L, "Anfitrion", "avatar_gallo", true);
        JugadorDTO sofiaAsignada = new JugadorDTO(10001L, "Sofia", "avatar_dama", true);
        SolicitudIngresoDTO aprobacion = new SolicitudIngresoDTO(
                TipoMensaje.SALA_ACTUALIZADA,
                "Ingreso aprobado",
                10001L,
                sofiaAsignada,
                List.of(anfitrion, sofiaAsignada),
                "127.0.0.1",
                8002
        );

        modelo.update(serializadora.serializar(aprobacion));

        assertEquals(1, observador.notificaciones);
        assertTrue(modelo.isPartidaDisponible());
        assertTrue(modelo.isSolicitudAprobada());
        assertNull(modelo.getSolicitudPendiente());
        assertNull(modelo.getMensajeError());
        assertNotNull(modelo.getJugadorLocal());
        assertEquals(10001L, modelo.getJugadorLocal().getId());
        assertTrue(modelo.getJugadorLocal().isActivo());
        assertEquals(2, modelo.getJugadoresEnSala().size());
        assertThrows(UnsupportedOperationException.class,
                () -> modelo.getJugadoresEnSala().add(anfitrion));
    }

    @Test
    void updateSalaActualizadaSincronizaPorNombreSiSolicitanteNoTraeId() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);
        ObservadorEspia observador = new ObservadorEspia();
        modelo.suscribir(observador);

        modelo.solicitarUnirse("Elena", "avatar_luna");

        JugadorDTO anfitrion = new JugadorDTO(1L, "Anfitrion", "avatar_gallo", true);
        JugadorDTO elenaEnSala = new JugadorDTO(77L, "Elena", "avatar_luna", true);
        SolicitudIngresoDTO aprobacion = new SolicitudIngresoDTO(
                TipoMensaje.SALA_ACTUALIZADA,
                "Sala actualizada",
                null,
                null,
                List.of(anfitrion, elenaEnSala),
                "127.0.0.1",
                8003
        );

        modelo.update(serializadora.serializar(aprobacion));

        assertEquals(1, observador.notificaciones);
        assertTrue(modelo.isSolicitudAprobada());
        assertEquals(77L, modelo.getJugadorLocal().getId());
    }

    @Test
    void updateIgnoraMensajesNulosVaciosOMalformados() {
        DispatcherEspia dispatcher = new DispatcherEspia();
        ModeloUnirsePartida modelo = new ModeloUnirsePartida(dispatcher, serializadora);
        ObservadorEspia observador = new ObservadorEspia();
        modelo.suscribir(observador);

        modelo.update(null);
        modelo.update(new byte[0]);
        modelo.update("no-es-json".getBytes());

        assertEquals(0, observador.notificaciones);
        assertTrue(modelo.isPartidaDisponible());
        assertFalse(modelo.isSolicitudAprobada());
    }
}
