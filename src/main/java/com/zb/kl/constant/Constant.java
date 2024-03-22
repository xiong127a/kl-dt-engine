package com.zb.kl.constant;

/**
 * @date 2024/1/24 16:36
 * @author chenghuikang
 * @version 1.0
 * @description 常量类
 **/
public class Constant {
    public static final String MODEL_TYPE = "modelType";

    public static final String ASPECT_MODEL = "AspectModel";

    public static final String DIGITAL_TWIN = "DigitalTwin";

    /**
     * 已经创建的孪生体redis key前缀
     */
    public static final String DIGITAL_TWIN_CREATED_PREFIX = "DIGITAL:TWIN:CREATED";

    //redis,存储初始化后的孪生体服务所在机器IP
    public static final String DT_GATEWAY_CLUSTER = "dt_gateway_cluster_";

    /**
     * 创建孪生体实体id
     */
    public static final String DIGITAL_TWIN_ENTITY_ID = "DIGITAL:TWIN:ENTITY:ID";

    /**
     * 创建孪生体id
     */
    public static final String DIGITAL_TWIN_CREATED = "DIGITAL:TWIN:CREATED";

}
