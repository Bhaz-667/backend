package com.kalos.backend.service;

import com.kalos.backend.dto.response.CryptoNetworkResponse;
import com.kalos.backend.dto.response.ExchangeRateResponse;

import java.util.List;

public interface ReferenceDataService {

    List<CryptoNetworkResponse> listActiveNetworks();

    ExchangeRateResponse getCurrentExchangeRate(String baseCurrency, String quoteCurrency);
}