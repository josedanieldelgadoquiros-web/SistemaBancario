/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package principal;

import conexion.ConexionBD;
import java.sql.Connection;
import java.sql.SQLException;
import vista.FrmPrincipal;

/**
 *
 * @author ElectrickS
 */
public class Principal {
    
    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new FrmPrincipal().setVisible(true));

        try (Connection con = ConexionBD.conectar()) {

            System.out.println("Conexión exitosa.");

            System.out.println(
                    "Base de datos: " + con.getCatalog());

        } catch (SQLException e) {

            System.out.println(
                    "Error de conexión: " + e.getMessage());

            System.out.println(
                    "SQLState: " + e.getSQLState());

            System.out.println(
                    "Código de error: " + e.getErrorCode());
        }
    }
    
}
