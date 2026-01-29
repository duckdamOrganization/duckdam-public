package com.yh2.duckdam.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;

@Service
public class FcmService {

    // ✅ 기존 테스트 컨트롤러 호환용(그대로 유지)
    public String sendToToken(String token, String title, String body) throws FirebaseMessagingException {
        return sendToToken(token, title, body, Collections.emptyMap());
    }

    // ✅ data payload 포함 버전(스케줄러에서 사용)
    public String sendToToken(String token, String title, String body, Map<String, String> data)
            throws FirebaseMessagingException {

        Message message = Message.builder()
                .setToken(token)
                .setNotification(Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .putAllData(data == null ? Collections.emptyMap() : data)
                .build();

        return FirebaseMessaging.getInstance().send(message);
    }
}
