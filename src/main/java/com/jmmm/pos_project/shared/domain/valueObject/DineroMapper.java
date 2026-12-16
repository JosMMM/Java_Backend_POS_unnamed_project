package com.jmmm.pos_project.shared.domain.valueObject;

import java.math.BigDecimal;

// Para evitar NullPointException para campos de cantidades de dinero que no son obligatorias
public class DineroMapper {
    
    public static BigDecimal toBigDecimal(Dinero d){
        return d == (null) ? null : d.cantidad();
    }

    public static Dinero toDinero(BigDecimal b){
        return b == (null) ? null : Dinero.de(b);
    }
}