package com.zb.kl.busi.service;

import com.zb.kl.mapper.IgniteTestMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

@Slf4j
@Service
public class IgniteTestService {

    @Resource
    private IgniteTestMapper igniteTestMapper;

    public List<String> test() {
        List<String> idList = igniteTestMapper.testQuery("1");
        return idList;
    }

}

