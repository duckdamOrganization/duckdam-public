package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.*;
import com.yh2.duckdam.entity.AISetting;
import com.yh2.duckdam.service.UserService;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class UserController
{
    UserService userService;

    public UserController(UserService userService)
    {
        this.userService = userService;
    }

    @PostMapping("/duckdam/v1/signup")
    public ResponseEntity<Object> signup(@Valid @RequestBody UserRequest userRequest)
    {
        try
        {
            userService.signup(userRequest);
            return ResponseEntity.status(201).build();
        } catch (Exception e)
        {
            if(e.getMessage().equals("중복된 이메일"))
            {
                return ResponseEntity.status(409).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @PutMapping("/duckdam/v1/signup/google")
    public ResponseEntity<Object> signupgoogle(@Valid @RequestBody GoogleRequest googleRequest,
                                               @RequestHeader("Authorization") String token)
    {
        try
        {
            userService.signupgoogle(googleRequest, token);
            return ResponseEntity.status(201).build();
        } catch (Exception e)
        {
            if(e.getMessage().equals("중복된 이메일"))
            {
                return ResponseEntity.status(409).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @PostMapping("/duckdam/v1/login")
    public ResponseEntity<? extends Object> login(@RequestBody UserRequest userRequest)
    {
        try
        {
            LoginResponse response = userService.login(userRequest);
            return ResponseEntity.status(201).body(response);
        } catch (Exception e)
        {
            if(e.getMessage().equals("회원가입 필요") || e.getMessage().equals("비밀번호 다름"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @PostMapping("/duckdam/v1/logout")
    public ResponseEntity<Object> logout(@RequestHeader("Authorization") String token)
    {
        return ResponseEntity.status(200).build();
    }

    @PutMapping("/duckdam/v1/updateuser")
    public ResponseEntity<Object> updateUser(
            @RequestHeader("Authorization") String token,
            @RequestParam(value = "age", required = false) Long age,
            @RequestParam(value = "nickname", required = false) String nickname,
            @RequestParam(value = "comment", required = false) String comment,
            @RequestParam(value = "type", required = false) List<String> type,
            @RequestParam(value = "profileImg", required = false) MultipartFile image,
            @RequestParam(value = "borderId", required = false) Long borderId)

    {
        try
        {
            userService.updateUser(token, age, nickname, comment, type, image, borderId);
            return ResponseEntity.status(200).build();
        } catch (Exception e)
        {
            if(e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @PutMapping("/duckdam/v1/updateAIsetting")
    public ResponseEntity<Object> updateAISetting(@RequestHeader("Authorization") String token,
                                                    @RequestBody AISettingRequest userSettingRequest)
    {
        try
        {
            userService.updateAISetting(token, userSettingRequest);
            return ResponseEntity.status(200).build();
        } catch (Exception e)
        {
            if (e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            } else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @GetMapping("/duckdam/v1/getuser")
    public ResponseEntity<? extends Object> getUserSettingProfile(@RequestHeader("Authorization") String token)
    {
        try
        {
            UserSettingProfileResponse response = userService.getUserSettingProfile(token);
            return ResponseEntity.status(200).body(response);
        } catch (Exception e)
        {
            if(e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @GetMapping("/duckdam/v1/getAIsetting")
    public ResponseEntity<? extends Object> getAISetting(@RequestHeader("Authorization") String token)
    {
        try
        {
            AISettingResponse response = userService.getAISetting(token);
            return ResponseEntity.status(200).body(response);
        } catch (Exception e)
        {
            if(e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    // 이메일 중복 체크
    @PostMapping("/duckdam/v1/check-email")
    public ResponseEntity<Object> checkEmail(@RequestBody EmailCheckRequest req)
    {
        try {
            boolean taken = userService.isEmailTaken(req.getEmail());
            return ResponseEntity.status(200).body(new SimpleBooleanResponse(taken));
        } catch (Exception e) {
            return ResponseEntity.status(400).build();
        }
    }

    // 닉네임 중복 체크
    @PostMapping("/duckdam/v1/check-nickname")
    public ResponseEntity<Object> checkNickname(@RequestBody NicknameCheckRequest req)
    {
        try {
            boolean taken = userService.isNicknameTaken(req.getNickname());
            return ResponseEntity.status(200).body(new SimpleBooleanResponse(taken));
        } catch (Exception e) {
            return ResponseEntity.status(400).build();
        }
    }
}
