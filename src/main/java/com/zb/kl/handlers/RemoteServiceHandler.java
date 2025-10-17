package com.zb.kl.handlers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.APIResponse;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 *  孪生体在其他节点上时，构建RemoteDigitalTwin对象，调用RemoteServiceHandler的internalProcessService方法执行服务
 *
 * @author demo2
 * @since 2019-08-17
 */
@NoArgsConstructor
@Slf4j
public class RemoteServiceHandler extends AbstractServiceHandler {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private String serviceCode;

    @Override
    protected void initializeHandler() {
        //need implement

        throw new UnsupportedOperationException();
    }

    @Override
    public void setServiceName(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    @Override
    protected Object internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        RemoteDigitalTwin remoteDigitalTwin = (RemoteDigitalTwin) serviceProvider;

        JSONObject requestParams = new JSONObject();

        for (Map.Entry<String, IBasicType> entry : params.entrySet()) {
            requestParams.put(entry.getKey(), entry.getValue() != null ? entry.getValue().getValue() : null);
        }

        requestParams.put("entityCode", ThreadLocalUtil.getEntityCode());
        requestParams.put("abilityCode", ThreadLocalUtil.getAbilityCode());

        String localHostAddress = NetUtil.getFirstNonLoopbackAddress(true, false);
        String hostAddress = remoteDigitalTwin.getHostAddress();
        if (hostAddress.equals(localHostAddress)) {
            log.error("Remote digital twin host address [{}] equal to local host address [{}]. Please check process.", hostAddress, localHostAddress);

            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                    String.format("Remote digital twin host address [%s] equal to local host address [%s]. Please check process.", hostAddress, localHostAddress));
        }

        String url = String.format("http://%s:7667/kunlun/dt/api/entity/%s/Services/%s", hostAddress, remoteDigitalTwin.getCode(), serviceCode);

        log.info("Prepared remote invoke service, data url [{}] content [{}]", url, requestParams);

        // 流式数据返回
        if ("executeTask".equals(serviceCode)) {
            return getFlux(requestParams.toMap(), url);
        }

        String content = requestParams.toString();
        /*2. execute service*/
        String responseStr = HttpUtilities.postWithTrace(url, content);

        log.info("Remote invoke completed ! response [{}]", responseStr);

        APIResponse<?> response = objectMapper.readValue(responseStr, new TypeReference<>() {
        });

        if (response == null) {
            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                    "Remote invoke error!!!   response [" + responseStr + "]");
        }
        if (StatusCode.SUCCESS.getCode() != response.getCode()) {
            throw StatusCodeException.error(StatusCode.E_INTERNAL_ERROR,
                    response.getMessage());
        }

        if (null == response.getData()) {
            return new DataSet();
        }

        return DataSet.fromJSON(new JSONObject(objectMapper.writeValueAsString(response.getData())));
    }

    @NotNull
    private static Flux<String> getFlux(Map<String, Object> params, String url) {
        return WebClient.create()
                .post()
                .uri(url)
                .header("X-Trace-Id", MDC.get("traceId") == null ? "" : MDC.get("traceId"))
                .header(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE)
                .bodyValue(params)
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError, r -> r.bodyToMono(String.class).map(body -> new RuntimeException("Client error: " + body)))
                .bodyToFlux(String.class);
    }
}
