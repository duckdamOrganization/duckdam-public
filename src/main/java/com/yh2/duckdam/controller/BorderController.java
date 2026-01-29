package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.BorderUpdateRequest;
import com.yh2.duckdam.dto.UserBorderResponse;
import com.yh2.duckdam.service.BorderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/duckdam/v1/borders")
public class BorderController
{
    BorderService borderService;

    public BorderController(BorderService borderService)
    {
        this.borderService = borderService;
    }

    @PostMapping("/put")
    public ResponseEntity<Object> putBorder(@RequestParam("name") String name,
                                            @RequestParam(value = "image", required = false) MultipartFile image)
    {
        try
        {
            borderService.putBorder(name, image);
            return ResponseEntity.status(201).build();
        } catch (Exception e)
        {
            if(e.getMessage().equals("BAD_REQ"))
            {
                return ResponseEntity.status(400).build();
            }
            else
            {
                return ResponseEntity.status(404).build();
            }
        }
    }

    @GetMapping("/getborder")
    public ResponseEntity<UserBorderResponse> getBorder(
            @RequestHeader("Authorization") String token) {

        try {
            UserBorderResponse response = borderService.getUserBorders(token);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            if ("NOUSER".equals(e.getMessage())) {
                return ResponseEntity.status(401).build();
            }
            return ResponseEntity.status(404).build();
        }
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateBorder(@RequestHeader("Authorization") String token,
                                               @RequestBody BorderUpdateRequest request)
    {
        try
        {
            borderService.updateBorder(token, request);
            return ResponseEntity.status(201).build();
        } catch (Exception e)
        {
            if(e.getMessage().equals("BAD_REQ"))
            {
                return ResponseEntity.status(400).build();
            }
            else
            {
                return ResponseEntity.status(404).build();
            }
        }
    }
}
