/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controlador;

import dao.MovimientosDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import modelo.Movimiento;

/**
 *
 * @author ElectrickS
 */
public class HistorialControlador {
    
     private final MovimientosDAO movimientosDAO = new MovimientosDAO();

    public ArrayList<Movimiento> listarMovimientos(String numeroCuenta)
            throws SQLException {
        return movimientosDAO.listarMovimientos(numeroCuenta);
    }
    
    
    
}
