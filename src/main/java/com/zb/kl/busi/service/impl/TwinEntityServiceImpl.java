package com.zb.kl.busi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.busi.service.TwinEntityService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.entity.*;
import com.zb.kl.kldtcommons.entity.dto.Alias;
import com.zb.kl.kldtcommons.entity.dto.EntityAlias;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtcommons.entity.dto.Organization;
import com.zb.kl.kldtcommons.utils.SnowflakeIdWorker;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicInteger;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtppp.entity.dto.ColumnDefinition;
import com.zb.kl.kldtppp.entity.dto.ColumnValue;
import com.zb.kl.kldtppp.entity.dto.TableData;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeDataInsertDto;
import com.zb.kl.kldtppp.entity.dto.nebula.KnowledgeGraphEdgeDropDto;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityDataInsertUpdateDto;
import com.zb.kl.kldtppp.entity.dto.nebula.TwinEntityPropertyDto;
import com.zb.kl.kldtppp.graphdb.GraphDBOperations;
import com.zb.kl.kldtppp.manticoresearch.EmbeddingSearchService;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.entity.AssociationEntity;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalEntitiesManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.mapper.*;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwinProperty;
import com.zb.kl.kldtskeleton.skeleton.KnowledgeBase;
import com.zb.kl.kldtskeleton.utils.*;
import com.zb.kl.model.DigitalTwinEntityVo;
import com.zb.kl.model.Node;
import com.zb.kl.model.TwinBaseVo;
import com.zb.kl.model.TwinEntityVo;
import com.zb.kl.util.ColUtil;
import com.zb.kl.util.MenuUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @date 2024/8/1 10:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
public class TwinEntityServiceImpl implements TwinEntityService {
    @Resource
    private DigitalTwinEntityMapper digitalTwinEntityMapper;
    @Resource
    private DigitalTwinEntityRelationMapper relationMapper;
    @Resource
    private DigitalTwinEntityAliasMapper aliasMapper;
    @Resource
    private DigitalTwinEntityConfigMapper configMapper;
    @Resource
    private DigitalTwinEntityMcpMapper mcpMapper;
    @Resource
    private KnowledgeGraphEntityRelationMapper graphRelationMapper;

    @Resource
    private DigitalTwinEntityAlignmentMapper alignmentMapper;

    @Resource
    private EmbeddingSearchService searchService;

    @Resource
    private IgniteCacheAble igniteCacheAble;

    @Resource
    private MinioAble minIoUtils;

    @Resource
    private GraphDBOperations graphDBOperations;

    @Value("${minio.bucketName}")
    private String bucketName;

    @Value("${nebula.abilityCenterCode}")
    private String abilityCenterCode;

    @Value("${download_url}")
    private String uploadUrl;

    private static final String PROPERTY_CODE = "PROP_generalPropertyCode";
    // 对齐表
    private static final String vectorTableName = "digital_twin_entity_align";
    // 实体表
    private static final String vectorEntityTableName = "digital_twin_entity";
    private static final List<String> vectorFieldName = List.of("ability_code","entity_id","entity_code","entity_name","twin_id","twin_code","twin_name","organization_id","organization_code","attributes","entity_attributes_vector-float_vector");

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private final SnowflakeIdWorker idWorker = new SnowflakeIdWorker(1, 2);

    @Override
    public PageInfo<DigitalTwinEntity> findPage(TwinEntityQuery twinEntityQuery) {
        DigitalTwinEntity twinEntity = BeanUtil.copyProperties(twinEntityQuery, DigitalTwinEntity.class);
        twinEntity.setEntityName(twinEntityQuery.getName());
        Long pageNo = twinEntityQuery.getPageNo();
        Long pageSize = twinEntityQuery.getPageSize();
        if(pageSize > 1000){
            throw new CommonException("查询条数不能大于1000");
        }
        long total = 0;

        List<DigitalTwinEntity> twinEntities = new ArrayList<>();
        List<String> entityIdList = null;

        List<String> idList = null;
        if (StrUtil.isNotEmpty(twinEntityQuery.getAlias())) {
            List<DigitalTwinEntityAlias> aliasList = aliasMapper.getListByAliasName(twinEntityQuery.getAlias());
            if (!aliasList.isEmpty()) {
                idList = aliasList.stream().map(DigitalTwinEntityAlias::getEntityId).toList();
                twinEntity.setIdList(idList);
            } else {
                return PageInfo.page(twinEntities, total, 0L, pageNo, pageSize);
            }
        }
        if (twinEntityQuery.getEntityType() == 3) {
            twinEntities = digitalTwinEntityMapper.page(twinEntity, (pageNo - 1) * pageSize, pageSize);
            total = digitalTwinEntityMapper.total(twinEntity);
        } else {
            if (StrUtil.isNotEmpty(twinEntityQuery.getOrganizationId())) {
                List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(twinEntityQuery.getAbilityCode(), 1, null);
                // 获取organizationId节点下所有子节点
                Set<String> idSet = new HashSet<>();
                String organizationId = twinEntityQuery.getOrganizationId();
                if (!organizationId.contains(",")){
                    buildChileTreeByRelation(twinEntityQuery.getOrganizationId(), list, idSet);
                    idSet.add(organizationId);
                }else {
                    Arrays.stream(organizationId.split(",")).forEach(id -> {
                        buildChileTreeByRelation(id, list, idSet);
                        idSet.add(id);
                    });
                }
                twinEntity.setOrgIds(new ArrayList<>(idSet));
            }
            entityIdList = relationMapper.page(twinEntity, (pageNo - 1) * pageSize, pageSize);
            if (entityIdList != null && !entityIdList.isEmpty()) {
                total = relationMapper.countPage(twinEntity);
            }
        }
        if(total > 0){
            // 实体
            List<DigitalTwinEntity> entityList = new ArrayList<>((int) total);
            Map<String, List<DigitalTwinEntityAlias>> aliasMap = new HashMap<>();
            List<List<String>> multilayerList = ColUtil.split(entityIdList, 100);
            if(multilayerList != null && !multilayerList.isEmpty()){
                for (List<String> list : multilayerList) {
                    // 实体
                    List<DigitalTwinEntity> dataList = digitalTwinEntityMapper.entityByIdList(list, null);
                    if(dataList != null && !dataList.isEmpty()){
                        entityList.addAll(dataList);
                    }
                    // 别名
                    List<DigitalTwinEntityAlias> aliasList = aliasMapper.listByEntityId(list);
                    if(aliasList != null && !aliasList.isEmpty()){
                        aliasMap.putAll(aliasList.stream().collect(Collectors.groupingBy(DigitalTwinEntityAlias::getEntityId)));
                    }
                }
            }
            // 组织
            Map<String, DigitalTwinEntity> orgMap = new HashMap<>();
            if(!entityList.isEmpty()){
                Set<String> orgIdList = new HashSet<>();
                entityList.forEach(entity -> {
                    if(entity.getOrganizationId() != null){
                        String[] idArray = entity.getOrganizationId().split(",");
                        for(String id : idArray){
                            if(!id.trim().isEmpty()){
                                orgIdList.add(id);
                            }
                        }
                    }
                });
                List<List<String>> multilayerList1 = ColUtil.split(new ArrayList<>(orgIdList), 100);
                if(multilayerList1 != null && !multilayerList1.isEmpty()){
                    for (List<String> list : multilayerList1) {
                        List<DigitalTwinEntity> dataList = digitalTwinEntityMapper.entityByIdList(list, null);
                        if(dataList != null && !dataList.isEmpty()){
                            orgMap.putAll(dataList.stream().collect(Collectors.toMap(DigitalTwinEntity::getId, entity -> entity)));
                        }
                    }
                }
            }
            List<DigitalTwinEntity> finalTwinEntities = twinEntities;
            entityList.forEach(entity -> {
                // 组织名称
                List<String> orgNames = new ArrayList<>();
                String[] idArray = entity.getOrganizationId().split(",");
                for(String id : idArray){
                    if(!id.trim().isEmpty()){
                        if(orgMap.get(id) != null){
                            orgNames.add(orgMap.get(id).getEntityName());
                        }
                    }
                }
                entity.setOrgNames(orgNames);
                // 是否为管理中心添加 2-能力中心实体 3-管理中心添加
                entity.setManageCenterFlag(entity.getEntityType());
                // 获取别名
                List<DigitalTwinEntityAlias> aliasList = aliasMap.get(entity.getId());
                if(aliasList != null && !aliasList.isEmpty()){
                    List<Alias> aList = new ArrayList<>();
                    for(DigitalTwinEntityAlias alias: aliasList){
                        aList.add(new Alias(alias.getId(), alias.getAlias()));
                    }
                    entity.setAliasList(aList);
                }
                // 设置图片地址
                setImageUrl(entity);
                finalTwinEntities.add(entity);
            });
        }
        long totalPage = BigDecimal.valueOf(total) .divide(BigDecimal.valueOf(pageSize), RoundingMode.UP) .longValue();

        return PageInfo.page(twinEntities, total, totalPage, pageNo, pageSize);
    }

    @Override
    public PageInfo<DigitalTwinEntityRelation> getDigitalTwinEntity(TwinEntityQuery query) {
        List<String> orgIdList = null;
        if (StrUtil.isNotEmpty(query.getOrganizationId())) {
            List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(query.getAbilityCode(), 1, null);
            // 获取organizationId节点下所有子节点
            Set<String> idSet = new HashSet<>();
            buildChileTreeByRelation(query.getOrganizationId(), list, idSet);
            idSet.add(query.getOrganizationId());
            orgIdList = new ArrayList<>(idSet);
        }
        long total = 0;
        query.setPageNo((query.getPageNo() - 1) * query.getPageSize());

        List<DigitalTwinEntityRelation> relationList = relationMapper.entityPageList(query, orgIdList);
        if (!relationList.isEmpty()) {
            total = relationMapper.entityCountPage(query, orgIdList);
            log.info("relationList={}, total={}", relationList.size(), total);
        }
        long totalPage = BigDecimal.valueOf(total).divide(BigDecimal.valueOf(query.getPageSize()), RoundingMode.UP).longValue();





        return PageInfo.page(relationList, total, totalPage, query.getPageNo(), query.getPageSize());
    }

    /**
     * 查询实体列表
     * @param twinEntity
     * @return
     */
    @Override
    public List<DigitalTwinEntity> getDigitalTwinEntityList(TwinEntityQuery twinEntity) {
        return digitalTwinEntityMapper.getDigitalTwinEntityList(twinEntity);
    }

    @Override
    public void deleteById(String id) {
        try {
            DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(id);

            if (null == twinEntity) {
                log.error("This entity[id={}] does not exist in the database.", id);

                throw CommonException.error(String.format("This entity[id=%s] does not exist in the database.", id));
            }

            String abilityCode = twinEntity.getAbilityCode();
            String twinCode = twinEntity.getTwinCode();
            String entityCode = twinEntity.getEntityCode();

            //删除实体关系
            relationMapper.deleteEntityRelation(entityCode, abilityCode, null);
            aliasMapper.deleteByEntityId(twinEntity.getId());
//            configMapper.deleteByEntityId(twinEntity.getId());
//            mcpMapper.deleteByEntityId(twinEntity.getId());
            //删除实体数据
            digitalTwinEntityMapper.deleteById(id);

            deleteOther(twinCode, entityCode, twinEntity, abilityCode);
        } catch (Exception e) {
            log.error("Delete twin entity error.", e);

            throw CommonException.error("Delete twin entity error.", e);
        }
    }

    /**
     * 根据实体编码删除实体
     * @param entityCode
     */
    @Override
    public void deleteEntityByCode(String entityCode) {
        try {
            LambdaQueryWrapper <DigitalTwinEntity> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(DigitalTwinEntity::getEntityCode, entityCode);
            DigitalTwinEntity twinEntity = digitalTwinEntityMapper.selectOne(queryWrapper);

            if (null == twinEntity) {
                log.error("This entity[entityCode={}] does not exist in the database.", entityCode);

                throw CommonException.error(String.format("This entity[entityCode=%s] does not exist in the database.", entityCode));
            }

            String id = twinEntity.getId();

            String abilityCode = twinEntity.getAbilityCode();
            String twinCode = twinEntity.getTwinCode();

            //删除实体关系
            relationMapper.deleteEntityRelation(entityCode, abilityCode, null);
            aliasMapper.deleteByEntityId(twinEntity.getId());
//            configMapper.deleteByEntityId(twinEntity.getId());
//            mcpMapper.deleteByEntityId(twinEntity.getId());
            //删除实体数据
            digitalTwinEntityMapper.deleteById(id);

            deleteOther(twinCode, entityCode, twinEntity, abilityCode);
        } catch (Exception e) {
            log.error("Delete twin entity error.", e);

            throw CommonException.error("Delete twin entity error.", e);
        }
    }

    private void deleteOther(String twinCode, String entityCode, DigitalTwinEntity twinEntity, String abilityCode) {
        // 删除实体事件
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (digitalTwin != null) {
            digitalTwin.deleteTableByEntityCode(abilityCode, entityCode);
            digitalTwin.twinEntityLifeCycleEvent(twinCode, entityCode, "DESTROY");
        }

        // 删除实体缓存
        deleteEntityCache(twinEntity);

        //删除图数据库实体数据
        graphDBOperations.deleteTwinEntityData(TwinEntityDataInsertUpdateDto.builder()
                .twinCode(twinCode)
                .entityCode(entityCode)
                .build());
        //删除图数据库中该实体建立的关系,这段暂时不用了,使用WITH EDGE删除点时会同步删除EDGE关系,不用单独删关系
        //graphDBOperations.deleteTwinEntityRelaDataInAndOut(entityCode);

        /**
         * 删除向量库实体
         */
        this.deleteEntityFromVectorByEntityCode(entityCode);

        DigitalEntitiesManager.getInstance().remove(entityCode);

        /**
         * 如果是软件本体，需要将向量库中数据删除,因为软件中功能树叶子节点在向量库中
         */
        if ("Software".equalsIgnoreCase(twinCode)){
            this.deleteVectorDBSoftwareEntity(entityCode, abilityCode);
        }
    }

    /**
     * 删除向量库中软件本体的实体,
     * @param entityCode
     * @param abilityCode
     */
    private void deleteVectorDBSoftwareEntity(String entityCode, String abilityCode) {
        try {
            /**
             * 保存新数据前先将所有旧数据删除再插入,不判断增量,减少数据不一致
             */
            Map<String, Object> deleteMap = Maps.newHashMap();
            Map<String, String> deletePramMap = new HashMap<>();
            deletePramMap.put("entity_code", entityCode);
            deleteMap.put("operateType", "3");//2-删除
            deleteMap.put("dataParam", deletePramMap);
            String deleteUrl = String.format("%s/gateway/%s/twin/Software/entity/%s/service/SERV_manticoreSearch",
                    SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl(),
                    abilityCode,
                    entityCode);
            log.info("删除向量库数据开始[url={}, request={}].", deleteUrl, deleteMap);
            //deleteResponseStr格式：{"code":0,"msg":"请求成功！","data":{"schema":[{"code":"result","dataType":"STRING","name":"result","description":"","ordinal":0}],"data":[{"result":"{\"code\":200,\"data\":{\"result\":\"created\",\"created\":true,\"id\":6.2001524721036841E18,\"table\":\"entity_tree_node\",\"status\":201},\"message\":\"操作成功\"}"}]}}
            String deleteResponseStr = HttpUtilities.postWithTrace(deleteUrl, JSON.toJSONString(deleteMap));
            log.info("删除向量库数据结束[url={}, response={}].", deleteUrl, deleteResponseStr);
            /*----------------------------------删除向量库中的旧数据-END----------------------------------------*/
        } catch (Exception e) {
            log.error("删除向量库数据异常e={}", e);
        }
    }

    @Override
    public void updateDeleteFlag(String id) {
        DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(id);

        if (null == twinEntity) {
            log.error("This entity[id={}] does not exist in the database.", id);

            throw CommonException.error(String.format("This entity[id=%s] does not exist in the database.", id));
        }

        String abilityCode = twinEntity.getAbilityCode();
        String twinCode = twinEntity.getTwinCode();
        String entityCode = twinEntity.getEntityCode();
        twinEntity.setDeleteFlag(1);
        digitalTwinEntityMapper.update(twinEntity);

        relationMapper.deleteEntityRelation(entityCode, abilityCode, null);
        aliasMapper.deleteByEntityId(twinEntity.getId());

        deleteOther(twinCode, entityCode, twinEntity, abilityCode);
    }

    public void deleteEntityCache(DigitalTwinEntity twinEntity) {
        try {
            //remove already created entityCode of cache
            igniteCacheAble.delSetValue(Constant.DIGITAL_TWIN_ENTITY_CODE, twinEntity.getEntityCode());

            //remove dbEntityCode mapping entityCode relation
            igniteCacheAble.delKey(Constant.ENTITY_MAPPING_PRE + twinEntity.getEntityCode());

            //remove entityDataId of cache
            igniteCacheAble.delKey(Constant.DIGITAL_TWIN_ENTITY_PRE + twinEntity.getAbilityCode() +
                    ":" + twinEntity.getTwinCode() + ":" + twinEntity.getEntityCode());

            // 删除缓存中的实体基本信息
            igniteCacheAble.delKey(Constant.ENTITY_BASE_INFO_PRE + twinEntity.getEntityCode());
        } catch (Exception e) {
            log.error("deleteEntityCache异常,e={}", e);
        }
    }


    @Override
    public Long countTwinEntity(List<String> arrangeTwinIdList) {
        return digitalTwinEntityMapper.countTwinEntity(arrangeTwinIdList);
    }

    @Override
    public boolean filesUpload(String id, String fileName, MultipartFile file) {
        try {
            DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(id);
            if (twinEntity == null) {
                log.error("id = {}, 没有获取到实体", id);
                return false;
            }
            if (StringUtils.isNotEmpty(twinEntity.getFileUrl())) {
                // 删除minio文件
                String[] split = twinEntity.getFileUrl().split(",");
                if (split.length == 2) {
                    minIoUtils.removeObject(bucketName, split[1]);
                }
                twinEntity.setFileUrl("");
            }

            if (file != null && file.getSize() > 0) {
                // 上传
                MinIoUploadResDTO resFile = minIoUtils.upload(file, bucketName, MinioAble.MINIO_BUCKET_FILE_PATH);
                String path = fileName + "," + resFile.getMinFileName();
                twinEntity.setFileUrl(path);
            }
            digitalTwinEntityMapper.update(twinEntity);
            return true;
        } catch (Exception e) {
            log.error("filesUpload twin entity error.", e);
        }
        return false;
    }

    @Override
    public List<TwinEntityVo> getTwinEntityVoList(String twinCode, String abilityCode) {
        List<DigitalTwinEntity> list = digitalTwinEntityMapper.getTwinEntityByTwinCodeAndAbilityCode(twinCode, abilityCode);
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        return getCollect(list);
    }

    @Override
    public List<Node> organizationTree(String abilityCode, String queryParam, String nodeId) {
        List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(abilityCode, 1, queryParam);
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        List<Node> voList = new ArrayList<>(list.size());
        for (DigitalTwinEntityRelation entity : list) {
            long updateTime = entity.getUpdateTime().getTime();
            Node vo = Node.builder()
                    .id(entity.getEntityId())
                    .code(entity.getEntityCode())
                    .name(entity.getEntityName())
                    .updateTime(updateTime)
                    .twinCode(entity.getTwinCode())
                    .entityCode(entity.getEntityCode())
                    .parentNodeId(entity.getOrganizationId()).build();
            nodeHandle(vo, entity.getTwinCode(), entity.getEntityCode(), abilityCode);
            voList.add(vo);
        }
        MenuUtils menuTree = new MenuUtils(voList);
        if (StrUtil.isNotEmpty(nodeId)) {
            Node node = menuTree.getAllTreeNode(nodeId);
            voList.clear();
            voList.add(node);
        } else {
            voList = menuTree.buildTree();
        }
        voList.sort(Comparator.comparingLong(Node::getUpdateTime));
        return voList;
    }

    private void nodeHandle(Node node, String twinCode, String entityCode, String abilityCode) {
        JSONObject result = getKnowledgeBasePropertyValues(twinCode, "PROP_KnowledgeBaseDocList", entityCode, abilityCode);
        if (result != null) {
            Node.KnowledgeBaseData data = new Node.KnowledgeBaseData();
            data.setSize(result.getIntValue("size"));
            data.setFileNum(result.getIntValue("fileNum"));
            DigitalTwinEntityConfig entityConfig = configMapper.getByEntityCode(entityCode);
            if (entityConfig != null) {
                String configInfo = entityConfig.getConfigInfo();
                if (StrUtil.isNotEmpty(configInfo)) {
                    JSONObject configInfoObj = JSON.parseObject(configInfo);
                    JSONArray arr = configInfoObj.getJSONArray("indexRule");
                    if (arr != null && !arr.isEmpty()) {
                        JSONObject obj = arr.getJSONObject(0);
                        if (obj != null) {
                            String indexingTechnique = obj.getString("indexingTechnique");
                            data.setIndexingTechnique(indexingTechnique);
                        }
                    }

                }
            } else {
                log.warn("当前知识库默认配置不存在！请保存默认配置！twinCode: {}, entityCode: {}, abilityCode: {}", twinCode, entityCode, abilityCode);
            }
            node.setKnowledgeBaseData(data);
        }
    }

    private JSONObject getKnowledgeBasePropertyValues(String twinCode, String propCodes, String entityCode, String abilityCode) {
        DigitalTwin knowledgeBase = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == knowledgeBase) {
            log.error("twinCode = {}, 没有获取到实例", twinCode);
            return null;
        }
        if (!knowledgeBase.getTwinningDefinition().getLineages().contains("KnowledgeBase")) {
            log.error("该本体[{}]不属于知识库", twinCode);
            return null;
        }
        JSONObject retObj = new JSONObject();
        LocalStoreInfo localStoreInfo = LocalStoreInfo.builder()
                .entityCode(entityCode)
                .abilityCode(abilityCode)
                .serviceCode("dataQueryList")
                .twinCode(twinCode)
                .build();

        try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {

            KVCollection params = new KVCollection();
            params.put("pageNumber", new BasicInteger(1));
            params.put("pageSize", new BasicInteger(10000));
            params.put("whereData", null);
            params.put("propCode", new BasicString(propCodes));
            DataSet dataSet = (DataSet) knowledgeBase.executeService("dataQueryList", params);
            log.info("数据表分页列表结果DataSet => " + JSON.toJSONString(dataSet.toJSONFormatMap()));
            if (null == dataSet || dataSet.isEmpty()) {
                retObj.put("size", 0);
                retObj.put("fileNum", 0);
                return retObj;
            }

            LinkedList list = (LinkedList) dataSet.getFirstRow().getValue("result");
            if (list.isEmpty()) {
                retObj.put("size", 0);
                retObj.put("fileNum", 0);
                return retObj;
            }
            org.json.JSONObject jsonObject = (org.json.JSONObject) list.get(0);
            List<Map<String, Object>> mapList = (List<Map<String, Object>>) jsonObject.get("result");
            int allSize = 0;

            for (Object o : mapList) {
                Map<String, Object> map = (Map<String, Object>) o;
                Object sizeObj = map.get("size");
                Object uniqueId = map.get("uniqueId");
                Object name = map.get("name");
                int size = 0;
                if (sizeObj instanceof Integer sizeInt) {
                    size = sizeInt;
                } else if (sizeObj instanceof String sizeStr) {
                    size = Integer.parseInt(sizeStr);
                } else {
                    log.error(String.format("该文件的数据量存储错误!!! uniqueId:%s, name:%s", uniqueId, name));
                }
                allSize += size;
            }

            retObj.put("size", allSize);
            retObj.put("fileNum", mapList.size());
            return retObj;
        } catch (Exception e) {
            log.error("知识库获取文档列表失败!", e);
            throw new RuntimeException("知识库获取文档列表失败!");
        }
    }

    @Override
    public Boolean deleteOrganization(String abilityCode, String id) {
        if(digitalTwinEntityMapper.organizationExistEntity(abilityCode, id) > 0){
            return false;
        }

        List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(abilityCode, 1, null);
        if (list.isEmpty()) {
            return false;
        }
        Set<String> idSet = new HashSet<>();
        buildChileTreeByRelation(id, list, idSet);
        if (!idSet.isEmpty()) {
            if (relationMapper.countTwinEntityByRelation(new ArrayList<>(idSet)) > 0L) {
                return false;
            }
        }
        // 删除实体事件
        DigitalTwinEntityRelation entity = list.stream().filter(v -> id.equals(v.getEntityId())).findFirst().orElse(null);
        if (entity != null) {
            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(entity.getTwinCode());
            if (digitalTwin != null) {
                digitalTwin.twinEntityLifeCycleEvent(entity.getTwinCode(), entity.getEntityCode(), "DESTROY");
            }

            // 删除实体缓存
            DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(entity.getEntityId());
            deleteEntityCache(twinEntity);

            // 删除关联关系
            relationMapper.deleteById(entity.getId());
        }
        //若该组织实体的本体是【知识图谱】,则删除相应的Nebula中EDGE
        deleteKnowledgeGraphEdge(abilityCode, id);

        // 若该组织实体的本体是知识库及子知识库，则删除对应的知识库配置和知识库向量表
        deleteKnowledgeBaseRelated(abilityCode, id);

        // 删除具体实体
        digitalTwinEntityMapper.deleteById(id);
        return true;
    }

    /**
     * 删除知识库周边；若该组织实体的本体是知识库及子知识库，则删除对应的知识库配置和知识库向量表
     * @param abilityCode 能力中心code
     * @param id 组织实体id
     */
    private void deleteKnowledgeBaseRelated(String abilityCode, String id) {
        try {
            DigitalTwin knowledgeBaseDigitalTwin = DigitalTwinManager.getInstance().getEntity("KnowledgeBase");
            if (null == knowledgeBaseDigitalTwin) {
                log.error("内置知识库缺失！ [{}]", "KnowledgeBase");
                throw new RuntimeException("内置知识库缺失！ [KnowledgeBase]");
            }
            StringBuilder lineagesPathBuilder = new StringBuilder();
            List<String> lineagesList = knowledgeBaseDigitalTwin.getTwinningDefinition().getEntityReferences().getLineages();
            lineagesList.forEach(lineage -> {
                lineagesPathBuilder.append("/").append(lineage);
            });
            lineagesPathBuilder.append("/");
            String lineages = lineagesPathBuilder.toString();
            DigitalTwinEntity digitalTwinEntity = digitalTwinEntityMapper.getById(id);
            if (null == digitalTwinEntity) {
                log.info("当前要删除的实体不存在！ id: {}", id);
                return;
            }
            if (!digitalTwinEntity.getLineagesPath().startsWith(lineages)) {
                log.info("当前实体不是知识库实体！ entityCode: {}, twinCode: {}, abilityCode: {}", digitalTwinEntity.getEntityCode(), digitalTwinEntity.getTwinCode(), digitalTwinEntity.getAbilityCode());
                log.info("当前实体的本体血缘：{} ； 知识库本体血缘：{}", digitalTwinEntity.getLineagesPath(), lineages);
                return;
            }
            // 删除知识库向量表
            String tableName = KnowledgeBase.VECTOR_TABLE_NAME_PREFIX + digitalTwinEntity.getEntityCode().toLowerCase();
            searchService.deleteTable(tableName);
            // 删除知识库配置
            configMapper.deleteByEntityId(digitalTwinEntity.getId());
        } catch (Exception e) {
            log.error("知识库组织实体删除异常！ deleteKnowledgeBase异常,e = {}", e.getMessage());
            throw new RuntimeException("知识库组织实体删除异常！ e = " + e.getMessage());
        }
    }

    /**
     * 若该组织实体的本体是【知识图谱】,则删除相应的Nebula中EDGE
     * @param abilityCode
     * @param id
     */
    private void deleteKnowledgeGraphEdge(String abilityCode, String id) {
        try {
            log.info("删除【知识图谱】下的组织实体,同时删除Nebula中EDGE,abilityCode={},id={}", abilityCode, id);
            DigitalTwinEntity digitalTwinEntity = digitalTwinEntityMapper.getById(id);
            if (digitalTwinEntity != null && StringUtils.equals(digitalTwinEntity.getTwinCode(), "KnowledgeGraph")){
                graphDBOperations.dropKnowledgeGraphEdge(KnowledgeGraphEdgeDropDto.builder()
                        .abilityCode(abilityCode)
                        .organizationEntityCode(digitalTwinEntity.getEntityCode())
                        .build());
            }
        } catch (Exception e) {
            log.error("deleteKnowledgeGraphEdge异常,e={}", e);
        }
    }

    @Override
    public DigitalTwinEntity entityDetailsById(String id) {
        DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(id);
        if (twinEntity == null) {
            return null;
        }
        return entityDetails(twinEntity);
    }

    @Override
    public DigitalTwinEntity entityDetailsByCode(String code) {
        DigitalTwinEntity twinEntity = digitalTwinEntityMapper.queryEntityByCode(code);
        if (twinEntity == null) {
            return null;
        }
        return entityDetails(twinEntity);
    }

    public void setImageUrl(DigitalTwinEntity twinEntity) {
        if (StrUtil.isNotEmpty(twinEntity.getFileUrl())) {
            String[] array = twinEntity.getFileUrl().split(",");
            String filePath = array[1];
            String[] arrayData = filePath.split("/");
            String imageName = arrayData[arrayData.length - 1];
            twinEntity.setImageUrl(uploadUrl + imageName);
        } else {
            DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinEntity.getTwinCode());
            if (digitalTwin != null) {
                twinEntity.setImageUrl(digitalTwin.getIconUrl());
            }
        }
    }

    @Override
    public DigitalTwinEntity entityDetails(DigitalTwinEntity twinEntity) {
        setImageUrl(twinEntity);
        // 获取组织名称
        if (StrUtil.isNotEmpty(twinEntity.getOrganizationId())) {
            String[] orgIds = twinEntity.getOrganizationId().split(",");
            List<Organization> orgList = new ArrayList<>();
            for (String orgId : orgIds) {
                DigitalTwinEntity organization = digitalTwinEntityMapper.getById(orgId);
                if (organization != null) {
                    Organization o = new Organization();
                    o.setOrganizationId(organization.getId());
                    o.setOrganizationCode(organization.getEntityCode());
                    o.setOrganizationName(organization.getEntityName());
                    orgList.add(o);
                }
                twinEntity.setOrgList(orgList);
            }
        }
        // 获取别名
        List<DigitalTwinEntityAlias> list = aliasMapper.getEntityAliasList(twinEntity.getId());
        if (CollUtil.isNotEmpty(list)) {
            List<Alias> aliasList = new ArrayList<>();
            for (DigitalTwinEntityAlias alias : list) {
                aliasList.add(new Alias(alias.getId(), alias.getAlias()));
            }
            twinEntity.setAliasList(aliasList);
        }
        return twinEntity;
    }

    @Override
    public List<TwinBaseVo> getAllElementTwin(String abilityCode) {
        List<DigitalTwinEntityRelation> list = relationMapper.getTwinByAbilityCode(abilityCode);
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        List<TwinBaseVo> listVo = new ArrayList<>();
        for (DigitalTwinEntityRelation entity : list) {
            TwinBaseVo vo = new TwinBaseVo();
            vo.setTwinId(entity.getTwinId());
            vo.setTwinCode(entity.getTwinCode());
            vo.setTwinName(entity.getTwinName());
            listVo.add(vo);
        }
        return listVo;
    }

    @Override
    public Long countEntityByAbilityCode(String abilityCode) {
        return digitalTwinEntityMapper.countEntityByAbilityCode(abilityCode);
    }

    @Override
    public List<DigitalTwinEntityVo> getEntityByTwinCodes(List<String> twinCodeList, int entityType) {
        List<DigitalTwinEntity> digitalTwinEntityList = digitalTwinEntityMapper.getEntityByTwinCodes(twinCodeList, entityType);
        if (digitalTwinEntityList.isEmpty()) {
            return null;
        }
        List<DigitalTwinEntityVo> entityVos = new ArrayList<>(digitalTwinEntityList.size());
        for (DigitalTwinEntity entity : digitalTwinEntityList) {
            DigitalTwinEntityVo vo = new DigitalTwinEntityVo();
            vo.setId(entity.getId());
            vo.setEntityCode(entity.getEntityCode());
            vo.setEntityName(entity.getEntityName());
            vo.setTwinId(entity.getTwinId());
            vo.setTwinCode(entity.getTwinCode());
            vo.setTwinName(entity.getTwinName());
            entityVos.add(vo);
        }
        return entityVos;
    }

    @Override
    public List<TwinEntityVo> getAbilityAllEntity(String abilityCode) {
        List<DigitalTwinEntity> list = digitalTwinEntityMapper.getAbilityAllEntity(abilityCode);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return getCollect(list);
    }

    @Override
    public Set<String> saveEntityAlias(EntityAlias entityAlias) {
        Set<String> aliasSet = new HashSet<>();
        Date now = new Date();
        List<Alias> aliasList = entityAlias.getAlias();

        aliasMapper.deleteByEntityId(entityAlias.getEntityId());

        for (Alias alias : aliasList) {
            DigitalTwinEntityAlias newEntityAlias = new DigitalTwinEntityAlias();
            newEntityAlias.setEntityId(entityAlias.getEntityId());
            newEntityAlias.setEntityCode(entityAlias.getEntityCode());
            newEntityAlias.setEntityName(entityAlias.getEntityName());
            if (StrUtil.isEmpty(alias.getId())) {
                // 别名已存在、别名与实体名称重复（需要查询实体表），则跳过
                if (aliasMapper.getByAlias(alias.getAlias()) > 0 || digitalTwinEntityMapper.countByName(alias.getAlias()) > 0) {
                    aliasSet.add(alias.getAlias());
                    continue;
                }
                newEntityAlias.setId(idWorker.nextId() + "");
                newEntityAlias.setAlias(alias.getAlias());
                newEntityAlias.setCreateTime(now);
                newEntityAlias.setUpdateTime(now);
                aliasMapper.save(newEntityAlias);
            }
        }
        return aliasSet;
    }

    @Override
    public List<DigitalTwinEntityAlias> getEntityAlias(String entityId) {
        return aliasMapper.getEntityAliasList(entityId);
    }

    @Override
    public PageInfo<DigitalTwinEntityRelation> getEntityByOrganization(String abilityCode, String organizationId, Long pageNo, Long pageSize, String entityNameParam) {
        List<String> orgIdList = null;
        if (StrUtil.isNotEmpty(organizationId)) {
            List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(abilityCode, 1, null);
            // 获取organizationId节点下所有子节点
            Set<String> idSet = new HashSet<>();
            buildChileTreeByRelation(organizationId, list, idSet);
            idSet.add(organizationId);
            orgIdList = new ArrayList<>(idSet);
        }
        List<DigitalTwinEntityRelation> relationList = relationMapper.getEntityByNode(abilityCode, orgIdList, (pageNo - 1) * pageSize, pageSize, entityNameParam);
        for (DigitalTwinEntityRelation relation : relationList) {
            DigitalTwinEntity twinEntity = digitalTwinEntityMapper.getById(relation.getEntityId());
            setImageUrl(twinEntity);
            relation.setImageUrl(twinEntity.getImageUrl());
        }
        long total = relationMapper.getEntityByNodeCount(abilityCode, orgIdList, entityNameParam);
        long totalPage = BigDecimal.valueOf(total).divide(BigDecimal.valueOf(pageSize), RoundingMode.UP).longValue();
        return PageInfo.page(relationList, total, totalPage, pageNo, pageSize);
    }

    @Override
    public Map<String, Object> queryOtherEntities(String abilityCode, String currentTwinCode, String currentEntityCode, String entityName) {
        Map<String, Object> result = new HashMap<>();

        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(currentTwinCode);
        if (null == digitalTwin) {
            log.error("No twin instance[{}] was obtained.", currentTwinCode);

            return result;
        }

        try {
            LocalStoreInfo localStoreInfo = new LocalStoreInfo();
            localStoreInfo.setAbilityCode(abilityCode);
            localStoreInfo.setTwinCode(currentTwinCode);
            localStoreInfo.setEntityCode(currentEntityCode);
            localStoreInfo.setEntityDataId(currentEntityCode);

            Set<String> relationEntityCodes = new HashSet<>();
            try (DigitalEntityReserver ignore = new DigitalEntityReserver(localStoreInfo)) {
                DataSet relationDataSet = digitalTwin.getRelationEntityCode(null, null, null, null);

                KVCollectionList kvCollections = relationDataSet.getData();
                if (!kvCollections.isEmpty()) {
                    for (KVCollection kvCollection : kvCollections) {
                        List<AssociationEntity.RelatedEntity> relationEntities = (List) kvCollection.getValue("relationEntities");

                        if (!relationEntities.isEmpty()) {
                            for (AssociationEntity.RelatedEntity relatedEntity : relationEntities) {
                                relationEntityCodes.add(relatedEntity.getRelationEntityCode());
                            }
                        }
                    }
                }
            }

            List<DigitalTwinEntity> digitalTwinEntities = digitalTwinEntityMapper.listTwinEntities(abilityCode, entityName);
            digitalTwinEntities.removeIf(entity -> relationEntityCodes.contains(entity.getEntityCode()) || currentEntityCode.equals(entity.getEntityCode()));

            result.put("total", digitalTwinEntities.size());

            List<TwinEntityVo> voList = new ArrayList<>();
            digitalTwinEntities.stream().limit(100).forEach(entity -> {
                TwinEntityVo vo = new TwinEntityVo();
                vo.setId(entity.getId());
                vo.setTwinId(entity.getTwinId());
                vo.setTwinCode(entity.getTwinCode());
                vo.setEntityCode(entity.getEntityCode());
                vo.setEntityName(entity.getEntityName());

                voList.add(vo);
            });
            result.put("data", voList);
        } catch (Exception e) {
            log.error("Failed to get a related entity.", e);

            return result;
        }

        return result;
    }

    @Override
    public Response<Object> manageCenterAddEntity(String abilityCode, String organizationIds, String entityIds, int entityType, String relationCode, String relationName) {
        if (entityType == 2 && StrUtil.isEmpty(organizationIds)) {
            return Response.failure("请选择组织");
        }
        String[] entityIdArray = entityIds.split(",");
        List<String> entityIdList = Arrays.asList(entityIdArray);
        long count = relationMapper.isManageCenterEntity(abilityCode, entityIdList, entityType);
        if (count > 0) {
            return Response.failure("已选实体部分已存在");
        }
        for (String entityId : entityIdList) {
            DigitalTwinEntity entity = digitalTwinEntityMapper.getById(entityId);
            if (entity == null) {
                log.error("实体不存在");
                continue;
            }

            if (StrUtil.isEmpty(organizationIds)) {
                // 只有组织实体 organizationIds才有可能为null
                saveEntityRelation(abilityCode, entityId, null, entityType, relationCode, relationName, entity);
            } else {
                String[] orgIdArray = organizationIds.split(",");
                for (String orgId : orgIdArray) {
                    saveEntityRelation(abilityCode, entityId, orgId, entityType, relationCode, relationName, entity);
                }
            }
        }
        return Response.success();
    }

    @Override
    public Response<Object> updateManageCenterEntity(String abilityCode, String entityId, int entityType, String organizationIds, String alias) {
        List<DigitalTwinEntityRelation> relationList = relationMapper.getEntityByAbilityCodeAndEntityId(abilityCode, entityType, entityId);
        if (CollUtil.isEmpty(relationList)) {
            return Response.failure("实体不存在");
        }
        // 如果是组织实体，并且修改了上级组织，则判断是否是当前组织的子节点
        DigitalTwinEntityRelation relation = relationList.get(0);
        if (entityType == 1) {
            if(StrUtil.isNotEmpty(relation.getOrganizationId()) && !relation.getOrganizationId().equals(organizationIds)){
                List<DigitalTwinEntityRelation> list = relationMapper.getTwinEntityByEntityType(abilityCode, 1, null);
                // 获取organizationId节点下所有子节点
                Set<String> idSet = new HashSet<>();
                buildChileTreeByRelation(relation.getOrganizationId(), list, idSet);
                if (idSet.contains(organizationIds)) {
                    return Response.failure("不能选择当前组织的下级组织");
                }
            }
            relation.setOrganizationId(organizationIds);
            relationMapper.update(relation);
        } else {
            relationMapper.deleteByEntityAbilityCode(relation.getEntityCode(), abilityCode);
            DateTime dateTime = DateUtil.date();
            String[] organizationIdArray = organizationIds.split(",");
            for (String id : organizationIdArray) {
                DigitalTwinEntityRelation entityRelation = new DigitalTwinEntityRelation();
                entityRelation.setId(idWorker.nextId() + "")
                        .setEntityId(entityId)
                        .setEntityCode(relation.getEntityCode())
                        .setEntityName(relation.getEntityName())
                        .setEntityType(entityType)
                        .setTwinCode(relation.getTwinCode())
                        .setTwinId(relation.getTwinId())
                        .setTwinName(relation.getTwinName())
                        .setManageCenterFlag(1)
                        .setAbilityCode(abilityCode)
                        .setRelationCode(relation.getRelationCode())
                        .setRelationName(relation.getRelationName())
                        .setOrganizationId(id)
                        .setCreateTime(dateTime)
                        .setUpdateTime(dateTime);
                relationMapper.save(entityRelation);
            }
            if (StrUtil.isNotEmpty(alias)) {
                EntityAlias entityAlias = new EntityAlias();
                entityAlias.setEntityId(entityId);
                entityAlias.setEntityCode(relation.getEntityCode());
                entityAlias.setEntityName(relation.getEntityName());
                String[] aliasArray = alias.split(",");
                List<Alias> aliasList = new ArrayList<>();
                for (String a : aliasArray) {
                    Alias al = new Alias();
                    al.setAlias(a);
                    aliasList.add(al);
                }
                entityAlias.setAlias(aliasList);
                saveEntityAlias(entityAlias);
            }
        }
        return Response.success();
    }

    @Override
    public Response<Object> removeManageCenterEntity(String abilityCode, String entityId) {
        relationMapper.deleteByEntityId(abilityCode, entityId);
        return Response.success();
    }

    @Override
    public void deleteDataTable(String twinCode, String propCodes) {
        // 删除实体事件
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (digitalTwin != null) {
            digitalTwin.deleteDataTable(propCodes);
        }
    }

    @Override
    public Boolean doubleNameCheck(String entityName, String userId, String twinCode) {
        return digitalTwinEntityMapper.countByNameUserId(entityName, userId, twinCode) > 0;
    }

    @Override
    public List<DigitalTwinEntity> orgNameCheck(String abilityCode, String entityName, Integer entityType) {
        return digitalTwinEntityMapper.orgNameCheck(abilityCode, entityName, entityType);
    }

    @Override
    public PageInfo<JSONObject> getTwinEntityProperty(TwinEntityQuery query) {
        LambdaQueryWrapper<DigitalTwinEntity> qw = new LambdaQueryWrapper<>();
        qw.eq(DigitalTwinEntity::getEntityCode, query.getOrganizationCode())
                .eq(DigitalTwinEntity::getAbilityCode, query.getAbilityCode())
                .eq(DigitalTwinEntity::getEntityType, 1);
        DigitalTwinEntity orgEntity = digitalTwinEntityMapper.selectOne(qw);
        if (null == orgEntity) {
            log.error("没有当前组织 {}", query.getOrganizationCode());
            throw new RuntimeException("没有当前组织 " + query.getOrganizationCode());
        }
        query.setOrganizationId(orgEntity.getId());
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(query.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", query.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + query.getTwinCode());
        }
//        query.setAudit(2);
        PageInfo<DigitalTwinEntity> pageInfo = findPage(query);
        List<DigitalTwinEntity> twinEntities = pageInfo.getTotalList();
        if(twinEntities.isEmpty()){
            return PageInfo.page(new ArrayList<>(), 0L, 0L, query.getPageNo(), query.getPageSize());
        }
        String propertyName = query.getPropertyCode() ;//"PROP_event";  DS_PROP_eventRelationship_DT_MilitaryIncident
        List<JSONObject> list = new ArrayList<>();
        for(DigitalTwinEntity entity : twinEntities){
            //设置上级组织与新建实体的包含关系
            LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                    .abilityCode(entity.getAbilityCode())
                    .twinCode(entity.getTwinCode())
                    .entityCode(entity.getEntityCode())
                    .entityDataId(entity.getEntityCode())
                    .build();
            try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
                DataSet dataSet = digitalTwin.getAspectValues(propertyName, null);
                if(dataSet.isEmpty()){
                    continue;
                }
                KVCollection kv = dataSet.getFirstRow();
                JSONObject map = new JSONObject();
                map.put("entityId", entity.getId());
                map.put("entityName", entity.getEntityName());
                map.put("entityCode", entity.getEntityCode());
                JSONArray array = new JSONArray();
                map.put("propertyList", array);
                List<FieldDefinition> list1 = dataSet.getSchema().getFields();
                for (FieldDefinition fieldDefinition : list1) {
                    Object value = kv.getValue(fieldDefinition.getCode());
                    if(value == null){
                        value = "";
                    }
                    JSONObject json = new JSONObject();
                    json.put("fieldName", fieldDefinition.getName());
                    json.put("fieldCode", fieldDefinition.getCode());
                    json.put("fieldValue", value);
                    array.add(json);
                }
                list.add(map);
            } catch (Exception e) {
                log.error("获取孪生体属性异常", e);
            }
        }
        return PageInfo.page(list, pageInfo.getTotal(), pageInfo.getTotalPage(), query.getPageNo(), query.getPageSize());
    }

    @Override
    public JSONObject entityPropertyDetails(String entityId, String propertyCode) {
        DigitalTwinEntity entity = digitalTwinEntityMapper.selectById(entityId);
        if (null == entity) {
            log.error("没有当前实体 {}", entityId);
            throw new RuntimeException("没有当前实体 " + entityId);
        }
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(entity.getTwinCode());
        if (null == digitalTwin) {
            log.error("没有当前孪生体 {}", entity.getTwinCode());
            throw new RuntimeException("没有当前孪生体 " + entity.getTwinCode());
        }
        //设置上级组织与新建实体的包含关系
        LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                .abilityCode(entity.getAbilityCode())
                .twinCode(entity.getTwinCode())
                .entityCode(entity.getEntityCode())
                .entityDataId(entity.getEntityCode())
                .build();
        JSONObject map = new JSONObject();
        try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
            DataSet dataSet = digitalTwin.getAspectValues(propertyCode, null);
            if(dataSet.isEmpty()){
                log.error("当前孪生体 = {},没有此属性 = {}", entity.getTwinCode(), propertyCode);
                throw new RuntimeException("当前孪生体 = " + entity.getTwinCode()+", 没有此属性 = "+propertyCode);
            }
            KVCollection kv = dataSet.getFirstRow();
            map.put("entityId", entity.getId());
            map.put("entityName", entity.getEntityName());
            map.put("entityCode", entity.getEntityCode());
            JSONArray array = new JSONArray();
            map.put("propertyList", array);
            List<FieldDefinition> list1 = dataSet.getSchema().getFields();
            for (FieldDefinition fieldDefinition : list1) {
                Object value = kv.getValue(fieldDefinition.getCode());
                if(value == null){
                    value = "";
                }
                JSONObject json = new JSONObject();
                json.put("fieldName", fieldDefinition.getName());
                json.put("fieldCode", fieldDefinition.getCode());
                json.put("fieldType", fieldDefinition.getDataType());
                json.put("fieldValue", value);
                array.add(json);
            }
            return map;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public JSONArray dimEntityName(String entityName, Long pageNo, Long pageSize) {
        if(pageNo == null || pageNo < 0){
            pageNo = 0L;
        }
        if(pageSize == null || pageSize < 0){
            pageSize = 10L;
        }
        List<DigitalTwinEntity> list = digitalTwinEntityMapper.dimEntityName(entityName, pageNo, pageSize);
        if(list == null || list.isEmpty()){
            return new JSONArray();
        }
        JSONArray array = new JSONArray();
        for (DigitalTwinEntity entity : list){
            JSONObject json = new JSONObject();
            json.put("entityId", entity.getId());
            json.put("entityCode", entity.getEntityCode());
            json.put("entityName", entity.getEntityName());
            json.put("twinCode", entity.getTwinCode());
            array.add(json);
        }
        return array;
    }

    @Override
    public void entityPropertyToVectorDB(String entityId) {
        // 创建向量表
        createVectorizerTable();

        DigitalTwinEntity entity = digitalTwinEntityMapper.selectById(entityId);
        TableData tableData = createTableData(entity, vectorTableName);
        // 获取孪生体实例对象
        DigitalTwin digitalTwin = getDigitalTwin(entity.getTwinCode());
        if (null == digitalTwin) {
            return;
        }
        // 实体属性添加向量库
        entityPropToVector(entity, digitalTwin, tableData);
    }

    public TableData createTableData(DigitalTwinEntity entity, String tableName){
        TableData tableData = new TableData();
        List<ColumnValue> documentData = new ArrayList<>();
        tableData.setDocumentData(documentData);
        tableData.setTableName(tableName);
        // 添加列数据
        addColumnValue(tableData, entity);
        return tableData;
    }

    public DigitalTwin getDigitalTwin(String twinCode){
        // 获取孪生体实例对象
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("实体相似性检测1 没有当前孪生体 {}", twinCode);
            return null;
        }
        if(digitalTwin.getProperties() == null){
            log.error("实体相似性检测 孪生体 {} 属性为空", twinCode);
            return null;
        }
        return digitalTwin;
    }

    /**
     * 创建向量表
     */
    public void createVectorizerTable(){
        String sql = "SHOW TABLES LIKE '"+vectorTableName+"'";
        Object result = searchService.exeSql(sql, true);
        if(result == null){
            return;
        }
        cn.hutool.json.JSONArray array =  JSONUtil.parseArray(result);
        cn.hutool.json.JSONObject object = array.getJSONObject(0);
        if(object.getInt("total") > 0){
            array = object.getJSONArray("data");
            for(int i = 0; i < array.size(); i++){
                cn.hutool.json.JSONObject item = array.getJSONObject(i);
                // 判断表是否存在
                if(vectorTableName.equals(item.getStr("Table"))){
                    return;
                }
            }
        }
        List<ColumnDefinition> columns = new ArrayList<>();
        for(String fieldName : vectorFieldName){
            ColumnDefinition column = new ColumnDefinition();
            column.setTableName(vectorTableName);
            String[] fieldNameArr = fieldName.split("-");
            if(fieldNameArr.length == 1){
                column.setColumnName(fieldName);
                column.setColumnType("string");
            }else{
                column.setColumnName(fieldNameArr[0]);
                column.setColumnType(fieldNameArr[1]);
                column.setIsVector(true);
            }
            columns.add(column);
        }
        searchService.create(columns);
    }

    /**
     * 实体属性添加向量库
     */
    @Override
    public void entityPropToVector(DigitalTwinEntity entity, DigitalTwin digitalTwin, TableData tableData){
        String entityAttributes = entityAllProp(entity, digitalTwin);
        if(entityAttributes == null){
            return ;
        }
        entityPropToVectorDB(entity, tableData);
        tableData.addColumnValue("attributes", entityAttributes, false);
        tableData.addColumnValue("entity_attributes_vector", entityAttributes, true);
        searchService.insert(tableData);
    }

    /**
     * 获取实体全部属性
     */
    public String entityAllProp(DigitalTwinEntity entity, DigitalTwin digitalTwin){
        //设置上级组织与新建实体的包含关系
        LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                .abilityCode(entity.getAbilityCode())
                .twinCode(entity.getTwinCode())
                .entityCode(entity.getEntityCode())
                .entityDataId(entity.getEntityCode())
                .build();
        org.json.JSONObject map = new org.json.JSONObject();
//        map.put("entityCode", entity.getEntityCode());
        map.put("entityName", entity.getEntityName());
        org.json.JSONArray array = new org.json.JSONArray();
        map.put("propertyList", array);
        try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
            for(Map.Entry<String, DigitalTwinProperty> entry : digitalTwin.getProperties().entrySet()){
                String propertyCode = entry.getKey();
                if(DigitalTwin.isInnerProperty(propertyCode)){
                    continue;
                }
                DataSet dataSet = digitalTwin.getAspectValues(propertyCode, null);
                if(dataSet == null || dataSet.isEmpty()){
                    log.info("当前孪生体 = {},没有此属性 = {}", entity.getTwinCode(), propertyCode);
                    return null;
                }
                org.json.JSONObject property = new org.json.JSONObject();
                org.json.JSONObject attributes = new org.json.JSONObject();
                KVCollection kv = dataSet.getFirstRow();
                List<FieldDefinition> list = dataSet.getSchema().getFields();
                for (FieldDefinition fieldDefinition : list) {
                    Object value = kv.getValue(fieldDefinition.getCode());
                    if(value != null){
                        attributes.put(fieldDefinition.getCode(), value);
                    }
                }
                property.put("attributes", attributes);
                property.put("propertyCode", entry.getValue().getPropertyDefinition().getName());
                array.put( property);
            }
            return map.toString();
        } catch (Exception e) {
            log.error("entityAllProp error", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * 实体属性添加向量库
     */
    public void entityPropToVectorDB(DigitalTwinEntity entity, TableData tableData){
        if (tableData == null){
            return;
        }
        Map<String, Object> queryConditions = new HashMap<>();
        queryConditions.put("entity_id", entity.getId());
        queryConditions.put("entity_code", entity.getEntityCode());
        Object result = searchService.preciseSearch(queryConditions, tableData.getTableName(), 0,1);
        org.json.JSONObject object = new org.json.JSONObject(result);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            if(object.getInt("total") >= 0){
                if(object.getInt("total") >= 1){
                    // 删除
                    searchService.delete(tableData.getTableName(), queryConditions);
                }
            }
        }
    }

    /**
     * 删除向量库中实体
     */
    @Override
    public void deleteEntityFromVectorByEntityCode(String entityCode){
        Map<String, Object> queryConditions = new HashMap<>();
        queryConditions.put("entity_code", entityCode);
        searchService.delete(vectorEntityTableName, queryConditions);
    }

    /**
     * 添加列值
     */
    public void addColumnValue(TableData tableData, DigitalTwinEntity entity){
        tableData.addColumnValue("ability_code", entity.getAbilityCode(), false);
        tableData.addColumnValue("entity_id", entity.getId(), false);
        tableData.addColumnValue("entity_code", entity.getEntityCode(), false);
        tableData.addColumnValue("entity_name", entity.getEntityName(), false);
        tableData.addColumnValue("twin_id", entity.getTwinId(), false);
        tableData.addColumnValue("twin_code", entity.getTwinCode(), false);
        tableData.addColumnValue("twin_name", entity.getTwinName(), false);
        tableData.addColumnValue("organization_id", entity.getOrganizationId(), false);
        tableData.addColumnValue("organization_code", entity.getOrganizationCode(), false);
    }

    public void saveEntityRelation(String abilityCode, String entityId, String orgId, int entityType, String relationCode, String relationName, DigitalTwinEntity entity) {
        Date date = new Date();
        DigitalTwinEntityRelation relation = new DigitalTwinEntityRelation();
        relation.setId(idWorker.nextId() + "");
        relation.setAbilityCode(abilityCode);
        relation.setEntityId(entityId);
        relation.setEntityCode(entity.getEntityCode());
        relation.setEntityName(entity.getEntityName());
        relation.setEntityType(entityType);
        relation.setManageCenterFlag(1);
        relation.setTwinId(entity.getTwinId());
        relation.setTwinCode(entity.getTwinCode());
        relation.setTwinName(entity.getTwinName());
        relation.setRelationCode(relationCode);
        relation.setRelationName(relationName);
        relation.setOrganizationId(orgId);
        relation.setCreateTime(date);
        relation.setUpdateTime(date);
        relationMapper.save(relation);
        try {
            if (StrUtil.isNotEmpty(orgId)) {

                DigitalTwinEntity organizedEntity = digitalTwinEntityMapper.getById(orgId);
                // 元素实体 需要设置与组织孪生体关系
                DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(entity.getTwinCode());
                if (null == digitalTwin) {
                    log.error("没有当前孪生体 {}", entity.getTwinCode());
                    throw new RuntimeException("没有当前孪生体 " + entity.getTwinCode());
                }
                //设置上级组织与新建实体的包含关系
                LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(entity.getTwinCode())
                        .entityCode(entity.getEntityCode())
                        .entityDataId(entity.getEntityCode())
                        .build();
                try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)) {
                    // 绑定实体与组织实体的属于关系
                    log.info("REF_entity_belong_org  digitalTwin={}, param={}", digitalTwin.getCode(), Constant.ORGANIZATION+", "+organizedEntity.getEntityCode());
                    digitalTwin.setRelationEntityCode(Constant.REF_entity_belong_org, Constant.ORGANIZATION, organizedEntity.getEntityCode());
                }

                DigitalTwin orgDigitalTwin;
                if (StringUtils.equals(Constant.ORGANIZATION, digitalTwin.getCode())) {
                    orgDigitalTwin = digitalTwin;
                } else {
                    orgDigitalTwin = DigitalTwinManager.getInstance().getEntity(Constant.ORGANIZATION);
                }

                //设置上级组织与新建实体的包含关系
                LocalStoreInfo orgStoreInfo = LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(Constant.ORGANIZATION)
                        .entityCode(organizedEntity.getEntityCode())
                        .entityDataId(organizedEntity.getEntityCode())
                        .build();
                try (DigitalEntityReserver ignored = new DigitalEntityReserver(orgStoreInfo)) {
                    // 设置当前孪生体实体关联孪生体实体code
                    log.info("REF_org_include_entity  digitalTwin={}, param={}", orgDigitalTwin.getCode(), entity.getTwinCode()+", "+entity.getEntityCode());
                    orgDigitalTwin.setRelationEntityCode(Constant.REF_org_include_entity, entity.getTwinCode(), entity.getEntityCode());
                }
            }
        }catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private List<TwinEntityVo> getCollect(List<DigitalTwinEntity> list) {
        return list.stream().map(entity -> {
            TwinEntityVo vo = new TwinEntityVo();
            vo.setId(entity.getId());
            vo.setEntityCode(entity.getEntityCode());
            vo.setEntityName(entity.getEntityName());
            vo.setTwinId(entity.getTwinId());
            vo.setTwinCode(entity.getTwinCode());
            try {
                if (StrUtil.isNotEmpty(entity.getFileUrl())) {
                    String[] array = entity.getFileUrl().split(",");
                    String filePath = array[1];
                    String[] arrayData = filePath.split("/");
                    String imageName = arrayData[arrayData.length - 1];
                    vo.setImageUrl(uploadUrl + imageName);
                }
            } catch (Exception e) {
                log.error("获取实体图片地址异常,e={}", e);
            }
            return vo;
        }).collect(Collectors.toList());
    }


    public void buildChileTree(String id, List<DigitalTwinEntity> list, Set<String> idList) {
        for (DigitalTwinEntity entity : list) {
            if (CharSequenceUtil.isEmpty(entity.getOrganizationId())) {
                continue;
            }
            if (entity.getOrganizationId().equals(id)) {
                idList.add(entity.getId());
                buildChileTree(entity.getId(), list, idList);
            }
        }
    }

    /**
     *
     * @param id 实体id
     * @param list 实体关系列表
     * @param idList 某一节点下的所有子节点id
     */
    public void buildChileTreeByRelation(String id, List<DigitalTwinEntityRelation> list, Set<String> idList) {
        for (DigitalTwinEntityRelation entity : list) {
            if (CharSequenceUtil.isEmpty(entity.getOrganizationId())) {
                continue;
            }
            if (entity.getOrganizationId().equals(id)) {
                idList.add(entity.getEntityId());
                buildChileTreeByRelation(entity.getEntityId(), list, idList);
            }
        }
    }


    @Override
    public boolean addUpdateEntityRela(String abilityCode, String twinCode, KnowledgeGraphEdgeDataInsertDto dto) {
        LambdaQueryWrapper<KnowledgeGraphEntityRelation> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(KnowledgeGraphEntityRelation::getEntityCode, dto.getEntityCode());
        KnowledgeGraphEntityRelation relation = graphRelationMapper.selectOne(queryWrapper);
        DateTime dateTime = DateTime.now();
        if (null == relation) {
            relation = new KnowledgeGraphEntityRelation()
                    .setId(String.valueOf(IdUtil.getSnowflakeNextId()))
                    .setEntityCode(dto.getEntityCode())
                    .setAbilityCode(dto.getAbilityCode())
                    .setTwinCode(twinCode)
                    .setEntityRelation(JSONUtil.toJsonStr(dto))
                    .setCreateTime(dateTime)
                    .setUpdateTime(dateTime);
        }else{
            relation.setEntityRelation(JSONUtil.toJsonStr(dto))
                    .setUpdateTime(dateTime);
        }
        return graphRelationMapper.insertOrUpdate(relation);
    }

    @Override
    public void similarityDetection(String entityCode) {
        DigitalTwinEntity entity = digitalTwinEntityMapper.queryEntityByCode(entityCode);
        if (null == entity || entity.getAudit() == null) {
            return;
        }

        // 获取孪生体实例对象
        DigitalTwin digitalTwin = getDigitalTwin(entity.getTwinCode());
        if (null == digitalTwin) {
            return;
        }

        // 创建向量表
        createVectorizerTable();

        // 获取实体全部属性
        String entityAttributes = entityAllProp(entity, digitalTwin);
        // 查询相似数据
        Map<String, Object> filterCollection = new HashMap<>();
        filterCollection.put("ability_code", entity.getAbilityCode());
        filterCollection.put("twin_code", entity.getTwinCode());
        Object obj = searchService.compoundQuery(20, entityAttributes, "entity_attributes_vector", vectorTableName, filterCollection);
        System.out.println("向量结果 = "+ obj);

        Set<String> idList = new HashSet<>();
        List<String> attributes = new ArrayList<>();
        // 解析 相似 数据
        org.json.JSONObject object = new org.json.JSONObject( obj);
        if(object.has("hits")){
            object = object.getJSONObject("hits");
            org.json.JSONArray hits = object.getJSONArray("hits");
            for (int i = 0; i < hits.length(); i++) {
                org.json.JSONObject hit = hits.getJSONObject(i);
                if(hit.has("knnDist")){
                    // 过滤掉 距离 > 0.5 的数据
                    double knnDist = hit.getDouble("knnDist");
                    if(knnDist > 0.5){
                        continue;
                    }
                }
                org.json.JSONObject source = hit.getJSONObject("source");
                // 相似的实体id
                String entityId = source.getString("entity_id");
                // 获取实体属性 并把实体id 添加到属性中
                String entityAttribute = source.getString("attributes");
                JSONObject entityAttributeJson = JSON.parseObject(entityAttribute);
                entityAttributeJson.put("entityId", entityId);
                attributes.add(entityAttributeJson.toJSONString());
                idList.add(entityId);
            }
        }
        Date now = new DateTime();
        TableData tableData = createTableData(entity, vectorTableName);
        LambdaQueryWrapper<DigitalTwinEntityRelation> relQW = new LambdaQueryWrapper<>();
        LambdaQueryWrapper<DigitalTwinEntityAlignment> alignmentQW = new LambdaQueryWrapper<>();
        // 如果没有相似数据
        if(idList.isEmpty()){
            alignmentQW.eq(DigitalTwinEntityAlignment::getTargetEntityId, entity.getId());
            DigitalTwinEntityAlignment alignment = alignmentMapper.selectOne(alignmentQW);
            if(alignment == null) {
                alignment = new DigitalTwinEntityAlignment();
                alignment.setId(String.valueOf(IdUtil.getSnowflakeNextId()));
                alignment.setTargetEntityId(entity.getId());
                alignment.setTargetEntityCode(entity.getEntityCode());
                alignment.setTargetEntityName(entity.getEntityName());
                alignment.setTwinId(entity.getTwinId());
                alignment.setTwinCode(entity.getTwinCode());
                alignment.setTwinName(entity.getTwinName());
                alignment.setAbilityCode(entity.getAbilityCode());
                // 更新问题表状态
                alignment.setStatusFlag(2);
                alignment.setCreateTime(now).setUpdateTime(now);
                alignmentMapper.insert(alignment);
            }
            // 更新实体状态
            entity.setAudit(2);
            digitalTwinEntityMapper.updateById(entity);
            // 更新关系表状态
            relQW.eq(DigitalTwinEntityRelation::getEntityId, entity.getId());
            List<DigitalTwinEntityRelation> relationList = relationMapper.selectList(relQW);
            for(DigitalTwinEntityRelation relation : relationList){
                relation.setAudit(2);
            }
            relationMapper.updateById(relationList);

            // 添加数据到向量库中
            entityPropToVectorDB(entity, tableData);
            tableData.addColumnValue("attributes", entityAttributes, false);
            tableData.addColumnValue("entity_attributes_vector", entityAttributes, true);
            searchService.insert(tableData);
            tableData.setTableName(vectorEntityTableName);
            entityPropToVectorDB(entity, tableData);
            searchService.insert(tableData);

            // 添加数据到图数据库
            dataToGraphDB(entity, digitalTwin);
            return;
        }
        // 查询被召回的数据 有没有主实体
        alignmentQW.clear();
        alignmentQW.in(DigitalTwinEntityAlignment::getTargetEntityId, idList);
        List<DigitalTwinEntityAlignment> alignmentList = alignmentMapper.selectList(alignmentQW);
        // 重排序
        String result = searchService.getReranker(entityAttributes, attributes);
        org.json.JSONObject resJson = new org.json.JSONObject( result);
        if(resJson.has("results")){
            // 将JSONArray转换为List进行排序
            List<org.json.JSONObject> resultsList = new ArrayList<>();
            org.json.JSONArray array = resJson.getJSONArray("results");
            for (int i = 0; i < array.length(); i++) {
                org.json.JSONObject d = array.getJSONObject(i);
                resultsList.add(d);
            }

            // 使用Stream API排序，按relevance_score（评分）降序排列（最大的在第一个）
            resultsList = resultsList.stream()
                    .filter(j -> j.getDouble("relevance_score") > 0.1)
                    .sorted(Comparator.comparingDouble((org.json.JSONObject j) -> j.getDouble("relevance_score")).reversed())
                    .toList();
            System.out.println("过滤>0.5并且倒序 重排序结果："+ resultsList);

            // 如果存在主实体，则直接更新数据
            if(alignmentList != null && !alignmentList.isEmpty()) {
                DigitalTwinEntityAlignment alignment = null;
                Map<String, DigitalTwinEntityAlignment> map = alignmentList.stream().collect(Collectors.toMap(DigitalTwinEntityAlignment::getTargetEntityId, Function.identity()));
                // 遍历排序好的数据，找到第一个匹配的
                for (org.json.JSONObject d : resultsList) {
                    String text = d.getJSONObject("document").getString("text");
                    org.json.JSONObject txtJson = new org.json.JSONObject(text);
                    // 获取实体ID
                    String id = txtJson.getString("entityId");
                    if (map.containsKey(id)) {
                        alignment = map.get(id);
                        break;
                    }
                }
                if (alignment != null) {
                    org.json.JSONArray fArray;
                    Set<String> idSet = new HashSet<>();
                    // 取出待融合实体
                    String entityBlend = alignment.getEntityBlend();
                    if (StrUtil.isEmpty(entityBlend)) {
                        fArray = new org.json.JSONArray();
                    } else {
                        fArray = new org.json.JSONArray(entityBlend);
                        for (int i = 0; i < fArray.length(); i++) {
                            org.json.JSONObject f = fArray.getJSONObject(i);
                            idSet.add(f.getString("entityId"));
                        }
                    }
                    if(!idSet.contains(entity.getId())){
                        org.json.JSONObject fObj = new org.json.JSONObject();
                        fObj.put("entityId", entity.getId());
                        fObj.put("entityCode", entity.getEntityCode());
                        fObj.put("entityName", entity.getEntityName());
                        fArray.put(fObj);
                        // 修改状态
                        entity.setAudit(3);
                        digitalTwinEntityMapper.updateById(entity);

                        relQW.clear();
                        relQW.eq(DigitalTwinEntityRelation::getEntityId, entity.getId());
                        List<DigitalTwinEntityRelation> relationList = relationMapper.selectList(relQW);
                        for(DigitalTwinEntityRelation relation : relationList){
                            relation.setAudit(3);
                        }
                        relationMapper.updateById(relationList);
                    }
                    alignment.setUpdateTime(now);
                    alignment.setEntityBlend(fArray.toString());
                    alignmentMapper.updateById(alignment);
                    return;
                }
            }
//
//            DigitalTwinEntity pEntity = entity;
//            if(!resultsList.isEmpty()){
//                org.json.JSONObject firstResult = resultsList.get(0);
//                String  text = firstResult.getJSONObject("document").getString("text");
//                org.json.JSONObject txtJson = new org.json.JSONObject(text);
//                String pId = txtJson.getString("entityId");
//                if(!entity.getId().equals(pId)){
//                    pEntity = digitalTwinEntityMapper.selectById(pId);
//                }
//            }
//            // 主实体
//            DigitalTwinEntityAlignment alignment = new DigitalTwinEntityAlignment();
//            alignment.setTargetEntityId(pEntity.getId());
//            alignment.setTargetEntityCode(pEntity.getEntityCode());
//            alignment.setTargetEntityName(pEntity.getEntityName());
//            alignment.setTwinId(pEntity.getTwinId());
//            alignment.setTwinCode(pEntity.getTwinCode());
//            alignment.setTwinName(pEntity.getTwinName());
//            alignment.setAbilityCode(pEntity.getAbilityCode());
//
//            // 相似实体
//            org.json.JSONArray fArray = new org.json.JSONArray();
//            List<String> entityIdList = new ArrayList<>();
//            for(org.json.JSONObject json : resultsList){
//                String t = json.getJSONObject("document").getString("text");
//                org.json.JSONObject txtJsonU = new org.json.JSONObject(t);
//                String id = txtJsonU.getString("entityId");
//                if(pEntity.getId().equals(id)){
//                    continue;
//                }
//                entityIdList.add( id);
//            }
//            // 修改相似实体状态
//            List<DigitalTwinEntity> updateList = digitalTwinEntityMapper.selectByIds(entityIdList);
//            if(!updateList.isEmpty()){
//                for (DigitalTwinEntity e: updateList){
//                    e.setAudit(3);
//                    org.json.JSONObject fObj = new org.json.JSONObject();
//                    fObj.put("entityId", e.getId());
//                    fObj.put("entityCode", e.getEntityCode());
//                    fObj.put("entityName", e.getEntityName());
//                    fArray.put(fObj);
//                }
//            }
//
//            if(!fArray.isEmpty()){
//                alignment.setEntityBlend(fArray.toString());
//            }
//            // 重排 结果只有一条数据 表示合并完成
//            if(resultsList.size() == 1){
//                alignment.setStatusFlag(2);
//            }else{
//                alignment.setStatusFlag(1);
//            }
//            alignment.setCreateTime( now).setUpdateTime( now);
//            alignmentMapper.insert(alignment);
//            // 修改相似实体关系 状态
//            if(!updateList.isEmpty()){
//                relQW.clear();
//                List<String> idArray = new ArrayList<>(updateList.stream().map(DigitalTwinEntity::getId).toList());
//                // 主实体也一并修改了
//                idArray.add(pEntity.getId());
//                relQW.in(DigitalTwinEntityRelation::getEntityId, idArray);
//                List<DigitalTwinEntityRelation> relationList = relationMapper.selectList(relQW);
//                for(DigitalTwinEntityRelation relation : relationList){
//                    if(relation.getEntityId().equals(pEntity.getId())){
//                        relation.setAudit(2);
//                    }
//                    relation.setAudit(3);
//                }
//                relationMapper.updateById(relationList);
//            }
//
//            // 批量修改实体状态
//            pEntity.setAudit(2);
//            updateList.add(pEntity);
//            if(CollUtil.isNotEmpty(updateList)){
//                digitalTwinEntityMapper.updateById(updateList);
//            }
//
//            tableData = createTableData(pEntity, vectorTableName);
//            // 添加数据到向量库中
//            entityPropToVectorDB(entity, tableData);
//            tableData.addColumnValue("attributes", entityAttributes, false);
//            tableData.addColumnValue("entity_attributes_vector", entityAttributes, true);
//            searchService.insert(tableData);
//            tableData.setTableName(vectorEntityTableName);
//            entityPropToVectorDB(entity, tableData);
//            searchService.insert(tableData);
//
//            // 重排结果只有一条数据的话 表示合并完成 并且是主实体
//            if(!resultsList.isEmpty()){
//                if(!pEntity.getTwinCode().equals(entity.getTwinCode())){
//                    digitalTwin = DigitalTwinManager.getInstance().getEntity(pEntity.getTwinCode());
//                }
//                if (null == digitalTwin) {
//                    log.error("实体相似性检测3 没有当前孪生体 {}", pEntity.getTwinCode());
//                    return;
//                }
//
//                // 添加数据到图数据库
//                dataToGraphDB(pEntity, digitalTwin);
//            }
        }
    }

    /**
     * 对齐后的数据添加到图数据库
     */
    public void dataToGraphDB(DigitalTwinEntity entity, DigitalTwin digitalTwin){
        LocalStoreInfo newStoreInfo = LocalStoreInfo.builder()
                .abilityCode(entity.getAbilityCode())
                .twinCode(entity.getTwinCode())
                .entityCode(entity.getEntityCode())
                .entityDataId(entity.getEntityCode())
                .build();
        try (DigitalEntityReserver ignored = new DigitalEntityReserver(newStoreInfo)){
            // 将实体添加到图数据库
            digitalTwin.saveEntityToGraphDB(entity.getAbilityCode(), entity.getEntityCode(), 2);

            // 查询该实体的问题数据
            LambdaQueryWrapper<DigitalTwinEntityAlignment> qw = new LambdaQueryWrapper<>();
            qw.eq(DigitalTwinEntityAlignment::getTargetEntityCode, entity.getEntityCode());
            DigitalTwinEntityAlignment alignment = alignmentMapper.selectOne(qw);
            if(alignment != null && StrUtil.isNotEmpty(alignment.getEntityBlend())){
                List<String> entityCodeList = new ArrayList<>();
                org.json.JSONArray fArray = new org.json.JSONArray(alignment.getEntityBlend());
                for (int i = 0; i < fArray.length(); i++) {
                    org.json.JSONObject f = fArray.getJSONObject(i);
                    String entityCode = f.getString("entityCode");
                    entityCodeList.add(entityCode);
                }
                // 把相似 实体关系导入图数据库
                LambdaQueryWrapper<KnowledgeGraphEntityRelation> relationQW = new LambdaQueryWrapper<>();
                relationQW.in(KnowledgeGraphEntityRelation::getEntityCode, entityCodeList);
                List<KnowledgeGraphEntityRelation> list = graphRelationMapper.selectList(relationQW);
                for (KnowledgeGraphEntityRelation relation : list) {
                    KnowledgeGraphEdgeDataInsertDto dto = objectMapper.readValue(relation.getEntityRelation(), KnowledgeGraphEdgeDataInsertDto.class);
                    graphDBOperations.insertKnowledgeGraphEdgeData(dto);
                }
            }

            // 找出主实体后，实体属性添加图数据库
            DigitalTwinProperty property = digitalTwin.getProperties().get(PROPERTY_CODE);
            if(property != null){
                DataSet dataSet = digitalTwin.getAspectValues(PROPERTY_CODE, null);
                if(dataSet == null || dataSet.isEmpty()){
                    log.info("当前孪生体 = {},没有此属性 = {}", entity.getTwinCode(), PROPERTY_CODE);
                    return ;
                }
                List<TwinEntityPropertyDto> propertyList = new ArrayList<>();
                KVCollection kv = dataSet.getFirstRow();
                List<FieldDefinition> list = dataSet.getSchema().getFields();
                for (FieldDefinition fieldDefinition : list) {
                    Object value = kv.getValue(fieldDefinition.getCode());
                    if(value != null){
                        String dataType = fieldDefinition.getDataType();
                        IBasicType localValue = DataType.convertToPrimitive(value, dataType);
                        TwinEntityPropertyDto propertyDto = TwinEntityPropertyDto.builder()
                                .propertyCode(PROPERTY_CODE + "·" + fieldDefinition.getCode())
                                .propertyDataType(DataType.toNebulaDataType(dataType))
                                .propertyValue(localValue.getStringValue())
                                .build();
                        propertyList.add(propertyDto);
                    }
                }
                digitalTwin.updateTwinEntityIntoGraph(entity.getTwinCode(), propertyList);
            }
        }catch (Exception e){
            log.error("添加图数据库 实体={}", entity.getEntityCode());
        }
    }

}
