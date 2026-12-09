package dao;

import conexion.ConexionBD;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class OperacionBancariaDAO {

    private static final BigDecimal MAX_SALDO = new BigDecimal("9999999999999.99");
    private static final String SQL_BLOQUEAR_CUENTA
            = "SELECT saldo, estado FROM cuentas WHERE id_cuenta = ? FOR UPDATE";
    private static final String SQL_REGISTRAR_MOVIMIENTO
            = "{CALL sp_registrar_movimiento(?, ?, ?, ?, ?, ?)}";

    public String depositar(int idCuentaDestino, BigDecimal monto) throws SQLException {
        validarMonto(monto);
        Connection con = null;
        try {
            con = ConexionBD.conectar();
            con.setAutoCommit(false);

            CuentaBloqueada destino = bloquearCuenta(con, idCuentaDestino);
            if (destino == null) {
                con.rollback();
                return "RECHAZADA:La cuenta destino no existe.";
            }
            if (!"ACTIVA".equals(destino.estado)) {
                registrarMovimiento(con, null, idCuentaDestino, "DEPOSITO", monto,
                        "RECHAZADO", "La cuenta destino está cerrada.");
                con.commit();
                return "RECHAZADA:La cuenta destino está cerrada.";
            }

            BigDecimal nuevoSaldo = destino.saldo.add(monto);
            if (nuevoSaldo.compareTo(MAX_SALDO) > 0) {
                registrarMovimiento(con, null, idCuentaDestino, "DEPOSITO", monto,
                        "RECHAZADO", "El saldo superaría el máximo permitido.");
                con.commit();
                return "RECHAZADA:El saldo superaría el máximo permitido.";
            }

            actualizarSaldo(con, idCuentaDestino, destino.saldo, nuevoSaldo);
            registrarMovimiento(con, null, idCuentaDestino, "DEPOSITO", monto,
                    "APLICADO", "Depósito bancario.");
            con.commit();
            return "APLICADA:Depósito aplicado correctamente.";
        } catch (SQLException e) {
            rollbackSeguro(con);
            throw e;
        } finally {
            cerrarConexion(con);
        }
    }

    public String retirar(int idCuentaOrigen, BigDecimal monto) throws SQLException {
        validarMonto(monto);
        Connection con = null;
        try {
            con = ConexionBD.conectar();
            con.setAutoCommit(false);

            CuentaBloqueada origen = bloquearCuenta(con, idCuentaOrigen);
            if (origen == null) {
                con.rollback();
                return "RECHAZADA:La cuenta origen no existe.";
            }
            if (!"ACTIVA".equals(origen.estado)) {
                registrarMovimiento(con, idCuentaOrigen, null, "RETIRO", monto,
                        "RECHAZADO", "La cuenta origen está cerrada.");
                con.commit();
                return "RECHAZADA:La cuenta origen está cerrada.";
            }
            if (origen.saldo.compareTo(monto) < 0) {
                registrarMovimiento(con, idCuentaOrigen, null, "RETIRO", monto,
                        "RECHAZADO", "Saldo insuficiente.");
                con.commit();
                return "RECHAZADA:Saldo insuficiente en la cuenta origen.";
            }

            BigDecimal nuevoSaldo = origen.saldo.subtract(monto);
            actualizarSaldo(con, idCuentaOrigen, origen.saldo, nuevoSaldo);
            registrarMovimiento(con, idCuentaOrigen, null, "RETIRO", monto,
                    "APLICADO", "Retiro bancario.");
            con.commit();
            return "APLICADA:Retiro aplicado correctamente.";
        } catch (SQLException e) {
            rollbackSeguro(con);
            throw e;
        } finally {
            cerrarConexion(con);
        }
    }

    public String transferir(int idCuentaOrigen, int idCuentaDestino,
            BigDecimal monto, boolean simularError) throws SQLException {
        validarMonto(monto);
        if (idCuentaOrigen == idCuentaDestino) {
            return "RECHAZADA:Las cuentas deben ser diferentes.";
        }

        int primero = Math.min(idCuentaOrigen, idCuentaDestino);
        int segundo = Math.max(idCuentaOrigen, idCuentaDestino);
        Connection con = null;
        try {
            con = ConexionBD.conectar();
            con.setAutoCommit(false);
            CuentaBloqueada cuentaPrimera = bloquearCuenta(con, primero);
            CuentaBloqueada cuentaSegunda = bloquearCuenta(con, segundo);
            CuentaBloqueada origen = idCuentaOrigen == primero ? cuentaPrimera : cuentaSegunda;
            CuentaBloqueada destino = idCuentaDestino == primero ? cuentaPrimera : cuentaSegunda;

            if (origen == null || destino == null) {
                con.rollback();
                return "RECHAZADA:No se encontró una de las cuentas.";
            }
            if (!"ACTIVA".equals(origen.estado) || !"ACTIVA".equals(destino.estado)) {
                registrarMovimiento(con, idCuentaOrigen, idCuentaDestino, "TRANSFERENCIA", monto,
                        "RECHAZADO", "Una de las cuentas está cerrada.");
                con.commit();
                return "RECHAZADA:Una de las cuentas está cerrada.";
            }
            if (origen.saldo.compareTo(monto) < 0) {
                registrarMovimiento(con, idCuentaOrigen, idCuentaDestino, "TRANSFERENCIA", monto,
                        "RECHAZADO", "Saldo insuficiente en la cuenta origen.");
                con.commit();
                return "RECHAZADA:Saldo insuficiente en la cuenta origen.";
            }

            BigDecimal saldoOrigenNuevo = origen.saldo.subtract(monto);
            BigDecimal saldoDestinoNuevo = destino.saldo.add(monto);
            if (saldoDestinoNuevo.compareTo(MAX_SALDO) > 0) {
                registrarMovimiento(con, idCuentaOrigen, idCuentaDestino, "TRANSFERENCIA", monto,
                        "RECHAZADO", "El saldo destino superaría el máximo permitido.");
                con.commit();
                return "RECHAZADA:El saldo destino superaría el máximo permitido.";
            }

            actualizarSaldo(con, idCuentaOrigen, origen.saldo, saldoOrigenNuevo);
            if (simularError) {
                throw new SQLException("Error simulado durante la transferencia.");
            }
            actualizarSaldo(con, idCuentaDestino, destino.saldo, saldoDestinoNuevo);
            registrarMovimiento(con, idCuentaOrigen, idCuentaDestino, "TRANSFERENCIA", monto,
                    "APLICADO", "Transferencia bancaria.");
            con.commit();
            return "APLICADA:Transferencia aplicada correctamente.";
        } catch (SQLException e) {
            rollbackSeguro(con);
            throw e;
        } finally {
            cerrarConexion(con);
        }
    }

    private CuentaBloqueada bloquearCuenta(Connection con, int idCuenta) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR_CUENTA)) {
            ps.setInt(1, idCuenta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new CuentaBloqueada(rs.getBigDecimal("saldo"), rs.getString("estado"));
                }
            }
        }
        return null;
    }

    private void actualizarSaldo(Connection con, int idCuenta, BigDecimal saldoAnterior,
            BigDecimal saldoNuevo) throws SQLException {
        String sql = "UPDATE cuentas SET saldo = ? "
                + "WHERE id_cuenta = ? AND estado = 'ACTIVA' AND saldo = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, saldoNuevo);
            ps.setInt(2, idCuenta);
            ps.setBigDecimal(3, saldoAnterior);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se pudo actualizar el saldo de la cuenta " + idCuenta + ".");
            }
        }
    }

    private void registrarMovimiento(Connection con, Integer cuentaOrigen, Integer cuentaDestino,
            String tipo, BigDecimal monto, String estado, String detalle) throws SQLException {
        try (CallableStatement cs = con.prepareCall(SQL_REGISTRAR_MOVIMIENTO)) {
            if (cuentaOrigen == null) {
                cs.setNull(1, Types.INTEGER);
            } else {
                cs.setInt(1, cuentaOrigen);
            }
            if (cuentaDestino == null) {
                cs.setNull(2, Types.INTEGER);
            } else {
                cs.setInt(2, cuentaDestino);
            }
            cs.setString(3, tipo);
            cs.setBigDecimal(4, monto);
            cs.setString(5, estado);
            cs.setString(6, detalle);
            cs.execute();
        }
    }

    private void validarMonto(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0
                || monto.compareTo(MAX_SALDO) > 0
                || monto.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El monto debe ser positivo, tener máximo dos decimales y no superar el límite permitido.");
        }
    }

    private void rollbackSeguro(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void cerrarConexion(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private static class CuentaBloqueada {
        private final BigDecimal saldo;
        private final String estado;

        private CuentaBloqueada(BigDecimal saldo, String estado) {
            this.saldo = saldo;
            this.estado = estado;
        }
    }
}
