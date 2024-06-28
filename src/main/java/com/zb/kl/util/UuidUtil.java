package com.zb.kl.util;

import java.security.SecureRandom;
import java.util.Random;
import java.util.UUID;

public class UuidUtil {
    public static String getUuid() {
        return UUID.randomUUID().toString().replaceAll("-", "");
    }

    private static final Random random = new Random();

    public static long generateRandomId() {
        long timestamp = System.currentTimeMillis();
        long randomNum = generateRandomNumber(100000, 999999);

        long id = timestamp * 100000000 + randomNum;
        return id;
    }

    private static long generateRandomNumber(long min, long max) {
        return min + random.nextLong() % (max - min + 1);
    }
}
