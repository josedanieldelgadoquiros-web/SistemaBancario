/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package vista;

import controlador.OperacionControlador;
import controlador.OperacionControlador.EventoProcesamiento;
import dao.CuentaDAO;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import modelo.Cuenta;
import modelo.SolicitudOperacion;
import modelo.TipoOperacion;
import utilidades.FormateadorMoneda;

/**
 *
 * @author MarcoR
 */
public class PanelOperaciones extends javax.swing.JPanel {

    public interface BloqueoExterno {
        void cambiarEstado(boolean bloquear);
    }

    private final OperacionControlador controlador;
    private final CuentaDAO cuentaDAO;
    private final List<Cuenta> cuentasActivas;
    private BloqueoExterno bloqueoExterno;
    private Runnable alActualizarDatos;

    /**
     * Creates new form PanelOperaciones
     */
    public PanelOperaciones() {
        this.controlador = new OperacionControlador();
        this.cuentaDAO = new CuentaDAO();
        this.cuentasActivas = new ArrayList<>();
        initComponents();
        configurarEventos();
        actualizarCamposSegunTipo();
        cargarCuentas();
    }

    public void setBloqueoExterno(BloqueoExterno bloqueoExterno) {
        this.bloqueoExterno = bloqueoExterno;
    }

    public void setAlActualizarDatos(Runnable alActualizarDatos) {
        this.alActualizarDatos = alActualizarDatos;
    }

    public void cargarCuentas() {
        try {
            List<Cuenta> todas = cuentaDAO.listarTodas();
            cuentasActivas.clear();

            DefaultComboBoxModel<String> modeloOrigen = new DefaultComboBoxModel<>();
            DefaultComboBoxModel<String> modeloDestino = new DefaultComboBoxModel<>();
            modeloOrigen.addElement("Seleccione una cuenta");
            modeloDestino.addElement("Seleccione una cuenta");

            for (Cuenta cuenta : todas) {
                if ("ACTIVA".equalsIgnoreCase(cuenta.getEstado())) {
                    cuentasActivas.add(cuenta);
                    String texto = cuenta.getIdCuenta()
                            + " - " + cuenta.getNombreCliente()
                            + " (" + FormateadorMoneda.formatear(cuenta.getSaldo()) + ")";
                    modeloOrigen.addElement(texto);
                    modeloDestino.addElement(texto);
                }
            }

            cmbCuentaOrigen.setModel(modeloOrigen);
            cmbCuentaDestino.setModel(modeloDestino);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudieron cargar las cuentas: " + e.getMessage(),
                    "Error de conexión",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void configurarEventos() {
        cmbTipoOperacion.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                actualizarCamposSegunTipo();
            }
        });

        btnEjecutarOperacion.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ejecutarOperacionIndividual();
            }
        });

        btnAgregarSolicitud.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                agregarSolicitudACola();
            }
        });

        btnQuitarSolicitud.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                quitarSolicitudSeleccionada();
            }
        });

        btnProcesarSolicitudes.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                procesarSolicitudesEnHilos();
            }
        });
    }

    private void actualizarCamposSegunTipo() {
        TipoOperacion tipo = obtenerTipoSeleccionado();
        if (tipo == TipoOperacion.DEPOSITO) {
            cmbCuentaOrigen.setEnabled(false);
            cmbCuentaOrigen.setSelectedIndex(0);
            cmbCuentaDestino.setEnabled(true);
            chkSimularError.setSelected(false);
            chkSimularError.setEnabled(false);
        } else if (tipo == TipoOperacion.RETIRO) {
            cmbCuentaOrigen.setEnabled(true);
            cmbCuentaDestino.setEnabled(false);
            cmbCuentaDestino.setSelectedIndex(0);
            chkSimularError.setSelected(false);
            chkSimularError.setEnabled(false);
        } else {
            cmbCuentaOrigen.setEnabled(true);
            cmbCuentaDestino.setEnabled(true);
            chkSimularError.setEnabled(true);
        }
    }

    private void ejecutarOperacionIndividual() {
        try {
            TipoOperacion tipo = obtenerTipoSeleccionado();
            Cuenta origen = obtenerCuentaSeleccionada(cmbCuentaOrigen);
            Cuenta destino = obtenerCuentaSeleccionada(cmbCuentaDestino);
            Integer idOrigen = origen != null ? origen.getIdCuenta() : null;
            Integer idDestino = destino != null ? destino.getIdCuenta() : null;
            BigDecimal monto = controlador.parsearYValidarMonto(txtMonto.getText());
            boolean simularError = tipo == TipoOperacion.TRANSFERENCIA && chkSimularError.isSelected();

            String respuesta = controlador.ejecutarOperacion(
                    tipo, idOrigen, idDestino, monto, simularError);

            if (respuesta.startsWith("APLICADA:")) {
                JOptionPane.showMessageDialog(this,
                        respuesta.substring("APLICADA:".length()),
                        "Operación aplicada",
                        JOptionPane.INFORMATION_MESSAGE);
                limpiarFormulario();
            } else if (respuesta.startsWith("RECHAZADA:")) {
                JOptionPane.showMessageDialog(this,
                        respuesta.substring("RECHAZADA:".length()),
                        "Operación rechazada",
                        JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, respuesta, "Resultado", JOptionPane.INFORMATION_MESSAGE);
            }

            cargarCuentas();
            notificarActualizacionExterna();
        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error al ejecutar la operación (se aplicó rollback): " + e.getMessage(),
                    "Error de transacción",
                    JOptionPane.ERROR_MESSAGE);
            cargarCuentas();
            notificarActualizacionExterna();
        }
    }

    private void agregarSolicitudACola() {
        try {
            TipoOperacion tipo = obtenerTipoSeleccionado();
            Cuenta origen = obtenerCuentaSeleccionada(cmbCuentaOrigen);
            Cuenta destino = obtenerCuentaSeleccionada(cmbCuentaDestino);
            Integer idOrigen = origen != null ? origen.getIdCuenta() : null;
            Integer idDestino = destino != null ? destino.getIdCuenta() : null;
            String etiquetaOrigen = origen != null ? "Cuenta #" + origen.getIdCuenta() : "—";
            String etiquetaDestino = destino != null ? "Cuenta #" + destino.getIdCuenta() : "—";
            BigDecimal monto = controlador.parsearYValidarMonto(txtMonto.getText());

            controlador.agregarSolicitud(
                    tipo, idOrigen, etiquetaOrigen, idDestino, etiquetaDestino, monto);
            refrescarTablaSolicitudes();
            limpiarFormulario();
        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void quitarSolicitudSeleccionada() {
        int fila = tblSolicitudes.getSelectedRow();
        try {
            controlador.quitarSolicitud(fila);
            refrescarTablaSolicitudes();
        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void procesarSolicitudesEnHilos() {
        try {
            controlador.procesarEnHilos(new EventoProcesamiento() {
                @Override
                public void alCambiarBloqueo(boolean bloquear) {
                    establecerBloqueoControles(bloquear);
                }

                @Override
                public void alActualizarTabla() {
                    refrescarTablaSolicitudes();
                }

                @Override
                public void alFinalizar() {
                    refrescarTablaSolicitudes();
                    cargarCuentas();
                    notificarActualizacionExterna();
                }
            });
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void establecerBloqueoControles(boolean bloquear) {
        boolean habilitar = !bloquear;
        cmbTipoOperacion.setEnabled(habilitar);
        btnEjecutarOperacion.setEnabled(habilitar);
        btnAgregarSolicitud.setEnabled(habilitar);
        btnQuitarSolicitud.setEnabled(habilitar);
        btnProcesarSolicitudes.setEnabled(habilitar);
        txtMonto.setEnabled(habilitar);

        if (habilitar) {
            actualizarCamposSegunTipo();
        } else {
            cmbCuentaOrigen.setEnabled(false);
            cmbCuentaDestino.setEnabled(false);
            chkSimularError.setEnabled(false);
        }

        if (bloqueoExterno != null) {
            bloqueoExterno.cambiarEstado(bloquear);
        }
    }

    private void refrescarTablaSolicitudes() {
        DefaultTableModel modelo = (DefaultTableModel) tblSolicitudes.getModel();
        modelo.setRowCount(0);

        for (SolicitudOperacion s : controlador.getSolicitudes()) {
            modelo.addRow(new Object[]{
                s.getId(),
                s.getTipo(),
                s.getEtiquetaCuentaOrigen(),
                s.getEtiquetaCuentaDestino(),
                FormateadorMoneda.formatear(s.getMonto()),
                s.getEstado(),
                s.getResultado(),
                s.getNombreHilo()
            });
        }
    }

    private TipoOperacion obtenerTipoSeleccionado() {
        String seleccionado = (String) cmbTipoOperacion.getSelectedItem();
        return TipoOperacion.valueOf(seleccionado);
    }

    private Cuenta obtenerCuentaSeleccionada(javax.swing.JComboBox<String> combo) {
        int indice = combo.getSelectedIndex();
        if (indice <= 0 || indice - 1 >= cuentasActivas.size()) {
            return null;
        }
        return cuentasActivas.get(indice - 1);
    }

    private void limpiarFormulario() {
        txtMonto.setText("");
        chkSimularError.setSelected(false);
    }

    private void notificarActualizacionExterna() {
        if (alActualizarDatos != null) {
            alActualizarDatos.run();
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        pnlFormulario = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        cmbTipoOperacion = new javax.swing.JComboBox<>();
        chkSimularError = new javax.swing.JCheckBox();
        jLabel3 = new javax.swing.JLabel();
        cmbCuentaOrigen = new javax.swing.JComboBox<>();
        jLabel4 = new javax.swing.JLabel();
        cmbCuentaDestino = new javax.swing.JComboBox<>();
        jLabel5 = new javax.swing.JLabel();
        txtMonto = new javax.swing.JTextField();
        btnEjecutarOperacion = new javax.swing.JButton();
        btnAgregarSolicitud = new javax.swing.JButton();
        pnlSolicitudes = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblSolicitudes = new javax.swing.JTable();
        btnQuitarSolicitud = new javax.swing.JButton();
        btnProcesarSolicitudes = new javax.swing.JButton();

        setPreferredSize(new java.awt.Dimension(950, 700));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setText("OPERACIONES BANCARIAS");

        pnlFormulario.setBorder(javax.swing.BorderFactory.createTitledBorder("Datos de la operación"));

        jLabel2.setText("Tipo de operación:");

        cmbTipoOperacion.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "DEPOSITO", "RETIRO", "TRANSFERENCIA" }));

        chkSimularError.setText("Simular error en transferencia");

        jLabel3.setText("Cuenta de origen:");

        cmbCuentaOrigen.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccione una cuenta" }));

        jLabel4.setText("Cuenta de destino:");

        cmbCuentaDestino.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccione una cuenta" }));

        jLabel5.setText("Monto (₡):");

        btnEjecutarOperacion.setText("Ejecutar operación");

        btnAgregarSolicitud.setText("Agregar solicitud");

        javax.swing.GroupLayout pnlFormularioLayout = new javax.swing.GroupLayout(pnlFormulario);
        pnlFormulario.setLayout(pnlFormularioLayout);
        pnlFormularioLayout.setHorizontalGroup(
            pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormularioLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormularioLayout.createSequentialGroup()
                        .addComponent(btnEjecutarOperacion, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(btnAgregarSolicitud, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(pnlFormularioLayout.createSequentialGroup()
                        .addComponent(cmbTipoOperacion, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(30, 30, 30)
                        .addComponent(chkSimularError))
                    .addComponent(cmbCuentaOrigen, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbCuentaDestino, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtMonto, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(290, Short.MAX_VALUE))
        );
        pnlFormularioLayout.setVerticalGroup(
            pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormularioLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(cmbTipoOperacion, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkSimularError))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(cmbCuentaOrigen, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(cmbCuentaDestino, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(txtMonto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(pnlFormularioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnEjecutarOperacion)
                    .addComponent(btnAgregarSolicitud))
                .addContainerGap(16, Short.MAX_VALUE))
        );

        pnlSolicitudes.setBorder(javax.swing.BorderFactory.createTitledBorder("Cola de solicitudes"));

        tblSolicitudes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Tipo", "Origen", "Destino", "Monto", "Estado", "Resultado", "Hilo"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tblSolicitudes);

        btnQuitarSolicitud.setText("Quitar solicitud");

        btnProcesarSolicitudes.setText("Procesar solicitudes");

        javax.swing.GroupLayout pnlSolicitudesLayout = new javax.swing.GroupLayout(pnlSolicitudes);
        pnlSolicitudes.setLayout(pnlSolicitudesLayout);
        pnlSolicitudesLayout.setHorizontalGroup(
            pnlSolicitudesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSolicitudesLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlSolicitudesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1)
                    .addGroup(pnlSolicitudesLayout.createSequentialGroup()
                        .addComponent(btnQuitarSolicitud, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnProcesarSolicitudes, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(16, 16, 16))
        );
        pnlSolicitudesLayout.setVerticalGroup(
            pnlSolicitudesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSolicitudesLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 320, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlSolicitudesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnQuitarSolicitud)
                    .addComponent(btnProcesarSolicitudes))
                .addGap(14, 14, 14))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel1)
                    .addComponent(pnlFormulario, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(pnlSolicitudes, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(24, 24, 24))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(pnlFormulario, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(pnlSolicitudes, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAgregarSolicitud;
    private javax.swing.JButton btnEjecutarOperacion;
    private javax.swing.JButton btnProcesarSolicitudes;
    private javax.swing.JButton btnQuitarSolicitud;
    private javax.swing.JCheckBox chkSimularError;
    private javax.swing.JComboBox<String> cmbCuentaDestino;
    private javax.swing.JComboBox<String> cmbCuentaOrigen;
    private javax.swing.JComboBox<String> cmbTipoOperacion;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JPanel pnlFormulario;
    private javax.swing.JPanel pnlSolicitudes;
    private javax.swing.JTable tblSolicitudes;
    private javax.swing.JTextField txtMonto;
    // End of variables declaration//GEN-END:variables
}
