package com.yh2.duckdam.service;

import com.yh2.duckdam.dto.PredictRequest;
import com.yh2.duckdam.dto.PredictResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class AiPredictService {

    private final RestTemplate restTemplate = new RestTemplate();

    public PredictResponse callAi(PredictRequest request) {
        String url = "http://localhost:8000/predict";

        return restTemplate.postForObject(
                url,
                request,
                PredictResponse.class
        );
    }
}
