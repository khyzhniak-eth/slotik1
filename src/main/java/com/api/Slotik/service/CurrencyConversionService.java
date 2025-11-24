package com.api.Slotik.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class CurrencyConversionService {

    private final RestTemplate restTemplate;

    public CurrencyConversionService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Double convertUsdToSolana(Double usdAmount) {
        try {
            String url = "https://api.coingecko.com/api/v3/simple/price?ids=solana&vs_currencies=usd";
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response != null && response.containsKey("solana")) {
                Map<String, Object> solanaData = (Map<String, Object>) response.get("solana");
                Double solanaPrice = ((Number) solanaData.get("usd")).doubleValue();

                return usdAmount / solanaPrice;
            }

            throw new RuntimeException("Failed to get Solana price");

        } catch (Exception e) {
            throw new RuntimeException("Error converting USD to Solana: " + e.getMessage());
        }
    }
}
