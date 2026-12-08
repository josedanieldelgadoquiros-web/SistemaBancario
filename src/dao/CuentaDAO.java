/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import conexion.ConexionBD;
import modelo.Cuenta;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.sql.Timestamp;
import java.util.ArrayList;

/**
 *
 * @author ElectrickS
 */
public class CuentaDAO {
    
    public int crearCuenta(int idCliente) throws SQLException {

        String sql = "{CALL sp_crear_cuenta(?, ?)}";

        try (Connection conexion = ConexionBD.conectar();
             CallableStatement consulta = conexion.prepareCall(sql)) {

            consulta.setInt(1, idCliente);
            consulta.registerOutParameter(2, Types.INTEGER);

            consulta.execute();

            return consulta.getInt(2);
        }
    }

    public ArrayList<Cuenta> listarTodas() throws SQLException {

        ArrayList<Cuenta> lista = new ArrayList<>();

        String sql = "SELECT c.*, cl.nombre AS nombre_cliente "
                + "FROM cuentas c "
                + "INNER JOIN clientes cl ON c.id_cliente=cl.id_cliente "
                + "ORDER BY c.id_cuenta";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {

                Cuenta cuenta = new Cuenta();

                cuenta.setIdCuenta(resultado.getInt("id_cuenta"));
                cuenta.setIdCliente(resultado.getInt("id_cliente"));
                cuenta.setNumeroCuenta(resultado.getString("numero_cuenta"));
                cuenta.setSaldo(resultado.getBigDecimal("saldo"));
                cuenta.setEstado(resultado.getString("estado"));
                cuenta.setNombreCliente(resultado.getString("nombre_cliente"));

                Timestamp fecha = resultado.getTimestamp("fecha_apertura");

                if (fecha != null) {
                    cuenta.setFechaApertura(fecha.toLocalDateTime());
                }

                lista.add(cuenta);
            }
        }

        return lista;
    }

    public ArrayList<Cuenta> listarPorCliente(int idCliente)
            throws SQLException {

        ArrayList<Cuenta> lista = new ArrayList<>();

        String sql = "SELECT c.*, cl.nombre AS nombre_cliente "
                + "FROM cuentas c "
                + "INNER JOIN clientes cl ON c.id_cliente=cl.id_cliente "
                + "WHERE c.id_cliente=? ORDER BY c.id_cuenta";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setInt(1, idCliente);

            try (ResultSet resultado = consulta.executeQuery()) {

                while (resultado.next()) {

                    Cuenta cuenta = new Cuenta();

                    cuenta.setIdCuenta(resultado.getInt("id_cuenta"));
                    cuenta.setIdCliente(resultado.getInt("id_cliente"));
                    cuenta.setNumeroCuenta(resultado.getString("numero_cuenta"));
                    cuenta.setSaldo(resultado.getBigDecimal("saldo"));
                    cuenta.setEstado(resultado.getString("estado"));
                    cuenta.setNombreCliente(resultado.getString("nombre_cliente"));

                    Timestamp fecha = resultado.getTimestamp("fecha_apertura");

                    if (fecha != null) {
                        cuenta.setFechaApertura(fecha.toLocalDateTime());
                    }

                    lista.add(cuenta);
                }
            }
        }

        return lista;
    }

    public ArrayList<Cuenta> listarActivas() throws SQLException {

        ArrayList<Cuenta> lista = new ArrayList<>();

        String sql = "SELECT c.*, cl.nombre AS nombre_cliente "
                + "FROM cuentas c "
                + "INNER JOIN clientes cl ON c.id_cliente=cl.id_cliente "
                + "WHERE c.estado='ACTIVA' ORDER BY c.id_cuenta";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {

                Cuenta cuenta = new Cuenta();

                cuenta.setIdCuenta(resultado.getInt("id_cuenta"));
                cuenta.setIdCliente(resultado.getInt("id_cliente"));
                cuenta.setNumeroCuenta(resultado.getString("numero_cuenta"));
                cuenta.setSaldo(resultado.getBigDecimal("saldo"));
                cuenta.setEstado(resultado.getString("estado"));
                cuenta.setNombreCliente(resultado.getString("nombre_cliente"));

                Timestamp fecha = resultado.getTimestamp("fecha_apertura");

                if (fecha != null) {
                    cuenta.setFechaApertura(fecha.toLocalDateTime());
                }

                lista.add(cuenta);
            }
        }

        return lista;
    }

    public boolean cerrarCuenta(int idCuenta) throws SQLException {

        String sql = "UPDATE cuentas SET estado='CERRADA' "
                + "WHERE id_cuenta=? AND saldo=0 AND estado='ACTIVA'";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setInt(1, idCuenta);

            return consulta.executeUpdate() == 1;
        }
    }
    
}
