package com.yh2.duckdam.dao;

import com.yh2.duckdam.dto.GoogleRequest;
import com.yh2.duckdam.dto.UserRequest;
import com.yh2.duckdam.dto.AISettingRequest;
import com.yh2.duckdam.entity.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.List;
import java.util.ArrayList;

@Repository
public class UserDAO
{
    JdbcTemplate jdbcTemplate;

    public UserDAO(JdbcTemplate jdbcTemplate)
    {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int signUp(UserRequest userRequest, String typeString)
    {
        String sql = "insert into users \n" +
                "(email , password , age, gender, nickname, type, comment)\n" +
                "values\n" +
                "(?, ?, ?, ?, ?, ?, ?);";

        return jdbcTemplate.update(sql, userRequest.getEmail(),
                userRequest.getPassword(), userRequest.getAge(), userRequest.getGender(),
                userRequest.getNickname(), typeString, userRequest.getComment());
    }


    public User login(UserRequest userRequest)
    {
        String sql = "select * from users\n" +
                "where email = ?;";

        return jdbcTemplate.queryForObject(sql, new UserRowMapper(), userRequest.getEmail());
    }

    public int insertUserProfile(Long id)
    {
        String sql = "insert into user_profile\n" +
                "(user_id)\n" +
                "values\n" +
                "(?);";

        return jdbcTemplate.update(sql, id);
    }

    public int insertUserSettings(Long id)
    {
        String sql = "insert into user_settings\n" +
                "(user_Id)\n" +
                "values\n" +
                "(?);";
        return jdbcTemplate.update(sql, id);
    }

    public UserProfile getUserProfileById(Long userId)
    {
        String sql = "select * from user_profile\n" +
                "where user_id = ?;";

        return jdbcTemplate.queryForObject(sql, new ProfileRowMapper(), userId);
    }

    public int updateUserPoint(Long userId, Integer point)
    {
        String sql = "update user_profile\n" +
                "set total_rankpoint = ?\n" +
                "where user_id = ?;";

        return jdbcTemplate.update(sql, point, userId);
    }

    public boolean isMember(Long userID)
    {
        String sql = "select * from users\n" +
                "where id = ?;";
        User user = jdbcTemplate.queryForObject(sql, new UserRowMapper(), userID);

        return user != null && Objects.equals(user.getId(), userID);
    }

    // 추가된 메서드: 이메일로 사용자 조회
    public User findByEmail(String email)
    {
        String sql = "select * from users where email = ?";
        try {
            return jdbcTemplate.queryForObject(sql, new UserRowMapper(), email);
        } catch (Exception e) {
            return null;
        }
    }

    // 추가: 이메일 중복 체크
    public boolean isEmailTaken(String email) {
        String sql = "select count(*) from users where email = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // 추가된 메서드: provider + provider_id 로 조회
    public User findByProviderAndProviderId(String provider, String providerId)
    {
        String sql = "select * from users where provider = ? and provider_id = ?";
        try {
            return jdbcTemplate.queryForObject(sql, new UserRowMapper(), provider, providerId);
        } catch (Exception e) {
            return null;
        }
    }

    public User findById(Long id)
    {
        String sql = "select * from users where id = ?";
        try {
            return jdbcTemplate.queryForObject(sql, new UserRowMapper(), id);
        } catch (Exception e) {
            return null;
        }
    }

    // 추가: 닉네임 중복 체크
    public boolean isNicknameTaken(String nickname) {
        String sql = "select count(*) from users where nickname = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, nickname);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // 추가된 메서드: 소셜 사용자 삽입 (비밀번호는 null 가능)
    public int insertSocialUser(String email, String nickname, String provider, String providerId)
    {
        String sql = "insert into users (email, nickname, provider, provider_id) values (?, ?, ?, ?)";
        return jdbcTemplate.update(sql, email, nickname, provider, providerId);
    }

    // 새 메서드: userId 기준으로 전달된 필드들만 업데이트함 (null은 무시)
    public int updateUser(Long userId, Long age, String nickname, String comment,
                          String typestring)
    {
        StringBuilder sql = new StringBuilder("update users set ");
        List<Object> params = new ArrayList<>();

        if (nickname != null) {
            sql.append("nickname = ?, ");
            params.add(nickname);
        }
        if (age != null) {
            sql.append("age = ?, ");
            params.add(age);
        }
        if (comment != null) {
            sql.append("comment = ?, ");
            params.add(comment);
        }
        if (typestring != null) {
            sql.append("type = ?, ");
            params.add(typestring);
        }

        // 변경할 필드가 없으면 0 반환
        if (params.isEmpty()) {
            return 0;
        }

        // 마지막 콤마 제거
        int len = sql.length();
        sql.delete(len - 2, len);
        sql.append(" where id = ?");
        params.add(userId);

        return jdbcTemplate.update(sql.toString(), params.toArray());
    }


    public int updateUserImage(Long userId, String imageUrl, Long borderId)
    {
        StringBuilder sql = new StringBuilder("update user_profile set ");
        List<Object> params = new ArrayList<>();

        if (imageUrl != null && !imageUrl.isEmpty()) {
            sql.append("profile_imgurl = ?, ");
            params.add(imageUrl);
        }
        if (borderId != null) {
            sql.append("equipped_border_id = ?, ");
            params.add(borderId);
        }

        if (params.isEmpty()) {
            return 0;
        }

        // 마지막 콤마 제거
        int len = sql.length();
        sql.delete(len - 2, len);

        sql.append(" where user_id = ?");
        params.add(userId); // ✅ userId

        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public int updateGoogleUser(Long userId, GoogleRequest req, String typeString) {
        StringBuilder sql = new StringBuilder("update users set ");
        List<Object> params = new ArrayList<>();

        if (req.getNickname() != null) {
            sql.append("nickname = ?, ");
            params.add(req.getNickname());
        }
        if (req.getAge() != null) {
            sql.append("age = ?, ");
            params.add(req.getAge());
        }
        if (req.getGender() != null) {
            sql.append("gender = ?, ");
            params.add(req.getGender());
        }
        if (req.getType() != null) {
            sql.append("type = ?, ");
            params.add(typeString);
        }
        if (req.getComment() != null) {
            sql.append("comment = ?, ");
            params.add(req.getComment());
        }

        // 변경할 필드가 없으면 0 반환
        if (params.isEmpty()) {
            return 0;
        }

        // 마지막 콤마 제거
        int len = sql.length();
        sql.delete(len - 2, len);
        sql.append(" where id = ?");
        params.add(userId);

        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public UserSetting getUserSettingsById(Long userId)
    {
        String sql = "select * from user_settings where user_id = ?;";

        return jdbcTemplate.queryForObject(sql, new UserSettingRowMapper(), userId);
    }

    public UserSettingProfile getUserSettingProfile(Long userId)
    {
        String sql = "select u.nickname, up.tier, u.created_at 'created at',\n" +
                "up.total_rankpoint, up.profile_imgurl,\n" +
                "up.equipped_border_id 'equipped border id', u.type, u.comment\n" +
                "from users u\n" +
                "join user_profile up on u.id = up.user_id\n" +
                "where u.id = ?;";

        return jdbcTemplate.queryForObject(sql, new UserSettingProfileRowMapper(), userId);
    }

    public List<UserBorder> getUserBorder(Long userId)
    {
        String sql = "select * from user_border\n" +
                "where user_id = ?;";

        return jdbcTemplate.query(sql, new UserBorderRowMapper(), userId);
    }

    public int updateAISetting(Long userId, AISettingRequest userSettingRequest) {
        StringBuilder sql = new StringBuilder("UPDATE user_settings us\n" +
                "JOIN user_profile up ON us.user_id = up.user_id\n" +
                "SET ");
        List<Object> params = new ArrayList<>();

        if (userSettingRequest.getAlarmFrequency() != null) {
            sql.append("us.alarm_frequency = ?, ");
            params.add(userSettingRequest.getAlarmFrequency());
        }
        if (userSettingRequest.getAlarmSound() != null) {
            sql.append("us.alarm_sound = ?, ");
            params.add(userSettingRequest.getAlarmSound());
        }
        if (userSettingRequest.getIsPushOn() != null) {
            sql.append("us.is_push_on = ?, ");
            params.add(userSettingRequest.getIsPushOn());
        }
        if (userSettingRequest.getAiMessageMode() != null) {
            sql.append("us.ai_message_mode = ?, ");
            params.add(userSettingRequest.getAiMessageMode());
        }

        // 변경할 필드가 없으면 0 반환
        if (params.isEmpty()) {
            return 0;
        }

        // 마지막 콤마 제거 및 WHERE 절 추가
        int len = sql.length();
        sql.delete(len - 2, len);
        sql.append(" WHERE us.user_id = ?");
        params.add(userId);

        return jdbcTemplate.update(sql.toString(), params.toArray());
    }

    public AISetting getAISetting(Long userId)
    {
        String sql = "select \n" +
                "us.alarm_frequency,\n" +
                "us.alarm_sound,\n" +
                "us.is_push_on,\n" +
                "us.ai_message_mode\n" +
                "from user_settings us\n" +
                "join users u on u.id = us.user_id\n" +
                "join user_profile up on u.id = up.user_id\n" +
                "where u.id = ?;";
        return jdbcTemplate.queryForObject(sql, new AISettingRowMapper(), userId);
    }

    public int joinRanking(Long userId)
    {
        String sql = "update users\n" +
                "set is_join_rank = true\n" +
                "where id = ?;";

        return jdbcTemplate.update(sql, userId);
    }

    public UserProfile getUserEquippedBorder(Long id) {
        String sql = "SELECT up.equipped_border_id FROM users u LEFT JOIN user_profile up ON u.id = up.user_id WHERE u.id = ?";

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            UserProfile profile = new UserProfile();
            profile.setEquippedBorderId(rs.getObject("equipped_border_id") != null ? rs.getLong("equipped_border_id") : null);
            return profile;
        }, id);
    }

    private class UserRowMapper implements RowMapper<User>
    {
        @Override
        public User mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            User user = new User();
            user.setId(rs.getLong("id"));
            user.setPassword(rs.getString("password"));
            user.setEmail(rs.getString("email"));
            user.setAge(rs.getInt("age"));
            user.setGender(rs.getString("gender"));
            user.setNickname(rs.getString("nickname"));
            user.setType(rs.getString("type"));
            user.setComment(rs.getString("comment"));
            user.setIsJoinRank(rs.getBoolean("is_join_rank"));
            user.setCreatedAt(rs.getString("created_at"));
            // provider fields may be null in existing schema
            user.setProvider(rs.getString("provider"));
            user.setProviderId(rs.getString("provider_id"));

            return user;
        }
    }

    private class ProfileRowMapper implements RowMapper<UserProfile>
    {

        @Override
        public UserProfile mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            UserProfile profile = new UserProfile();
            profile.setUserId(rs.getLong("user_id"));
            profile.setTotalRankPoint(rs.getInt("total_rankpoint"));
            profile.setTier(rs.getString("tier"));
            profile.setEquippedBorderId(rs.getLong("equipped_border_id"));
            return profile;
        }
    }

    private class UserSettingRowMapper implements RowMapper<UserSetting>
    {

        @Override
        public UserSetting mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            UserSetting setting = new UserSetting();
            setting.setUserId(rs.getLong("user_id"));
            setting.setAlarmFrequency(rs.getString("alarm_frequency"));
            setting.setAlarmSound(rs.getString("alarm_sound"));
            setting.setAiMessageMode(rs.getString("ai_message_mode"));
            setting.setIsPushOn(rs.getBoolean("is_push_on"));
            setting.setIsDarkMode(rs.getInt("is_dark_mode"));
            return setting;
        }
    }

    private class UserSettingProfileRowMapper implements RowMapper<UserSettingProfile>
    {

        @Override
        public UserSettingProfile mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            UserSettingProfile usp = new UserSettingProfile();
            usp.setNickname(rs.getString("nickname"));
            usp.setTier(rs.getString("tier"));
            usp.setTotalRankPoint(rs.getInt("total_rankpoint"));
            usp.setProfileImgUrl(rs.getString("profile_imgurl"));
            usp.setCreatedAt(rs.getString("created at"));
            usp.setEquippedBorderId(rs.getLong("equipped border id"));
            usp.setType(rs.getString("type"));
            usp.setComment(rs.getString("comment"));
            return usp;
        }
    }

    private class UserBorderRowMapper implements RowMapper<UserBorder>
    {

        @Override
        public UserBorder mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            UserBorder border = new UserBorder();
            border.setUserId(rs.getLong("user_id"));
            border.setUserId(rs.getLong("user_id"));
            border.setBorderId(rs.getLong("border_id"));
            border.setAcquiredAt(rs.getString("acquired_at"));
            border.setExpiresAt(rs.getString("expires_at"));
            return border;
        }
    }

    private class AISettingRowMapper implements RowMapper<AISetting>
    {
        @Override
        public AISetting mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            AISetting aisetting = new AISetting();
            aisetting.setAlarmFrequency(rs.getString("alarm_frequency"));
            aisetting.setAlarmSound(rs.getString("alarm_sound"));
            aisetting.setIsPushOn(rs.getBoolean("is_push_on"));
            aisetting.setAiMessageMode(rs.getString("ai_message_mode"));
            return aisetting;
        }
    }
}
