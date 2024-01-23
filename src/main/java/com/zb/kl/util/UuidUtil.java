package com.zb.kl.util;

import java.util.Random;
import java.util.UUID;

public class UuidUtil {
    public static String getUuid() {
        return UUID.randomUUID().toString().replaceAll("-", "");
    }


    public static long generateRandomId() {
        long timestamp = System.currentTimeMillis();
        long randomNum = generateRandomNumber(100000, 999999);

        long id = timestamp * 100000000 + randomNum;
        return id;
    }

    private static long generateRandomNumber(long min, long max) {
        Random random = new Random();
        return min + random.nextLong() % (max - min + 1);
    }
}
