package com.zb.kl.busi.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zb.kl.busi.demo.Entity.DemoEntity;
import com.zb.kl.busi.demo.Entity.DemoVo;
import com.zb.kl.busi.demo.mapper.DemoMapper;
import com.zb.kl.busi.demo.service.DemoService;
import com.zb.kl.common.RequestPage;
import com.zb.kl.util.UuidUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DemoServiceImpl extends ServiceImpl<DemoMapper, DemoEntity> implements DemoService {

    @Override
    public boolean add(DemoVo demoTest) {
        DemoEntity DemoEntityTemp = new DemoEntity();
        DemoEntityTemp.setId(UuidUtil.getUuid());
        DemoEntityTemp.setName(demoTest.getName());
        return this.save(DemoEntityTemp);
    }

    @Override
    public DemoVo find(DemoVo demoTest) {
        DemoVo result = new DemoVo();
        LambdaQueryWrapper<DemoEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(DemoEntity::getId, demoTest.getId());
        List<DemoEntity> demoEntityList = this.list(queryWrapper);
        if (demoEntityList != null && demoEntityList.size() > 0) {
            DemoEntity demoEntity = demoEntityList.get(0);
            result.setName(demoEntity.getName());
            result.setId(demoEntity.getId());
        }
        return result;
    }

    @Override
    public PageInfo<DemoEntity> pageList(RequestPage<DemoVo> demoTest) {
        LambdaQueryWrapper<DemoEntity> queryWrapper = new LambdaQueryWrapper<>();
        //按名称模糊匹配
        if (StringUtils.isNotBlank(demoTest.getParam() != null ? demoTest.getParam().getName() : null)) {
            queryWrapper.like(DemoEntity::getName, demoTest.getParam().getName());
        }
        //按名称倒叙排序
        queryWrapper.orderByDesc(DemoEntity::getName);
        demoTest.startPage();
        List<DemoEntity> demoEntityList = this.list(queryWrapper);
        PageInfo<DemoEntity> pageInfo = new PageInfo<>(demoEntityList);
        return pageInfo;
    }

}
