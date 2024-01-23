package com.zb.kl.busi.demo.service;

import com.github.pagehelper.PageInfo;
import com.zb.kl.busi.demo.Entity.DemoEntity;
import com.zb.kl.busi.demo.Entity.DemoVo;
import com.zb.kl.common.RequestPage;

public interface DemoService {

    boolean add(DemoVo demoTest);

    DemoVo find(DemoVo demoTest);

    PageInfo<DemoEntity> pageList(RequestPage<DemoVo> demoTest);
}
