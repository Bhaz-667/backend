package com.kalos.backend.service.impl;

import com.kalos.backend.dto.response.CryptoNetworkResponse;
import com.kalos.backend.dto.response.ExchangeRateResponse;
import com.kalos.backend.mapper.CryptoNetworkMapper;
import com.kalos.backend.mapper.ExchangeRateMapper;
import com.kalos.backend.repository.CryptoNetworkRepository;
import com.kalos.backend.service.ExchangeRateService;
import com.kalos.backend.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReferenceDataServiceImpl implements ReferenceDataService {

    private final CryptoNetworkRepository cryptoNetworkRepository;
    private final CryptoNetworkMapper cryptoNetworkMapper;
    private final ExchangeRateService exchangeRateService;
    private final ExchangeRateMapper exchangeRateMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CryptoNetworkResponse> listActiveNetworks() {
        return cryptoNetworkRepository.findByIsActiveTrue().stream()
                .map(cryptoNetworkMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExchangeRateResponse getCurrentExchangeRate(String baseCurrency, String quoteCurrency) {
        return exchangeRateMapper.toResponse(exchangeRateService.getActiveRate(baseCurrency, quoteCurrency));
    }
}