package com.kalos.backend.mapper;

import com.kalos.backend.dto.response.CryptoNetworkResponse;
import com.kalos.backend.entity.CryptoNetwork;
import org.mapstruct.Mapper;

/**
 * Conversion CryptoNetwork (entité JPA) <-> CryptoNetworkResponse (DTO public).
 */
@Mapper(componentModel = "spring")
public interface CryptoNetworkMapper {

    CryptoNetworkResponse toResponse(CryptoNetwork entity);
}