package com.uade.ecom.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Respuesta de las operaciones que no tienen datos para devolver (por
 * ejemplo, los DELETE): el backend nunca contesta vacio, siempre avisa
 * con un mensaje que salio bien.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MensajeResponseDTO {

    private String mensaje;
}
