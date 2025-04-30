package com.xxl.job.executor.service.jobhandler;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.xxl.job.admin.core.model.XxlJobInfo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.schedule.entity.ScheduledJobInfo;
import com.xxl.job.schedule.model.TriggerConf;
import com.xxl.job.schedule.service.IScheduledJobInfoService;
import com.xxl.job.schedule.service.impl.SSEManager;
import com.xxl.job.schedule.service.impl.XxlJobAgencyService;
import com.zb.kl.common.APIResponse;
import com.zb.kl.common.ResponseCode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * XxlJob开发示例（Bean模式）
 *
 * 开发步骤：
 *      1、任务开发：在Spring Bean实例中，开发Job方法；
 *      2、注解配置：为Job方法添加注解 "@XxlJob(value="自定义jobhandler名称", init = "JobHandler初始化方法", destroy = "JobHandler销毁方法")"，注解value值对应的是调度中心新建任务的JobHandler属性的值。
 *      3、执行日志：需要通过 "XxlJobHelper.log" 打印执行日志；
 *      4、任务结果：默认任务结果为 "成功" 状态，不需要主动设置；如有诉求，比如设置任务结果为失败，可以通过 "XxlJobHelper.handleFail/handleSuccess" 自主设置任务结果；
 *
 * @author xuxueli 2019-12-11 21:52:51
 */
@Slf4j
@Component
public class AgentJob {

    @Resource
    private XxlJobAgencyService xxlJobAgencyService;
    @Resource
    private SSEManager sseManager;
    @Resource
    private IScheduledJobInfoService scheduledJobInfoService;

    private static Logger logger = LoggerFactory.getLogger(AgentJob.class);

    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");


    @XxlJob("agentJobHandler")
    public void agentJobHandler() throws Exception {
        XxlJobHelper.log("执行器 [agentJobHandler] 开始执行...");
        log.info("---------------执行器 [agentJobHandler] 开始执行...");
        log.info("-------------------------------------------------");
        String jobParam = XxlJobHelper.getJobParam();
        long jobId = XxlJobHelper.getJobId();
        System.out.println("~~~任务被执行~~~ " + dateFormat.format(new Date()));
        System.out.println("--- 执行器参数 --- ：" + jobParam);

        ScheduledJobInfo scheduledJobInfo = scheduledJobInfoService.getById(jobParam);
        if (scheduledJobInfo == null) {
            return;
        }

        TriggerConf triggerConf = scheduledJobInfo.getTriggerConf();
        if (triggerConf == null) {
            log.info("触发配置错误！");
            return;
        }
        String beginTime = triggerConf.getBeginTime();
        String endTime = triggerConf.getEndTime();
        if (StrUtil.isEmpty(beginTime) || StrUtil.isEmpty(endTime)) {
            log.info("触发配置时间错误！");
            String s = """
                    {
                        week: 'Sat',
                        time: '23:23:24'
                    }
                    """;
            return;
        }
        if (DateUtil.parse(beginTime).isAfter(new Date()) || DateUtil.parse(endTime).isBefore(new Date())) {
            log.info("不予执行，未达到执行期限！");
            return;
        }

        System.out.println("--- 执行大模型 --- ：" + scheduledJobInfo.getId());
        ThreadUtil.execute(() -> {
            APIResponse<Object> response = scheduledJobInfoService.executeTask(scheduledJobInfo.getId());
            System.out.println("--- 执行大模型完成 --- ：" + JSONObject.toJSONString(response));
        });

//        XxlJobInfo jobInfo = xxlJobAgencyService.loadById((int) jobId);
//        if (jobInfo != null) {
//            if (StrUtil.isNotEmpty(jobInfo.getAuthor())) {
//                SseEmitter emitter = sseManager.get(jobInfo.getAuthor());
//                if (emitter != null) {
//                    try {
//                        JSONObject mess = new JSONObject();
//                        mess.put("promt", scheduledJobInfo.getPromt());
//                        mess.put("agentName", scheduledJobInfo.getAgentName());
//                        mess.put("agentCode", scheduledJobInfo.getAgentCode());
//                        mess.put("time", dateFormat.format(new Date()));
//                        emitter.send(SseEmitter.event()
//                                .name("Message")
//                                .data(mess.toJSONString()));
//                    } catch (IOException e) {
//                        emitter.complete();
//                    }
//                }
//            }
//        }

//        ConcurrentHashMap<String, SseEmitter> emitters = SseController.emitters;
//        emitters.forEach((key,  emitter) -> {
//            try {
//                emitter.send(SseEmitter.event()
//                        .name("message")
//                        .data("自定义新消息: " + dateFormat.format(new Date())));
//            } catch (IOException e) {
//                emitter.complete();
//            }
//        });
        // default success
    }

    /**
     * 1、简单任务示例（Bean模式）
     */
//    @XxlJob("demoJobHandler")
//    public void demoJobHandler() throws Exception {
//        XxlJobHelper.log("XXL-JOB, Hello World.");
//
//        for (int i = 0; i < 5; i++) {
//            XxlJobHelper.log("beat at:" + i);
//            TimeUnit.SECONDS.sleep(2);
//        }
//        // default success
//    }
//
//
//    /**
//     * 2、分片广播任务
//     */
//    @XxlJob("shardingJobHandler")
//    public void shardingJobHandler() throws Exception {
//
//        // 分片参数
//        int shardIndex = XxlJobHelper.getShardIndex();
//        int shardTotal = XxlJobHelper.getShardTotal();
//
//        XxlJobHelper.log("分片参数：当前分片序号 = {}, 总分片数 = {}", shardIndex, shardTotal);
//
//        // 业务逻辑
//        for (int i = 0; i < shardTotal; i++) {
//            if (i == shardIndex) {
//                XxlJobHelper.log("第 {} 片, 命中分片开始处理", i);
//            } else {
//                XxlJobHelper.log("第 {} 片, 忽略", i);
//            }
//        }
//
//    }
//
//
//    /**
//     * 3、命令行任务
//     *
//     *  参数示例："ls -a" 或者 "pwd"
//     */
//    @XxlJob("commandJobHandler")
//    public void commandJobHandler() throws Exception {
//        String command = XxlJobHelper.getJobParam();
//        int exitValue = -1;
//
//        BufferedReader bufferedReader = null;
//        try {
//            // valid
//            if (command==null || command.trim().length()==0) {
//                XxlJobHelper.handleFail("command empty.");
//                return;
//            }
//
//            // command split
//            String[] commandArray = command.split(" ");
//
//            // command process
//            ProcessBuilder processBuilder = new ProcessBuilder();
//            processBuilder.command(commandArray);
//            processBuilder.redirectErrorStream(true);
//
//            Process process = processBuilder.start();
//            //Process process = Runtime.getRuntime().exec(command);
//
//            BufferedInputStream bufferedInputStream = new BufferedInputStream(process.getInputStream());
//            bufferedReader = new BufferedReader(new InputStreamReader(bufferedInputStream));
//
//            // command log
//            String line;
//            while ((line = bufferedReader.readLine()) != null) {
//                XxlJobHelper.log(line);
//            }
//
//            // command exit
//            process.waitFor();
//            exitValue = process.exitValue();
//        } catch (Exception e) {
//            XxlJobHelper.log(e);
//        } finally {
//            if (bufferedReader != null) {
//                bufferedReader.close();
//            }
//        }
//
//        if (exitValue == 0) {
//            // default success
//        } else {
//            XxlJobHelper.handleFail("command exit value("+exitValue+") is failed");
//        }
//
//    }
//
//
//    /**
//     * 4、跨平台Http任务
//     *
//     *  参数示例：
//     *  <pre>
//     *      {
//     *          "url": "http://www.baidu.com",
//     *          "method": "get",
//     *          "data": "hello world"
//     *      }
//     *  </pre>
//     */
//    @XxlJob("httpJobHandler")
//    public void httpJobHandler() throws Exception {
//
//        // param
//        String param = XxlJobHelper.getJobParam();
//        if (param==null || param.trim().length()==0) {
//            XxlJobHelper.log("param["+ param +"] invalid.");
//
//            XxlJobHelper.handleFail();
//            return;
//        }
//
//        // param parse
//        String url;
//        String method;
//        String data;
//        try {
//            Map<String, String> paramMap =GsonTool.fromJson(param, Map.class);
//            url = paramMap.get("url");
//            method = paramMap.get("method");
//            data = paramMap.get("data");
//        } catch (Exception e) {
//            XxlJobHelper.log(e);
//            XxlJobHelper.handleFail();
//            return;
//        }
//
//        // param valid
//        if (url==null || url.trim().length()==0) {
//            XxlJobHelper.log("url["+ url +"] invalid.");
//
//            XxlJobHelper.handleFail();
//            return;
//        }
//        if (method==null || !Arrays.asList("GET", "POST").contains(method.toUpperCase())) {
//            XxlJobHelper.log("method["+ method +"] invalid.");
//
//            XxlJobHelper.handleFail();
//            return;
//        }
//        method = method.toUpperCase();
//        boolean isPostMethod = method.equals("POST");
//
//        // request
//        HttpURLConnection connection = null;
//        BufferedReader bufferedReader = null;
//        try {
//            // connection
//            URL realUrl = new URL(url);
//            connection = (HttpURLConnection) realUrl.openConnection();
//
//            // connection setting
//            connection.setRequestMethod(method);
//            connection.setDoOutput(isPostMethod);
//            connection.setDoInput(true);
//            connection.setUseCaches(false);
//            connection.setReadTimeout(5 * 1000);
//            connection.setConnectTimeout(3 * 1000);
//            connection.setRequestProperty("connection", "Keep-Alive");
//            connection.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
//            connection.setRequestProperty("Accept-Charset", "application/json;charset=UTF-8");
//
//            // do connection
//            connection.connect();
//
//            // data
//            if (isPostMethod && data!=null && data.trim().length()>0) {
//                DataOutputStream dataOutputStream = new DataOutputStream(connection.getOutputStream());
//                dataOutputStream.write(data.getBytes("UTF-8"));
//                dataOutputStream.flush();
//                dataOutputStream.close();
//            }
//
//            // valid StatusCode
//            int statusCode = connection.getResponseCode();
//            if (statusCode != 200) {
//                throw new RuntimeException("Http Request StatusCode(" + statusCode + ") Invalid.");
//            }
//
//            // result
//            bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
//            StringBuilder result = new StringBuilder();
//            String line;
//            while ((line = bufferedReader.readLine()) != null) {
//                result.append(line);
//            }
//            String responseMsg = result.toString();
//
//            XxlJobHelper.log(responseMsg);
//
//            return;
//        } catch (Exception e) {
//            XxlJobHelper.log(e);
//
//            XxlJobHelper.handleFail();
//            return;
//        } finally {
//            try {
//                if (bufferedReader != null) {
//                    bufferedReader.close();
//                }
//                if (connection != null) {
//                    connection.disconnect();
//                }
//            } catch (Exception e2) {
//                XxlJobHelper.log(e2);
//            }
//        }
//
//    }
//
//    /**
//     * 5、生命周期任务示例：任务初始化与销毁时，支持自定义相关逻辑；
//     */
//    @XxlJob(value = "demoJobHandler2", init = "init", destroy = "destroy")
//    public void demoJobHandler2() throws Exception {
//        XxlJobHelper.log("XXL-JOB, Hello World.");
//    }
//    public void init(){
//        logger.info("init");
//    }
//    public void destroy(){
//        logger.info("destroy");
//    }


}
