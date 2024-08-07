package com.zb.kl.busi.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zb.kl.busi.service.ArrangeDigitalTwinManageMenuService;
import com.zb.kl.entity.ArrangeDigitalTwinManageMenu;
import com.zb.kl.mapper.ArrangeDigitalTwinManageMenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * @date 2024/8/5 15:37
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@RequiredArgsConstructor
@Service
public class ArrangeDigitalTwinManageMenuServiceImpl implements ArrangeDigitalTwinManageMenuService {
    private final ArrangeDigitalTwinManageMenuMapper twinManageMenuMapper;

    @Override
    public String findArrangeTwinByTwinId(String twinId, String abilityCode) {
        if (StrUtil.isEmpty(twinId) || StrUtil.isEmpty(abilityCode)){
            return null;
        }

        ArrangeDigitalTwinManageMenu twinManageMenu = twinManageMenuMapper.selectOne(Wrappers.lambdaQuery(ArrangeDigitalTwinManageMenu.class)
                .eq(ArrangeDigitalTwinManageMenu::getTwinId, twinId)
                .eq(ArrangeDigitalTwinManageMenu::getAbilityCode, abilityCode)
                .last("limit 1"));

        if (null != twinManageMenu){
            return twinManageMenu.getId();
        }

        return null;
    }
}
