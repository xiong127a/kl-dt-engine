package com.zb.kl.test;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.*;

/**
 * @date 2024/2/4 14:58
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class MainTest {

    public static void main(String[] args) throws Exception{
//        test1();

        String json = "{\"name\":\"lilei\",\"age\":\"16\"}";

        ObjectMapper objectMapper = new ObjectMapper();
        Student student = objectMapper.readValue(json, Student.class);
        Class<? extends Student> aClass = Class.forName("com.zb.kl.test.Student1").asSubclass(Student.class);
        Student o2 = objectMapper.convertValue(student, aClass);
        System.out.println(o2.ok());
        System.out.println(o2);

        Object o1 = objectMapper.readValue(json, aClass);
        System.out.println(o1);


        Object o = aClass.newInstance();

        System.out.println(o);

    }

    private static void test1() throws IOException, ClassNotFoundException {
        String path = "C:\\Users\\lenovo\\Desktop\\digital-twin\\test\\test.txt";

        ObjectOutputStream objectOutputStream = new ObjectOutputStream(new FileOutputStream(path));

        objectOutputStream.writeObject(new Person("andy",40));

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