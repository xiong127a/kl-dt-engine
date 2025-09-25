package com.zb.kl.busi.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.google.common.collect.Lists;
import com.zb.kl.busi.service.DigitalTwinApiService;
import com.zb.kl.kldtcommons.common.Constant;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtmetadata.types.basictypes.BasicBoolean;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.digital_system.definition.DigitalSystem;
import com.zb.kl.kldtskeleton.entity.LocalStoreInfo;
import com.zb.kl.kldtskeleton.managers.DigitalSystemManager;
import com.zb.kl.kldtskeleton.managers.DigitalTwinManager;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.skeleton.*;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.kldtskeleton.utils.ParamsVerifyUtil;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.K;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * @date 2024/4/11 15:26
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@Service
@Transactional
@DS("igniteBuilder")
public class DigitalTwinApiServiceImpl implements DigitalTwinApiService {
    private static final String ENTITY_RESOURCE_SERVICE = "DigitalTwinEntityService";

    @Resource
    private IgniteCacheAble igniteCacheAble;
    @Resource
    private MinioAble minioAble;

    @DS("igniteBuilder")
    @Override
    public Object invokeDigitalTwinService(Map<String, Object> params, String twinCode, String serviceCode, String accept, HttpServletResponse response, String format) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("引擎容器中没有孪生体[twinCode={}]实例。", twinCode);
            return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
        }

        Object abilityCodeObj = params.get("abilityCode");
        Object entityCodeObj = params.get("entityCode");
        //通过SSE接收结果时会传sessionId
        Object sessionId = params.get("sessionId");
        //网关回调接口地址
        Object gatewayUrl = params.get("gatewayUrl");

        // 能力中心code为必须参数的服务校验
        if (abilityCodeObj == null && ParamsVerifyUtil.ABILITY_CODE_REQUIRED_SERVICES.contains(serviceCode)) {
            return Response.failure("能力中心[abilityCode]为必须参数。");
        }
        if (entityCodeObj == null && ParamsVerifyUtil.ENTITY_CODE_REQUIRED_SERVICES.contains(serviceCode)) {
            // 实体code为必须参数的服务校验
            return Response.failure("实体[entityCode]为必须参数。");
        }

        Response<?> verified = ParamsVerifyUtil.verifyTwinCode(abilityCodeObj, entityCodeObj, twinCode, igniteCacheAble);
        if (null != verified) {
            return verified;
        }
        LocalStoreInfo.LocalStoreInfoBuilder storeInfoBuilder = LocalStoreInfo.builder()
                .twinCode(twinCode)
                .serviceCode(serviceCode);

        if (null != abilityCodeObj) {
            storeInfoBuilder.abilityCode(abilityCodeObj.toString());
        }
        String entityCode = null;
        if (null != entityCodeObj) {
            entityCode = entityCodeObj.toString();
            storeInfoBuilder.entityCode(entityCode).entityDataId(entityCode);
        }
        if (null != sessionId) {
            storeInfoBuilder.sessionId(sessionId.toString());
        }
        if (null != gatewayUrl) {
            storeInfoBuilder.gatewayUrl(gatewayUrl.toString());
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(storeInfoBuilder.build());

            boolean isAddEntityReq = ParamsVerifyUtil.ADD_TWIN_ENTITY_SERVICES.contains(serviceCode);
            if (isAddEntityReq) {
                if (digitalTwin.hasTwinEntity(entityCode)) {
                    return Response.failure("实体[" + entityCode + "]已存在");
                }
            } else if (ParamsVerifyUtil.HAS_TWIN_ENTITY_SERVICE.equals(serviceCode)) {
                //如果是判断是否有当前实体，直接在此处处理
                DataSet dataSet = new DataSet(new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("result", DataType.BOOLEAN))));
                KVCollection kvCollection = new KVCollection();
                kvCollection.put("result", new BasicBoolean(digitalTwin.hasTwinEntity(entityCode)));
                dataSet.addRow(kvCollection);

                return Response.success(dataSet.toJSONFormatMap());
            }

            return invokeDigitalTwinService(params, serviceCode, digitalTwin, accept, response, format);
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeResourceService(Map<String, Object> params, String resourceName, String serviceCode) {
        ResourceManager resourceManager = ResourceManager.getInstance();

        ResourceModel resourceModel = resourceManager.getEntity(resourceName);

        ServiceDefinition serviceDefinition = resourceModel.getServiceDefinition(serviceCode);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();

        KVCollection kvCollection = new KVCollection();
        for (FieldDefinition fieldDefinition : parameters) {
            String param = fieldDefinition.getCode();
            Object value = params.get(param);
            if (null == value) {
                value = fieldDefinition.getDefaultValue();
            }

            if (null == value && fieldDefinition.isRequired()) {
                return Response.failure(String.format("执行[resourceName=%s]资源的[serviceCode=%s]服务时[param=%s]参数是必须的。", resourceName, serviceCode, param));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("执行[resourceName={}]资源的[serviceCode={}]服务时，给类型为[dataType={}]的参数[param={}]设置[value={}]值时失败。",
                        resourceName, serviceCode, fieldDefinition.getDataType(), param, value, e);

                if (e instanceof StatusCodeException sce) {
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                }

                return Response.failure(String.format("执行[resourceName=%s]资源的[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[param=%s]设置[value=%s]值时失败，失败原因为[reason=%s]。",
                        resourceName, serviceCode, fieldDefinition.getDataType(), param, value, e.getMessage()));
            }
        }

        try {
            if (ENTITY_RESOURCE_SERVICE.equals(resourceName) && ("filter".equals(serviceCode) || "pageFilter".equals(serviceCode) || "count".equals(serviceCode))) {
                String abilityCode = params.get("abilityCode").toString();
                String twinCode = params.get("twinCode").toString();

                ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(twinCode)
                        .serviceCode(serviceCode)
                        .build());
            } else if (ENTITY_RESOURCE_SERVICE.equals(resourceName) && !"entityFind".equals(serviceCode)
                    && !"getRelCodeByRelNameAndEntityCodes".equals(serviceCode) && !"deleteEntity".equals(serviceCode) && !"deleteEntityByFilter".equals(serviceCode)) {
                Object twinCodeObj = params.get("twinCode");
                if (twinCodeObj == null) {
                    return Response.failure("孪生体[twinCode]为必须参数。");
                }
                String twinCode = twinCodeObj.toString();
                DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
                if (null == digitalTwin) {
                    log.error("引擎容器中没有孪生体[twinCode={}]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode);
                    return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
                }
                Object abilityCodeObj = params.get("abilityCode");
                Integer entityType = Convert.toInt(params.get("entityType"), 0);
                String entityCode = params.get("entityCode").toString();
                String abilityCode;
                if (entityType == 3) {
                    abilityCode = Constant.PUBLIC_DOMAIN_CODE;
                } else {
                    abilityCode = abilityCodeObj.toString();
                }
                ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                        .abilityCode(abilityCode)
                        .twinCode(twinCode)
                        .entityCode(entityCode)
                        .entityDataId(entityCode)
                        .serviceCode(serviceCode)
                        .build());
            }

            Object result = resourceModel.executeService(serviceCode, kvCollection);

            if (result instanceof DataSet dataSet) {
                return Response.success(dataSet.toJSONFormatMap());
            } else if (result instanceof Flux<?> flux) {
                return flux;
            } else {
                return Response.success(result);
            }
        } catch (Exception e) {
            log.error("执行[resourceName={}]资源[serviceCode={}]服务失败", resourceName, serviceCode, e);
            return Response.failure(String.format("执行[resourceName=%s]资源[serviceCode=%s]服务失败，失败原因是[reason=%s]", resourceName, serviceCode, e.getMessage()));
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeDatasourceService(Map<String, Object> params, String datasourceInstanceId, String serviceCode) {
        DigitalSystemManager systemManager = DigitalSystemManager.getInstance();

        DigitalSystem<?, ?> digitalSystem = systemManager.getEntity(datasourceInstanceId);
        if (null == digitalSystem) {
            log.error("未获取到[{}]数据源实例，请先初始化。", datasourceInstanceId);
            return Response.failure(String.format("未获取到[%s]数据源实例，请先初始化。", datasourceInstanceId));
        }

        KVCollection kvCollection = new KVCollection();
        ServiceDefinition serviceDefinition = digitalSystem.getServiceDefinition(serviceCode);
        List<FieldDefinition> parameters = serviceDefinition.getParameters();
        for (FieldDefinition parameter : parameters) {
            String parameterCode = parameter.getCode();

            Object value = params.get(parameterCode);
            try {
                kvCollection.put(parameterCode, DataType.convertToPrimitive(value, parameter.getDataType()));
            } catch (Exception e) {
                log.error("执行[datasourceInstanceId={}]数据源[serviceCode={}]服务时，给类型为[dataType={}]的参数[parameter={}]设置[value={}]值时失败",
                        datasourceInstanceId, serviceCode, parameter.getDataType(), parameterCode, value, e);

                return Response.failure(String.format("执行[datasourceInstanceId=%s]数据源[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[parameter=%s]设置[value=%s]值时失败，失败原因为[reason=%s]",
                        datasourceInstanceId, serviceCode, parameterCode, parameter.getDataType(), value, e.getMessage()));
            }
        }

        try {
            Object result = digitalSystem.executeService(serviceCode, kvCollection);

            if (result instanceof Flux<?> flux) {
                return flux;
            } else if (result instanceof DataSet dataSet) {
                return Response.success(dataSet.toJSONFormatMap());
            } else {
                return Response.success(result);
            }
        } catch (Exception e) {
            log.error("执行[datasourceInstanceId={}]数据源[serviceCode={}]服务失败", datasourceInstanceId, serviceCode, e);

            return Response.failure(String.format("执行[datasourceInstanceId=%s]数据源[serviceCode=%s]服务失败，失败原因为[reason=%s]",
                    datasourceInstanceId, serviceCode, e.getMessage()));
        }
    }

    @Override
    public Object invokeModelService(Map<String, Object> params, String abilityCode, String twinCode, String entityCode, String propCode, String function) throws Exception {
        DigitalTwin digitalTwin = DigitalTwinManager.getInstance().getEntity(twinCode);
        if (null == digitalTwin) {
            log.error("引擎容器中没有孪生体[twinCode={}]实例", twinCode);
            return Response.failure(String.format("引擎容器中没有孪生体[twinCode=%s]实例，请在管理中心页面重新编辑保存该孪生体，必要时可以监控后台日志。", twinCode));
        }
        if (!digitalTwin.hasTwinEntity(entityCode)) {
            return Response.failure(String.format("实体[%s]不存在", entityCode));
        }
        BaseAspectModel aspectModel = digitalTwin.getAspect(propCode);
        if (null == aspectModel) {
            return Response.failure(String.format("孪生体[twinCode=%s]属性[propCode=%s]不存在", twinCode, propCode));
        }
        ServiceDefinition serviceDefinition = aspectModel.getServiceDefinition(function);
        if (null == serviceDefinition) {
            return Response.failure(String.format("孪生体[twinCode=%s]属性[propCode=%s]服务[serviceCode=%s]不存在", twinCode, propCode, function));
        }

        try {
            ThreadLocalUtil.setLocalStoreInfo(LocalStoreInfo.builder()
                    .abilityCode(abilityCode)
                    .twinCode(twinCode)
                    .entityCode(entityCode)
                    .entityDataId(entityCode)
                    .serviceCode(function)
                    .build());

            List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();

            KVCollection kvCollection = new KVCollection();
            for (FieldDefinition fieldDefinition : fieldDefinitions) {
                String param = fieldDefinition.getCode();
                Object value = params.get(param);
                if (null == value) {
                    value = fieldDefinition.getDefaultValue();
                }

                if (null == value && fieldDefinition.isRequired()) {
                    return Response.failure(String.format("执行孪生体[twinCode=%s]的[serviceCode=%s]服务时，[paramCode=%s]为必须参数。", twinCode, function, param));
                }

                try {
                    kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
                } catch (Exception e) {
                    log.error("执行孪生体[twinCode={}]上模型[aspectModel={}]的[serviceCode={}]服务时，给类型为[dataType={}]的参数[paramCode={}]设置值[value={}]失败",
                            twinCode, aspectModel.getCode(), function, fieldDefinition.getDataType(), param, value, e);

                    if (e instanceof StatusCodeException sce) {
                        return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                    }

                    return Response.failure(String.format("执行孪生体[twinCode=%s]上模型[aspectModel=%s]的[serviceCode=%s]服务时，给类型为[dataType=%s]的参数[paramCode=%s]设置值[value=%s]失败，失败原因为[reason=%s]",
                            twinCode, aspectModel.getCode(), function, fieldDefinition.getDataType(), param, value, e.getMessage()));
                }
            }

            try {
                Object dataSet = aspectModel.executeService(function, kvCollection);

                if (dataSet instanceof DataSet dataSetResult) {
                    return Response.success(dataSetResult.toJSONFormatMap());
                } else if (dataSet instanceof Flux<?> flux) {
                    return flux;
                } else {
                    return Response.success(dataSet);
                }
            } catch (Exception e) {
                log.error("执行孪生体[twinCode={}]上模型[aspectModel={}]的[serviceCode={}]服务时失败", twinCode, aspectModel.getCode(), function, e);
                return Response.failure(String.format("执行孪生体[twinCode=%s]上模型[aspectModel=%s]的[serviceCode=%s]服务时失败,失败原因为[reason=%s]",
                        twinCode, aspectModel.getCode(), function, e.getMessage()));
            }
        } finally {
            ThreadLocalUtil.clear();
        }
    }

    @Override
    public Object invokeDigitalTwinStreamService(MultipartFile file, String twinCode, Map<String, Object> params) {
        String directory = null;
        String entityCode = null;
        String fileRepository = FileRepository.FILE_REPOSITORY_BUCKET_NAME;
        if (params != null && !params.isEmpty()) {
            Object dirObj = params.get("directory");
            directory = dirObj != null ? dirObj.toString() : null;
            Object entityCodeObj = params.get("entityCode");
            entityCode = entityCodeObj != null ? entityCodeObj.toString() : null;
            Object typeObj = params.get("type");
            if (typeObj != null) {
                String type = typeObj.toString();
                if (KnowledgeBase.class.getSimpleName().equals(type)) {
                    fileRepository = KnowledgeBase.FILE_REPOSITORY_BUCKET_NAME;
                }
            }
        }
        try {
            if (StrUtil.isEmpty(entityCode)) {
                return Response.failure("[参数错误] 缺少实体编码！");
            }
            String baseInfoCacheKey = Constant.ENTITY_BASE_INFO_PRE + entityCode;
            Map<Object, Object> entityBaseInfo = igniteCacheAble.getHashEntries(baseInfoCacheKey);
            if (null == entityBaseInfo) {
                return Response.failure("[参数错误] 库实体不存在！");
            }
            if (entityBaseInfo.containsKey("lineage")) {
                List<String> lineage = (List<String>) entityBaseInfo.get("lineage");
                if (lineage == null || lineage.isEmpty() || (!lineage.contains(FileRepository.class.getSimpleName()) && !lineage.contains(KnowledgeBase.class.getSimpleName()))) {
                    return Response.failure("[参数错误] 当前本体不是文档库或知识库！");
                }
            }

//            Map<String, Object> tmpParams = new HashMap<>();
//            tmpParams.put("entityCode", entityCode);
//            Object flagResult = this.invokeDigitalTwinService(tmpParams, "DigitalTwin", "hasTwinEntity", null, response, null);
//            log.info("调用“实体是否存在”服务参数: [{}], 结果result: [{}]", JSON.toJSONString(tmpParams), JSON.toJSONString(flagResult));
//            DataSet dataSet = DataSet.fromJSON(new org.json.JSONObject(flagResult));
//            KVCollection row = dataSet.getRow(0);
//            if (row == null) {
//                return Response.failure("[参数错误] 文档库实体不存在！");
//            }
            String realDirectory = StrUtil.isNotEmpty(directory) ? twinCode + "/" + entityCode + "/" + directory : twinCode + "/" + entityCode;
            MinIoUploadResDTO result = minioAble.upload(file, fileRepository, realDirectory + "/");

            JSONObject resultObj = new JSONObject();
            resultObj.put("name", StrUtil.isNotEmpty(result.getMinFileName()) ? result.getMinFileName().replace(twinCode + "/" + entityCode + "/", "") : result.getMinFileName());
            resultObj.put("url", result.getMinFileUrl());

            log.info("invokeDigitalTwinStreamService completed [result={}].", resultObj);

            return Response.success(resultObj);
        } catch (Exception e) {
            log.error("invokeDigitalTwinStreamService error", e);

            return Response.failure();
        }
    }

    @Override
    public ResponseEntity<ByteArrayResource> previewFile(String filename) {
        if (!StringUtils.hasText(filename)) {
            throw CommonException.error("文件名参数【filename】不能为空！");
        }

        InputStream object = this.minioAble.getObject(FileRepository.FILE_REPOSITORY_BUCKET_NAME, filename);
        if (object == null) {
            throw CommonException.error(String.format("文件 %s 不存在", filename));
        }

        try {
            ByteArrayResource resource = new ByteArrayResource(StreamUtils.copyToByteArray(object));

            Optional<MediaType> mediaType = MediaTypeFactory.getMediaType(filename);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=" + filename)
                    .contentType(mediaType.orElse(MediaType.APPLICATION_OCTET_STREAM))
                    .body(resource);
        } catch (Exception e) {
            log.error(String.format("文件（%s）转换操作异常", filename), e);
            throw CommonException.error(String.format("文件（%s）转换操作异常", filename));
        }
    }

    private Object invokeDigitalTwinService(Map<String, Object> params, String serviceCode, DigitalTwin digitalTwin, String accept, HttpServletResponse response, String format) {
        Object dataSet = null;
        Object propertyCodeObj = params.get("propertyCode");
        ServiceDefinition serviceDefinition = null;
        if (propertyCodeObj != null) {
            DigitalTwinProperty twinProperty = digitalTwin.internalGetProperty(propertyCodeObj.toString());
            if (twinProperty != null && twinProperty.getAspectModel() != null) {
                serviceDefinition = twinProperty.getAspectModel().getServiceDefinition(serviceCode);
            }
        } else {
            serviceDefinition = digitalTwin.getServiceDefinition(serviceCode);
        }
        if (serviceDefinition == null) {
            if (propertyCodeObj == null) {
                return Response.failure(String.format("孪生体中[twinCode=%s]中[serviceCode=%s]服务未初始化完成，请在管理中心重新编辑该孪生体并保存，必要时可以监控后台日志。",
                        digitalTwin.getCode(), serviceCode));
            }

            return Response.failure(String.format("孪生体中[twinCode=%s]中属性[propCode=%s]上[serviceCode=%s]服务未初始化完成，请在管理中心重新编辑该孪生体并保存，必要时可以监控后台日志。",
                    digitalTwin.getCode(), propertyCodeObj, serviceCode));
        }
        List<FieldDefinition> fieldDefinitions = serviceDefinition.getParameters();
        KVCollection kvCollection = new KVCollection();
        DataSchemaDefinition ds = new DataSchemaDefinition();
        for (FieldDefinition fieldDefinition : fieldDefinitions) {
            ds.addFieldDefinition(fieldDefinition);
            String param = fieldDefinition.getCode();
            Object value = params.get(param);
            if (null == value) {
                value = fieldDefinition.getDefaultValue();
            }

            if (null == value && fieldDefinition.isRequired()) {
                return Response.failure(String.format("执行孪生体[twinCode=%s]中[serviceCode=%s]服务时，[param=%s]为必须参数，请补充该参数。",
                        digitalTwin.getCode(), serviceCode, param));
            }

            try {
                kvCollection.setValue(param, value, DataType.lookup(fieldDefinition.getDataType()));
            } catch (Exception e) {
                log.error("执行孪生体[twinCode={}]的[serviceCode={}]服务时，给类型为[dataType={}]的参数[paramCode={}]设置值[value={}]失败。",
                        digitalTwin.getCode(), serviceCode, fieldDefinition.getDataType(), param, value, e);
                if (e instanceof StatusCodeException sce) {
                    return Response.failure(sce.getStatusCode().getCode(), sce.getStatusCodeMsg());
                }

                return Response.failure(String.format("执行孪生体[twinCode=%s]的[serviceCode=%s]服务时失败，失败原因为[reason=%s]。",
                        digitalTwin.getCode(), serviceCode, e.getMessage()));
            }
        }

        try {
            if (propertyCodeObj != null) {
                DigitalTwinProperty twinProperty = digitalTwin.internalGetProperty(propertyCodeObj.toString());
                if (twinProperty != null && twinProperty.getAspectModel() != null) {
                    dataSet = twinProperty.getAspectModel().executeService(serviceCode, kvCollection);
                }
            } else {
                dataSet = digitalTwin.executeService(serviceCode, kvCollection);
                if (dataSet instanceof DataSet d) {
                    serviceEvent(digitalTwin, ds, kvCollection, serviceCode, d);
                }
            }

            if (dataSet instanceof DataSet dataSetResult) {
                if ("true".equals(format)) {
                    return Response.success(dataSetResult.toJSONFormatMap());
                }

                /**
                 * 下面代码暂时不用_250818
                 * 判断ThreadLocal中有没有sessionId
                 * 有sessionId时发送事件
                 */
                /*try {
                    if (null != ThreadLocalUtil.getSessionId()) {
                        //【sessionId-事件编码】全局缓存
                        //CopyOnWriteArraySet<String> eventCodeSet = igniteCacheAble.getHashValue("sessionToEvents", ThreadLocalUtil.getSessionId());
                        digitalTwin.fireEventNoEventCode((DataSet) dataSet);
                    }
                } catch (Exception e) {
                    log.error("服务执行完后发送事件异常,e={}", e);
                }*/
                return Response.success(dataSetResult.toJSON().toMap());
            } else if (dataSet instanceof Mono<?> mono) {
                return APIResponse.success(mono.block());
            } else if (dataSet instanceof Flux<?> flux) {
                if (MediaType.TEXT_EVENT_STREAM_VALUE.equals(accept)) {
                    return flux;
                }

                response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
                response.setCharacterEncoding("UTF-8");
                flux.subscribe(item -> {
                    try {
                        String data = item.toString();
                        data += "\n";
                        log.info("此处被执行过+++++++++++++++++++++++++,订阅消息！！！，消息内容为:{}", JSONObject.toJSONString(data));
//                        System.out.println(data);
                        response.getWriter().write(data);
                        response.getWriter().flush();
                    } catch (IOException e) {
                        log.error("Error writing to response", e);
                    }
                }, e -> {
                    log.error("Error in flux stream", e);
                    try {
                        response.getWriter().write("Error: " + e.getMessage());
                        response.getWriter().flush();
                    } catch (IOException ioe) {
                        log.error("Error writing error message to response", ioe);
                    }
                }, () -> {
                    try {
                        response.getWriter().close();
                    } catch (IOException e) {
                        log.error("Error closing response writer", e);
                    }
                });

                return null;
            } else if (dataSet instanceof APIResponse<?> apiResponse) {
                //此处用fastjson转一下是因为org.json.JSONObject不支持序列化APIResponse,会将data中元素转为"empty": false,fastjson没有这个问题
                return JSON.toJSON(apiResponse);
            } else {
                return Response.success(dataSet);
            }
        } catch (Exception e) {
            log.error("执行孪生体[twinCode={}]中[serviceCode={}]服务失败。", digitalTwin.getCode(), serviceCode, e);
            return Response.failure(String.format("执行孪生体[twinCode=%s]中[serviceCode=%s]服务失败，失败原因[reason=%s]。", digitalTwin.getCode(), serviceCode, e.getMessage()));
        }
    }

    public void serviceEvent(DigitalTwin twin, DataSchemaDefinition ds, KVCollection kvList, String serviceCode, DataSet dataSet) {
        // 触发事件
        DataSet paramDS = new DataSet();
        paramDS.setSchema(ds);
        paramDS.addRow(kvList);
        twin.twinEntityServiceEvent(twin.getCode(), serviceCode, paramDS, dataSet);
    }
}
