package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.MainResponse;
import com.yh2.duckdam.service.MainService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MainController {
    private final MainService mainService;

    public MainController(MainService mainService) {
        this.mainService = mainService;
    }

    @GetMapping("/duckdam/v1/getmain")
    public ResponseEntity<? extends Object> getMain(@RequestHeader("Authorization") String token) {
        try {
            MainResponse resp = mainService.getMain(token);
            return ResponseEntity.status(200).body(resp);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().equals("NO_USER")) {
                return ResponseEntity.status(401).build();
            }
            return ResponseEntity.status(400).build();
        }
    }
}

