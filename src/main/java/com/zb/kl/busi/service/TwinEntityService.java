package com.zb.kl.busi.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityAlias;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.dto.EntityAlias;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeDataInsertDto;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.model.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @date 2024/8/1 10:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public interface TwinEntityService {
    PageInfo<DigitalTwinEntity> findPage(TwinEntityQuery twinEntityQuery);

    PageInfo<DigitalTwinEntityRelation> getDigitalTwinEntity(TwinEntityQuery twinEntityQuery);

    List<DigitalTwinEntity> getDigitalTwinEntityList(TwinEntityQuery twinEntityQuery);

    void deleteById(String id);

    void deleteEntityByCode(String entityCode);

    void updateDeleteFlag(String id);

    Long countTwinEntity(List<String> arrangeTwinIdList);

    boolean filesUpload(String id, String fileName, MultipartFile file);

    List<TwinEntityVo> getTwinEntityVoList(String twinId, String abilityCode);

    List<Node> organizationTree(String abilityCode, String queryParam, String nodeId);

    Boolean deleteOrganization(String abilityCode, String id);

    DigitalTwinEntity entityDetails(DigitalTwinEntity twinEntity);

    DigitalTwinEntity entityDetailsById(String id);
    DigitalTwinEntity entityDetailsByCode(String code);

    List<TwinBaseVo> getAllElementTwin(String abilityCode);

    Long countEntityByAbilityCode(String abilityCode);

    List<DigitalTwinEntityVo> getEntityByTwinCodes(List<String> twinCodeList, int entityType);

    List<TwinEntityVo> getAbilityAllEntity(String abilityCode);

    Set<String> saveEntityAlias(EntityAlias entityAlias);

    List<DigitalTwinEntityAlias> getEntityAlias(String entityId);

    PageInfo<DigitalTwinEntityRelation> getEntityByOrganization(String abilityCode, String organizationId, Long pageNo, Long pageSize, String entityNameParam);

    Map<String, Object> queryOtherEntities(String abilityCode, String currentTwinCode, String currentEntityCode, String entityName);
    /**
     * 从管理中心添加实体到能力中心
     * @param abilityCode 能力中心code
     * @param organizationIds 所属组织
     * @param entityIds 所选的实体id
     * @param entityType 实体类型，1：组织实体，2：元素实体
     * @param relationCode 关系Code
     * @param relationName 关系名称
     * @return
     */
    Response<Object> manageCenterAddEntity(String abilityCode, String organizationIds, String entityIds, int entityType, String relationCode, String relationName);

    /**
     *
     * @param abilityCode 能力中心code
     * @param entityId 所选的实体id
     * @param entityType 实体类型，1：组织实体，2：元素实体
     * @param organizationIds 所属组织
     * @param alias 别名
     * @return
     */
    Response<Object> updateManageCenterEntity(String abilityCode, String entityId, int entityType, String organizationIds, String alias);

    /**
     * 从能力中心删除管理中心实体
     * @param abilityCode 能力中心code
     * @param entityId 所选的实体id
     * @return
     */
    Response<Object> removeManageCenterEntity(String abilityCode, String entityId);

    void deleteDataTable(String twinCode, String propCodes);

    Boolean doubleNameCheck(String entityName, String userId, String twinCode);

    List<DigitalTwinEntity> orgNameCheck(String abilityCode, String entityName, Integer entityType);


    PageInfo<JSONObject> getTwinEntityProperty(TwinEntityQuery query);

    JSONObject entityPropertyDetails(String entityId, String propertyCode);

    /**
     * 模糊查询实体名称
     * @param entityName
     * @return
     */
    JSONArray dimEntityName(String entityName, Long pageNo, Long pageSize);

    void entityPropertyToVectorDB(String entityId);

    /**
     * 实体属性向量入库
     * @param entity
     * @param digitalTwin
     * @param tableData
     */
    void entityPropToVector(DigitalTwinEntity entity, DigitalTwin digitalTwin, TableData tableData);

    void deleteEntityFromVectorByEntityCode(String entityCode);

    boolean addUpdateEntityRela(String abilityCode, String twinCode, KnowledgeGraphEdgeDataInsertDto dto);

    /**
     *  相似度检测
     * @param entityCode
     */
    void similarityDetection(String entityCode);

}
