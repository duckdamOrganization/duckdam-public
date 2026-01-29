package com.yh2.duckdam.client;

import com.yh2.duckdam.dto.MlPredictRequest;
import com.yh2.duckdam.dto.MlPredictResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class MlClient {

    private final WebClient webClient;

    public MlClient(WebClient.Builder builder) {
        this.webClient = builder
                .baseUrl("http://localhost:8000")
                .build();
    }

    public Mono<MlPredictResponse> predict(MlPredictRequest req) {
        return webClient.post()
                .uri("/predict")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .retrieve()
                .onStatus(HttpStatusCode::isError, resp ->
                        resp.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .flatMap(body -> Mono.error(
                                        new RuntimeException("ML HTTP " + resp.statusCode() + " body=" + body)
                                ))
                )
                .bodyToMono(MlPredictResponse.class)
                .doOnNext(res -> log.info("ML OK: prob={}, percent={}", res.success_probability(), res.success_percent()))
                .doOnError(e -> log.error("ML FAILED", e));
    }
}
