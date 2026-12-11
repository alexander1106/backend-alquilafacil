package com.gaslac.arrendamientos.entity;

import com.gaslac.arrendamientos.entity.Usuarios.EstadoPagoPlan;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * La columna estado_pago_plan guarda los valores en minúscula
 * (al_dia, vencido, en_prueba). Este conversor escribe en minúscula y lee
 * sin distinguir mayúsculas, así el enum de Java puede seguir en MAYÚSCULAS.
 */
@Converter
public class EstadoPagoPlanConverter implements AttributeConverter<EstadoPagoPlan, String> {

    @Override
    public String convertToDatabaseColumn(EstadoPagoPlan attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public EstadoPagoPlan convertToEntityAttribute(String dbData) {
        return dbData == null ? null : EstadoPagoPlan.valueOf(dbData.trim().toUpperCase());
    }
}
