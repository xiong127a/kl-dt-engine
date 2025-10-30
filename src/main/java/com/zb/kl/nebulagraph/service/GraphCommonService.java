package com.zb.kl.nebulagraph.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.vesoft.nebula.client.graph.net.Session;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.nebulagraph.config.NebulaSession;
import com.zb.kl.nebulagraph.dto.GraphShowInfo;
import com.zb.kl.nebulagraph.exception.GraphExecuteException;
import com.zb.kl.nebulagraph.util.NebulaUtil;
import com.zb.kl.kldtcommons.entity.vo.nebulaGraph.AttributeVo;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 图数据库语句执行
 */
@Slf4j
@Service
public class GraphCommonService {

    @Resource
    NebulaSession nebulaSession;

    /**
     * 执行ngql直接返回数据
     * [{"spaceName":"kl_ability_center","latencyInUs":1565,"errors":{"code":0},"data":[{"meta":[null,null,null,null,null],"row":["abilityCode","string","YES","NULL","能力中心code"]},{"meta":[null,null,null,null,null],"row":["relationCode","string","YES","NULL","关联code"]},{"meta":[null,null,null,null,null],"row":["relationName","string","YES","NULL","关联名称"]},{"meta":[null,null,null,null,null],"row":["linkType","string","YES","NULL","关联类型"]},{"meta":[null,null,null,null,null],"row":["REF_guanxileixing","string","YES","NULL","关系类型"]},{"meta":[null,null,null,null,null],"row":["REF_xianxingyinxing","string","YES","NULL","显性隐性"]},{"meta":[null,null,null,null,null],"row":["REF_kaishishijian","string","YES","NULL","开始时间"]},{"meta":[null,null,null,null,null],"row":["REF_jieshushijian","string","YES","NULL","结束时间"]}],"columns":["Field","Type","Null","Default","Comment"]}]
     * @param gql
     * @param voClass
     * @return
     */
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
                log.error("executeJson gql[{}] error,code[{}] msg [{}]", gql, code, error0.getString("message"));
                throw new GraphExecuteException("execute gql error, gql: " + gql +
                    " ,code:" + code + ", message:" + error0.getString("message"));
            }
            JSONArray results = JSONUtil.parseArray(jsonObject.get("results"));
            if (log.isDebugEnabled()){
                log.debug("executeJson返回结果: {}", results);
            }
            return JSONUtil.toList(results, voClass);
        } catch (Exception e) {
            log.error("executeJson gql[{}] error, msg [{}]", gql, e.getMessage());
            return null;
            //throw new GraphExecuteException("execute gql error, gql: " + gql, e);
        }finally {
            /*if (session != null){
                // 修改为正确归还连接到连接池
                try {
                    nebulaSession.returnSession(session);
                } catch (Exception e) {
                    log.warn("Failed to return session to pool", e);
                    session.release();
                }
            }*/
            if (session != null){
                session.release();
            }
        }
    }

    /**
     * 执行ngql返回response
     * @param gql
     * @param voClass
     * @return
     */
    public Response executeJsonWithResponse(String gql, Class<?> voClass) {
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
                return Response.failure(-1, String.format("execute gql error, gql:%s, code:%s, message:%s", gql, code, error0.getString("message")));
            }
            JSONArray results = JSONUtil.parseArray(jsonObject.get("results"));
            if (log.isDebugEnabled()){
                log.debug("executeJson返回结果: {}", results);
            }
            return Response.success(JSONUtil.toList(results, voClass));
        } catch (Exception e) {
            log.error("executeJson gql[{}] error, msg [{}]", gql, e);
            return Response.failure(-1, String.format("execute gql error, gql: %s, error:%s", gql, e));
        }finally {
            /*if (session != null){
                // 修改为正确归还连接到连接池
                try {
                    nebulaSession.returnSession(session);
                } catch (Exception e) {
                    log.warn("Failed to return session to pool", e);
                    session.release();
                }
            }*/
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

    /**
     * 获取边数量
     * @param nGql
     * @return
     */
    public int getEdgeCount(String nGql) {
        try {
            List<AttributeVo> list = executeJson(nGql, AttributeVo.class);
            if (CollUtil.isNotEmpty( list)){
                AttributeVo attributeVo = list.get(0);
                if (CollUtil.isNotEmpty(attributeVo.getData())){
                    AttributeVo.DataBean dataBean = attributeVo.getData().get(0);
                    if (CollUtil.isNotEmpty(dataBean.getRow())){
                        return Integer.parseInt(dataBean.getRow().get(0));
                    }
                }
            }
            return 0;
        } catch (Exception e) {
            log.error("获取边数量异常:", e);
            return 0;
        }
    }

}
