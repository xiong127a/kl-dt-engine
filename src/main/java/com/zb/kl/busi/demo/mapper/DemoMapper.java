package com.zb.kl.busi.demo.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zb.kl.busi.demo.Entity.DemoEntity;
import org.springframework.stereotype.Repository;

@DS("master")
@Repository
public interface DemoMapper   extends BaseMapper<DemoEntity> {

}
