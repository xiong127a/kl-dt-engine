package com.zb.kl.test;

import javax.annotation.PostConstruct;

/**
 * @date 2024/3/7 15:15
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public abstract class A {
    @PostConstruct
    protected abstract void init();


}

class B extends A {

    @PostConstruct
    @Override
    protected void init() {
        System.out.println(1);
    }
}