package com.zb.kl.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * @date 2024/1/25 15:09
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Component
@Slf4j
public class RedisUtil {
    private static RedisTemplate<String, Object> redisTemplate;

    public RedisUtil(RedisTemplate<String, Object> redisTemplate) {
        RedisUtil.redisTemplate = redisTemplate;
    }


    /***************************************Set********************************************start**/

    /**
     * Add given values to set at key.
     *
     * @param key
     * @param value
     * @return
     */
    public static boolean addSetValues(String key, Object... value) {
        try {
            redisTemplate.opsForSet().add(key, value);

            return true;
        } catch (Exception e) {
            log.error("Add value to set error!");

            return false;
        }
    }

    /**
     * Remove given values from set at key and return the number of removed elements.
     *
     * @param key
     * @param value
     * @return
     */
    public static boolean removeSetValues(String key, Object... value) {
        try {
            redisTemplate.opsForSet().remove(key, value);

            return true;
        } catch (Exception e) {
            log.error("Remove value from set error!");

            return false;
        }
    }

    /**
     * Check if set at key contains value.
     *
     * @param key
     * @param value
     * @return
     */
    public static boolean isMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
    }

    /***************************************Set********************************************end**/
}
