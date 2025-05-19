package com.zb.kl.nebulagraph.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.vesoft.nebula.client.graph.net.Session;
import com.zb.kl.nebulagraph.config.NebulaSession;
import com.zb.kl.nebulagraph.dto.GraphShowInfo;
import com.zb.kl.nebulagraph.exception.GraphExecuteException;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.nebulagraph.vo.AttributeVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 图数据库语句执行
 */
@Slf4j
@Service
public class GraphCommonService {

    @Resource
    NebulaSession nebulaSession;

    public List executeJson(String gql, Class<?> voClass) {
        Session session = null;
        try {
            session = nebulaSession.session();
            //log.info("计时-session={}", session);
            final String data = session.executeJson(gql);
            final JSONObject jsonObject = JSON.parseObject(data);
            // 查询语句异常分析, 根据 json 返回结果解析 error 节点信息
            final JSONObject error0 = jsonObject.getJSONArray("errors").getJSONObject(0);
            final Integer code = error0.getInteger("code");
            if (code != 0) {
                throw new GraphExecuteException("execute gql error, gql: " + gql +
                    " ,code:" + code + ", message:" + error0.getString("message"));
            }
            JSONArray results = JSONUtil.parseArray(jsonObject.get("results"));
            if (log.isDebugEnabled()){
                log.debug("executeJson返回结果: {}", results);
            }
            return JSONUtil.toList(results, voClass);
        } catch (Exception e) {
            log.error("executeJson ql[{}] error, msg [{}]", gql, e.getMessage());
            throw new GraphExecuteException("execute gql error, gql: " + gql, e);
        }finally {
            if (session != null){
                session.release();
            }
        }
    }

    public String getVidType(String space) {
        List<AttributeVo> spaceList = executeJson(NebulaUtil.showAttributeInfo(GraphShowInfo.builder()
                        .attribute("space").attributeName(space).space(space).build())
                , AttributeVo.class);
        AttributeVo attributeVo = spaceList.get(0);
        AttributeVo.DataBean dataBean = attributeVo.getData().get(0);
        return dataBean.getRow().get(6);
    }

}
