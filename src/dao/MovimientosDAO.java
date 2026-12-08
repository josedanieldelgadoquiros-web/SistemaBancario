/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import conexion.ConexionBD;
import modelo.Movimiento;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;


/**
 *
 * @author ElectrickS
 */
public class MovimientosDAO {
    
    public ArrayList<Movimiento> listarMovimientos(String numCuenta)
            throws SQLException {

        ArrayList<Movimiento> lista = new ArrayList<>();

        String sql = "SELECT m.*, "
                + "co.numero_cuenta AS numero_origen, "
                + "cd.numero_cuenta AS numero_destino "
                + "FROM movimientos m "
                + "LEFT JOIN cuentas co ON m.cuenta_origen=co.id_cuenta "
                + "LEFT JOIN cuentas cd ON m.cuenta_destino=cd.id_cuenta ";

        if (numCuenta != null && !numCuenta.trim().isEmpty()) {
            sql += "WHERE co.numero_cuenta=? OR cd.numero_cuenta=? ";
        }

        sql += "ORDER BY m.fecha DESC, m.id_movimiento DESC";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            if (numCuenta != null && !numCuenta.trim().isEmpty()) {
                consulta.setString(1, numCuenta);
                consulta.setString(2, numCuenta);
            }

            try (ResultSet resultado = consulta.executeQuery()) {

                while (resultado.next()) {

                    Movimiento movimiento = new Movimiento();

                    movimiento.setIdMovimiento(
                            resultado.getInt("id_movimiento"));

                    int origen = resultado.getInt("cuenta_origen");

                    if (!resultado.wasNull()) {
                        movimiento.setCuentaOrigen(origen);
                    }

                    int destino = resultado.getInt("cuenta_destino");

                    if (!resultado.wasNull()) {
                        movimiento.setCuentaDestino(destino);
                    }

                    movimiento.setTipo(resultado.getString("tipo"));
                    movimiento.setMonto(resultado.getBigDecimal("monto"));
                    movimiento.setEstado(resultado.getString("estado"));
                    movimiento.setDetalle(resultado.getString("detalle"));

                    movimiento.setNumeroOrigen(
                            resultado.getString("numero_origen"));

                    movimiento.setNumeroDestino(
                            resultado.getString("numero_destino"));

                    Timestamp fecha = resultado.getTimestamp("fecha");

                    if (fecha != null) {
                        movimiento.setFecha(fecha.toLocalDateTime());
                    }

                    lista.add(movimiento);
                }
            }
        }

        return lista;
    }
    
}
