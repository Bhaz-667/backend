package com.kalos.backend.service;

import com.kalos.backend.dto.request.MobileMoneyToCryptoInitiateRequest;
import com.kalos.backend.dto.request.MobileMoneyToCryptoQuoteRequest;
import com.kalos.backend.dto.response.MobileMoneyToCryptoInitiationResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoQuoteResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoStatusResponse;

public interface MobileMoneyToCryptoService {

    MobileMoneyToCryptoQuoteResponse computeQuote(MobileMoneyToCryptoQuoteRequest request);

    MobileMoneyToCryptoInitiationResponse initiate(MobileMoneyToCryptoInitiateRequest request,
                                                   String originIpAddress, String userAgent);

    MobileMoneyToCryptoStatusResponse getStatusByReference(String reference);
}