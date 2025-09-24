package com.zb.kl.test.knowledgeGraph;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeCreateDto;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;


/**
 * 生成子图测试
 */
@Slf4j
public class CreateSubGraphTest {

    /**
     * 生成保存子图nGQL
     */
    @Test
    public void testCreateSubGraphNgql() {
        String subGraphCode = "ENTITY_2e91bdaf2cb84ccf824a87441ca70f54";
        String ngql = " RETURN 'INSERT EDGE knowledge_"+subGraphCode+"(abilityCode,relationCode,relationName,linkType,REF_guanxileixing,REF_xianxingyinxing) VALUES \\\"' +\n" +
                "       id(a) + '\\\"->\\\"' + id(b) + '\\\"@' + toString(rank(e)) + ':(' +\n" +
                "       '\"' + coalesce(e.abilityCode, \"\") + '\", ' +\n" +
                "       '\"' + coalesce(e.relationCode, \"\") + '\", ' +\n" +
                "       '\"' + coalesce(e.relationName, \"\") + '\", ' +\n" +
                "       '\"' + coalesce(e.linkType, \"\") + '\", ' +\n" +
                "       '\"' + coalesce(e.REF_guanxileixing, \"\") + '\", ' +\n" +
                "       '\"' + coalesce(e.REF_xianxingyinxing, \"\") + '\\\");' AS insert_stmt";

        System.out.println(ngql);
    }

    /**
     * 生成保存子图nGQL-动态
     */
    @Test
    public void testCreateSubGraphNgql2() {
        StringBuilder entityCondition = new StringBuilder();

        //全量图谱编码
        String subGraphCode = "ENTITY_KnowledgeGraph";
        String organizationEntityCode = "ENTITY_KnowledgeGraph";

        //查询knowledge_ENTITY_KnowledgeGraph的字段有哪些,动态生成字段
        KnowledgeGraphEdgeCreateDto request = new KnowledgeGraphEdgeCreateDto();
        request.setOrganizationEntityCode(organizationEntityCode);
        List<String> columnCodeList = new ArrayList<>();
        columnCodeList.add("abilityCode");
        columnCodeList.add("relationCode");
        columnCodeList.add("relationName");
        columnCodeList.add("linkType");
        columnCodeList.add("REF_xianxingyinxing");
        columnCodeList.add("REF_kaishishijian");
        columnCodeList.add("REF_jieshushijian");
        log.info("全量知识图谱中字段有:{}", JSON.toJSON(columnCodeList));

        String ngql = "MATCH (a)-[e:knowledge_"+organizationEntityCode+"]->(b) WHERE 1==1 ";
        // 添加实体属性条件
        if (entityCondition.length() > 0) {
            ngql += entityCondition.toString();
        }

        // 动态生成插入子图的nGQL字段部分
        StringBuilder fieldBuilder = new StringBuilder();
        StringBuilder valueBuilder = new StringBuilder();
        if (CollUtil.isNotEmpty(columnCodeList)) {
            for (int i = 0; i < columnCodeList.size(); i++) {
                if (i > 0) {
                    fieldBuilder.append(",");
                    //valueBuilder.append(", ");
                }
                fieldBuilder.append(columnCodeList.get(i));
                //valueBuilder.append("\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") + '\"");
                //最后一个元素
                if (i == columnCodeList.size() - 1){
                    valueBuilder.append("'\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") ");
                }else{//其它元素
                    //valueBuilder.append("coalesce(e.").append(columnCodeList.get(i)).append(", \"\") + \"', '\"");
                    valueBuilder.append(" '\"' + coalesce(e.").append(columnCodeList.get(i)).append(", \"\") + '\", ' +\n");
                }
            }
        }

        // 生成插入子图的nGQL, 子图名为: knowledge_【子图实体code】
        ngql += " RETURN 'INSERT EDGE knowledge_" + subGraphCode + "(" + fieldBuilder.toString() + ") VALUES \"' +\n" +
                "       id(a) + '\"->\"' + id(b) + '\"@' + toString(rank(e)) + ':(' +\n" +
                "       " + valueBuilder.toString() + " + '\\\");' AS insert_stmt";

        System.out.println(ngql);
    }

}
