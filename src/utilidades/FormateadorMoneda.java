/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package utilidades;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Currency;

/**
 *
 * @author ElectrickS
 */
public class FormateadorMoneda {
    
     public static String formatear(BigDecimal monto) {

        NumberFormat formato =
                NumberFormat.getCurrencyInstance(
                        new Locale("es", "CR"));

        formato.setCurrency(Currency.getInstance("CRC"));

        return formato.format(monto);
    }
    
}
