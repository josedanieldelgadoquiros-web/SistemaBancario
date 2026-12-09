package controlador;

import dao.OperacionBancariaDAO;
import dao.CuentaDAO;
import hilos.TrabajadorBancario;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import javax.swing.SwingUtilities;
import modelo.SolicitudOperacion;
import modelo.TipoOperacion;
import modelo.Cuenta;

public class OperacionControlador {

    public interface EventoProcesamiento {
        void alCambiarBloqueo(boolean bloquear);
        void alActualizarTabla();
        void alFinalizar();
    }

    private static final BigDecimal MAX_MONTO = new BigDecimal("9999999999999.99");

    private final OperacionBancariaDAO dao = new OperacionBancariaDAO();
    private final CuentaDAO cuentaDAO = new CuentaDAO();
    private final List<SolicitudOperacion> solicitudes = new ArrayList<>();
    private int consecutivo = 1;
    private boolean procesando = false;

    public List<Cuenta> listarCuentasActivas() throws SQLException {
        return cuentaDAO.listarActivas();
    }

    public BigDecimal parsearYValidarMonto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Ingrese un monto.");
        }
        String limpio = texto.replace("₡", "").replace(",", "").trim();
        BigDecimal monto;
        try {
            monto = new BigDecimal(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Monto inválido.");
        }
        validarMonto(monto);
        return monto;
    }

    public synchronized String ejecutarOperacion(TipoOperacion tipo, Integer idOrigen,
            Integer idDestino, BigDecimal monto, boolean simularError) throws SQLException {
        asegurarNoProcesando();
        validarCuentas(tipo, idOrigen, idDestino);
        validarMonto(monto);

        if (tipo == TipoOperacion.DEPOSITO) {
            return dao.depositar(idDestino, monto);
        } else if (tipo == TipoOperacion.RETIRO) {
            return dao.retirar(idOrigen, monto);
        } else if (tipo == TipoOperacion.TRANSFERENCIA) {
            return dao.transferir(idOrigen, idDestino, monto, simularError);
        } else {
            throw new IllegalArgumentException("Seleccione un tipo de operación válido.");
        }
    }

    public synchronized String ejecutarOperacion(TipoOperacion tipo, Cuenta origen,
            Cuenta destino, String textoMonto, boolean simularError) throws SQLException {
        return ejecutarOperacion(
                tipo,
                obtenerIdCuenta(origen),
                obtenerIdCuenta(destino),
                parsearYValidarMonto(textoMonto),
                simularError
        );
    }

    public synchronized SolicitudOperacion agregarSolicitud(TipoOperacion tipo, Integer idOrigen,
            String etiquetaOrigen, Integer idDestino, String etiquetaDestino, BigDecimal monto) {
        return agregarSolicitud(tipo, idOrigen, etiquetaOrigen, idDestino,
                etiquetaDestino, monto, false);
    }

    public synchronized SolicitudOperacion agregarSolicitud(TipoOperacion tipo, Integer idOrigen,
            String etiquetaOrigen, Integer idDestino, String etiquetaDestino,
            BigDecimal monto, boolean simularError) {
        asegurarNoProcesando();
        validarCuentas(tipo, idOrigen, idDestino);
        validarMonto(monto);

        SolicitudOperacion solicitud = new SolicitudOperacion(
                consecutivo++, tipo, idOrigen, etiquetaOrigen,
                idDestino, etiquetaDestino, monto,
                tipo == TipoOperacion.TRANSFERENCIA && simularError);
        solicitudes.add(solicitud);
        return solicitud;
    }

    public synchronized SolicitudOperacion agregarSolicitud(TipoOperacion tipo,
            Cuenta origen, Cuenta destino, String textoMonto, boolean simularError) {
        return agregarSolicitud(
                tipo,
                obtenerIdCuenta(origen),
                crearEtiquetaCuenta(origen),
                obtenerIdCuenta(destino),
                crearEtiquetaCuenta(destino),
                parsearYValidarMonto(textoMonto),
                simularError
        );
    }

    public synchronized void quitarSolicitud(int fila) {
        asegurarNoProcesando();
        if (fila < 0 || fila >= solicitudes.size()) {
            throw new IllegalArgumentException("Seleccione una solicitud.");
        }
        if (!solicitudes.get(fila).esPendiente()) {
            throw new IllegalStateException("Solo puede quitar solicitudes pendientes.");
        }
        solicitudes.remove(fila);
    }

    public synchronized List<SolicitudOperacion> getSolicitudes() {
        return Collections.unmodifiableList(new ArrayList<>(solicitudes));
    }

    public synchronized void procesarEnHilos(final EventoProcesamiento evento) {
        asegurarNoProcesando();

        ConcurrentLinkedQueue<SolicitudOperacion> cola = new ConcurrentLinkedQueue<>();
        for (SolicitudOperacion solicitud : solicitudes) {
            if (solicitud.esPendiente()) {
                cola.add(solicitud);
            }
        }
        if (cola.isEmpty()) {
            throw new IllegalStateException("No hay solicitudes pendientes.");
        }

        boolean coordinarRetiros = sonDosRetirosIguales(cola);
        CountDownLatch inicio = coordinarRetiros ? new CountDownLatch(2) : null;
        procesando = true;
        notificarBloqueo(evento, true);

        Runnable refrescarTabla = new Runnable() {
            @Override
            public void run() {
                if (evento != null) {
                    evento.alActualizarTabla();
                }
            }
        };

        final Thread h1 = new Thread(
                new TrabajadorBancario(cola, dao, inicio, refrescarTabla), "Hilo 1");
        final Thread h2 = new Thread(
                new TrabajadorBancario(cola, dao, inicio, refrescarTabla), "Hilo 2");

        Thread coordinador = new Thread(new Runnable() {
            @Override
            public void run() {
                boolean interrumpido = false;
                try {
                    h1.start();
                    h2.start();
                    while (h1.isAlive() || h2.isAlive()) {
                        try {
                            h1.join();
                            h2.join();
                        } catch (InterruptedException e) {
                            interrumpido = true;
                        }
                    }
                } finally {
                    if (interrumpido) {
                        Thread.currentThread().interrupt();
                    }
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            finalizarProcesamiento(evento);
                        }
                    });
                }
            }
        }, "Coordinador de operaciones");

        coordinador.setDaemon(true);
        coordinador.start();
    }

    private synchronized void finalizarProcesamiento(EventoProcesamiento evento) {
        procesando = false;
        if (evento != null) {
            evento.alFinalizar();
            evento.alCambiarBloqueo(false);
        }
    }

    public synchronized boolean estaProcesando() {
        return procesando;
    }

    private boolean sonDosRetirosIguales(ConcurrentLinkedQueue<SolicitudOperacion> cola) {
        if (cola.size() != 2) {
            return false;
        }
        SolicitudOperacion primera = null;
        SolicitudOperacion segunda = null;
        for (SolicitudOperacion s : cola) {
            if (primera == null) {
                primera = s;
            } else {
                segunda = s;
            }
        }
        return primera != null && segunda != null
                && primera.getTipo() == TipoOperacion.RETIRO
                && segunda.getTipo() == TipoOperacion.RETIRO
                && primera.getIdCuentaOrigen().equals(segunda.getIdCuentaOrigen())
                && primera.getMonto().compareTo(segunda.getMonto()) == 0;
    }

    private void validarCuentas(TipoOperacion tipo, Integer idOrigen, Integer idDestino) {
        if (tipo == null) {
            throw new IllegalArgumentException("Seleccione un tipo de operación.");
        }
        if (tipo == TipoOperacion.DEPOSITO) {
            validarId(idDestino, "destino");
        } else if (tipo == TipoOperacion.RETIRO) {
            validarId(idOrigen, "origen");
        } else if (tipo == TipoOperacion.TRANSFERENCIA) {
            validarId(idOrigen, "origen");
            validarId(idDestino, "destino");
            if (idOrigen.equals(idDestino)) {
                throw new IllegalArgumentException("Las cuentas deben ser diferentes.");
            }
        }
    }

    private void validarId(Integer id, String lado) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Seleccione una cuenta " + lado + " válida.");
        }
    }

    private Integer obtenerIdCuenta(Cuenta cuenta) {
        return cuenta == null ? null : cuenta.getIdCuenta();
    }

    private String crearEtiquetaCuenta(Cuenta cuenta) {
        return cuenta == null ? "—" : "Cuenta #" + cuenta.getIdCuenta();
    }

    private void validarMonto(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0
                || monto.compareTo(MAX_MONTO) > 0
                || monto.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "El monto debe ser positivo, tener máximo dos decimales y no superar ₡9.999.999.999.999,99.");
        }
    }

    private void asegurarNoProcesando() {
        if (procesando) {
            throw new IllegalStateException("Espere a que termine el procesamiento de solicitudes.");
        }
    }

    private void notificarBloqueo(final EventoProcesamiento evento, final boolean bloquear) {
        if (evento == null) {
            return;
        }
        if (SwingUtilities.isEventDispatchThread()) {
            evento.alCambiarBloqueo(bloquear);
        } else {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    evento.alCambiarBloqueo(bloquear);
                }
            });
        }
    }
}
