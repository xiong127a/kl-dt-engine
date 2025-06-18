package com.zb.kl.busi.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zb.kl.kldtcommons.entity.MagicAgentTaskTools;
import com.zb.kl.kldtcommons.entity.dto.MinIoUploadResDTO;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtskeleton.common.PageInfo;
import com.zb.kl.kldtskeleton.mapper.MagicAgentTaskToolsMapper;
import com.zb.kl.kldtskeleton.skeleton.service.IMagicAgentTaskToolsService;
import com.zb.kl.kldtskeleton.utils.MinioAble;
import com.zb.kl.kldtskeleton.utils.PageUtils;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MagicAgentTaskToolsServiceImpl extends ServiceImpl<MagicAgentTaskToolsMapper, MagicAgentTaskTools> implements IMagicAgentTaskToolsService {

    private final MagicAgentTaskToolsMapper MagicAgentTaskToolsMapper;
    @Resource
    MinioAble minioComponent;
    @Value("${minio.multimediaBucketName}")
    private String bucketName;

    @Override
    public Boolean checkToolExistsByEntityCodeAndToolName(String entityCode, String toolName) {
        LambdaQueryWrapper<MagicAgentTaskTools> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MagicAgentTaskTools::getEntityCode, entityCode)
                .eq(MagicAgentTaskTools::getToolName, toolName);
        return count(wrapper) > 0;
    }

    @Override
    public APIResponse saveTask(MagicAgentTaskTools magicAgentTaskTools) {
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
            //入库
            if (!save(magicAgentTaskTools)) {
                return APIResponse.failure(-1, "保存分解任务失败！");
            }

            // TODO 上传文件到minio
            //要上传的文件的路径
            //String filePath = "D:\\NorinWorkspace\\AIAgent\\GoldMineDemo_client\\logs\\events16.log";
            String filePath = magicAgentTaskTools.getFilePath();

            String minioPath = "magicAgentLog/" + magicAgentTaskTools.getEntityCode() + "/";

            // 创建文件对象
            File file = new File(filePath);
            if (!file.exists()) {
                return APIResponse.failure(-1, "日志文件不存在！");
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
                .eq(MagicAgentTaskTools::getUserId, userId);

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
        MagicAgentTaskToolsMapper.deleteByIds(idList);
        return APIResponse.success("删除成功！");
    }

    /**
     * @param magicAgentTaskTools
     * @return
     */
    @Override
    public Boolean updateTaskStatus(MagicAgentTaskTools magicAgentTaskTools) {
        return MagicAgentTaskToolsMapper.updateById(magicAgentTaskTools) > 0;
    }

}