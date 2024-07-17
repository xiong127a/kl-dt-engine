package com.zb.kl.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;


@DS("ignite")
public interface IgniteTestMapper {

    List<String> testQuery(String id);

}