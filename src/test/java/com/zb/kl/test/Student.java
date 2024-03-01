package com.zb.kl.test;

import lombok.Data;

/**
 * @date 2024/2/20 14:51
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@Data
public class Student {
    private String name;
    private String age;

    public String ok() {
        return "ok student !";
    }
}

class Student1 extends Student {
    @Override
    public String ok() {
        return "ok student1 !";
    }
}