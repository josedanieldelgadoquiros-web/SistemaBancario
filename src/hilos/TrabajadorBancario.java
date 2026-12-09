/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package hilos;

import dao.OperacionBancariaDAO;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import modelo.SolicitudOperacion;
import modelo.TipoOperacion;

/**
 *
 * @author MarcoR
 */
public class TrabajadorBancario implements Runnable {

    private final ConcurrentLinkedQueue<SolicitudOperacion> cola;
    private final OperacionBancariaDAO dao;
    private final CountDownLatch inicio;
    private final Runnable refrescarTabla;

    public TrabajadorBancario(ConcurrentLinkedQueue<SolicitudOperacion> cola,
            OperacionBancariaDAO dao, CountDownLatch inicio, Runnable refrescarTabla) {
        this.cola = cola;
        this.dao = dao;
        this.inicio = inicio;
        this.refrescarTabla = refrescarTabla;
    }

    @Override
    public void run() {
        String nombreHilo = Thread.currentThread().getName();
        SolicitudOperacion solicitud;

        while ((solicitud = cola.poll()) != null) {
            solicitud.setEstado(SolicitudOperacion.ESTADO_PROCESANDO);
            solicitud.setNombreHilo(nombreHilo);
            refrescarUI();

            if (!esperarInicio(solicitud)) {
                break;
            }

            try {
                String resultado;
                if (solicitud.getTipo() == TipoOperacion.DEPOSITO) {
                    resultado = dao.depositar(
                            solicitud.getIdCuentaDestino(), solicitud.getMonto());
                } else if (solicitud.getTipo() == TipoOperacion.RETIRO) {
                    resultado = dao.retirar(
                            solicitud.getIdCuentaOrigen(), solicitud.getMonto());
                } else {
                    resultado = dao.transferir(
                            solicitud.getIdCuentaOrigen(), solicitud.getIdCuentaDestino(),
                            solicitud.getMonto(), solicitud.isSimularError());
                }

                if (resultado != null && resultado.startsWith("APLICADA:")) {
                    solicitud.setEstado(SolicitudOperacion.ESTADO_APLICADA);
                    solicitud.setResultado(resultado.substring("APLICADA:".length()));
                } else if (resultado != null && resultado.startsWith("RECHAZADA:")) {
                    solicitud.setEstado(SolicitudOperacion.ESTADO_RECHAZADA);
                    solicitud.setResultado(resultado.substring("RECHAZADA:".length()));
                } else {
                    solicitud.setEstado(SolicitudOperacion.ESTADO_ERROR);
                    solicitud.setResultado(resultado != null ? resultado : "Respuesta vacía del servidor.");
                }
            } catch (SQLException | IllegalArgumentException e) {
                solicitud.setEstado(SolicitudOperacion.ESTADO_ERROR);
                solicitud.setResultado(e.getMessage() == null
                        ? "No fue posible procesar la solicitud." : e.getMessage());
            } finally {
                refrescarUI();
            }
        }
    }

    private boolean esperarInicio(SolicitudOperacion solicitud) {
        if (inicio == null) {
            return true;
        }

        try {
            inicio.countDown();
            if (!inicio.await(5, TimeUnit.SECONDS)) {
                solicitud.setEstado(SolicitudOperacion.ESTADO_ERROR);
                solicitud.setResultado("No fue posible coordinar el inicio de los hilos.");
                refrescarUI();
                return false;
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            solicitud.setEstado(SolicitudOperacion.ESTADO_ERROR);
            solicitud.setResultado("El hilo fue interrumpido antes de iniciar la transacción.");
            refrescarUI();
            return false;
        }
    }

    private void refrescarUI() {
        if (refrescarTabla != null) {
            SwingUtilities.invokeLater(refrescarTabla);
        }
    }
}
