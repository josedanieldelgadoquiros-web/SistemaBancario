/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controlador;

import dao.ClienteDAO;
import dao.CuentaDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import modelo.Cliente;
import modelo.Cuenta;

/**
 *
 * @author ElectrickS
 */
public class CuentaControlador {
    
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final CuentaDAO cuentaDAO = new CuentaDAO();

    public ArrayList<Cliente> listarClientes() throws SQLException {
        return clienteDAO.listarTodos();
    }

    public ArrayList<Cuenta> listarCuentasDeCliente(int idCliente)
            throws SQLException {
        return cuentaDAO.listarPorCliente(idCliente);
    }

    public ArrayList<Cuenta> listarTodasLasCuentas() throws SQLException {
        return cuentaDAO.listarTodas();
    }

    public int crearCuenta(int idCliente) throws SQLException {
        if (idCliente <= 0) {
            throw new IllegalArgumentException("Selecciona un cliente.");
        }

        return cuentaDAO.crearCuenta(idCliente);
    }

    public boolean cerrarCuenta(int idCuenta) throws SQLException {
        if (idCuenta <= 0) {
            throw new IllegalArgumentException("Selecciona una cuenta.");
        }

        return cuentaDAO.cerrarCuenta(idCuenta);
    }
}
    

