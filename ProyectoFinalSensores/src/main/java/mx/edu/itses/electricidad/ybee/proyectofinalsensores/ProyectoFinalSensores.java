package mx.edu.itses.electricidad.ybee.ProyectoFinalSensores;

import com.fazecast.jSerialComm.SerialPort;
import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Scanner;

public class ProyectoFinalSensores extends JFrame {

    private SerialPort PuertoArduino;
    private JLabel PanelGIF;
    private OutputStream SalidaSerial;
    
    private static final String GIF_NORMAL = "/normal.gif"; 
    private static final String GIF_MOVER = "/moving.gif";
    private static final String GIF_LUZ_ALTA = "/luz_alta.gif";
    private static final String GIF_LUZ_BAJA = "/luz_baja.gif";

    long UltimaPosicion = 0; 
    
    public ProyectoFinalSensores() {
        super("Micrometro Digital");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 600); 
        
        PanelGIF = new JLabel(cargarGIF(GIF_NORMAL), SwingConstants.CENTER);
        add(PanelGIF, BorderLayout.CENTER);
        
        JButton btnSetZero = new JButton("Establecer Cero (SET_ZERO)");
        btnSetZero.addActionListener(e -> enviarComandoSerial("SET_ZERO"));
        
        JPanel PanelBoton = new JPanel();
        PanelBoton.add(btnSetZero);
        add(PanelBoton, BorderLayout.SOUTH);

        conectar();
        setVisible(true);
    }

    private ImageIcon cargarGIF(String ruta) {
        String rutaInterna = ruta.startsWith("/") ? ruta.substring(1) : ruta;
        
        java.net.URL urlImagen = Thread.currentThread().getContextClassLoader().getResource(rutaInterna);
        
        if (urlImagen == null) {
            System.err.println("ERROR: No se pudo cargar el recurso: " + rutaInterna);
            return null;
        }
        return new ImageIcon(urlImagen, ruta);
    }

    private void conectar() {
        PuertoArduino = SerialPort.getCommPort("COM5"); 
        PuertoArduino.setBaudRate(9600);

        if (!PuertoArduino.openPort()) {
            System.err.println("ERROR: No se pudo abrir el puerto.");
            return;
        }

        SalidaSerial = PuertoArduino.getOutputStream();

        PuertoArduino.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);
        new Thread(this::leerDatosSeriales).start();
    }
    
    private void enviarComandoSerial(String comando) {
        if (SalidaSerial != null) {
            try {
                SalidaSerial.write((comando + "\n").getBytes());
                SalidaSerial.flush();
                System.out.println("Comando enviado: " + comando);
            } catch (Exception e) {
                System.err.println("Error al enviar comando serial: " + e.getMessage());
            }
        }
    }
    
    private void leerDatosSeriales() {
        try (InputStream Entrada = PuertoArduino.getInputStream();
             Scanner Lector = new Scanner(Entrada)) {
            
            while (Lector.hasNextLine()) {
                String Linea = Lector.nextLine().trim();
                if (Linea.startsWith("POS:")) {
                    SwingUtilities.invokeLater(() -> procesarDatos(Linea));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void procesarDatos(String Datos) {
        try {
            long Pos = 0;
            int LDR = 0;
            boolean PosCambio = false; 

            String[] Partes = Datos.split(",");
            for (String Parte : Partes) {
                if (Parte.startsWith("POS:")) {
                    Pos = Long.parseLong(Parte.substring(4));
                } else if (Parte.startsWith("LDR:")) {
                    LDR = Integer.parseInt(Parte.substring(4));
                }
            }
            
            if (Pos != UltimaPosicion) {
                PosCambio = true;
            }

            if (LDR < 300) { 
                actualizarGIF(GIF_LUZ_BAJA);
            } else if (LDR > 700) { 
                actualizarGIF(GIF_LUZ_ALTA);
            } 
            
            else if (PosCambio) { 
                actualizarGIF(GIF_MOVER);
            }
            
            else {
                actualizarGIF(GIF_NORMAL);
            }
            
            UltimaPosicion = Pos; 

        } catch (Exception e) {
            System.err.println("Error de Parseo en línea: " + Datos);
        }
    }
    
    private void actualizarGIF(String rutaGIF) {
        if (((ImageIcon) PanelGIF.getIcon()).getImageLoadStatus() == MediaTracker.COMPLETE) {
            if (!rutaGIF.equals(((ImageIcon) PanelGIF.getIcon()).getDescription())) {
                PanelGIF.setIcon(cargarGIF(rutaGIF));
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ProyectoFinalSensores::new);
    }
}