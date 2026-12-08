/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import conexion.ConexionBD;
import modelo.Cliente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 *
 * @author ElectrickS
 */
public class ClienteDAO {
     public boolean registrar(Cliente cliente) throws SQLException {

        String sql = "INSERT INTO clientes "
                + "(identificacion, nombre, telefono, correo) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, cliente.getIdentificacion());
            consulta.setString(2, cliente.getNombre());
            consulta.setString(3, cliente.getTelefono());
            consulta.setString(4, cliente.getCorreo());

            return consulta.executeUpdate() > 0;
        }
    }

    public ArrayList<Cliente> listarTodos() throws SQLException {

        ArrayList<Cliente> lista = new ArrayList<>();

        String sql = "SELECT * FROM clientes ORDER BY id_cliente";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {

                Cliente cliente = new Cliente();

                cliente.setIdCliente(resultado.getInt("id_cliente"));
                cliente.setIdentificacion(resultado.getString("identificacion"));
                cliente.setNombre(resultado.getString("nombre"));
                cliente.setTelefono(resultado.getString("telefono"));
                cliente.setCorreo(resultado.getString("correo"));

                lista.add(cliente);
            }
        }

        return lista;
    }

    public ArrayList<Cliente> buscarPorNombreOId(String texto)
            throws SQLException {

        ArrayList<Cliente> lista = new ArrayList<>();

        String sql = "SELECT * FROM clientes "
                + "WHERE nombre LIKE ? OR identificacion LIKE ? "
                + "ORDER BY id_cliente";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, "%" + texto + "%");
            consulta.setString(2, "%" + texto + "%");

            try (ResultSet resultado = consulta.executeQuery()) {

                while (resultado.next()) {

                    Cliente cliente = new Cliente();

                    cliente.setIdCliente(resultado.getInt("id_cliente"));
                    cliente.setIdentificacion(resultado.getString("identificacion"));
                    cliente.setNombre(resultado.getString("nombre"));
                    cliente.setTelefono(resultado.getString("telefono"));
                    cliente.setCorreo(resultado.getString("correo"));

                    lista.add(cliente);
                }
            }
        }

        return lista;
    }

    public boolean actualizar(Cliente cliente) throws SQLException {

        String sql = "UPDATE clientes SET identificacion=?, "
                + "nombre=?, telefono=?, correo=? WHERE id_cliente=?";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, cliente.getIdentificacion());
            consulta.setString(2, cliente.getNombre());
            consulta.setString(3, cliente.getTelefono());
            consulta.setString(4, cliente.getCorreo());
            consulta.setInt(5, cliente.getIdCliente());

            return consulta.executeUpdate() > 0;
        }
    }

    public boolean tieneCuentasAsociadas(int idCliente)
            throws SQLException {

        String sql = "SELECT id_cuenta FROM cuentas WHERE id_cliente=?";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setInt(1, idCliente);

            try (ResultSet resultado = consulta.executeQuery()) {
                return resultado.next();
            }
        }
    }

    public boolean eliminar(int idCliente) throws SQLException {

        String sql = "DELETE FROM clientes WHERE id_cliente=? "
                + "AND NOT EXISTS "
                + "(SELECT * FROM cuentas WHERE cuentas.id_cliente=clientes.id_cliente)";

        try (Connection conexion = ConexionBD.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setInt(1, idCliente);

            return consulta.executeUpdate() > 0;
        }
    }
    
}
