package com.zb.kl.test;

import java.util.concurrent.ConcurrentHashMap;

/**
 * @date 2024/9/27 18:13
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class MapTest {
    public static void main(String[] args) {
        Map2 map2 = new Map2();

        System.out.println(map2.containsKey("1"));
    }

}

class Map2 extends ConcurrentHashMap<String,String> {
    @Override
    public String get(Object key) {
        return "1";
    }

    @Override
    public boolean containsKey(Object key) {
        for (Entry<String, String> stringStringEntry : entrySet()) {

            if (key.equals(stringStringEntry.getKey())){
                return true;
            }
        }

        return false;
    }
}