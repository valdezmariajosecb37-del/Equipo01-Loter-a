package com.mycompany.mvc_salaespera;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.mvc_salaespera.interfaces.IModeloSalaEspera;
import com.mycompany.mvc_salaespera.interfaces.IObserverSalaEspera;
import com.mycompany.mvc_salaespera.modelo.ModeloSalaEspera;
import dispatcher.IDispatcher;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.SolicitudIngresoDTO;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import serializadora.IDeserializadoraParcial;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModeloSalaEsperaTest {

    private ISerializadora serializadora;
    private IDeserializadoraParcial deserializadoraParcial;
    private DispatcherDouble dispatcher;
    private ObserverDouble observador;

    @BeforeEach
    void setUp() {
        serializadora = SerializadoraFactory.crearSerializadora();
        deserializadoraParcial = SerializadoraFactory.crearDeserializadoraParcial();
        dispatcher = new DispatcherDouble();
        observador = new ObserverDouble();
    }

    @Test
    void recibirSolicitarUnirseEncolaMultiplesSolicitudesYEvitaDuplicados() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Anfitrión", "avatar_1.png", true);
        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora, "127.0.0.1", 7000, anfitrion);
        modelo.suscribir(observador);

        JugadorDTO lucia = new JugadorDTO(201L, "Lucía", "avatar_2.png", false);
        JugadorDTO mateo = new JugadorDTO(202L, "Mateo", "avatar_3.png", false);
        JugadorDTO sofia = new JugadorDTO(203L, "Sofía", "avatar_4.png", false);

        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, lucia, List.of(anfitrion)));
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, lucia, List.of(anfitrion)));
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, mateo, List.of(anfitrion)));
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, sofia, List.of(anfitrion)));

        assertEquals(1, modelo.getJugadoresEnSala().size());
        assertEquals(101L, modelo.getJugadoresEnSala().get(0).getId());
        assertNotNull(modelo.getSolicitudPendiente());
        assertEquals(201L, modelo.getSolicitudPendiente().getId());
        assertEquals(4, observador.notificaciones);

        modelo.aprobarSolicitud(201L);
        assertNotNull(modelo.getSolicitudPendiente());
        assertEquals(202L, modelo.getSolicitudPendiente().getId());

        modelo.rechazarSolicitud(202L);
        assertNotNull(modelo.getSolicitudPendiente());
        assertEquals(203L, modelo.getSolicitudPendiente().getId());

        modelo.aprobarSolicitud(203L);
        assertNull(modelo.getSolicitudPendiente());
    }

    @Test
    void aprobarSolicitudEnviaAprobarIngresoConIdEmisorAnfitrionYSolicitante() {
        Long idAnfitrion = 101L;
        Long idSolicitante = 202L;
        JugadorDTO anfitrion = new JugadorDTO(idAnfitrion, "Anfitrión", "avatar_1.png", true);
        JugadorDTO solicitante = new JugadorDTO(idSolicitante, "Mateo", "avatar_2.png", false);

        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora, "127.0.0.1", 7001, anfitrion);
        modelo.suscribir(observador);
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, solicitante, List.of(anfitrion)));

        modelo.aprobarSolicitud(idSolicitante);

        assertEquals(1, dispatcher.enviosConDestino.size());
        EnvioConDestino envio = dispatcher.enviosConDestino.get(0);
        assertEquals("127.0.0.1", envio.ip);
        assertEquals(7001, envio.puerto);

        MensajeDTO msg = serializadora.deserializar(envio.datos);
        SolicitudIngresoDTO dto = assertInstanceOf(SolicitudIngresoDTO.class, msg);
        assertEquals(TipoMensaje.APROBAR_INGRESO, dto.getTipoMensaje());
        assertEquals(idAnfitrion, dto.getIdEmisor());
        assertNotNull(dto.getSolicitante());
        assertEquals(idSolicitante, dto.getSolicitante().getId());
        assertEquals("Mateo", dto.getSolicitante().getNombre());
        assertEquals(1, dto.getJugadoresEnSala().size());
        assertEquals(idAnfitrion, dto.getJugadoresEnSala().get(0).getId());
        assertEquals(TipoMensaje.APROBAR_INGRESO, deserializadoraParcial.extraerTipo(envio.datos));
        assertEquals(idAnfitrion, deserializadoraParcial.extraerJugador(envio.datos));
        assertNull(modelo.getSolicitudPendiente());
        assertEquals(2, observador.notificaciones);
    }

    @Test
    void rechazarSolicitudEnviaRechazarIngresoConIdEmisorAnfitrionYSolicitante() {
        Long idAnfitrion = 101L;
        Long idSolicitante = 303L;
        JugadorDTO anfitrion = new JugadorDTO(idAnfitrion, "Anfitrión", "avatar_1.png", true);
        JugadorDTO solicitante = new JugadorDTO(idSolicitante, "Carlos", "avatar_3.png", false);

        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora, "127.0.0.1", 7002, idAnfitrion, List.of(anfitrion));
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, solicitante, List.of(anfitrion)));

        modelo.rechazarSolicitud(idSolicitante);

        assertEquals(1, dispatcher.enviosConDestino.size());
        byte[] bytes = dispatcher.enviosConDestino.get(0).datos;
        SolicitudIngresoDTO dto = assertInstanceOf(SolicitudIngresoDTO.class, serializadora.deserializar(bytes));

        assertEquals(TipoMensaje.RECHAZAR_INGRESO, dto.getTipoMensaje());
        assertEquals(idAnfitrion, dto.getIdEmisor());
        assertNotNull(dto.getSolicitante());
        assertEquals(idSolicitante, dto.getSolicitante().getId());
        assertEquals(TipoMensaje.RECHAZAR_INGRESO, deserializadoraParcial.extraerTipo(bytes));
        assertEquals(idAnfitrion, deserializadoraParcial.extraerJugador(bytes));
        assertNull(modelo.getSolicitudPendiente());
    }

    @Test
    void constructorDeDosArgumentosUsaRespaldoDeSalaComoEmisorYEnviaSinDestinoExplicito() {
        Long idAnfitrion = 500L;
        Long idSolicitante = 600L;
        JugadorDTO anfitrion = new JugadorDTO(idAnfitrion, "Host", "avatar_h.png", true);
        JugadorDTO solicitante = new JugadorDTO(idSolicitante, "Invitado", "avatar_i.png", false);

        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora);
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, solicitante, List.of(anfitrion)));
        modelo.aprobarSolicitud(idSolicitante);

        assertEquals(1, dispatcher.enviosSinDestino.size());
        assertTrue(dispatcher.enviosConDestino.isEmpty());
        byte[] bytes = dispatcher.enviosSinDestino.get(0);
        SolicitudIngresoDTO dto = assertInstanceOf(SolicitudIngresoDTO.class, serializadora.deserializar(bytes));

        assertEquals(TipoMensaje.APROBAR_INGRESO, dto.getTipoMensaje());
        assertEquals(idAnfitrion, dto.getIdEmisor());
        assertEquals(idSolicitante, dto.getSolicitante().getId());
        assertEquals(idAnfitrion, deserializadoraParcial.extraerJugador(bytes));
    }

    @Test
    void salaActualizadaActualizaListaDeJugadoresYLimpiaSolicitudesYaIngresadas() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Anfitrión", "avatar_1.png", true);
        JugadorDTO lucia = new JugadorDTO(201L, "Lucía", "avatar_2.png", false);
        JugadorDTO mateo = new JugadorDTO(202L, "Mateo", "avatar_3.png", false);

        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora, "127.0.0.1", 7000, anfitrion);
        modelo.suscribir(observador);
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, lucia, List.of(anfitrion)));
        modelo.update(serializarSolicitud(TipoMensaje.SOLICITAR_UNIRSE, mateo, List.of(anfitrion)));

        JugadorDTO luciaActiva = new JugadorDTO(201L, "Lucía", "avatar_2.png", true);
        SolicitudIngresoDTO actualizacion = new SolicitudIngresoDTO(
                TipoMensaje.SALA_ACTUALIZADA,
                "Sala de espera actualizada",
                101L,
                anfitrion,
                List.of(anfitrion, luciaActiva),
                "127.0.0.1",
                7000
        );
        modelo.update(serializadora.serializar(actualizacion));

        List<JugadorDTO> enSala = modelo.getJugadoresEnSala();
        assertEquals(2, enSala.size());
        assertEquals(101L, enSala.get(0).getId());
        assertEquals(201L, enSala.get(1).getId());
        assertThrows(UnsupportedOperationException.class, () -> enSala.add(mateo));

        assertNotNull(modelo.getSolicitudPendiente());
        assertEquals(202L, modelo.getSolicitudPendiente().getId());
        assertEquals(3, observador.notificaciones);
    }

    @Test
    void updateManejaMensajesNulosVacioCorruptosYOtroTipoSinFallar() {
        ModeloSalaEspera modelo = new ModeloSalaEspera(dispatcher, serializadora);
        modelo.suscribir(observador);

        modelo.update(null);
        modelo.update(new byte[0]);
        modelo.update(new byte[]{1, 2, 3});
        modelo.update(serializadora.serializar(new DominioDTO()));

        assertTrue(modelo.getJugadoresEnSala().isEmpty());
        assertNull(modelo.getSolicitudPendiente());
        assertEquals(0, observador.notificaciones);
    }

    private byte[] serializarSolicitud(TipoMensaje tipo, JugadorDTO solicitante, List<JugadorDTO> sala) {
        SolicitudIngresoDTO dto = new SolicitudIngresoDTO(
                tipo,
                null,
                solicitante != null ? solicitante.getId() : null,
                solicitante,
                sala,
                "127.0.0.1",
                7000
        );
        return serializadora.serializar(dto);
    }

    private record EnvioConDestino(byte[] datos, String ip, int puerto) {
    }

    private static final class DispatcherDouble implements IDispatcher {

        private final List<EnvioConDestino> enviosConDestino = new ArrayList<>();
        private final List<byte[]> enviosSinDestino = new ArrayList<>();

        @Override
        public void enviar(byte[] info, String ip, int puerto) {
            enviosConDestino.add(new EnvioConDestino(info, ip, puerto));
        }

        @Override
        public void enviar(byte[] info) {
            enviosSinDestino.add(info);
        }
    }

    private static final class ObserverDouble implements IObserverSalaEspera {

        private int notificaciones;

        @Override
        public void update(IModeloSalaEspera modelo) {
            notificaciones++;
        }
    }
}
