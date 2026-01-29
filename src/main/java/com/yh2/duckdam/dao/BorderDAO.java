package com.yh2.duckdam.dao;

import com.yh2.duckdam.dto.BorderUpdateRequest;
import com.yh2.duckdam.dto.UserBorderResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;


import java.util.List;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Repository
public class BorderDAO
{
    JdbcTemplate jdbcTemplate;


    public BorderDAO(JdbcTemplate jdbcTemplate)
    {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int putBorder(String name, String imgUrl)
    {
        String sql = "insert into border \n" +
                "(name, image_url)\n" +
                "values\n" +
                "(?, ?);";

        return jdbcTemplate.update(sql, name, imgUrl);
    }

    public int updateBorder(Long userId, BorderUpdateRequest request)
    {
        String sql = "update user_border ub\n" +
                "set border_id = ?\n" +
                "where user_id = ?;";

        return jdbcTemplate.update(sql, request.getBorderId(), userId);
    }

    public int insertUserBorder(Long userId)
    {
        String sql = "insert into user_border\n" +
                "(user_id)\n" +
                "values\n" +
                "(?);";

        return jdbcTemplate.update(sql, userId);
    }
    // user_profile에서 착용중인 border 정보
    public UserBorderResponse getEquippedBorder(Long userId) {
        String sql =
                "SELECT up.equipped_border_id AS border_id, b.image_url " +
                        "FROM user_profile up " +
                        "LEFT JOIN border b ON up.equipped_border_id = b.id " +
                        "WHERE up.user_id = ?";

        return jdbcTemplate.query(sql, rs -> {
            UserBorderResponse resp = new UserBorderResponse();
            if (rs.next()) {
                resp.setEquippedBorderId(rs.getLong("border_id"));
                resp.setEquippedBorderImageUrl(rs.getString("image_url"));
            }
            return resp;
        }, userId);
    }

    // 2) user_border + border에서 사용자가 가진 border 목록
        public List<UserBorderResponse.OwnedBorder> getUserOwnedBorders (Long userId){
            String sql1 = "SELECT DISTINCT border_id FROM user_border WHERE user_id = ?";
            List<Long> borderIds = jdbcTemplate.queryForList(sql1, Long.class, userId);

            if (borderIds.isEmpty()) return new ArrayList<>();

            List<UserBorderResponse.OwnedBorder> result = new ArrayList<>();
            for (Long borderId : borderIds) {
                String imageUrl = jdbcTemplate.queryForObject(
                        "SELECT image_url FROM border WHERE id = ?",
                        String.class, borderId
                );
                UserBorderResponse.OwnedBorder ob = new UserBorderResponse.OwnedBorder();
                ob.setBorderId(borderId);
                ob.setImageUrl(imageUrl);
                result.add(ob);
            }
            return result;
        }
    }




