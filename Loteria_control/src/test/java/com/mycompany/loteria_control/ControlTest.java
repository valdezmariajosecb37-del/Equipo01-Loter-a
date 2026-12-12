package com.mycompany.loteria_control;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import dtos.DominioDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class ControlTest {

    private FuenteFalsa f1;
    private FuenteFalsa f2;
    private NotificableFalso n1;
    private NotificableFalso n2;
    private Control control;

    private static class FuenteFalsa extends FuenteConocimiento {
        int vecesDetenida;

        FuenteFalsa() {
            super(null);
        }

        @Override
        protected void ejecutar() {
        }

        @Override
        public void detener() {
            vecesDetenida++;
        }
    }

    private static class NotificableFalso implements IFuenteNotificable {
        int vecesNotificado;
        DominioDTO ultimoDominio;

        @Override
        public void notificarCambio(DominioDTO dominio) {
            vecesNotificado++;
            ultimoDominio = dominio;
        }
    }

    @BeforeEach
    public void setUp() {
        f1 = new FuenteFalsa();
        f2 = new FuenteFalsa();
        n1 = new NotificableFalso();
        n2 = new NotificableFalso();
        control = new Control(List.of(f1, f2), List.of(n1, n2));
    }

    @Test
    public void notificaElEstadoATodosLosNotificables() {
        DominioDTO dominio = crearDominio(false);

        control.alCambiarEstado(dominio);

        assertEquals(1, n1.vecesNotificado);
        assertEquals(1, n2.vecesNotificado);
        assertSame(dominio, n1.ultimoDominio);
        assertSame(dominio, n2.ultimoDominio);
    }

    @Test
    public void detieneFuentesSiPartidaTermino() {
        control.alCambiarEstado(crearDominio(true));

        assertEquals(1, f1.vecesDetenida);
        assertEquals(1, f2.vecesDetenida);
    }

    @Test
    public void noDetieneFuentesSiPartidaSigue() {
        control.alCambiarEstado(crearDominio(false));

        assertEquals(0, f1.vecesDetenida);
        assertEquals(0, f2.vecesDetenida);
    }

    @Test
    public void detieneFuentesSiEstadoEsFinalizada() {
        DominioDTO dominio = new DominioDTO();
        dominio.setEstado(EstadoPartida.FINALIZADA);
        control.alCambiarEstado(dominio);

        assertEquals(1, f1.vecesDetenida);
        assertEquals(1, f2.vecesDetenida);
    }

    @Test
    public void suscribirFuenteYNotificable() {
        Control controlDinamico = new Control();

        controlDinamico.suscribirFuente(f1);
        controlDinamico.suscribirNotificable(n1);

        DominioDTO sigue = crearDominio(false);
        controlDinamico.alCambiarEstado(sigue);
        assertEquals(1, n1.vecesNotificado);
        assertEquals(0, f1.vecesDetenida);

        DominioDTO finalizada = crearDominio(true);
        controlDinamico.alCambiarEstado(finalizada);
        assertEquals(2, n1.vecesNotificado);
        assertEquals(1, f1.vecesDetenida);
    }

    @Test
    public void suscripcionDinamicaDuranteNotificacionNoLanzaConcurrentModification() {
        Control controlDinamico = new Control();
        NotificableFalso nuevoNotificable = new NotificableFalso();
        FuenteFalsa nuevaFuente = new FuenteFalsa();

        IFuenteNotificable registrador = dominio -> {
            controlDinamico.suscribirFuente(nuevaFuente);
            controlDinamico.suscribirNotificable(nuevoNotificable);
        };
        controlDinamico.suscribirNotificable(registrador);
        controlDinamico.suscribirNotificable(n1);

        assertDoesNotThrow(() -> controlDinamico.alCambiarEstado(crearDominio(false)));
        assertEquals(1, n1.vecesNotificado);
        assertEquals(0, nuevoNotificable.vecesNotificado);

        controlDinamico.alCambiarEstado(crearDominio(false));
        assertEquals(2, n1.vecesNotificado);
        assertEquals(1, nuevoNotificable.vecesNotificado);
    }

    private static DominioDTO crearDominio(boolean terminada) {
        DominioDTO dominio = new DominioDTO();
        dominio.setPartidaTerminada(terminada);
        dominio.setEstado(terminada ? EstadoPartida.TERMINADA : EstadoPartida.EN_CURSO);
        return dominio;
    }
}
