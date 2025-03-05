package com.zb.kl.interceptor;

import com.zb.kl.kldtskeleton.resource.utils.HttpUtilities;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.slf4j.MDC;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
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
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 优先从请求头获取traceId（用于跨服务传递）
        String traceId = request.getHeader(HttpUtilities.TRACE_ID);
        if (StringUtils.isBlank(traceId))  {
            traceId = UUID.randomUUID().toString();  // 生成唯一ID
        }
        MDC.put("traceId",  traceId); // 存入MDC
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        MDC.remove("traceId");  // 请求完成后清理
    }
}