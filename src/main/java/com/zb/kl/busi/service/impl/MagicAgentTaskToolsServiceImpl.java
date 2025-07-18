package com.zb.kl.busi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.zb.kl.kldtcommons.entity.MagicAgentTaskTools;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtcommons.jdbckl.KLJdbc;
import com.zb.kl.kldtcommons.jdbckl.handler.ResultSetHandler;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtppp.entity.dto.FunctionTreeDto;
import com.zb.kl.kldtppp.tsdb.TSDBPersistence;
import com.zb.kl.kldtskeleton.common.PageInfo;
import com.zb.kl.kldtskeleton.config.YmlPropConfig;
import com.zb.kl.kldtskeleton.entity.FunctionTree;
import com.zb.kl.kldtskeleton.entity.FunctionTreeParam;
import com.zb.kl.kldtskeleton.mapper.MagicAgentTaskToolsMapper;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.kldtskeleton.skeleton.service.IMagicAgentTaskToolsService;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.kldtskeleton.utils.PageUtils;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MagicAgentTaskToolsServiceImpl extends ServiceImpl<MagicAgentTaskToolsMapper, MagicAgentTaskTools> implements IMagicAgentTaskToolsService {

    @Resource
    MagicAgentTaskToolsMapper magicAgentTaskToolsMapper;
    @Resource
    MinioAble minioComponent;
    @Value("${minio.multimediaBucketName}")
    private String bucketName;
    //http://192.168.1.161:8135/parse_logs/
    @Value("${rag.generateFunctionTreePyUrl}")
    private String generateFunctionTreePyUrl;
    @Resource
    private TSDBPersistence tsdbPersistence;

    @Override
    public Boolean checkTaskExistsByEntityCodeAndTaskName(String entityCode, String taskName) {
        LambdaQueryWrapper<MagicAgentTaskTools> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MagicAgentTaskTools::getEntityCode, entityCode)
                .eq(MagicAgentTaskTools::getToolName, taskName);
        return count(wrapper) > 0;
    }

    @Override
    public APIResponse saveOrUpdateTask(MagicAgentTaskTools magicAgentTaskTools, String id) {
        String minFileUrl = "";
        try {
            /**
             * 自定义工具的code为空时，自动生成
             * 对于山哥智能体是没有code的，自己生成一个
             */
            String toolCode = null;
            if (StrUtil.isEmpty(magicAgentTaskTools.getToolCode())) {
                toolCode = "magicAgentTask_" + UUID.randomUUID();
            } else {
                toolCode = magicAgentTaskTools.getToolCode();
            }
            magicAgentTaskTools.setToolCode(toolCode);
            //通过是否有id判断保存或更新任务表
            if (StrUtil.isNotEmpty(id)){
                if (!this.updateById(magicAgentTaskTools)){
                    return APIResponse.failure(-1, "任务更新失败！");
                }
            }else{
                if (!save(magicAgentTaskTools)) {
                    return APIResponse.failure(-1, "任务保存失败！");
                }
            }

            //上传文件到minio
            //要上传的文件的路径
            //String filePath = "D:\\NorinWorkspace\\AIAgent\\GoldMineDemo_client\\logs\\events16.log";
            String filePath = magicAgentTaskTools.getFilePath();

            String minioPath = "magicAgentLog/" + magicAgentTaskTools.getEntityCode() + "/";

            // 创建文件对象
            File file = new File(filePath);
            if (!file.exists()) {
                return APIResponse.failure(-1, "log日志文件不存在！请检查filePath=" + filePath);
            }
            //文件名：events16.log
            String fileName = file.getName();

            try (InputStream inputStream = new FileInputStream(file)) {
                // 上传至 MinIO（假设你已添加支持 InputStream 的 upload 方法）
                String contentType = "text/plain"; // 表示纯文本文件
                /**
                 * {"fileName":"events16.log","minFileUrl":"http://192.168.5.224/digital-twin-multimedia/18CCA0A8B3B540F98B12F4C5F3B93982.log?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=root%2F20250614%2Fus-east-1%2Fs3%2Faws4_request&X-Amz-Date=20250614T092053Z&X-Amz-Expires=302400&X-Amz-SignedHeaders=host&X-Amz-Signature=3ca84813959a54995af9a47d8594d1b2bfab3d511b5611fd27d198e4dc921447","minFileName":"18CCA0A8B3B540F98B12F4C5F3B93982.log"}
                 */
                MinIoUploadResDTO uploadResDTO = minioComponent.uploadInputStream(inputStream, bucketName, minioPath, contentType, fileName);
                //上传后的minio文件访问地址
                minFileUrl = uploadResDTO.getMinFileUrl();
                log.info("上传后的文件地址={}", minFileUrl);
            } catch (Exception e) {
                log.error("读取或上传日志文件失败：{}", e.getMessage());
                return APIResponse.failure(-1, "读取或上传日志文件失败！" + e.getMessage());
            }
        } catch (Exception e) {
            log.error("saveTask异常：{}", e);
            return APIResponse.failure(-1, "saveTask异常！" + e.getMessage());
        }
        return APIResponse.success(minFileUrl);
    }

    /**
     * @param entityCode
     * @param userId
     * @param pageNo
     * @param pageSize
     * @return
     */
    @Override
    public PageInfo<MagicAgentTaskTools> findTasksPageByEntiyCodeAndUserId(String entityCode, String userId, Long pageNo, Long pageSize) {
        LambdaQueryWrapper<MagicAgentTaskTools> wrapper = new LambdaQueryWrapper<>();
        // 通过toolCodes、userId查询
        wrapper.eq(MagicAgentTaskTools::getEntityCode, entityCode)
                .eq(MagicAgentTaskTools::getUserId, userId)
                .orderByDesc(MagicAgentTaskTools::getCreateTime);

        Page<MagicAgentTaskTools> pageResult = this.page(new Page<>(pageNo, pageSize), wrapper);

        List<MagicAgentTaskTools> voList = pageResult.getRecords();

        return PageUtils.getPageList(voList, pageNo, pageSize);
    }

    /**
     * @param entityCode
     * @param idList
     * @return
     */
    @Override
    public APIResponse<String> deleteTaskByIds(String entityCode, List<String> idList) {
        magicAgentTaskToolsMapper.deleteByIds(idList);
        return APIResponse.success("删除成功！");
    }

    /**
     * @param magicAgentTaskTools
     * @return
     */
    @Override
    public APIResponse<String> updateTaskById(MagicAgentTaskTools magicAgentTaskTools) {
        if(magicAgentTaskToolsMapper.updateById(magicAgentTaskTools) > 0){
            return APIResponse.success("更新成功！");
        }
        return APIResponse.failure(-1, "更新失败！");
    }

    /**
     * @param abilityCode
     * @param entityCode
     * @param logPath
     * @param taskId       MAGIC_AGENT_TASK_TOOLS表id
     * @param userId
     * @param softwareName
     * @param softwareDesc
     * @return
     */
    @Override
    public APIResponse<String> generateFunctionTree(String abilityCode, String entityCode, String logPath, String taskId, String userId, String softwareName, String softwareDesc) {
        try {
            //先从时序库中查是否有旧树,有的话算法需要合并树,生成新树
            FunctionTreeDto oldFunctionTreeDto = null;
            try {
                oldFunctionTreeDto = tsdbPersistence.getFunctionTree(entityCode);
            } catch (Exception e) {
                log.error("The entity[entityCode={}] failed to save time series data.",
                        ThreadLocalUtil.getEntityCode());
            }

            /**
             * 调用算法(覃祥坤)接口生成功能树
             */
            String requestBody = null;
            HttpResponse response = null;
            try {
                //logPath需要将/转义为//
                requestBody = String.format("{\"log_list\":[\"%s\"],\"software\":{\"name\":\"%s\",\"description\":\"%s\"}}",
                        logPath.replace("\\", "\\\\"), softwareName, softwareDesc);
                //替换转义符
                if (requestBody.contains("\n")){
                    requestBody = requestBody.replace("\n", "\\n").strip();
                }
                HttpRequest httpRequest = HttpUtil.createPost(generateFunctionTreePyUrl)
                        .header("Content-Type", "application/json")
                        .timeout(-1) //-1表示永不超时
                        .body(requestBody);
                log.info("调用算法接口,url:{},requestBody:{}", generateFunctionTreePyUrl, requestBody);
                response = httpRequest.execute();
            } catch (Exception e) {
                log.error("调用算法接口异常,url:{},requestBody:{},response:{}", generateFunctionTreePyUrl, requestBody, e);
                return APIResponse.failure(-1, String.format("调用算法接口异常,入参=%s,原因=%s", requestBody, e));
            }

            if (response.getStatus() != 200){
                log.error("调用算法接口失败,url:{},requestBody:{},response:{}", generateFunctionTreePyUrl, requestBody, response);
                return APIResponse.failure(-1, String.format("调用算法接口失败,入参=%s,原因=%s", requestBody, response));
            }

            // 获取响应内容
            String responseStr = response.body();
            log.info("调用算法接口解析树成功,入参={},响应={}", requestBody, responseStr);

            // 前后有双引号时删除
            responseStr = responseStr.replaceAll("^\"|\"$", "");

            //TODO 测试
            //String responseStr = "{\"data\":[{\"logfile\":\"D:\\\\work\\\\FastAPIProject\\\\data\\\\events11.log\",\"paths\":[{\"software\":[{\"hwnd\":0.0,\"softName\":\"chrome.exe\",\"position\":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9629629629629629],\"className\":\"Chrome_WidgetWin_1\",\"winName\":\"用户登录 - 方舟 - Google Chrome\",\"type\":\"software\",\"timestamp\":1749546737.884127,\"id\":0,\"tag\":1}],\"path\":[{\"type\":\"mouseEvent\",\"timestamp\":1749546737.884127,\"id\":1,\"x\":0.5072916666666667,\"y\":0.48518518518518516,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"用户名\",\"tag\":1,\"keyEvent_input\":{\"name\":\"param_a13aa03c\",\"label\":\"keyEvent\",\"params\":{\"key\":[\"param_a13aa03c\"],\"action\":[\"par\"]}}},{\"type\":\"mouseEvent\",\"timestamp\":1749546740.6574342,\"id\":4,\"x\":0.49583333333333335,\"y\":0.5166666666666667,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"密码\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546743.3091362,\"id\":7,\"x\":0.5026041666666666,\"y\":0.6,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"登录\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546747.2679715,\"id\":9,\"x\":0.4161458333333333,\"y\":0.09907407407407408,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"迭代\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546750.1797469,\"id\":11,\"x\":0.14010416666666667,\"y\":0.14629629629629629,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"智平台V4.2.1\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546756.635232,\"id\":13,\"x\":0.14010416666666667,\"y\":0.24074074074074073,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"MagicAgentV1.0.8\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546762.4687724,\"id\":15,\"x\":0.9151041666666667,\"y\":0.18888888888888888,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"+建任务\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546765.2598348,\"id\":17,\"x\":0.2921875,\"y\":0.3287037037037037,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务类型\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546768.2197666,\"id\":19,\"x\":0.271875,\"y\":0.4009259259259259,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"测试\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546771.0437546,\"id\":21,\"x\":0.2598958333333333,\"y\":0.4777777777777778,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务名称\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546775.7926052,\"id\":24,\"x\":0.4348958333333333,\"y\":0.8694444444444445,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"保存\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546781.9123995,\"id\":26,\"x\":0.7755208333333333,\"y\":0.20092592592592592,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546784.000244,\"id\":28,\"x\":0.7708333333333334,\"y\":0.225,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出数据\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546787.3206635,\"id\":30,\"x\":0.3953125,\"y\":0.562962962962963,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"确定\",\"tag\":1,\"keyEvent_input\":\"\"}]},{\"software\":[{\"hwnd\":0.0,\"softName\":\"chrome.exe\",\"position\":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9629629629629629],\"className\":\"Chrome_WidgetWin_1\",\"winName\":\"智平台-需求列表 - 方舟 - Google Chrome\",\"type\":\"software\",\"timestamp\":1749546747.2679715,\"id\":8,\"tag\":1}],\"path\":[{\"type\":\"mouseEvent\",\"timestamp\":1749546737.884127,\"id\":1,\"x\":0.5072916666666667,\"y\":0.48518518518518516,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"用户名\",\"tag\":1,\"keyEvent_input\":{\"name\":\"param_a13aa03c\",\"label\":\"keyEvent\",\"params\":{\"key\":[\"param_a13aa03c\"],\"action\":[\"par\"]}}},{\"type\":\"mouseEvent\",\"timestamp\":1749546740.6574342,\"id\":4,\"x\":0.49583333333333335,\"y\":0.5166666666666667,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"密码\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546743.3091362,\"id\":7,\"x\":0.5026041666666666,\"y\":0.6,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"登录\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546747.2679715,\"id\":9,\"x\":0.4161458333333333,\"y\":0.09907407407407408,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"迭代\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546750.1797469,\"id\":11,\"x\":0.14010416666666667,\"y\":0.14629629629629629,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"智平台V4.2.1\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546756.635232,\"id\":13,\"x\":0.14010416666666667,\"y\":0.24074074074074073,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"MagicAgentV1.0.8\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546762.4687724,\"id\":15,\"x\":0.9151041666666667,\"y\":0.18888888888888888,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"+建任务\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546765.2598348,\"id\":17,\"x\":0.2921875,\"y\":0.3287037037037037,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务类型\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546768.2197666,\"id\":19,\"x\":0.271875,\"y\":0.4009259259259259,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"测试\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546771.0437546,\"id\":21,\"x\":0.2598958333333333,\"y\":0.4777777777777778,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务名称\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546775.7926052,\"id\":24,\"x\":0.4348958333333333,\"y\":0.8694444444444445,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"保存\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546781.9123995,\"id\":26,\"x\":0.7755208333333333,\"y\":0.20092592592592592,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546784.000244,\"id\":28,\"x\":0.7708333333333334,\"y\":0.225,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出数据\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546787.3206635,\"id\":30,\"x\":0.3953125,\"y\":0.562962962962963,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"确定\",\"tag\":1,\"keyEvent_input\":\"\"}]},{\"software\":[{\"hwnd\":0.0,\"softName\":\"chrome.exe\",\"position\":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9629629629629629],\"className\":\"Chrome_WidgetWin_1\",\"winName\":\"迭代主页 - 方舟 - Google Chrome\",\"type\":\"software\",\"timestamp\":1749546750.1797469,\"id\":10,\"tag\":1}],\"path\":[{\"type\":\"mouseEvent\",\"timestamp\":1749546737.884127,\"id\":1,\"x\":0.5072916666666667,\"y\":0.48518518518518516,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"用户名\",\"tag\":1,\"keyEvent_input\":{\"name\":\"param_a13aa03c\",\"label\":\"keyEvent\",\"params\":{\"key\":[\"param_a13aa03c\"],\"action\":[\"par\"]}}},{\"type\":\"mouseEvent\",\"timestamp\":1749546740.6574342,\"id\":4,\"x\":0.49583333333333335,\"y\":0.5166666666666667,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"密码\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546743.3091362,\"id\":7,\"x\":0.5026041666666666,\"y\":0.6,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"登录\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546747.2679715,\"id\":9,\"x\":0.4161458333333333,\"y\":0.09907407407407408,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"迭代\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546750.1797469,\"id\":11,\"x\":0.14010416666666667,\"y\":0.14629629629629629,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"智平台V4.2.1\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546756.635232,\"id\":13,\"x\":0.14010416666666667,\"y\":0.24074074074074073,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"MagicAgentV1.0.8\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546762.4687724,\"id\":15,\"x\":0.9151041666666667,\"y\":0.18888888888888888,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"+建任务\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546765.2598348,\"id\":17,\"x\":0.2921875,\"y\":0.3287037037037037,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务类型\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546768.2197666,\"id\":19,\"x\":0.271875,\"y\":0.4009259259259259,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"测试\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546771.0437546,\"id\":21,\"x\":0.2598958333333333,\"y\":0.4777777777777778,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务名称\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546775.7926052,\"id\":24,\"x\":0.4348958333333333,\"y\":0.8694444444444445,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"保存\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546781.9123995,\"id\":26,\"x\":0.7755208333333333,\"y\":0.20092592592592592,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546784.000244,\"id\":28,\"x\":0.7708333333333334,\"y\":0.225,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出数据\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546787.3206635,\"id\":30,\"x\":0.3953125,\"y\":0.562962962962963,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"确定\",\"tag\":1,\"keyEvent_input\":\"\"}]},{\"software\":[{\"hwnd\":0.0,\"softName\":\"chrome.exe\",\"position\":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9629629629629629],\"className\":\"Chrome_WidgetWin_1\",\"winName\":\"MagicAgentV1.0.8-任务列表 - 方舟 - Google Chrome\",\"type\":\"software\",\"timestamp\":1749546762.4687724,\"id\":14,\"tag\":1}],\"path\":[{\"type\":\"mouseEvent\",\"timestamp\":1749546737.884127,\"id\":1,\"x\":0.5072916666666667,\"y\":0.48518518518518516,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"用户名\",\"tag\":1,\"keyEvent_input\":{\"name\":\"param_a13aa03c\",\"label\":\"keyEvent\",\"params\":{\"key\":[\"param_a13aa03c\"],\"action\":[\"par\"]}}},{\"type\":\"mouseEvent\",\"timestamp\":1749546740.6574342,\"id\":4,\"x\":0.49583333333333335,\"y\":0.5166666666666667,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"密码\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546743.3091362,\"id\":7,\"x\":0.5026041666666666,\"y\":0.6,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"登录\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546747.2679715,\"id\":9,\"x\":0.4161458333333333,\"y\":0.09907407407407408,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"迭代\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546750.1797469,\"id\":11,\"x\":0.14010416666666667,\"y\":0.14629629629629629,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"智平台V4.2.1\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546756.635232,\"id\":13,\"x\":0.14010416666666667,\"y\":0.24074074074074073,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"MagicAgentV1.0.8\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546762.4687724,\"id\":15,\"x\":0.9151041666666667,\"y\":0.18888888888888888,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"+建任务\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546765.2598348,\"id\":17,\"x\":0.2921875,\"y\":0.3287037037037037,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务类型\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546768.2197666,\"id\":19,\"x\":0.271875,\"y\":0.4009259259259259,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"测试\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546771.0437546,\"id\":21,\"x\":0.2598958333333333,\"y\":0.4777777777777778,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务名称\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546775.7926052,\"id\":24,\"x\":0.4348958333333333,\"y\":0.8694444444444445,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"保存\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546781.9123995,\"id\":26,\"x\":0.7755208333333333,\"y\":0.20092592592592592,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546784.000244,\"id\":28,\"x\":0.7708333333333334,\"y\":0.225,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出数据\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546787.3206635,\"id\":30,\"x\":0.3953125,\"y\":0.562962962962963,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"确定\",\"tag\":1,\"keyEvent_input\":\"\"}]},{\"software\":[{\"hwnd\":0.0,\"softName\":\"chrome.exe\",\"position\":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9629629629629629],\"className\":\"Chrome_WidgetWin_1\",\"winName\":\"MagicAgentV1.0.8-建任务 - 方舟 - Google Chrome\",\"type\":\"software\",\"timestamp\":1749546765.2598348,\"id\":16,\"tag\":1}],\"path\":[{\"type\":\"mouseEvent\",\"timestamp\":1749546737.884127,\"id\":1,\"x\":0.5072916666666667,\"y\":0.48518518518518516,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"用户名\",\"tag\":1,\"keyEvent_input\":{\"name\":\"param_a13aa03c\",\"label\":\"keyEvent\",\"params\":{\"key\":[\"param_a13aa03c\"],\"action\":[\"par\"]}}},{\"type\":\"mouseEvent\",\"timestamp\":1749546740.6574342,\"id\":4,\"x\":0.49583333333333335,\"y\":0.5166666666666667,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"密码\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546743.3091362,\"id\":7,\"x\":0.5026041666666666,\"y\":0.6,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"登录\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546747.2679715,\"id\":9,\"x\":0.4161458333333333,\"y\":0.09907407407407408,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"迭代\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546750.1797469,\"id\":11,\"x\":0.14010416666666667,\"y\":0.14629629629629629,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"智平台V4.2.1\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546756.635232,\"id\":13,\"x\":0.14010416666666667,\"y\":0.24074074074074073,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"MagicAgentV1.0.8\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546762.4687724,\"id\":15,\"x\":0.9151041666666667,\"y\":0.18888888888888888,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"+建任务\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546765.2598348,\"id\":17,\"x\":0.2921875,\"y\":0.3287037037037037,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务类型\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546768.2197666,\"id\":19,\"x\":0.271875,\"y\":0.4009259259259259,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"测试\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546771.0437546,\"id\":21,\"x\":0.2598958333333333,\"y\":0.4777777777777778,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"任务名称\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546775.7926052,\"id\":24,\"x\":0.4348958333333333,\"y\":0.8694444444444445,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"保存\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546781.9123995,\"id\":26,\"x\":0.7755208333333333,\"y\":0.20092592592592592,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546784.000244,\"id\":28,\"x\":0.7708333333333334,\"y\":0.225,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"导出数据\",\"tag\":1,\"keyEvent_input\":\"\"},{\"type\":\"mouseEvent\",\"timestamp\":1749546787.3206635,\"id\":30,\"x\":0.3953125,\"y\":0.562962962962963,\"scrollNum\":0.0,\"button\":\"Button.left\",\"action\":\"released\",\"clickType\":\"single\",\"cont\":\"确定\",\"tag\":1,\"keyEvent_input\":\"\"}]}]}]}";

            /**
             * 出参为多个log日志的解析结果
             * responseStr为{"data":[{"logfile":"C:\\Program Files\\NorinDigitalTechnology\\MagicAgent\\magicAgent\\logs\\events16.log","paths":[[[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.0,0.0,1.0,1.0],"className":"Progman","winName":"Program Manager","type":"software","timestamp":1748482538.364413,"id":0,"tag":1}],[{"type":"mouseEvent","timestamp":1748482538.364413,"id":1,"x":0.321875,"y":0.33240740740740743,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-0","tag":1},{"type":"mouseEvent","timestamp":1748482538.9481962,"id":3,"x":0.29583333333333334,"y":0.3592592592592593,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-1","tag":1},{"type":"mouseEvent","timestamp":1748482540.2678738,"id":5,"x":0.025,"y":0.1259259259259259,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"\阿\里\邮\箱","tag":1}]],[[{"hwnd":0.0,"softName":"AliMail.exe","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"Chrome_WidgetWin_1","winName":"\阿\里\邮\箱","type":"software","timestamp":1748482614.2038682,"id":89,"tag":90}],[{"type":"mouseEvent","timestamp":1748482614.2038682,"id":90,"x":0.028645833333333332,"y":0.9324074074074075,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":null,"tag":90},{"type":"mouseEvent","timestamp":1748482619.4279163,"id":92,"x":0.215625,"y":0.18055555555555555,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\发\送","tag":90}]],[[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.0,0.0,1.0,1.0],"className":"Progman","winName":"Program Manager","type":"software","timestamp":1748482586.076187,"id":77,"tag":78}],[{"type":"mouseEvent","timestamp":1748482586.076187,"id":78,"x":0.34791666666666665,"y":0.36018518518518516,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-7","tag":78},{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"\回\收\站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\关\闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"\阿\里\邮\箱","tag":78}]],[[{"hwnd":0.0,"softName":"AliMail.exe","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"Chrome_WidgetWin_1","winName":"\阿\里\邮\箱","type":"software","timestamp":1748482544.6276956,"id":6,"tag":7}],[{"type":"mouseEvent","timestamp":1748482544.6276956,"id":7,"x":0.19635416666666666,"y":0.05925925925925926,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-2","tag":7},{"type":"mouseEvent","timestamp":1748482545.9321609,"id":9,"x":0.06510416666666667,"y":0.1037037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\写\邮\件","tag":7},{"type":"mouseEvent","timestamp":1748482548.2837207,"id":11,"x":0.09375,"y":0.1037037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\收\件\人\输\入\框","tag":7},{"type":"mouseEvent","timestamp":1748482556.492652,"id":34,"x":0.11145833333333334,"y":0.09722222222222222,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-3","tag":7},{"type":"mouseEvent","timestamp":1748482557.9155805,"id":36,"x":0.0671875,"y":0.13518518518518519,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-4","tag":7},{"type":"mouseEvent","timestamp":1748482561.2836108,"id":38,"x":0.046875,"y":0.34444444444444444,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-5","tag":7},{"type":"mouseEvent","timestamp":1748482562.2280207,"id":40,"x":0.08854166666666667,"y":0.17592592592592593,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\主\题\输\入\框","tag":7},{"type":"mouseEvent","timestamp":1748482569.6918845,"id":59,"x":0.1109375,"y":0.35462962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\内\容\输\入\框","tag":7},{"type":"mouseEvent","timestamp":1748482585.1157146,"id":76,"x":0.9541666666666667,"y":0.020370370370370372,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events16.log-\待\补\充-6","tag":7}]]]},{"logfile":"C:\\Program Files\\NorinDigitalTechnology\\MagicAgent\\magicAgent\\logs\\events15.log","paths":[[[{"x":0.016666666666666666,"y":0.12407407407407407,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"\阿\里\邮\箱","type":"mouseEvent","timestamp":1748423795.3751278,"id":0,"tag":0}],[]],[[{"type":"software","timestamp":1748423798.8319223,"id":1,"hwnd":0.0,"softName":"AliMail.exe","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"Chrome_WidgetWin_1","winName":"\阿\里\邮\箱","tag":2}],[{"x":0.109375,"y":0.10277777777777777,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\写\邮\件","type":"mouseEvent","timestamp":1748423798.8319223,"id":2,"tag":2},{"x":0.1859375,"y":0.09351851851851851,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events15.log-\待\补\充-0","type":"mouseEvent","timestamp":1748423808.103801,"id":29,"tag":2},{"x":0.06302083333333333,"y":0.18425925925925926,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\主\题\输\入\框","type":"mouseEvent","timestamp":1748423809.3589463,"id":31,"tag":2},{"x":0.08645833333333333,"y":0.22777777777777777,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\添\加\附\件","type":"mouseEvent","timestamp":1748423826.6554704,"id":64,"tag":2},{"x":0.049479166666666664,"y":0.38981481481481484,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\账\号\密\码.txt","type":"mouseEvent","timestamp":1748423828.679623,"id":66,"tag":2},{"x":0.11510416666666666,"y":0.4074074074074074,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"\账\号\密\码.txt","type":"mouseEvent","timestamp":1748423830.0960317,"id":68,"tag":2},{"x":0.18697916666666667,"y":0.28703703703703703,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"events15.log-\待\补\充-1","type":"mouseEvent","timestamp":1748423833.5201116,"id":70,"tag":2},{"x":0.1421875,"y":0.4444444444444444,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\内\容\输\入\框","type":"mouseEvent","timestamp":1748423835.0232904,"id":72,"tag":2},{"x":0.128125,"y":0.4361111111111111,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"\发\送","type":"mouseEvent","timestamp":1748423843.0877962,"id":95,"tag":2},{"x":0.03229166666666667,"y":0.9268518518518518,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"events15.log-\待\补\充-2","type":"mouseEvent","timestamp":1748423844.6242921,"id":97,"tag":2}]]]}]}
             */
            JSONObject responseObj = JSON.parseObject(responseStr);
            if (responseObj != null && responseObj.containsKey("data")) {
                JSONArray dataArray = responseObj.getJSONArray("data");
                // 最终生成的树
                Map<String, Object> tree = new HashMap<>();

                //解析日志的消息
                StringBuffer parseLogMsg = new StringBuffer();
                //标记外层循环
                outerLoop:
                for (int i = 0; i < dataArray.size(); i++) {
                    JSONObject data = dataArray.getJSONObject(i);
                    if (data == null || !data.containsKey("paths")) {
                        continue;
                    }

                    /**
                     * pathsJsonArray=[{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.0,0.0,1.0,1.0],"className":"Progman","winName":"Program Manager","type":"software","timestamp":1748482538.364413,"id":0,"tag":1}],"path":[{"type":"mouseEvent","timestamp":1748482540.2678738,"id":5,"x":0.025,"y":0.1259259259259259,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":1},{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]},{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"CabinetWClass","winName":"回收站","type":"software","timestamp":1748482595.0033252,"id":81,"tag":78}],"path":[{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]},{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.37083333333333335,0.36018518518518516,0.6291666666666667,0.6018518518518519],"className":"#32770","winName":"删除文件","type":"software","timestamp":1748482603.8602183,"id":84,"tag":78}],"path":[{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]},{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.0,0.0,1.0,1.0],"className":"Progman","winName":"Program Manager","type":"software","timestamp":1748482538.364413,"id":0,"tag":1}],"path":[{"type":"mouseEvent","timestamp":1748482540.2678738,"id":5,"x":0.025,"y":0.1259259259259259,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":1},{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]},{"software":[{"hwnd":0.0,"softName":"AliMail.exe","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"Chrome_WidgetWin_1","winName":"阿里邮箱","type":"software","timestamp":1748482544.6276956,"id":6,"tag":7}],"path":[{"type":"mouseEvent","timestamp":1748482545.9321609,"id":9,"x":0.06510416666666667,"y":0.1037037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"写邮件","tag":7},{"type":"mouseEvent","timestamp":1748482548.2837207,"id":11,"x":0.09375,"y":0.1037037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"收件人输入框","tag":7},{"type":"mouseEvent","timestamp":1748482562.2280207,"id":40,"x":0.08854166666666667,"y":0.17592592592592593,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"主题输入框","tag":7},{"type":"mouseEvent","timestamp":1748482569.6918845,"id":59,"x":0.1109375,"y":0.35462962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"内容输入框","tag":7},{"type":"mouseEvent","timestamp":1748482619.4279163,"id":92,"x":0.215625,"y":0.18055555555555555,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"发送","tag":90}]},{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703],"className":"CabinetWClass","winName":"回收站","type":"software","timestamp":1748482595.0033252,"id":81,"tag":78}],"path":[{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]},{"software":[{"hwnd":0.0,"softName":"Explorer.EXE","position":[0.37083333333333335,0.36018518518518516,0.6291666666666667,0.6018518518518519],"className":"#32770","winName":"删除文件","type":"software","timestamp":1748482603.8602183,"id":84,"tag":78}],"path":[{"type":"mouseEvent","timestamp":1748482589.9881423,"id":80,"x":0.022916666666666665,"y":0.21574074074074073,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"回收站","tag":78},{"type":"mouseEvent","timestamp":1748482595.0033252,"id":82,"x":0.16302083333333334,"y":0.6851851851851852,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"host.txt","tag":78},{"type":"mouseEvent","timestamp":1748482603.8602183,"id":85,"x":0.5463541666666667,"y":0.5685185185185185,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"是","tag":78},{"type":"mouseEvent","timestamp":1748482607.4602377,"id":87,"x":0.9875,"y":0.012962962962962963,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"single","cont":"关闭","tag":78},{"type":"mouseEvent","timestamp":1748482610.700112,"id":88,"x":0.025,"y":0.1287037037037037,"scrollNum":0.0,"button":"Button.left","action":"released","clickType":"double","cont":"阿里邮箱","tag":78}]}]
                     */
                    JSONArray pathsJsonArray = data.getJSONArray("paths");

                    //参数，paramsArray结构：[{"par":"p17509045786","val":null,"name":"收件人","action":"mouse","dsc":null},{"par":"p17509046407","val":null,"name":"抄送","action":"mouse","dsc":null},{"par":"p17509046976","val":null,"name":"主题","action":"mouse","dsc":null}]
                    JSONArray paramsArray = data.getJSONArray("params");
                    Map<String, Object> paramsMap = new HashMap<>();
                    if (paramsArray != null){
                        if (paramsArray != null && !paramsArray.isEmpty()) {
                            for (Object paramObj : paramsArray) {
                                JSONObject paramJson = (JSONObject) paramObj;
                                String par = paramJson.getString("par");
                                paramsMap.put(par, paramJson);
                            }
                        }
                    }

                    // 遍历 pathsJsonArray
                    for (int j = 0; j < pathsJsonArray.size(); j++) {
                        JSONObject pathsElement = pathsJsonArray.getJSONObject(j);

                        JSONArray softwareJsonArray = pathsElement.getJSONArray("software");
                        JSONObject softwareJsonObject = (JSONObject) softwareJsonArray.get(0);

                        //如果没有软件名的直接过滤掉
                        if (!softwareJsonObject.containsKey("winName")){
                            continue;
                        }

                        //是否和目标系统是同一软件,1-是;0-否
                        String isEqual = softwareJsonObject.getString("is_equal");
                        if ("0".equals(isEqual)){
                            log.info("录制的软件和软件名不同:is_equal={},输入的软件名={}, appName={}, winName={}", isEqual, softwareName, softwareJsonObject.getString("appName"), softwareJsonObject.getString("winName"));
                            parseLogMsg.append(String.format("录制的软件和软件名不同:is_equal=%s,输入的软件名=%s,appName=%s,winName=%s；", isEqual, softwareName, softwareJsonObject.getString("appName"), softwareJsonObject.getString("winName")));
                            // 跳过当前软件,继续处理下一个软件
                            continue outerLoop;
                        }
                        //根节点id为0,pid=-1
                        tree.put("id", 0);
                        tree.put("pid", "-1");
                        //appName为点击的快捷方式名称,winName为打开的浏览器标题,优先取appName
                        String winName = softwareJsonObject.getString("winName");
                        String appName = softwareJsonObject.getString("appName");
                        tree.put("label", StrUtil.isNotEmpty(appName) ? appName : softwareName);
                        //坐标位置:"position":[-0.004166666666666667,-0.007407407407407408,1.0041666666666667,0.9703703703703703]
                        //rootNode.put("position", softwareJsonObject.getString("position"));
                        //rootNode.put("hwnd", softwareJsonObject.getString("hwnd"));
                        tree.put("softName", softwareJsonObject.getString("softName"));
                        String description = softwareJsonObject.getString("description");
                        //描述没有时取名称
                        tree.put("description", StrUtil.isNotEmpty(description) ? description : "打开软件：" + softwareName);//描述
                        tree.put("functionType", "1");//点击文字

                        // 获取软件操作步骤（子节点）
                        JSONArray softwareStepJsonArray = pathsElement.getJSONArray("path");
                        // 创建子节点并添加到根节点的 children 列表中
                        Map<String, Object> previousChildNode = null; // 用于保存上一个子节点
                        for (int k = 0; k < softwareStepJsonArray.size(); k++) {
                            JSONObject stepJsonObject = softwareStepJsonArray.getJSONObject(k);
                            //cont为空且没有image时表示未识别到文字或图片,不处理
                            if ((!stepJsonObject.containsKey("cont") || StrUtil.isEmpty(stepJsonObject.getString("cont")) || "None".equalsIgnoreCase(stepJsonObject.getString("cont")))
                                && (!stepJsonObject.containsKey("image") || StrUtil.isEmpty(stepJsonObject.getString("image")) || "None".equalsIgnoreCase(stepJsonObject.getString("image")))){
                                continue;
                            }
                            Map<String, Object> childNode = new HashMap<>();
                            childNode.put("id", IdUtil.fastSimpleUUID());
                            //点击类型:1-点击文字;2-点击图片
                            if (null != stepJsonObject.get("image") && StrUtil.isNotEmpty(stepJsonObject.getString("image"))){
                                childNode.put("functionType", "2");
                                /**
                                 * 图片时image是base64,如：iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAIAAACQkWg2AAABHUlEQVR4nGN89eYtAymACbfU/Q1Jtrp64f2XPhOj4f6GpLgukY6jG/2OxqQg62HCo3pHlzWfYvQaVD1M+FRDBBRR9DCiehpDNQz8vD8v2n+n/8aVTMSoZmBgYFd09FS4ue/SGyZk1bVnGKz99DBVMzDcXxwauN1p0UR/ESaUMNlX/bPcq/TIZ0zVG60XzSsAm/XqzZlZfloqSZvuvHn76s3bV6fne6trxW94AGK/efvq6Zl2R1m7mv1Q2TdvGdYlIalG04Oh+tWbtyynLzGoZ0qhuFvRb/4ShsQYLwe2zyL+MJfAAFPhqg6RrrjEjfdRnC2layOFRTU44visu7ej6vl5f25M4Ha4L1EBLOI+HS31zN6BFjxYgB9aTBMGAKQav6Q+puFFAAAAAElFTkSuQmCC
                                 * 需要给前端将_b64_:换为data:image/png;base64,
                                 * 点击图片时前端取的icon，label是我自己使用合并树用的，既存文字也存图片
                                 */
                                String imageBase64 = stepJsonObject.getString("image").replace("_b64_:", "data:image/png;base64,");
                                childNode.put("label", "");
                                childNode.put("icon", imageBase64);
                            }else{
                                //点击文字
                                childNode.put("functionType", "1");
                                childNode.put("label", stepJsonObject.getString("cont"));
                            }

                            childNode.put("description", stepJsonObject.getString("description"));//描述
                            /**
                             * 解析节点参数
                             *
                             */
                            if (null != stepJsonObject.get("keyEvent_input") && !"".equals(stepJsonObject.get("keyEvent_input"))){
                                //"keyEvent_input":{"name":"p17509046407->Key.shift_r","label":"keyEvent","params":{"key":["p17509046407","Key.shift_r"],"action":["par","click"]}}
                                Map<String, Object> keyEventMap = (Map<String, Object>) stepJsonObject.get("keyEvent_input");
                                //paramsMap格式：{"key":["p17509046407","Key.shift_r"],"action":["par","click"]}
                                Map<String, Object> params = (Map<String, Object>) keyEventMap.get("params");
                                if (params != null) {
                                    List<String> keys = (List<String>) params.get("key");
                                    List<String> actions = (List<String>) params.get("action");
                                    if (keys != null && actions != null && !keys.isEmpty() && keys.size() == actions.size()) {
                                        for (int idx = 0; idx < actions.size(); idx++) {
                                            if ("par".equals(actions.get(idx)) && idx < keys.size()) {
                                                String par = keys.get(idx);
                                                //parMap格式：{"par":"p17509045786","val":null,"name":"收件人","action":"mouse","dsc":null}
                                                Map<String, Object> parMap = (Map<String, Object>) paramsMap.get(par);
                                                childNode.put("params", parMap);
                                            }
                                        }
                                    }
                                }
                            }

                            //childNode.put("timestamp", stepJsonObject.get("timestamp"));

                            // 将当前节点添加到上一个节点的 children 中
                            if (previousChildNode != null) {
                                if (!previousChildNode.containsKey("children")) {
                                    previousChildNode.put("children", new ArrayList<>());
                                }
                                childNode.put("pid", previousChildNode.get("id"));//父节点id
                                ((List<Map<String, Object>>) previousChildNode.get("children")).add(childNode);
                            } else {
                                //第一次添加时，将根节点的 children 列表设为空列表
                                tree.put("children", new ArrayList<>());
                                childNode.put("pid", tree.get("id"));//父节点id
                                ((List<Map<String, Object>>) tree.get("children")).add(childNode);
                            }

                            // 更新上一个节点为当前节点
                            previousChildNode = childNode;
                        }
                    }
                }

                //没有旧树 且 当前log未生成树时
                if((oldFunctionTreeDto == null || StrUtil.isEmpty(oldFunctionTreeDto.getTreeJson()))
                        && CollUtil.isEmpty(tree)){
                    log.info("没有旧树且当前日志未解析成树,不处理");
                    return APIResponse.failure(-1, "没有旧树且当前日志未解析成树,不处理,解析过程：" + parseLogMsg.toString());
                }

                if(oldFunctionTreeDto != null && CollUtil.isEmpty(tree)){
                    log.info("有旧树但当前日志未解析成树,不处理");
                    return APIResponse.failure(-1, "有旧树但当前日志未解析成树,不处理,解析结果：" + parseLogMsg.toString());
                }

                /**
                 * 前端要的功能树结构如下
                 * {"children":[{"hwnd":"0.0","softName":"chrome.exe","children":[{"button":"Button.left","children":[{"button":"Button.left","children":[{"button":"Button.left","children":[{"button":"Button.left","children":[{"button":"Button.left","children":[{"button":"Button.left","children":[{"button":"Button.left","x":0.7427083333333333,"y":0.33240740740740743,"action":"released","pid":76,"id":76,"label":"导出数据","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722408.0040095}],"x":0.75,"y":0.287962962962963,"action":"released","pid":74,"id":74,"label":"导出","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722406.6676462}],"x":0.296875,"y":0.23055555555555557,"action":"released","pid":72,"id":72,"label":"任务","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722402.4376647}],"x":0.396875,"y":0.17685185185185184,"action":"released","pid":70,"id":70,"label":"迭代","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722399.1125412}],"x":0.17447916666666666,"y":0.37777777777777777,"action":"released","pid":33,"id":33,"label":"MagicAgentV1.0.8","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722366.4338155}],"x":0.39791666666666664,"y":0.17685185185185184,"action":"released","pid":29,"id":29,"label":"迭代","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722361.867691}],"x":0.509375,"y":0.6388888888888888,"action":"released","pid":27,"id":27,"label":"登录","type":"mouseEvent","clickType":"single","scrollNum":0.0,"timestamp":1749722358.9694872}],"pid":-1,"id":0,"label":"用户登录 - 方舟 - Google Chrome","position":"[-0.0046875,-0.008333333333333333,1.0046875,0.9527777777777777]","timestamp":"1749722344.3990734"}],"id":"0","label":"根节点"}
                 */
                String functionTree = JSON.toJSONString(tree);
                log.info("================本次生成的树={}", JSON.toJSON(functionTree));


                /**
                 * 如果有旧树,需要将树合并
                 */
                if (oldFunctionTreeDto != null){
                    String oldFunctionTree = oldFunctionTreeDto.getTreeJson();
                    Map<String, Object> oldTree = JSON.parseObject(oldFunctionTree, Map.class);
                    Map<String, Object> newTree = JSON.parseObject(functionTree, Map.class);

                    // 调用合并方法生成新的树
                    Map<String, Object> mergedTree = mergeTrees(oldTree, newTree);
                    functionTree = JSON.toJSONString(mergedTree);
                    log.info("================合并后的树={}", JSON.toJSON(functionTree));
                }

                // 可以定期检查中断状态
                log.info("检查任务是否被取消,状态={}", Thread.currentThread().isInterrupted());
                if (Thread.currentThread().isInterrupted()) {
                    log.info("任务被取消，不进行后续操作");
                    return APIResponse.failure(-1, "任务被取消，不进行后续操作");
                }

                /**
                 * 将功能树节点和参数入数据表,ignite
                 */
                this.insertDataTable(abilityCode, entityCode, functionTree, taskId, userId);

                /**
                 * 查出叶子节点入向量库
                 */
                this.insertVectorDB(abilityCode, entityCode, userId);

                //功能树json入时序库
                long timestamp = System.currentTimeMillis() / 1000L; // 当前时间戳
                try {
                    log.info("功能树json入时序库,entityCode={},入参={}", entityCode, functionTree);
                    tsdbPersistence.saveFunctionTree(FunctionTreeDto.builder()
                            .entityCode(entityCode)
                            .logResult(responseStr)
                            .treeJson(functionTree)
                            .millis(timestamp).build());
                } catch (Exception e) {
                    log.error("The entity[entityCode={}] failed to save time series data.",
                            ThreadLocalUtil.getEntityCode());
                    return APIResponse.failure(-1, "树节点存opentsdb失败,e={}" + e.toString());
                }

                return APIResponse.success(functionTree);
            }
        } catch (Exception e) {
            log.error("generateFunctionTree entityCode={},logPath={} error={}", entityCode, logPath, e);
            return APIResponse.failure(-1, String.format("generateFunctionTree异常,原因=%s", e));
        }

        return APIResponse.success();
    }

    /**
     * 合并旧树和新树
     *
     * @param oldTree 旧树
     * @param newTree 新树
     * @return 合并后的树
     */
    private Map<String, Object> mergeTrees(Map<String, Object> oldTree, Map<String, Object> newTree) {
        //没有生成新树时直接返回旧树
        if (newTree == null || CollUtil.isEmpty(newTree)){
            return oldTree;
        }

        // 获取旧树的子节点列表
        List<Map<String, Object>> oldChildren = (List<Map<String, Object>>) oldTree.get("children");
        // 获取新树的子节点列表
        List<Map<String, Object>> newChildren = (List<Map<String, Object>>) newTree.get("children");

        // 如果旧树没有子节点，直接返回新树
        if (oldChildren == null || oldChildren.isEmpty()) {
            return newTree;
        }

        // 如果新树没有子节点，直接返回旧树
        if (newChildren == null || newChildren.isEmpty()) {
            return oldTree;
        }

        // 将旧树的子节点按 label 构建成 map
        Map<String, Map<String, Object>> oldChildMap = oldChildren.stream()
                .collect(Collectors.toMap(
                        child -> (String) child.get("label"),
                        child -> child
                ));

        // 遍历新树的子节点
        for (Map<String, Object> newChild : newChildren) {
            String newLabel = (String) newChild.get("label");
            // 如果旧树中存在相同 label 的子节点，则递归合并
            if (oldChildMap.containsKey(newLabel)) {
                mergeTreeNodes(oldChildMap.get(newLabel), newChild);
            } else {
                // 如果不存在，则将新子节点添加到旧树中，同时将旧树的pid更新
                String pid = String.valueOf(oldTree.get("id"));
                newChild.put("pid", pid);
                oldChildren.add(newChild);
            }
        }

        return oldTree;
    }

    /**
     * 递归合并两个节点的子节点
     *
     * @param oldNode 旧节点
     * @param newNode 新节点
     */
    private void mergeTreeNodes(Map<String, Object> oldNode, Map<String, Object> newNode) {
        // 获取旧节点的子节点列表
        List<Map<String, Object>> oldChildren = (List<Map<String, Object>>) oldNode.get("children");
        // 获取新节点的子节点列表
        List<Map<String, Object>> newChildren = (List<Map<String, Object>>) newNode.get("children");

        // 如果新节点没有子节点，无需合并，直接返回
        if (newChildren == null || newChildren.isEmpty()) {
            return;
        }

        // 如果旧节点没有子节点，直接将新节点的子节点赋值给旧节点
        if (oldChildren == null || oldChildren.isEmpty()) {
            oldNode.put("children", new ArrayList<>(newChildren));
            return;
        }

        // 将旧节点的子节点按 label 构建成 map
        Map<String, Map<String, Object>> oldChildMap = oldChildren.stream()
                .collect(Collectors.toMap(
                        child -> (String) child.get("label"),
                        child -> child
                ));

        // 遍历新节点的子节点
        for (Map<String, Object> newChild : newChildren) {
            String newLabel = (String) newChild.get("label");
            // 如果旧节点中存在相同 label 的子节点，则递归合并
            if (oldChildMap.containsKey(newLabel)) {
                mergeTreeNodes(oldChildMap.get(newLabel), newChild);
            } else {
                // 如果不存在，则将新子节点添加到旧节点中
                String pid = String.valueOf(oldNode.get("id"));
                newChild.put("pid", pid);
                oldChildren.add(newChild);
            }
        }
    }


    /**
     * 将功能树节点保存到数据表
     *
     * @param functionTreeList
     * @param abilityCode
     * @param entityCode
     * @param functionTreeJson 功能树json
     * @param taskId
     * @param userId
     */
    private void insertDataTable(String abilityCode, String entityCode, String functionTreeJson, String taskId, String userId) {
        try {
            //功能树、节点参数表要存的数据
            Map<String, Object> treeMap = this.buildFunctionTree(entityCode, functionTreeJson, taskId);
            List<FunctionTree> functionTreeList = (List<FunctionTree>) treeMap.get("functionTreeList");
            List<FunctionTreeParam> functionParamList = (List<FunctionTreeParam>) treeMap.get("functionParamList");
            if (CollUtil.isEmpty(functionTreeList) && CollUtil.isEmpty(functionParamList)){
                return;
            }
            /**
             * 保存数据表
             * http://192.168.6.86:8000/kl-dt-gateway/gateway/15523003548256/twin/DT_shice_1/entity/ENTITY_yinhexi/service/addDataTable
             */
            String url = String.format("%s/gateway/%s/twin/Software/entity/%s/service/addDataTable",
                    SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl(),
                    abilityCode,
                    entityCode);

            /**************入表：SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE******************/
            try {
                Map<String, Object> requestMap = Maps.newHashMap();
                requestMap.put("propCode", "PROP_functionTree");
                requestMap.put("dataJson", JSON.toJSON(functionTreeList));
                String requestStr = JSON.toJSONString(requestMap);
                String responseStr = HttpUtilities.postWithTrace(url, requestStr);
                log.info("功能树保存数据表addDataTable response [url={}, requestStr={}, ResponseStr={}].", url, requestStr, responseStr);
                Map<String, Object> responseMap = JSON.parseObject(responseStr, Map.class);
                if (!"0".equals(Convert.toStr(responseMap.get("code")))) {
                    log.error("addDataTable PROP_functionTree failed, [ResponseStr={}].", responseStr);
                }
            } catch (Exception e) {
                log.error("addDataTable PROP_functionTree error [e={}].", e);
            }

            /**************入表：SOFTWARE_PROP_FUNCTIONPARAM_DTB_PROP_FUNCTIONPARAM_SOFTWARE******************/
            try {
                // 根据Attr_functionid和Attr_paramname组合键，防止出现一个节点上挂多个重复参数
                functionParamList = functionParamList.stream()
                    .collect(Collectors.collectingAndThen(
                        Collectors.toMap(
                            item -> Arrays.asList(item.getAttr_functionid(), item.getAttr_paramname()),
                            item -> item,
                            (existing, replacement) -> existing // 保留第一个出现的元素
                        ),
                        map -> new ArrayList<>(map.values())
                    ));

                Map<String, Object> requestMap = Maps.newHashMap();
                requestMap.put("propCode", "PROP_functionParam");
                requestMap.put("dataJson", JSON.toJSON(functionParamList));
                String requestStr = JSON.toJSONString(requestMap);
                String responseStr = HttpUtilities.postWithTrace(url, requestStr);
                log.info("功能参数保存数据表addDataTable response [url={}, requestStr={}, ResponseStr={}].", url, requestStr, responseStr);
                Map<String, Object> responseMap = JSON.parseObject(responseStr, Map.class);
                if (!"0".equals(Convert.toStr(responseMap.get("code")))) {
                    log.error("addDataTable PROP_functionParam failed, [ResponseStr={}].", responseStr);
                }
            } catch (Exception e) {
                log.error("addDataTable PROP_functionParam error [={}].", e);
            }
        } catch (Exception e) {
            log.error("功能树、功能参数入数据表addDataTable error [e={}].", e);
        }

    }

    /**
     * 入向量库
     *
     * @param functionTreeJson
     * @param taskId
     * @param entityCode
     * @param userId
     * @return
     */
    private void insertVectorDB(String abilityCode, String entityCode, String userId) {
        try {
            // 表名
            String tableName = "SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE";
            // 根据实体查所有要入向量库的叶子节点
            String sql = "select * from "+ tableName + " where ATTR_LEAF_FLAG = '1' AND ENTITY_CODE = ?";
            List<Map<String, Object>> resultList = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), entityCode);
            if (resultList.isEmpty()){
                return;
            }

            /*----------------------------------删除向量库中的旧数据-START----------------------------------------*/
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
                log.error("删除向量库数据异常[e={}].", e);
            }

            /*----------------------------------插入向量库-START----------------------------------------*/
            try {
                for (Map<String, Object> dataMap : resultList) {
                    /**
                     * 将叶子节点到根节点的描述接拼起来,中间用；连接，用于RAG召回
                     * 如:点击进入写邮件主页面；在抄送栏输入邮箱地址；在收件人栏输入邮箱地址；输入邮件主题为test02；在指定位置输入测试内容test02；点击发送邮件按钮
                     */
                    String functionPathDesc = getFunctionPathDesc(String.valueOf(dataMap.get("ATTR_FUNCTIONID")));

                    //叶子节点入向量库
                    //dataParam格式：{"ability_code":"170601929429123","twin_code":"Software","entity_code":"ENTITY_SOFTWARE_1749728068384123","user_id":"","node_id":"1749728068384123","node_describe":}
                    Map<String, Object> insertPramMap = Maps.newHashMap();
                    insertPramMap.put("ability_code", abilityCode);
                    insertPramMap.put("twin_code", "Software");
                    insertPramMap.put("entity_code", entityCode);
                    insertPramMap.put("user_id", userId);
                    insertPramMap.put("node_id", dataMap.get("ATTR_FUNCTIONID"));
                    insertPramMap.put("node_describe", functionPathDesc);

                    /**
                     * 入向量库
                     * http://192.168.6.86:8000/kl-dt-gateway/gateway/15523003548256/twin/DT_shice_1/entity/ENTITY_yinhexi/service/SERV_manticoreSearch
                     */
                    Map<String, Object> insertMap = Maps.newHashMap();
                    insertMap.put("operateType", "2");//2-插入
                    insertMap.put("dataParam", insertPramMap);
                    String insertUrl = String.format("%s/gateway/%s/twin/Software/entity/%s/service/SERV_manticoreSearch",
                            SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl(),
                            abilityCode,
                            entityCode);
                    log.info("插入向量库数据开始[url={}, request={}].", insertUrl, insertMap);
                    String insertResponseStr = HttpUtilities.postWithTrace(insertUrl, JSON.toJSONString(insertMap));
                    //Map<String, Object> responseMap = JSON.parseObject(insertResponseStr, Map.class);
                    log.info("插入向量库数据结束[url={}, response={}].", insertUrl, insertResponseStr);
                }
                /*----------------------------------插入向量库-END----------------------------------------*/
            } catch (Exception e) {
                log.error("功能树入向量库异常[e={}].", e);
            }

        } catch (Exception e) {
            log.error("功能树入数据表addDataTable error [e={}].", e);
        }
    }

    /**
     * 根据 功能id(functionId) 获取当前节点到根节点的名称接拼起来：用户名/密码/登陆/收件人/主题/添加附件/发送
     */
    @Override
    public List<Map<String, Object>> getFunctionPath(String id) {
        List<String> pathNames = new ArrayList<>();
        buildPath(id, null, pathNames);
        Collections.reverse(pathNames); // 反转顺序，使根在前
        /**
         *转换成下面格式,包含data:image/png;base64时是图片，类型为2
         * [
         * 	    {
         * 		"contType": "1"; 1-文字；2-图片
         * 		"content"："需求" //文字或图片base64
         *    }
         * ]
         */
        List<Map<String, Object>> contentList = new ArrayList<>();
        for (String pathName : pathNames) {
            Map<String, Object> contentMap = Maps.newHashMap();
            if (pathName.contains("data:image/png;base64")){
                contentMap.put("contType", "2");
            }else{
                contentMap.put("contType", "1");
            }
            contentMap.put("content", pathName);
            contentList.add(contentMap);
        }
        return contentList;
    }

    /**
     * 递归构建路径
     */
    private void buildPath(String id, String entityCode, List<String> pathNames) {
        // 表名
        String tableName = "SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE";
        // 构建查询语句
        String sql = "select * from "+ tableName + " where ATTR_FUNCTIONID = ?";
        List<Map<String, Object>> result;
        if (entityCode != null){
            sql += " and ENTITY_CODE = ?";
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id, entityCode);
        }else {
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id);
        }
        if (result.isEmpty()){
            return;
        }
        Map<String, Object> node = result.get(0);
        // 终止条件：没有父节点或 pid=0
        if (node == null || "-1".equals(node.get("ATTR_PID"))) {
            String functiontype = String.valueOf(node.get("ATTR_FUNCTIONTYPE"));
            if ("1".equals(functiontype)){
                //点击的是文字
                pathNames.add(String.valueOf(node.get("ATTR_NAME")));
            }else if ("2".equals(functiontype)){
                //点击的是图片
                pathNames.add(String.valueOf(node.get("ATTR_ICON")));
            }
            return;
        }
        String name = String.valueOf(node.get("ATTR_NAME"));
        if (StrUtil.isEmpty(entityCode)){
            entityCode = String.valueOf(node.get("ENTITY_CODE"));
        }
        //点击图片时没有名称
        String functiontype = String.valueOf(node.get("ATTR_FUNCTIONTYPE"));
        if ("1".equals(functiontype)){
            //点击的是文字
            pathNames.add(name);
        }else if ("2".equals(functiontype)){
            //点击的是图片
            pathNames.add(String.valueOf(node.get("ATTR_ICON")));
        }
        buildPath(String.valueOf(node.get("ATTR_PID")), entityCode, pathNames);
    }

    /**
     * 根据 功能id(functionId) 获取当前节点到根节点的描述接拼起来：打开浏览器->输入用户名->输入密码->点击登陆->填写收件人->填写主题->发送
     */
    @Override
    public String getFunctionPathDesc(String id) {
        List<String> pathDesc = new ArrayList<>();
        buildPathDesc(id, null, pathDesc);
        Collections.reverse(pathDesc); // 反转顺序，使根在前
        return String.join("；", pathDesc);
    }

    /**
     * 递归构建路径
     */
    private void buildPathDesc(String id, String entityCode, List<String> pathDesc) {
        // 表名
        String tableName = "SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE";
        // 构建查询语句
        String sql = "select * from "+ tableName + " where ATTR_FUNCTIONID = ?";
        List<Map<String, Object>> result;
        if (entityCode != null){
            sql += " and ENTITY_CODE = ?";
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id, entityCode);
        }else {
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id);
        }
        if (result.isEmpty()){
            return;
        }
        Map<String, Object> node = result.get(0);
        if (node == null || "-1".equals(node.get("ATTR_PID"))) {
            // 终止条件：没有父节点或 pid=-1是根节点,根节点的描述为：打开软件：【软件名】
            String description =  "打开软件：" + String.valueOf(node.get("ATTR_NAME"));
            if (StrUtil.isNotEmpty(description)){
                pathDesc.add(description);
            }
            return;
        }
        String description = String.valueOf(node.get("ATTR_DESCRIPTION"));
        if (StrUtil.isEmpty(entityCode)){
            entityCode = String.valueOf(node.get("ENTITY_CODE"));
        }
        if (StrUtil.isNotEmpty(description)){
            pathDesc.add(description);
        }
        buildPathDesc(String.valueOf(node.get("ATTR_PID")), entityCode, pathDesc);
    }

    /**
     * 根据功能id(functionId) 获取当前节点到根节点的名称接拼起来：用户名/密码/登陆/收件人/主题/添加附件/发送
     * 同时返回遍历过的 ATTR_FUNCTIONID 列表
     */
    public Map<String, Object> getFunctionPathWithIds(String id) {
        List<String> pathNames = new ArrayList<>();
        List<String> functionIdList = new ArrayList<>();
        buildPathWithIds(id, pathNames, null, functionIdList);
        Collections.reverse(pathNames); // 反转顺序，使根在前
        Collections.reverse(functionIdList); // 反转顺序，使根在前
        String functionPath = String.join("\\", pathNames);

        Map<String, Object> result = new HashMap<>();
        result.put("functionPath", functionPath);
        result.put("functionIdList", functionIdList);
        return result;
    }

    /**
     * 递归构建路径和 ATTR_FUNCTIONID 列表
     */
    private void buildPathWithIds(String id, List<String> pathNames, String entityCode, List<String> functionIdList) {
        // 表名
        String tableName = "SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE";
        // 构建查询语句
        String sql = "select * from "+ tableName + " where ATTR_FUNCTIONID = ?";
        List<Map<String, Object>> result;
        if (entityCode != null){
            sql += " and ENTITY_CODE = ?";
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id, entityCode);
        }else {
            result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id);
        }
        if (result.isEmpty()){
            return;
        }
        Map<String, Object> node = result.get(0);
        if (node == null || "-1".equals(node.get("ATTR_PID"))) {
            // 终止条件：没有父节点或 pid=-1
            String name = String.valueOf(node.get("ATTR_NAME"));
            if (StrUtil.isNotEmpty(name)) {
                pathNames.add(name);
            }
            functionIdList.add(id); // 添加当前节点的 ID
            return;
        }
        String name = String.valueOf(node.get("ATTR_NAME"));
        if (StrUtil.isEmpty(entityCode)){
            entityCode = String.valueOf(node.get("ENTITY_CODE"));
        }
        if (StrUtil.isNotEmpty(name)) {
            pathNames.add(name);
        }else if (null != node.get("ATTR_ICON")){
            String icon = String.valueOf(node.get("ATTR_ICON"));
            //将图片前缀data:image/png;base64,换为_b64_: 山哥工具执行时是以前缀是否有_b64_:判断是否是图片进行识别
            pathNames.add(icon.replaceAll("data:image/png;base64,", "_b64_:"));
        }
        functionIdList.add(id); // 添加当前节点的 ID
        buildPathWithIds(String.valueOf(node.get("ATTR_PID")), pathNames, entityCode, functionIdList);
    }

    /**
     * 根据任务id删除数据表
     *
     * @param abilityCode
     * @param entityCode
     * @param taskId
     * @return
     */
    @Override
    public APIResponse<String> deleteDataTables(String abilityCode, String entityCode, String taskId) {
        try {
            Map<String, Object> requestMap = Maps.newHashMap();
            requestMap.put("propCode", "PROP_functionTree");
            requestMap.put("field", "ATTR_TASK_ID");
            requestMap.put("value", taskId);

            /**
             * 删除数据表数据
             * http://192.168.6.86:8000/kl-dt-gateway/gateway/15523003548256/twin/DT_shice_1/entity/ENTITY_yinhexi/service/dataTableDelete
             */
            String url = String.format("%s/gateway/%s/twin/Software/entity/%s/service/dataTableDelete",
                    SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl(),
                    abilityCode,
                    entityCode);

            String responseStr = HttpUtilities.postWithTrace(url, JSON.toJSONString(requestMap));
            Map<String, Object> responseMap = JSON.parseObject(responseStr, Map.class);

            if (!"0".equals(Convert.toStr(responseMap.get("code")))) {
                log.error("deleteDataTables PROP_functionTree error [ResponseStr={}].", responseStr);
                return APIResponse.failure(-1, String.format("删除数据表PROP_functionTree失败,原因=%s", responseStr));
            }
        } catch (Exception e) {
            log.error("deleteDataTables PROP_functionTree error [e={}].", e);
            return APIResponse.failure(-1, String.format("删除数据表PROP_functionTree异常,原因=%s", e));
        }

        try {
            Map<String, Object> requestMap = Maps.newHashMap();
            requestMap.put("propCode", "PROP_functionParam");
            requestMap.put("field", "ATTR_TASK_ID");
            requestMap.put("value", taskId);

            /**
             * 删除数据表
             * http://192.168.6.86:8000/kl-dt-gateway/gateway/15523003548256/twin/DT_shice_1/entity/ENTITY_yinhexi/service/dataTableDelete
             */
            String url = String.format("%s/gateway/%s/twin/Software/entity/%s/service/dataTableDelete",
                    SpringContextUtil.getBean(YmlPropConfig.class).getGatewayUrl(),
                    abilityCode,
                    entityCode);

            String responseStr = HttpUtilities.postWithTrace(url, JSON.toJSONString(requestMap));
            Map<String, Object> responseMap = JSON.parseObject(responseStr, Map.class);

            if (!"0".equals(Convert.toStr(responseMap.get("code")))) {
                log.error("deleteDataTables PROP_functionTree error [ResponseStr={}].", responseStr);
                return APIResponse.failure(-1, String.format("删除数据表PROP_functionParam失败,原因=%s", responseStr));
            }
        } catch (Exception e) {
            log.error("deleteDataTables PROP_functionTree error [e={}].", e);
            return APIResponse.failure(-1, String.format("删除数据表PROP_functionParam异常,原因=%s", e));
        }
        return APIResponse.success("删除数据表成功！");
    }

    /**
     * 功能树表要插入的数据
     *
     * @param functionTreeList
     * @param functionTree
     * @param entityCode
     * @param taskId
     * @return
     */
    private Map<String, Object> buildFunctionTree(String entityCode, String functionTreeJson, String taskId) {
        //通过ENTITY_CODE查询SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE表中已有的功能树节点,合并后的树中有这些id的排除,不要重复插入
        List<String> existFunctionIdList = magicAgentTaskToolsMapper.getFunctionIdList(entityCode);

        //通过ENTITY_CODE查询SOFTWARE_PROP_FUNCTIONPARAM_DTB_PROP_FUNCTIONPARAM_SOFTWARE表中已有的节点参数,不要重复插入
        List<String> existParamFunctionIdList = magicAgentTaskToolsMapper.getFunctionParamIdList(entityCode);

        //功能树节点
        List<FunctionTree> functionTreeList = new ArrayList<>();
        //功能树节点参数
        List<FunctionTreeParam> functionParamList = new ArrayList<>();
        Map<String, Object> tree = JSON.parseObject(functionTreeJson, Map.class);

        //解析需要入库的树节点
        this.parseAndBuildFunctionTree(tree, functionTreeList, taskId, existFunctionIdList);
        //解析需要入库的节点参数
        this.parseAndBuildFunctionTreeParams(tree, functionParamList, taskId, existParamFunctionIdList);

        Map<String, Object> result = new HashMap<>();
        result.put("functionTreeList", functionTreeList);
        result.put("functionParamList", functionParamList);
        return result;
    }

    /**
     * 遍历 JSON 树结构并转换为 FunctionTree 列表
     *
     * @param node              当前处理的 JSON 节点
     * @param functionTreeList  用来存储生成的 FunctionTree 对象
     * @param taskId            当前任务 ID
     * @param existIdList       已存在的功能节点 ID 列表（用于去重）
     */
    private void parseAndBuildFunctionTree(Map<String, Object> node,
                                           List<FunctionTree> functionTreeList,
                                           String taskId,
                                           List<String> existIdList) {
        try {
            // 提取当前节点的信息
            String id = String.valueOf(node.get("id"));
            String pid = String.valueOf(node.get("pid"));
            String label = String.valueOf(node.get("label"));
            String functionType = String.valueOf(node.get("functionType"));
            String icon = "";
            if ("2".equals(functionType)) {
                icon = String.valueOf(node.get("icon"));
            }
            String description = String.valueOf(node.getOrDefault("description", ""));

            // 跳过库里已存在的节点，但继续处理其子节点
            if (existIdList != null && existIdList.contains(id)) {
                List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
                if (children != null && !children.isEmpty()) {
                    for (Map<String, Object> child : children) {
                        parseAndBuildFunctionTree(child, functionTreeList, taskId, existIdList);
                    }
                }
                return;
            }

            // 构建 FunctionTree 对象并添加到列表中
            FunctionTree functionTree = FunctionTree.builder()
                    .Attr_pid(pid)
                    .Attr_functionId(id)
                    .Attr_name(label)
                    .Attr_icon(icon)
                    .Attr_functionType(functionType) // 类型:1-点击文字;2-点击图片
                    .Attr_description(description)
                    .Attr_task_id(taskId)
                    .build();
            functionTreeList.add(functionTree);

            // 如果存在子节点，则递归处理
            List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
            if (children != null && !children.isEmpty()) {
                for (Map<String, Object> childNode : children) {
                    parseAndBuildFunctionTree(childNode, functionTreeList, taskId, existIdList); // 递归调用
                }
            } else {
                //叶子节点
                functionTree.setAttr_leaf_flag("1");
            }
        } catch (Exception e) {
            log.error("解析树节点异常parseAndBuildFunctionTree error, e=", e);
        }
    }

    /**
     * 解析李入库的节点参数
     *
     * @param node
     * @param functionParamList
     * @param taskId
     * @param existParamFunctionIdList
     */
    private void parseAndBuildFunctionTreeParams(Map<String, Object> node,
                                           List<FunctionTreeParam> functionParamList,
                                           String taskId,
                                           List<String> existParamFunctionIdList) {
        try {
            //当前功能树节点id
            String id = String.valueOf(node.get("id"));

            // 跳过库里已存在的节点，但继续处理其子节点
            if (existParamFunctionIdList != null && existParamFunctionIdList.contains(id)) {
                List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
                if (children != null && !children.isEmpty()) {
                    for (Map<String, Object> child : children) {
                        parseAndBuildFunctionTreeParams(child, functionParamList, taskId, existParamFunctionIdList);
                    }
                }
                return;
            }

            /**
             * 解析节点参数
             * params格式：{"par":"p17509045786","val":null,"name":"收件人","action":"mouse","dsc":null}
             */
            if (null != node.get("params")) {
                Map<String, Object> paramsMap = (Map<String, Object>) node.get("params");
                if (paramsMap != null) {
                    FunctionTreeParam functionParam = FunctionTreeParam.builder()
                            .Attr_task_id(taskId)
                            .Attr_functionid(id)
                            .Attr_paramid(String.valueOf(paramsMap.get("par")))
                            .Attr_paramname(String.valueOf(paramsMap.get("name")))
                            .ATTR_defaultval(null != paramsMap.get("val") ? String.valueOf(paramsMap.get("val")) : "")
                            .build();
                    functionParamList.add(functionParam);
                }
            }

            // 如果存在子节点，则递归处理
            List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
            if (children != null && !children.isEmpty()) {
                for (Map<String, Object> childNode : children) {
                    parseAndBuildFunctionTreeParams(childNode, functionParamList, taskId, existParamFunctionIdList); // 递归调用
                }
            }
        } catch (Exception e) {
            log.error("解析树节点参数异常parseAndBuildFunctionTreeParams error:{}", e);
        }
    }

    /**
     * @param abilityCode
     * @param functionIdList
     * @return 出参中data格式：[{"functionPath":"阿里邮箱\写邮件\抄送\收件人\主题\发送","functionParam":"\\抄送\收件人\主题\","menuOrParam": { "抄送": "zhangsan@126.com", "收件人": "lisi@126.com", "主题": "5月月报" } } ]
     */
    @Override
    public APIResponse<String> generateExecuteParam(String abilityCode, List<String> functionIdList) {
        List<Map<String, Object>> resultList = new ArrayList<>();

        //遍历功能节点
        for (String functionId : functionIdList) {
            Map<String, Object> resultObject = new HashMap<>();
            resultObject.put("functionId", functionId);

            //获取功能路径,如:用户名\密码\登陆\收件人\主题\添加附件\发送
            Map<String, Object> functionPathWithIdsResultMap = this.getFunctionPathWithIds(functionId);
            String functionPath = String.valueOf(functionPathWithIdsResultMap.get("functionPath"));
            //根节点到当前节点的节点functionId集合
            List<String> allFunctionIdList = (List<String>) functionPathWithIdsResultMap.get("functionIdList");

            if (StrUtil.isEmpty(functionPath)){
                continue;
            }
            resultObject.put("functionPath", functionPath);
            //参数路径，没有参数时直接空着后面加上/：\\用户名\密码\月份\
            StringBuffer functionParam = new StringBuffer();

            /**
             * 根据id查询功能节点
             */
            String tableName = "SOFTWARE_PROP_FUNCTIONPARAM_DTB_PROP_FUNCTIONPARAM_SOFTWARE";
            // 构建查询语句，使用 IN 查询多个 functionId
            String sql = "select * from "+ tableName + " where ATTR_FUNCTIONID IN (" + String.join(",", Collections.nCopies(allFunctionIdList.size(), "?")) + ")";
            List<Map<String, Object>> paramList = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), allFunctionIdList.toArray());
            if (CollUtil.isEmpty(paramList)){
                //参数为空时，需要在functionParam中接拼上\占位，数量为allFunctionIdList大小-1
                for (int i = 0; i < allFunctionIdList.size() - 1; i++) {
                    functionParam.append("\\");
                }
                resultObject.put("functionParam", functionParam);
                resultList.add(resultObject);
                continue;
            }
            //将参数名提取出来
            List<String> paramNamesList = paramList.stream()
                    .map(param -> String.valueOf(param.get("ATTR_PARAMNAME")))
                    .filter(paramName -> paramName != null && !paramName.isEmpty())
                    .collect(Collectors.toList());

            //按\分割
            List<String> pathList = Arrays.asList(functionPath.split("\\\\"));
            Map<String, Object> menuOrParamMap = new LinkedHashMap<>();
            for (int i = 0; i < pathList.size(); i++) {
                String pathName = pathList.get(i);
                if (paramNamesList.contains(pathName)){
                    functionParam.append(pathName).append("\\");
                    menuOrParamMap.put(pathName, "");
                }else{
                    //最后一个元素不要加/
                    if (i != pathList.size() - 1){
                        functionParam.append("\\");
                    }
                }
            }

            resultObject.put("functionParam", functionParam.toString());
            resultObject.put("menuOrParam", menuOrParamMap);

            resultList.add(resultObject);
        }
        return APIResponse.success(JSON.toJSONString(resultList));
    }

    /**
     * @param entityCode
     * @param id
     * @param treeJson
     * @return
     */
    @Override
    public APIResponse deleteNode(String entityCode, String id, String treeJson) {
        //1.更新当前节点下所有节点的pid为当前节点的pid
        String tableName = "SOFTWARE_PROP_FUNCTIONTREE_DTB_PROP_FUNCTIONTREE_SOFTWARE";
        String sql = "select * from "+ tableName + " where ATTR_FUNCTIONID = ?";
        List<Map<String, Object>> result = KLJdbc.query(sql, ResultSetHandler.mapListHandler(), id);
        if (CollUtil.isEmpty(result)){
            return APIResponse.failure(-1, String.format("节点id={}的数据不存在", id));
        }
        Map<String, Object> node = result.get(0);
        String pid = String.valueOf(node.get("ATTR_PID"));

        //2.查询当前节点下的所有子节点
        String sql2 = "select * from "+ tableName + " where ATTR_PID = ?";
        List<Map<String, Object>> result2 = KLJdbc.query(sql2, ResultSetHandler.mapListHandler(), id);
        if (CollUtil.isNotEmpty(result)){
            List<String> childrenIdList = result2.stream()
                    .map(child -> String.valueOf(child.get("ATTR_FUNCTIONID")))
                    .collect(Collectors.toList());

            //3.更新子节点的pid为当前节点的pid
            KLJdbc.update("update "+ tableName + " set ATTR_PID = ? where ATTR_FUNCTIONID in (" + String.join(",", Collections.nCopies(childrenIdList.size(), "?")) + ")", pid, childrenIdList.toArray());
        }else{
            log.info("当前节点id={}下不存在子节点,无需更新", id);
        }

        //4.将最新树入时序库
        if (StrUtil.isNotEmpty(treeJson)){
            try {
                tsdbPersistence.saveFunctionTree(FunctionTreeDto.builder()
                        .entityCode(entityCode)
                        .treeJson(treeJson)
                        .millis(System.currentTimeMillis() / 1000L).build());
            } catch (Exception e) {
                log.error("保存时序库失败,entityCode={},treeJson={}", entityCode, treeJson);
            }
        }

        return APIResponse.success();
    }

}