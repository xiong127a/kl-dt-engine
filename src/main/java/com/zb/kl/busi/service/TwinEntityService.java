package com.zb.kl.busi.service;

import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityAlias;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityRelation;
import com.zb.kl.kldtcommons.entity.TwinEntityQuery;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntity;
import com.zb.kl.kldtcommons.entity.dto.EntityAlias;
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

    List<DigitalTwinEntity> getDigitalTwinEntityList(TwinEntityQuery twinEntityQuery);

    void deleteById(String id);

    Long countTwinEntity(List<String> arrangeTwinIdList);

    boolean filesUpload(String id, String fileName, MultipartFile file);

    List<TwinEntityVo> getTwinEntityVoList(String twinId, String abilityCode);

    List<Node> organizationTree(String abilityCode, String queryParam, String nodeId);

    Boolean deleteOrganization(String abilityCode, String id);

    DigitalTwinEntity entityDetails(String id);

    List<TwinBaseVo> getAllElementTwin(Integer entityType);

    Long countEntityByAbilityCode(String abilityCode);

    List<DigitalTwinEntityVo> getEntityByTwinCodes(List<String> twinCodeList, int entityType);

    List<TwinEntityVo> getAbilityAllEntity(String abilityCode);

    Set<String> saveEntityAlias(EntityAlias entityAlias);

    List<DigitalTwinEntityAlias> getEntityAlias(String entityId);

    PageInfo<DigitalTwinEntityRelation> getEntityByOrganization(String abilityCode, String organizationId, Long pageNo, Long pageSize);

    Map<String, Object> queryOtherEntities(String abilityCode, String currentTwinCode, String currentEntityCode, String entityName);
}
