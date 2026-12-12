package com.mycompany.loteria_fuentes;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.loteria_dominio.DominioFactory;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_interceptorared.Receptora;
import dispatcher.IDispatcher;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.SolicitudIngresoDTO;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoteriaFuentesCu2Test {

    private static final class Envio {
        final String ip;
        final int puerto;
        final byte[] datos;

        Envio(String ip, int puerto, byte[] datos) {
            this.ip = ip;
            this.puerto = puerto;
            this.datos = datos;
        }
    }

    private static final class DispatcherCapturaDoble implements IDispatcher {

        final List<Envio> envios = new CopyOnWriteArrayList<>();

        @Override
        public void enviar(byte[] info, String ip, int puerto) {
            envios.add(new Envio(ip, puerto, info));
        }

        @Override
        public void enviar(byte[] info) {
            envios.add(new Envio("default", -1, info));
        }

        List<SolicitudIngresoDTO> mensajesHacia(ISerializadora serializadora, String ip, int puerto) {
            return envios.stream()
                    .filter(e -> ip.equals(e.ip) && puerto == e.puerto)
                    .map(e -> serializadora.deserializar(e.datos))
                    .filter(SolicitudIngresoDTO.class::isInstance)
                    .map(SolicitudIngresoDTO.class::cast)
                    .toList();
        }
    }

    private static final class EscenarioBlackboard {
        final ISerializadora serializadora = SerializadoraFactory.crearSerializadora();
        final DispatcherCapturaDoble dispatcher = new DispatcherCapturaDoble();
        final IDominio dominio;
        final Receptora receptora;
        final List<IFuenteNotificable> notificables = new CopyOnWriteArrayList<>();
        final List<ClienteRemoto> clientesRegistrados = new CopyOnWriteArrayList<>();
        final ClienteRemoto clienteAnfitrion;
        final GestorIngreso gestorIngreso;

        EscenarioBlackboard(JugadorDTO anfitrion, int maxJugadores) {
            this.dominio = DominioFactory.crear(anfitrion, maxJugadores);
            this.receptora = new Receptora(SerializadoraFactory.crearDeserializadoraParcial());
            this.clienteAnfitrion = new ClienteRemoto(
                    anfitrion, serializadora, dominio, dispatcher, "127.0.0.1", 7001);
            this.gestorIngreso = new GestorIngreso(dominio, serializadora, dispatcher, nuevoCliente -> {
                clientesRegistrados.add(nuevoCliente);
                receptora.agregarFuente(nuevoCliente);
                notificables.add(nuevoCliente);
            });
            this.receptora.setIngresadora(gestorIngreso);
            this.receptora.agregarFuente(clienteAnfitrion);
            this.notificables.add(clienteAnfitrion);
            this.notificables.add(gestorIngreso);
            this.dominio.suscribir(dom -> {
                for (IFuenteNotificable n : notificables) {
                    n.notificarCambio(dom);
                }
            });
        }
    }

    @Test
    void flujoAprobacionNotificaAnfitrionRegistraNuevoClienteYDifundeSalaActualizada() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        EscenarioBlackboard esc = new EscenarioBlackboard(anfitrion, 4);

        JugadorDTO candidato = new JugadorDTO(null, "Eji", "avatar_2.png", false);
        byte[] solicitudBytes = esc.serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, candidato, "127.0.0.1", 7002));
        esc.receptora.update(solicitudBytes);

        List<SolicitudIngresoDTO> mensajesAnfitrion = esc.dispatcher.mensajesHacia(
                esc.serializadora, "127.0.0.1", 7001);
        assertEquals(1, mensajesAnfitrion.size());
        SolicitudIngresoDTO solicitudRecibida = mensajesAnfitrion.get(0);
        assertEquals(TipoMensaje.SOLICITAR_UNIRSE, solicitudRecibida.getTipoMensaje());
        JugadorDTO solicitanteAsignado = solicitudRecibida.getSolicitante();
        assertNotNull(solicitanteAsignado);
        assertNotNull(solicitanteAsignado.getId());

        byte[] aprobacionBytes = esc.serializadora.serializar(new SolicitudIngresoDTO(
                TipoMensaje.APROBAR_INGRESO,
                null,
                101L,
                solicitanteAsignado,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        ));
        esc.receptora.update(aprobacionBytes);

        assertEquals(1, esc.clientesRegistrados.size());
        assertEquals(solicitanteAsignado.getId(), esc.clientesRegistrados.get(0).getIdJugador());

        List<SolicitudIngresoDTO> haciaSolicitante = esc.dispatcher.mensajesHacia(
                esc.serializadora, "127.0.0.1", 7002);
        assertEquals(1, haciaSolicitante.size());
        assertEquals(TipoMensaje.SALA_ACTUALIZADA, haciaSolicitante.get(0).getTipoMensaje());
        assertEquals(2, haciaSolicitante.get(0).getJugadoresEnSala().size());
        assertTrue(haciaSolicitante.get(0).getJugadoresEnSala().stream()
                .anyMatch(j -> solicitanteAsignado.getId().equals(j.getId()) && j.isActivo()));

        List<SolicitudIngresoDTO> haciaAnfitrionTrasAprobar = esc.dispatcher.mensajesHacia(
                esc.serializadora, "127.0.0.1", 7001);
        assertEquals(2, haciaAnfitrionTrasAprobar.size());
        SolicitudIngresoDTO salaAnfitrion = haciaAnfitrionTrasAprobar.get(1);
        assertEquals(TipoMensaje.SALA_ACTUALIZADA, salaAnfitrion.getTipoMensaje());
        assertEquals(2, salaAnfitrion.getJugadoresEnSala().size());
    }

    @Test
    void flujoRechazoEnviaSolicitudRechazadaYNoRegistraClienteRemoto() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        EscenarioBlackboard esc = new EscenarioBlackboard(anfitrion, 4);

        JugadorDTO candidato = new JugadorDTO(202L, "Eji", "avatar_2.png", false);
        esc.receptora.update(esc.serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, candidato, "127.0.0.1", 7002)));

        byte[] rechazoBytes = esc.serializadora.serializar(new SolicitudIngresoDTO(
                TipoMensaje.RECHAZAR_INGRESO,
                "Sala privada",
                101L,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        ));
        esc.receptora.update(rechazoBytes);

        assertEquals(0, esc.clientesRegistrados.size());
        List<SolicitudIngresoDTO> haciaSolicitante = esc.dispatcher.mensajesHacia(
                esc.serializadora, "127.0.0.1", 7002);
        assertEquals(1, haciaSolicitante.size());
        assertEquals(TipoMensaje.SOLICITUD_RECHAZADA, haciaSolicitante.get(0).getTipoMensaje());
    }

    @Test
    void partidaNoDisponiblePorCupoLlenoOIniciadaRespondeNoDisponible() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        EscenarioBlackboard llena = new EscenarioBlackboard(anfitrion, 1);

        JugadorDTO candidato1 = new JugadorDTO(202L, "Eji", "avatar_2.png", false);
        llena.receptora.update(llena.serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, candidato1, "127.0.0.1", 7002)));

        assertEquals(0, llena.dispatcher.mensajesHacia(llena.serializadora, "127.0.0.1", 7001).size());
        List<SolicitudIngresoDTO> respLlena = llena.dispatcher.mensajesHacia(
                llena.serializadora, "127.0.0.1", 7002);
        assertEquals(1, respLlena.size());
        assertEquals(TipoMensaje.NO_DISPONIBLE, respLlena.get(0).getTipoMensaje());

        EscenarioBlackboard iniciada = new EscenarioBlackboard(anfitrion, 4);
        iniciada.dominio.registrarJugador(new JugadorDTO(102L, "Eji", "avatar_2.png", true));
        iniciada.dominio.iniciarPartida();
        iniciada.dispatcher.envios.clear();
        JugadorDTO candidato2 = new JugadorDTO(303L, "Shorter", "avatar_3.png", false);
        iniciada.receptora.update(iniciada.serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, candidato2, "127.0.0.1", 7003)));

        assertEquals(0, iniciada.dispatcher.mensajesHacia(iniciada.serializadora, "127.0.0.1", 7001).size());
        List<SolicitudIngresoDTO> respIniciada = iniciada.dispatcher.mensajesHacia(
                iniciada.serializadora, "127.0.0.1", 7003);
        assertEquals(1, respIniciada.size());
        MensajeDTO msg = assertInstanceOf(SolicitudIngresoDTO.class, respIniciada.get(0));
        assertEquals(TipoMensaje.NO_DISPONIBLE, msg.getTipoMensaje());
    }
}
