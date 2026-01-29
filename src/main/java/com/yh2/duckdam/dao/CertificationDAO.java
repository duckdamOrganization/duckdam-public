package com.yh2.duckdam.dao;


import com.yh2.duckdam.dto.CertificationRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CertificationDAO {
    private final JdbcTemplate jdbcTemplate;

    public CertificationDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 인증 생성
    public int createReview(Long userId, String content, String imgUrl,
                             Long goalId, Long stepId, String tag,
                            String aiComment, Integer duckType)
    {
        String sql = "insert into certifications \n" +
                "(user_Id, goal_Id, goal_steps_id, tags, image_url, comment, ai_comment, duck_type)\n" +
                "values\n" +
                "(?, ?, ?, ?, ?, ?, ?, ?);";

        return jdbcTemplate.update(sql, userId, goalId, stepId, tag, imgUrl, content, aiComment, duckType);
    }

    // 인증 생성 (이미지 없는 경우)
    public int createReview(Long userId, String content, Long goalId, Long stepId,
                            String tag, String aiComment, Integer duckType)
    {
        String sql = "insert into certifications \n" +
                "(user_Id, goal_Id, goal_steps_id, tags, comment, ai_comment, duck_type)\n" +
                "values\n" +
                "(?, ?, ?, ?, ?, ?, ?);";
        return jdbcTemplate.update(sql, userId, goalId, stepId, tag, content, aiComment, duckType);
    }

    // 특정 일정의 인증 조회
    public List<CertificationRequest> getCertificationsByScheduleId(Long scheduleId) {
        String sql = "SELECT schedule_id, step, gained_point, review, image_urls, tags " +
                "FROM certifications WHERE schedule_id = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            CertificationRequest cert = new CertificationRequest();
            cert.setScheduleId(rs.getLong("schedule_id"));
            cert.setStep(rs.getInt("step"));
            cert.setGainedPoint(rs.getInt("gained_point"));
            cert.setReview(rs.getString("review"));

            // imageUrls 처리 (콤마로 구분된 문자열을 List로 변환)
            String imageUrlsStr = rs.getString("image_urls");
            if (imageUrlsStr != null && !imageUrlsStr.isEmpty()) {
                cert.setImageUrls(List.of(imageUrlsStr.split(",")));
            }

            // tags 처리 (콤마로 구분된 문자열을 List로 변환)
            String tagsStr = rs.getString("tags");
            if (tagsStr != null && !tagsStr.isEmpty()) {
                cert.setTags(List.of(tagsStr.split(",")));
            }

            return cert;
        }, scheduleId);
    }

    // 인증 ID로 조회
    public CertificationRequest getCertificationById(Long certificationId) {
        String sql = "SELECT schedule_id, step, gained_point, review, image_urls, tags " +
                "FROM certifications WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            CertificationRequest cert = new CertificationRequest();
            cert.setScheduleId(rs.getLong("schedule_id"));
            cert.setStep(rs.getInt("step"));
            cert.setGainedPoint(rs.getInt("gained_point"));
            cert.setReview(rs.getString("review"));

            String imageUrlsStr = rs.getString("image_urls");
            if (imageUrlsStr != null && !imageUrlsStr.isEmpty()) {
                cert.setImageUrls(List.of(imageUrlsStr.split(",")));
            }

            String tagsStr = rs.getString("tags");
            if (tagsStr != null && !tagsStr.isEmpty()) {
                cert.setTags(List.of(tagsStr.split(",")));
            }

            return cert;
        }, certificationId);
    }

    // 인증 수정
    public void updateCertification(Long certificationId, Integer step, Integer gainedPoint,
                                    String review, List<String> imageUrls, List<String> tags) {
        String imageUrlsStr = imageUrls != null ? String.join(",", imageUrls) : null;
        String tagsStr = tags != null ? String.join(",", tags) : null;

        String sql = "UPDATE certifications SET step = ?, gained_point = ?, review = ?, " +
                "image_urls = ?, tags = ?, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, step, gainedPoint, review, imageUrlsStr, tagsStr, certificationId);
    }

    // 인증 삭제
    public void deleteCertification(Long certificationId) {
        String sql = "DELETE FROM certifications WHERE id = ?";
        jdbcTemplate.update(sql, certificationId);
    }

    // 사용자별 인증 목록 조회
    public List<CertificationRequest> getCertificationsByUserId(Long userId) {
        String sql = "SELECT c.schedule_id, c.step, c.gained_point, c.review, c.image_urls, c.tags " +
                "FROM certifications c " +
                "JOIN schedules s ON c.schedule_id = s.id " +
                "WHERE s.user_id = ? " +
                "ORDER BY c.created_at DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            CertificationRequest cert = new CertificationRequest();
            cert.setScheduleId(rs.getLong("schedule_id"));
            cert.setStep(rs.getInt("step"));
            cert.setGainedPoint(rs.getInt("gained_point"));
            cert.setReview(rs.getString("review"));

            String imageUrlsStr = rs.getString("image_urls");
            if (imageUrlsStr != null && !imageUrlsStr.isEmpty()) {
                cert.setImageUrls(List.of(imageUrlsStr.split(",")));
            }

            String tagsStr = rs.getString("tags");
            if (tagsStr != null && !tagsStr.isEmpty()) {
                cert.setTags(List.of(tagsStr.split(",")));
            }

            return cert;
        }, userId);
    }

    // 특정 일정의 총 획득 포인트 조회
    public Integer getTotalPointsByScheduleId(Long scheduleId) {
        String sql = "SELECT COALESCE(SUM(gained_point), 0) FROM certifications WHERE schedule_id = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, scheduleId);
    }

    // 회원 존재 여부 확인
    public boolean isMember(Long userId) {
        String sql = "SELECT COUNT(*) FROM users WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId);
        return count != null && count > 0;
    }
}
