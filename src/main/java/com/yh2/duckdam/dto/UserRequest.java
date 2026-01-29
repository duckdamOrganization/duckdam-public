package com.yh2.duckdam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UserRequest
{
    @NotEmpty
    @Email
    private String email;
    @NotEmpty
    @Size(min = 8)
    private String password;

    private Integer age;
    private String gender;
    @Size(min = 2, max = 20)
    private String nickname;
    private List<String> type;
    private String comment;
}
