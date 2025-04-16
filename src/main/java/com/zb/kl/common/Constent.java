package com.zb.kl.common;

import com.zb.kl.kldtcommons.enums.ExecutionStateEnum;

import java.util.HashSet;
import java.util.Set;

public class Constent {
    public static final String PAGE_NO ="1";  //当前页数
    public static final String PAGE_SIZE = "20"; //每页显示多少条
    public static final String PAGE_NO_KEY ="pageNo";  //当前页数的key值
    public static final String PAGE_SIZE_KEY = "pageSize"; //每页显示多少条key值
    public static final String ASPECT_MODEL_TYPE = "1";  //自定义模型分类
    public static final String DIGITAL_TWIN_TYPE_CUSTOM = "自定义";  //数字模型服务类型-自定义 = "1";
    public static final String DIGITAL_TWIN_TYPE_BUILD_IN = "内置";  //数字模型服务类型-内置 = "2";
    public static final String ASPECT_MODEL="AspectModel"; //模型类型：AspectModel(数字模型) DigitalTwin(孪生体模型)
    public static final String DIGITAL_TWIN="DigitalTwin"; //孪生体模型
    public static final String ORIGIN_TYPE="UserDef"; //模型定义来源类型:自定义模型和孪生体管理
    public static final String CATEGORY="自定义模型"; //自定义模型
    public static final String ASPECT_MODEL_VERSION="V1"; //自定义模型的版本号
    public static final String TWIN_PARAM_NAME="DigitalTwin"; //孪生体父类名称

    public static final String PUBLISH = "publish";   //发布操作
    public static final String REVOCATION="revocation";  //撤回操作
    public static final String RENEWAL="renewal";  //更新操作
    public static final String EDIT="edit";  //编辑操作
    public static final String DETAIL="detail";  //查看模型详情操作

    public static final String PUBLISH_MSG = "发布";   //发布操作
    public static final String REVOCATION_MSG="撤回";  //撤回操作
    public static final String RENEWAL_MSG="更新";  //更新操作
    public static final String EDIT_MSG="编辑";  //编辑操作

    public static final String NO_PUBLISH_STATE = "1";  //未发布   1:未发布 2:已撤回 3:已发布 4:待更新
    public static final String REVOCATION_STATE = "2";  //已撤回
    public static final String PUBLISH_FINISH_STATE = "3";  //已发布
    public static final String UPDATE_STATE = "4";  //待更新

    public static final String NO_PUBLISH_STATE_CN = "未发布";  //未发布   1:未发布 2:已撤回 3:已发布 4:待更新
    public static final String REVOCATION_STATE_CN = "已撤回";  //已撤回
    public static final String PUBLISH_FINISH_STATE_CN = "已发布";  //已发布
    public static final String UPDATE_STATE_CN = "待更新";  //待更新


    public static final String EQUALS_CONTENT = "等于";  //服务中的等于内容
    public static final String PARAMS = "params";  //params:请求参数 headers:请求头 body:请求体
    public static final String HEADERS = "headers"; //headers:请求头
    public static final String BODY = "body";  // body:请求体
    public static final String XXL_SSO_SESSIONID ="Satoken";  //sso的key
    public static final String SSO_NAME = "单点登录的token";  //sso的名称说明
    public static final String ALL = "all";  //全部
    public static final String OTHER = "other";  //其他
    public static final String DELETE_NO_FLAG = "1"; //逻辑删除状态 1：未删除；2：已删除
    public static final String DELETE_FLAG = "2"; //2：已删除
    public static final String CREATE_TIME_FLAG = "1";  //创建时间标识
    public static final String UPDATE_TIME_FLAG = "2";  //更新时间标识
    public static final String DESC = "desc";  //降序
    public static final String ASC = "asc";  //升序
    public static final String PART = "part"; //all:全部节点 part:部分节点（只加载已发布和待更新的）

    /**
     * 孪生体服务状态
     */
    public static final String TWIN_STATUS_Y = "1";//可用
    public static final String TWIN_STATUS_N = "2";//不可用


    /**
     * 实例未完成状态集合
     */
    public static final Set<Integer> INCOMPLETE_STATE = new HashSet<>();

    static {
        INCOMPLETE_STATE.add(ExecutionStateEnum.SUBMITTED_SUCCESS.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.RUNNING_EXECUTION.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.READY_PAUSE.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.READY_STOP.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.DELAY_EXECUTION.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.SERIAL_WAIT.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.READY_BLOCK.getCode());
        INCOMPLETE_STATE.add(ExecutionStateEnum.WAIT_TO_RUN.getCode());
    }

    /**
     * dolphin token
     */
    public static final String DOLPHIN_TOKEN = "token";

}
