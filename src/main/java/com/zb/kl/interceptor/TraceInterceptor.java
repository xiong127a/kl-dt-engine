package com.zb.kl.interceptor;

import com.zb.kl.kldtcommons.utils.NetUtil;
import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.slf4j.MDC;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;

/**
 * @date 2025/3/4 14:53
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@Slf4j
public class TraceInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 优先从请求头获取traceId（用于跨服务传递）
        String traceId = request.getHeader(HttpUtilities.TRACE_ID);
        if (StringUtils.isBlank(traceId)) {
            traceId = UUID.randomUUID().toString();  // 生成唯一ID
        }
        MDC.put("traceId", traceId); // 存入MDC
        MDC.put("ip", NetUtil.getFirstNonLoopbackAddress(true, false));
        if (null != request.getHeader(HttpUtilities.ABILITY_CODE)) {
            MDC.put("abilityCode", request.getHeader(HttpUtilities.ABILITY_CODE));
        }
        if (null != request.getHeader(HttpUtilities.TWIN_CODE)) {
            MDC.put("twinCode", request.getHeader(HttpUtilities.TWIN_CODE));
        }
        if (null != request.getHeader(HttpUtilities.ENTITY_CODE)) {
            MDC.put("entityCode", request.getHeader(HttpUtilities.ENTITY_CODE));
        }
        if (null != request.getHeader(HttpUtilities.SERVICE_CODE)) {
            MDC.put("serviceCode", request.getHeader(HttpUtilities.SERVICE_CODE));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        MDC.clear(); // 请求完成后清理
    }

}