package com.loteria.mvc_registrar.vista;

import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Pantalla inicial del flujo con el botón "Iniciar juego" centrada sobre el marco
 * tradicional de cartas de Lotería.
 */
public class PantallaInicio extends JFrame {

    private final ControlRegistrarJugador control;
    private final JButton btnIniciarJuego;
    private final JLabel lblEstado;

    public PantallaInicio(ControlRegistrarJugador control) {
        this.control = control;

        EstilosLoteria.configurarVentanaBase(this, "Lotería Mexicana — Inicio", control);

        JPanel raiz = new EstilosLoteria.FondoLoteriaPanel();
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(70, 90, 70, 90));

        JPanel contenido = new JPanel();
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));

        JPanel titulo = EstilosLoteria.crearTituloLoteria(68, 34);
        titulo.setAlignmentX(CENTER_ALIGNMENT);

        btnIniciarJuego = new EstilosLoteria.BotonRedondeado("Iniciar juego");
        btnIniciarJuego.setAlignmentX(CENTER_ALIGNMENT);
        btnIniciarJuego.setFont(EstilosLoteria.fuenteEtiqueta(java.awt.Font.BOLD, 16));
        btnIniciarJuego.setPreferredSize(new Dimension(180, 42));
        btnIniciarJuego.setMaximumSize(new Dimension(180, 42));
        btnIniciarJuego.addActionListener(e -> clickIniciarJuego());

        lblEstado = EstilosLoteria.crearEtiquetaMensaje();

        contenido.add(titulo);
        contenido.add(Box.createVerticalStrut(34));
        contenido.add(btnIniciarJuego);
        contenido.add(Box.createVerticalStrut(14));
        contenido.add(lblEstado);

        centro.add(contenido);
        raiz.add(centro, BorderLayout.CENTER);
        setContentPane(raiz);
        pack();
        setLocationRelativeTo(null);
    }

    public void iniciar() {
        btnIniciarJuego.setEnabled(true);
        EstilosLoteria.actualizarMensaje(lblEstado, null, null);
        setVisible(true);
    }

    public void clickIniciarJuego() {
        btnIniciarJuego.setEnabled(false);
        EstilosLoteria.actualizarMensaje(lblEstado, null, "Cargando avatares...");
        control.iniciarJuego();
    }

    public void mostrarError(String error) {
        btnIniciarJuego.setEnabled(true);
        EstilosLoteria.actualizarMensaje(lblEstado, error, null);
    }

    public void ocultar() {
        if (isVisible()) {
            setVisible(false);
        }
    }
}
