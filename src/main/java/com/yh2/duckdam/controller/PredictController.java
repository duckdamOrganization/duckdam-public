package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.PredictRequest;
import com.yh2.duckdam.dto.PredictResponse;
import com.yh2.duckdam.service.AiPredictService;
import com.yh2.duckdam.service.AiPredictService;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class PredictController {

    private final AiPredictService aiPredictService;

    @PostMapping("/predict")
    public PredictResponse predict(@RequestBody PredictRequest request) {
        return aiPredictService.callAi(request);
    }
}
