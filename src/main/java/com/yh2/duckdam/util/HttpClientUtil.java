package com.yh2.duckdam.util;

import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

public class HttpClientUtil {
    private static final RestTemplate restTemplate = new RestTemplate();

    public static Map<String, Object> postForm(String url, Map<String, Object> form) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<String, String>();
        for (Map.Entry<String, Object> e : form.entrySet()) {
            body.add(e.getKey(), e.getValue().toString());
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<MultiValueMap<String, String>>(body, headers);

        ResponseEntity<Map> resp = restTemplate.postForEntity(url, entity, Map.class);
        if (!resp.getStatusCode().is2xxSuccessful()) return null;
        return (Map<String, Object>) resp.getBody();
    }

    public static Map<String, Object> getWithAuth(String url, String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        HttpEntity<Void> entity = new HttpEntity<Void>(headers);
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
        if (!resp.getStatusCode().is2xxSuccessful()) return null;
        return (Map<String, Object>) resp.getBody();
    }
}
