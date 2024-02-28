package com.zb.kl.test;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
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

    public static void main(String[] args) throws Exception {
        Student student1 = new Student();
        Student student2 = new Student();

//        JSONArray jsonArray = new JSONArray();
//
//        jsonArray.add(student1);
//        jsonArray.add(student2);

        ArrayList<Student> objects = Lists.newArrayList();
        objects.add(student1);
        objects.add(student1);

        System.out.println(JSON.toJSON(objects));

//        System.out.println(jsonArray.toJSONString());


//        test1();

//        String json = "{\"name\":\"lilei\",\"age\":\"16\"}";
//
//        ObjectMapper objectMapper = new ObjectMapper();
//        Student student = objectMapper.readValue(json, Student.class);
//        Class<? extends Student> aClass = Class.forName("com.zb.kl.test.Student1").asSubclass(Student.class);
//        Student o2 = objectMapper.convertValue(student, aClass);
//        System.out.println(o2.ok());
//        System.out.println(o2);
//
//        Object o1 = objectMapper.readValue(json, aClass);
//        System.out.println(o1);
//
//
//        Object o = aClass.newInstance();
//
//        System.out.println(o);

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