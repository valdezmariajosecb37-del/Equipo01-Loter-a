package com.mycompany.loteria_interceptorared;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreTarjeta;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.CasillaDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.MarcarCasillaDTO;
import dtos.ReclamarAccionDTO;
import dtos.SolicitudIngresoDTO;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ReceptoraTest {

    private static class FuenteEntregableDoble implements IFuenteEntregable {

        private final Long idJugador;
        private final List<byte[]> recibidos = new CopyOnWriteArrayList<>();

        FuenteEntregableDoble(Long idJugador) {
            this.idJugador = idJugador;
        }

        @Override
        public void notificarLlegada(byte[] mensaje) {
            recibidos.add(mensaje);
        }

        @Override
        public Long getIdJugador() {
            return idJugador;
        }

        int totalRecibidos() {
            return recibidos.size();
        }

        byte[] ultimoMensaje() {
            return recibidos.get(recibidos.size() - 1);
        }
    }

    private ISerializadora serializadora;
    private FuenteEntregableDoble ingresadora;
    private FuenteEntregableDoble clienteAnfitrion;
    private FuenteEntregableDoble clienteOtro;
    private Receptora receptora;

    @BeforeEach
    void setUp() {
        serializadora = SerializadoraFactory.crearSerializadora();
        ingresadora = new FuenteEntregableDoble(null);
        clienteAnfitrion = new FuenteEntregableDoble(101L);
        clienteOtro = new FuenteEntregableDoble(303L);
        receptora = new Receptora(SerializadoraFactory.crearDeserializadoraParcial(), ingresadora);
        receptora.agregarFuente(clienteAnfitrion);
        receptora.agregarFuente(clienteOtro);
    }

    @Test
    void solicitarUnirseSeEnrutaExclusivamenteAIngresadora() {
        JugadorDTO solicitante = new JugadorDTO(202L, "Eji", "avatar_2.png", false);
        byte[] bytes = serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, solicitante, "127.0.0.1", 7002));

        receptora.update(bytes);

        assertEquals(1, ingresadora.totalRecibidos());
        assertArrayEquals(bytes, ingresadora.ultimoMensaje());
        assertEquals(0, clienteAnfitrion.totalRecibidos());
        assertEquals(0, clienteOtro.totalRecibidos());
    }

    @Test
    void aprobarYRechazarIngresoSeEnrutanAlClienteRemotoDelAnfitrionSegunIdEmisor() {
        JugadorDTO anfitrion = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        JugadorDTO candidato = new JugadorDTO(202L, "Eji", "avatar_2.png", false);

        byte[] aprobar = serializadora.serializar(new SolicitudIngresoDTO(
                TipoMensaje.APROBAR_INGRESO,
                null,
                101L,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        ));
        byte[] rechazar = serializadora.serializar(new SolicitudIngresoDTO(
                TipoMensaje.RECHAZAR_INGRESO,
                "Cupo limitado",
                101L,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        ));

        receptora.update(aprobar);
        receptora.update(rechazar);

        assertEquals(0, ingresadora.totalRecibidos());
        assertEquals(2, clienteAnfitrion.totalRecibidos());
        assertArrayEquals(aprobar, clienteAnfitrion.recibidos.get(0));
        assertArrayEquals(rechazar, clienteAnfitrion.recibidos.get(1));
        assertEquals(0, clienteOtro.totalRecibidos());
    }

    @Test
    void mensajesCu1SeEnrutanAlClienteRemotoCorrespondiente() {
        JugadorDTO j101 = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        JugadorDTO j303 = new JugadorDTO(303L, "Shorter", "avatar_3.png", true);

        CasillaDTO casilla = new CasillaDTO();
        casilla.setId(1L);
        casilla.setNumero(1);
        casilla.setNombre(NombreTarjeta.EL_GALLO);

        byte[] marcar = serializadora.serializar(new MarcarCasillaDTO(casilla, j101));
        byte[] reclamar = serializadora.serializar(new ReclamarAccionDTO(NombreAccion.CENTRO, j303));

        receptora.update(marcar);
        receptora.update(reclamar);

        assertEquals(1, clienteAnfitrion.totalRecibidos());
        assertArrayEquals(marcar, clienteAnfitrion.ultimoMensaje());
        assertEquals(1, clienteOtro.totalRecibidos());
        assertArrayEquals(reclamar, clienteOtro.ultimoMensaje());
        assertEquals(0, ingresadora.totalRecibidos());
    }

    @Test
    void manejaDeFormaSeguraIdInexistenteNuloIngresadoraAusenteYBytesInvalidos() {
        JugadorDTO inexistente = new JugadorDTO(999L, "Desconocido", "avatar_x.png", true);
        JugadorDTO candidato = new JugadorDTO(202L, "Eji", "avatar_2.png", false);

        byte[] msgInexistente = serializadora.serializar(new ReclamarAccionDTO(NombreAccion.LINEA, inexistente));
        byte[] msgSinEmisor = serializadora.serializar(new DominioDTO());
        byte[] msgAprobarSinEmisor = serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.APROBAR_INGRESO, candidato, List.of(), "127.0.0.1", 7001));
        byte[] msgSolicitud = serializadora.serializar(
                new SolicitudIngresoDTO(TipoMensaje.SOLICITAR_UNIRSE, candidato, "127.0.0.1", 7002));

        assertDoesNotThrow(() -> {
            receptora.update(msgInexistente);
            receptora.update(msgSinEmisor);
            receptora.update(msgAprobarSinEmisor);
            receptora.update(null);
            receptora.update(new byte[0]);
            receptora.update("{json-invalido".getBytes(StandardCharsets.UTF_8));
        });

        assertEquals(0, ingresadora.totalRecibidos());
        assertEquals(0, clienteAnfitrion.totalRecibidos());
        assertEquals(0, clienteOtro.totalRecibidos());

        Receptora sinIngresadora = new Receptora(SerializadoraFactory.crearDeserializadoraParcial());
        assertDoesNotThrow(() -> sinIngresadora.update(msgSolicitud));
        assertEquals(0, ingresadora.totalRecibidos());

        sinIngresadora.setIngresadora(ingresadora);
        sinIngresadora.update(msgSolicitud);
        assertEquals(1, ingresadora.totalRecibidos());
    }

    @Test
    void agregarFuenteEvitaDuplicadosYPermiteRegistroDinamico() {
        FuenteEntregableDoble duplicadoAnfitrion = new FuenteEntregableDoble(101L);
        FuenteEntregableDoble nuevoJugador = new FuenteEntregableDoble(202L);

        receptora.agregarFuente(null);
        receptora.agregarFuente(duplicadoAnfitrion);
        receptora.agregarFuente(nuevoJugador);

        JugadorDTO j101 = new JugadorDTO(101L, "Ash", "avatar_1.png", true);
        JugadorDTO j202 = new JugadorDTO(202L, "Eji", "avatar_2.png", true);

        receptora.update(serializadora.serializar(new ReclamarAccionDTO(NombreAccion.LLENA, j101)));
        receptora.update(serializadora.serializar(new ReclamarAccionDTO(NombreAccion.CENTRO, j202)));

        assertEquals(1, clienteAnfitrion.totalRecibidos());
        assertEquals(0, duplicadoAnfitrion.totalRecibidos());
        assertEquals(1, nuevoJugador.totalRecibidos());
    }
}
