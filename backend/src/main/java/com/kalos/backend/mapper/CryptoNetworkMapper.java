package com.kalos.backend.mapper;

import com.kalos.backend.dto.response.CryptoNetworkResponse;
import com.kalos.backend.entity.CryptoNetwork;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Conversion CryptoNetwork (entité JPA) <-> CryptoNetworkResponse (DTO public).
 */
@Mapper(componentModel = "spring")
public interface CryptoNetworkMapper {

    @Mapping(target = "minAmountFcfa", constant = "100L")
    @Mapping(target = "maxAmountFcfa", constant = "200000L")
    CryptoNetworkResponse toResponse(CryptoNetwork entity);
}