package com.zb.kl.config;

import com.zb.kl.exception.CommonException;
import com.zb.kl.kldtcommons.utils.response.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @date 2024/1/25 18:10
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
@RestControllerAdvice
public class GlobalException {

    @ExceptionHandler(CommonException.class)
    public Response handleCommonException(Exception e) {
        log.error("Global exception [{}]", e.getMessage());

        return Response.failure(Response.COMMON_FAILED, e.getMessage());
    }
}
