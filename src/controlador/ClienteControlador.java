/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controlador;


import dao.ClienteDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import modelo.Cliente;
/**
 *
 * @author ElectrickS
 */
public class ClienteControlador {
    
     private final ClienteDAO clienteDAO = new ClienteDAO();

    public ArrayList<Cliente> listarClientes() throws SQLException {
        return clienteDAO.listarTodos();
    }

    public ArrayList<Cliente> buscarClientes(String texto) throws SQLException {
        if (texto == null || texto.trim().isEmpty()) {
            return listarClientes();
        }

        return clienteDAO.buscarPorNombreOId(texto.trim());
    }

    public boolean registrarCliente(Cliente cliente) throws SQLException {
        validarCliente(cliente);
        return clienteDAO.registrar(cliente);
    }

    public boolean modificarCliente(Cliente cliente) throws SQLException {
        validarCliente(cliente);
        return clienteDAO.actualizar(cliente);
    }

    public boolean eliminarCliente(int idCliente) throws SQLException {
        return clienteDAO.eliminar(idCliente);
    }

    private void validarCliente(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("No se recibieron los datos del cliente.");
        }

        if (cliente.getIdentificacion() == null
                || cliente.getIdentificacion().trim().isEmpty()) {
            throw new IllegalArgumentException("Escribe la identificación.");
        }

        if (cliente.getNombre() == null
                || cliente.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("Escribe el nombre.");
        }

        if (cliente.getTelefono() == null
                || cliente.getTelefono().trim().isEmpty()) {
            throw new IllegalArgumentException("Escribe el teléfono.");
        }

        if (cliente.getCorreo() == null
                || cliente.getCorreo().trim().isEmpty()) {
            throw new IllegalArgumentException("Escribe el correo electrónico.");
        }
        
        String correo = cliente.getCorreo().trim();

         if (!correo.contains("@") || !correo.substring(correo.indexOf("@")).contains(".")) {
             
            throw new IllegalArgumentException("Escribe un correo válido.");
             }
    }
    
}
