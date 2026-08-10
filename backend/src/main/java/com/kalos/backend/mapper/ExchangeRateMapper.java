package com.kalos.backend.mapper;


import com.kalos.backend.dto.response.ExchangeRateResponse;
import com.kalos.backend.entity.ExchangeRate;
import org.mapstruct.Mapper;

/**
 * Conversion ExchangeRate (entité JPA) <-> ExchangeRateResponse (DTO public).
 */
@Mapper(componentModel = "spring")
public interface ExchangeRateMapper {

    ExchangeRateResponse toResponse(ExchangeRate entity);
}