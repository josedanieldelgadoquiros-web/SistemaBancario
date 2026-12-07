/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


/**
 *
 * @author ElectrickS
 */
public class ConexionBD {
    
    private static final String URL =
            "jdbc:mysql://localhost:3306/sistema_bancario"
            + "?sslMode=DISABLED"
            + "&allowPublicKeyRetrieval=true";

    private static final String USER = "usuario_banco";

    private static final String PASSWORD = "Banco2026";

    public static Connection conectar() throws SQLException {

        try {

            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (ClassNotFoundException e) {

            throw new SQLException(
                    "No se encontró el controlador JDBC.", e);
        }

        return DriverManager.getConnection(
                URL, USER, PASSWORD);
    }
    
}
