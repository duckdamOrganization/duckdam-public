package com.yh2.duckdam.dto;

import com.yh2.duckdam.entity.UserBorder;
import com.yh2.duckdam.entity.UserSettingProfile;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
public class UserSettingProfileResponse
{
    public UserSettingProfile profile;
    public List<UserBorder> borders;
}
