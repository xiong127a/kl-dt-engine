package com.zb.kl.rag;

import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.junit.Test;

@Slf4j
public class MagicAgentTest {

    @Test
    public void executePlanTest(){
        String request = "[\n" +
                "\t{\n" +
                "\t\t\"menuOrParam\": {\n" +
                "\t\t\t\"软件名称\": \"中兵数科邮箱\"\n" +
                "\t\t}\n" +
                "\t},\n" +
                "\t{\n" +
                "\t   \"functionPath\": \"写邮件\\\\收件人\\\\抄送\\\\主题\\\\发送\",\n" +
                "\t   \"functionParam\": \"\\\\收件人\\\\抄送\\\\主题\\\\\",\n" +
                "\t   \"menuOrParam\": {\n" +
                "\t\t\t\"抄送\": \"test@222.com\",\n" +
                "\t\t\t\"收件人\": \"bbb@222.com\",\n" +
                "\t\t\t\"主题\": \"测试主题\"\n" +
                "\t\t}\n" +
                "\t}\n" +
                "]";
        this.executePlan(request);
    }

    public APIResponse<JSONObject> executePlan(String request) {
        try {
            String url = "http://localhost:5000/soft/main";
            log.info("executePlan url={}, jsonParam={}", url, request);
            HttpResponse response = HttpUtil.createPost(url).body(request, "text/plain").execute();

            log.info("executePlan url={}, request={}, response={}", url, request, response);

            if (response.isOk()) {
                String body = response.body();
                return APIResponse.success(new JSONObject(body));
            } else {
                String errorMessage = response.body();
                log.error("调用MagicAgent服务失败, errorMessage={}", errorMessage);
                return APIResponse.failure(-1, "调用MagicAgent服务失败:" + errorMessage);
            }
        } catch (Exception e) {
            log.error("调用MagicAgent服务异常, e={}", e);
            return APIResponse.failure(-1, "调用MagicAgent服务异常:" + e);
        }
    }

}
