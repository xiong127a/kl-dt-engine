package com.zb.kl.busi.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zb.kl.common.PageInfo;
import com.zb.kl.kldtcommons.entity.DigitalTwinEntityAlignment;
import com.zb.kl.kldtcommons.entity.dto.EntityAlignmentDetails;
import com.zb.kl.kldtcommons.entity.dto.EntityAlignmentDto;

import java.util.Map;

public interface EntitySimilarityService extends IService<DigitalTwinEntityAlignment> {
     PageInfo<EntityAlignmentDto> similarityPage(String twinCode,String entityName, Long pageNo, Long pageSize);
     PageInfo<EntityAlignmentDetails> similarityDetailsPage(String id, Long pageNo, Long pageSize);
     boolean entityBlendIgnore(String id, String entityId);
     EntityAlignmentDetails similarityDetails(String id);
     Map<String, JSONArray> similarityComboBox(String id);

     boolean SetEntityProperties(String id, Map<String, JSONObject>  properties);
}
