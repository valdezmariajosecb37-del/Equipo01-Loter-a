package com.mycompany.loteria_control;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.PartidaDisponibleDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
        IMensajeRed ultimoEvento;

        @Override
        public void notificarCambio(IMensajeRed evento) {
            vecesNotificado++;
            ultimoEvento = evento;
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
    public void notificaEventoATodosLosNotificables() {
        IMensajeRed evento = new PartidaDisponibleDTO(true, NombreDificultad.AVANZADO, 3, "Nahomi");

        control.alCambiarEstado(evento);

        assertEquals(1, n1.vecesNotificado);
        assertEquals(1, n2.vecesNotificado);
        assertSame(evento, n1.ultimoEvento);
        assertSame(evento, n2.ultimoEvento);
        assertEquals(0, f1.vecesDetenida);
    }

    @Test
    public void detieneFuentesSiPartidaFinalizo() {
        control.alCambiarEstado(crearEstadoFinalizado(true));

        assertEquals(1, f1.vecesDetenida);
        assertEquals(1, f2.vecesDetenida);
    }

    @Test
    public void noDetieneFuentesSiPartidaSigue() {
        control.alCambiarEstado(crearEstadoFinalizado(false));

        assertEquals(0, f1.vecesDetenida);
        assertEquals(0, f2.vecesDetenida);
    }

    @Test
    public void suscribirFuenteYNotificable() {
        Control controlDinamico = new Control();

        controlDinamico.suscribirFuente(f1);
        controlDinamico.suscribirNotificable(n1);

        IMensajeRed enCurso = crearEstadoFinalizado(false);
        controlDinamico.alCambiarEstado(enCurso);
        assertEquals(1, n1.vecesNotificado);
        assertEquals(0, f1.vecesDetenida);

        IMensajeRed finalizada = crearEstadoFinalizado(true);
        controlDinamico.alCambiarEstado(finalizada);
        assertEquals(2, n1.vecesNotificado);
        assertEquals(1, f1.vecesDetenida);
    }

    private static IMensajeRed crearEstadoFinalizado(boolean finalizada) {
        DominioDTO dominio = new DominioDTO();
        dominio.setPartidaTerminada(finalizada);
        dominio.setEstado(finalizada ? EstadoPartida.FINALIZADA : EstadoPartida.EN_CURSO);
        return new EstadoActualizadoDTO(dominio);
    }
}
