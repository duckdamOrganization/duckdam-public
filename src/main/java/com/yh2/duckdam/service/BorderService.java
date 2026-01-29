package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.BorderDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.BorderUpdateRequest;
import com.yh2.duckdam.dto.UserBorderResponse;
import com.yh2.duckdam.util.UniqueFileNameGenerator;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;

@Service
public class BorderService
{
    BorderDAO borderDAO;
    S3Client s3Client;
    UserDAO userDAO;
    JwtConfig jwtConfig;

    @Value("${cloud.aws.s3.bucket}")
    String bucket;

    public BorderService(BorderDAO borderDAO, S3Client s3Client, UserDAO userDAO, JwtConfig jwtConfig)
    {
        this.borderDAO = borderDAO;
        this.s3Client = s3Client;
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
    }

    public void putBorder(String name, MultipartFile image)
    {
        String filename = UniqueFileNameGenerator.generateUniqueFileName(name, "jpg");
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(filename)
                .contentLength(image.getSize())
                .contentType(image.getContentType())
                .acl(ObjectCannedACL.PUBLIC_READ)
                .build();

        try
        {
            s3Client.putObject(putObjectRequest,
                    RequestBody.fromInputStream(image.getInputStream(), image.getSize()));
        } catch (IOException e)
        {
            throw new RuntimeException("S3_FAIL");
        }

        String imgURL = "https://" + bucket +".s3.amazonaws.com/" + filename;
        String imgURL2 = String.format("https://%s.s3.amazonaws.com/%s", bucket, filename);

        borderDAO.putBorder(name, imgURL);
    }

    public void updateBorder(String token, BorderUpdateRequest request)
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

        borderDAO.updateBorder(userId, request);
    }
    public UserBorderResponse getUserBorders(String token) {
        Long userId = getUserId(token);

        // 착용중인 border
        UserBorderResponse response = borderDAO.getEquippedBorder(userId);

        // 보유중인 border 목록
        response.setOwnedBorders(borderDAO.getUserOwnedBorders(userId));

        return response;
    }


    private Long getUserId(String token) {
        try {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NOUSER");
            }
            Claims claims = jwtConfig.getTokenClaims(token.substring(7));
            String strUserId = claims.getSubject();
            Long userId = Long.parseLong(strUserId);
            if (!userDAO.isMember(userId)) {
                throw new RuntimeException("NOUSER");
            }
            return userId;
        } catch (Exception e) {
            throw new RuntimeException("NOUSER");
        }
    }
}
