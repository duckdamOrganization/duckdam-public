package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.GoalStepsDao;
import com.yh2.duckdam.dao.GoalsDao;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.PaginationInfo;
import com.yh2.duckdam.dto.RecommendGoalResponse;
import com.yh2.duckdam.dto.SearchEndScheduleRequest;
import com.yh2.duckdam.dto.SearchEndScheduleResponse;
import com.yh2.duckdam.entity.EndSchedule;
import com.yh2.duckdam.entity.Goals;
import com.yh2.duckdam.entity.RecommendGoal;
import com.yh2.duckdam.entity.User;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

@Service
public class GoalService
{
    UserDAO userDAO;
    JwtConfig jwtConfig;
    GoalsDao goalsDAO;
    GoalStepsDao goalStepsDAO;

    public GoalService(UserDAO userDAO, JwtConfig jwtConfig, GoalsDao goalsDAO,  GoalStepsDao goalStepsDAO)
    {
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
        this.goalsDAO = goalsDAO;
        this.goalStepsDAO = goalStepsDAO;
    }

    public RecommendGoalResponse recommendGoal(String token)
    {
        Long userId;

        try
        {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        User user = userDAO.findById(userId);
        Integer userAge = (user.getAge() / 10) * 10;

        List<RecommendGoal> list = goalsDAO.recommendGoal(userAge, user.getGender());
        RecommendGoalResponse response = new RecommendGoalResponse(list);
        return response;
    }


    public SearchEndScheduleResponse searchEndSchedule(String token, SearchEndScheduleRequest request)
    {
        Long userId;

        try
        {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        final int size = 4; // 페이지당 항목 수

        if (request.getTags() == null || request.getTags().isEmpty()) {
            SearchEndScheduleResponse response = new SearchEndScheduleResponse(Collections.emptyList());
            response.getPagination().setTotalCount(0);
            return response;
        }

        String searchCondition = buildSearchCondition(request.getTags(), request.getKeyword());

        // 1. 전체 개수 먼저 조회 (페이징 정보용)
        long totalCount = goalsDAO.countEndSchedule(userId, searchCondition);

        // 2. 현재 페이지 데이터 조회
        List<EndSchedule> list = goalsDAO.searchEndSchedule(
                userId, request.getPage(), size, searchCondition);

        // 3. Response 구성
        SearchEndScheduleResponse response = new SearchEndScheduleResponse(list);
        PaginationInfo pagination = response.getPagination();

        pagination.setCurrentPage(request.getPage());
        pagination.setPageSize(size);
        pagination.setTotalCount(totalCount);
        pagination.setTotalPages((int) Math.ceil((double) totalCount / size));
        pagination.setHasNext(request.getPage() < pagination.getTotalPages());
        pagination.setHasPrevious(request.getPage() > 1);

        // 4. 다음/이전 링크 생성 (간단한 Map 사용)
        if (pagination.isHasNext()) {
            try {
                ObjectMapper simpleMapper = new ObjectMapper();  // 로컬에서만 생성
                Map<String, Object> nextReq = new HashMap<>();
                nextReq.put("page", request.getPage() + 1);
                nextReq.put("keyword", request.getKeyword());
                nextReq.put("tags", request.getTags());
                pagination.setNextPageLink(simpleMapper.writeValueAsString(nextReq));
            } catch (Exception e) {
                pagination.setNextPageLink(null);
            }
        }

        if (pagination.isHasPrevious()) {
            try {
                ObjectMapper simpleMapper = new ObjectMapper();
                Map<String, Object> prevReq = new HashMap<>();
                prevReq.put("page", request.getPage() - 1);
                prevReq.put("keyword", request.getKeyword());
                prevReq.put("tags", request.getTags());
                pagination.setPrevPageLink(simpleMapper.writeValueAsString(prevReq));
            } catch (Exception e) {
                pagination.setPrevPageLink(null);
            }
        }

        return response;
    }

    private Long getUserId(String token)
    {
        // Bearer 부분을 substring 으로 제거하고 토큰을 넣어준다.
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        // 유저 아이디를 뽑아낸다.
        String strUserId = claims.getSubject();
        // 문자열 유저 아이디를 Long으로 변환한다.
        Long userId = Long.parseLong(strUserId);
        // DB에 있는 유저가 맞는지 확인한다.
        if (!userDAO.isMember(userId))
        {
            throw new RuntimeException();
        }

        return userId;
    }

    public void addSameGoal(String token, Long goalId) {
        Long userId;
        try
        {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        // 유저아이디랑 골아이디 일치하는 goal 가져오기
        Goals oldGoal = goalsDAO.getGoal(userId, goalId);
        // 날짜 계산
        LocalDate oldStart = oldGoal.getStartDate();
        LocalDate oldEnd   = oldGoal.getEndDate();

        long durationDays =
                ChronoUnit.DAYS.between(oldStart, oldEnd) + 1;

        LocalDate newStart = oldEnd.plusDays(1);
        LocalDate newEnd   = newStart.plusDays(durationDays - 1);


        Long newGoalId = goalsDAO.insertSameGoal(
                userId,
                oldGoal.getTitle(),
                oldGoal.getCategory(),
                newStart,
                newEnd,
                oldGoal.getSourceConversationId()
        );

        goalStepsDAO.copySteps(oldGoal.getId(), newGoalId);
    }

    private String buildSearchCondition(List<String> tags, String keyword) {
        StringBuilder condition = new StringBuilder();

        // 1. 태그 조건 (필수 - 운동/다이어트/공부/취미/파이낸스/기타 중 선택된 것들)
        condition.append("AND (");
        for (int i = 0; i < tags.size(); i++) {
            String tag = tags.get(i);
            if (i > 0) condition.append(" OR ");
            condition.append("c.tags LIKE '%").append(tag).append("%'");
        }
        condition.append(") ");

        // 2. 검색어 조건 (옵션)
        if (keyword != null && !keyword.trim().isEmpty()) {
            condition.append("AND (");
            condition.append("g.title LIKE '%").append(keyword).append("%' ");
            condition.append("OR gs.step_title LIKE '%").append(keyword).append("%' ");
            condition.append("OR c.comment LIKE '%").append(keyword).append("%' ");
            condition.append("OR c.ai_comment LIKE '%").append(keyword).append("%'");
            condition.append(") ");
        }

        return condition.toString();
    }
}
