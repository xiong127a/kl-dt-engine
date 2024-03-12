package com.zb.kl.test;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.zb.kl.kldtcommons.enums.DbType;
import com.zb.kl.kldtcommons.metadata.DigitalSystemDefinition;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.*;
import java.util.ArrayList;

/**
 * @date 2024/2/4 14:58
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class MainTest {
    private static final String json = "{\"digitalSystemData\":{\"digitalSystemCode\":\"NOAH\",\"digitalSystemPath\":\"com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem\",\"digitalSystemConnectionPath\":\"com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystemConnParam\"},\"digitalSystemConnParam\":{\"host\":\"192.168.1.214\",\"port\":\"39080\",\"connectionParams\":\"{\\\"address\\\":\\\"http://192.168.1.214:39080\\\",\\\"systemKey\\\":\\\"d6ed2c7d43ef4ac0bab87c890343f616\\\"}\",\"dbType\":{\"code\":\"24\",\"name\":\"noah\"}}}";

    public static void main(String[] args) throws Exception {
        B b = new B();

    }

    private static void test1() throws IOException, ClassNotFoundException {
        String path = "C:\\Users\\lenovo\\Desktop\\digital-twin\\test\\test.txt";

        ObjectOutputStream objectOutputStream = new ObjectOutputStream(new FileOutputStream(path));

        objectOutputStream.writeObject(new Person("andy", 40));

        ObjectInputStream objectInputStream = new ObjectInputStream(new FileInputStream(path));
        Object o = objectInputStream.readObject();

        System.out.println(o);
    }
}

@NoArgsConstructor
@AllArgsConstructor
@Data
class Person implements Serializable {
    private String name;
    private Integer age;
}