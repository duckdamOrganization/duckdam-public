package com.yh2.duckdam.util;

import java.util.Random;

public class UniqueFileNameGenerator
{
    private static final Random random = new Random();

    public static String generateUniqueFileName(String name, String extension)
    {
        // name + 현재시간 밀리초 + 랜덤숫자 조합하여 유니크 생성
        long timestamp = System.currentTimeMillis();
        int randomNum = random.nextInt(10000); // 0~9999 랜덤 숫자
        String fileName = name + "_" + timestamp + "_" + randomNum;
        return extension != null && !extension.isEmpty() ? fileName + "." + extension : fileName;
    }

    public static String generateUniqueFileNameId(Long userId, String extension)
    {
        // userId + 현재시간 밀리초 + 랜덤숫자 조합하여 유니크 생성
        long timestamp = System.currentTimeMillis();
        int randomNum = random.nextInt(10000); // 0~9999 랜덤 숫자
        String fileName = userId + "_" + timestamp + "_" + randomNum;
        return extension != null && !extension.isEmpty() ? fileName + "." + extension : fileName;
    }
}
