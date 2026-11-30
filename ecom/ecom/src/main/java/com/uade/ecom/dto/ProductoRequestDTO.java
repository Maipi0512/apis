package com.uade.ecom.dto;

import java.math.BigDecimal;

import com.uade.ecom.model.UnidadMedida;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * categoriaId es obligatorio. descuentoPorcentaje es opcional: si no se
 * manda (o se manda null), el producto queda sin descuento (0).
 * unidadMedida es opcional: si no se manda, el producto queda como UNIDAD.
 * descripcion es opcional (hasta 1000 caracteres). Al editar, si no se
 * manda (null) se deja la que tenia; si se manda vacia, se borra.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductoRequestDTO {

    private Boolean activo;
    private String nombre;
    private String descripcion;
    private BigDecimal precio;
    private Integer stock;
    private Long categoriaId;
    private BigDecimal descuentoPorcentaje;
    private UnidadMedida unidadMedida;
}
