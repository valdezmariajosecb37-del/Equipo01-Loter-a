package com.loteria.mvc_registrar.vista;

import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IObserverRegistrarJugador;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Pantalla simple de confirmación que muestra al jugador listo para transicionar
 * hacia el siguiente caso de uso ("Aceptar jugador" / "Solicitar unirse a una partida").
 */
public class PantallaListaEspera extends JFrame implements IObserverRegistrarJugador {

    private final IModeloRegistrarJugador modelo;
    private final ControlRegistrarJugador control;
    private final JLabel lblResumenJugador;
    private final JLabel lblResumenPartida;
    private final JPanel lienzoAvatar;
    private String avatarActual;

    public PantallaListaEspera(IModeloRegistrarJugador modelo, ControlRegistrarJugador control) {
        this.modelo = modelo;
        this.control = control;

        EstilosLoteria.configurarVentanaBase(this, "Lotería Mexicana — Listo para jugar", control);

        JPanel raiz = new EstilosLoteria.FondoLoteriaPanel();

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(44, 72, 48, 72));

        JPanel marcoInterior = new JPanel(new BorderLayout(0, 12));
        marcoInterior.setOpaque(false);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);

        JPanel izqSpacer = new JPanel();
        izqSpacer.setOpaque(false);
        izqSpacer.setPreferredSize(new Dimension(150, 28));

        JButton btnAbandonar = EstilosLoteria.crearBotonEnlace("Abandonar partida");
        btnAbandonar.setPreferredSize(new Dimension(150, 28));
        btnAbandonar.addActionListener(e -> {
            control.abandonarPartida();
            dispose();
        });

        encabezado.add(izqSpacer, BorderLayout.WEST);
        encabezado.add(EstilosLoteria.crearTituloLoteria(42, 22), BorderLayout.CENTER);
        encabezado.add(btnAbandonar, BorderLayout.EAST);
        marcoInterior.add(encabezado, BorderLayout.NORTH);

        JPanel tarjetaResumen = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(0, 0, 0, 26));
                g2.fillRoundRect(3, 4, getWidth() - 6, getHeight() - 6, 18, 18);
                g2.setColor(new java.awt.Color(250, 246, 232, 238));
                g2.fillRoundRect(1, 1, getWidth() - 4, getHeight() - 4, 18, 18);
                g2.setColor(EstilosLoteria.COLOR_BORDE_CAMPO);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawRoundRect(1, 1, getWidth() - 5, getHeight() - 5, 18, 18);
                g2.dispose();
            }
        };
        tarjetaResumen.setOpaque(false);
        tarjetaResumen.setLayout(new BoxLayout(tarjetaResumen, BoxLayout.Y_AXIS));
        tarjetaResumen.setBorder(BorderFactory.createEmptyBorder(22, 34, 22, 34));

        lienzoAvatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                EstilosLoteria.dibujarAvatar(g2, avatarActual, getWidth(), getHeight());
                g2.dispose();
            }
        };
        lienzoAvatar.setOpaque(false);
        lienzoAvatar.setAlignmentX(CENTER_ALIGNMENT);
        lienzoAvatar.setPreferredSize(new Dimension(104, 104));
        lienzoAvatar.setMaximumSize(new Dimension(104, 104));

        lblResumenJugador = new JLabel(" ", SwingConstants.CENTER);
        lblResumenJugador.setAlignmentX(CENTER_ALIGNMENT);
        lblResumenJugador.setFont(EstilosLoteria.fuenteEtiqueta(Font.BOLD, 17));
        lblResumenJugador.setForeground(EstilosLoteria.COLOR_TEXTO);

        lblResumenPartida = new JLabel(" ", SwingConstants.CENTER);
        lblResumenPartida.setAlignmentX(CENTER_ALIGNMENT);
        lblResumenPartida.setFont(EstilosLoteria.fuenteEtiqueta(Font.PLAIN, 14));
        lblResumenPartida.setForeground(EstilosLoteria.COLOR_TEXTO_SUAVE);

        JLabel lblSiguienteCU = new JLabel(
                "Perfil registrado y partida disponible · Listo para el CU: Aceptar jugador",
                SwingConstants.CENTER
        );
        lblSiguienteCU.setAlignmentX(CENTER_ALIGNMENT);
        lblSiguienteCU.setFont(EstilosLoteria.fuenteSubtitulo(13));
        lblSiguienteCU.setForeground(EstilosLoteria.COLOR_TEXTO);

        tarjetaResumen.add(lienzoAvatar);
        tarjetaResumen.add(Box.createVerticalStrut(12));
        tarjetaResumen.add(lblResumenJugador);
        tarjetaResumen.add(Box.createVerticalStrut(8));
        tarjetaResumen.add(lblResumenPartida);
        tarjetaResumen.add(Box.createVerticalStrut(16));
        tarjetaResumen.add(lblSiguienteCU);

        JPanel envoltorio = new JPanel(new GridBagLayout());
        envoltorio.setOpaque(false);
        envoltorio.add(tarjetaResumen);

        marcoInterior.add(envoltorio, BorderLayout.CENTER);
        centro.add(marcoInterior);
        raiz.add(centro, BorderLayout.CENTER);
        setContentPane(raiz);
        pack();
        setLocationRelativeTo(null);

        this.modelo.suscribir(this);
    }

    @Override
    public void update(IModeloRegistrarJugador modelo) {
        if (!modelo.isListoParaSolicitarUnirse()) {
            if (isVisible()) {
                setVisible(false);
            }
            return;
        }

        this.avatarActual = modelo.getImagenLocal();
        EstilosLoteria.solicitarImagenRed(this.avatarActual, lienzoAvatar::repaint);

        String rol = modelo.isEsAnfitrion() ? "Anfitrión" : "Jugador";
        String nombreVisible = modelo.getNombreJugadorLocal() != null && !modelo.getNombreJugadorLocal().isBlank()
                ? modelo.getNombreJugadorLocal()
                : (modelo.isEsAnfitrion() && modelo.getAnfitrionPartida() != null
                        ? modelo.getAnfitrionPartida()
                        : "Jugador #" + modelo.getIdJugadorLocal());
        lblResumenJugador.setText(
                nombreVisible + "  (ID #" + modelo.getIdJugadorLocal() + " · " + rol + ")"
        );
        lienzoAvatar.repaint();

        NombreDificultad dif = modelo.getDificultadConfigurada();
        String nombreDif = dif != null ? dif.getEtiqueta() : "Configurada";
        StringBuilder resumen = new StringBuilder("<html><center>");
        resumen.append("Dificultad: <b>").append(nombreDif).append("</b>");
        if (modelo.getMaxJugadoresConfigurado() > 0) {
            resumen.append("  |  Máx. jugadores: <b>").append(modelo.getMaxJugadoresConfigurado()).append("</b>");
        }
        if (modelo.getAnfitrionPartida() != null && !modelo.getAnfitrionPartida().isBlank()) {
            resumen.append("  |  Anfitrión: <b>").append(modelo.getAnfitrionPartida()).append("</b>");
        }
        resumen.append("</center></html>");
        lblResumenPartida.setText(resumen.toString());

        if (!isVisible()) {
            setVisible(true);
        }
    }
}
