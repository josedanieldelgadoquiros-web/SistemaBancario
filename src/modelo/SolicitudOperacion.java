/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package modelo;

import java.math.BigDecimal;

/**
 *
 * @author MarcoR
 */
public class SolicitudOperacion {
    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_PROCESANDO = "PROCESANDO";
    public static final String ESTADO_APLICADA = "APLICADA";
    public static final String ESTADO_RECHAZADA = "RECHAZADA";
    public static final String ESTADO_ERROR = "ERROR";

    private final int id;
    private final TipoOperacion tipo;
    private final Integer idCuentaOrigen;
    private final String etiquetaCuentaOrigen;
    private final Integer idCuentaDestino;
    private final String etiquetaCuentaDestino;
    private final BigDecimal monto;
    private final boolean simularError;

    private volatile String estado;
    private volatile String resultado;
    private volatile String nombreHilo;

    public SolicitudOperacion(
            int id,
            TipoOperacion tipo,
            Integer idCuentaOrigen,
            String etiquetaCuentaOrigen,
            Integer idCuentaDestino,
            String etiquetaCuentaDestino,
            BigDecimal monto,
            boolean simularError) {
        this.id = id;
        this.tipo = tipo;
        this.idCuentaOrigen = idCuentaOrigen;
        this.etiquetaCuentaOrigen = etiquetaCuentaOrigen != null ? etiquetaCuentaOrigen : "—";
        this.idCuentaDestino = idCuentaDestino;
        this.etiquetaCuentaDestino = etiquetaCuentaDestino != null ? etiquetaCuentaDestino : "—";
        this.monto = monto;
        this.simularError = simularError;
        this.estado = ESTADO_PENDIENTE;
        this.resultado = "En espera de procesamiento";
        this.nombreHilo = "—";
    }

    public int getId() {
        return id;
    }

    public TipoOperacion getTipo() {
        return tipo;
    }

    public Integer getIdCuentaOrigen() {
        return idCuentaOrigen;
    }

    public String getEtiquetaCuentaOrigen() {
        return etiquetaCuentaOrigen;
    }

    public Integer getIdCuentaDestino() {
        return idCuentaDestino;
    }

    public String getEtiquetaCuentaDestino() {
        return etiquetaCuentaDestino;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public boolean isSimularError() {
        return simularError;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getResultado() {
        return resultado;
    }

    public void setResultado(String resultado) {
        this.resultado = resultado;
    }

    public String getNombreHilo() {
        return nombreHilo;
    }

    public void setNombreHilo(String nombreHilo) {
        this.nombreHilo = nombreHilo;
    }

    public boolean esPendiente() {
        return ESTADO_PENDIENTE.equals(this.estado);
    }
}
