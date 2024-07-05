package com.zb.kl.handlers;

import java.util.HashMap;
import java.util.Map;

public class ServiceExecutionException extends RuntimeException {
    private final transient Map<String, Object> parameters = new HashMap<>();

    public ServiceExecutionException(String message, Throwable e) {
        super(message, e);
    }

    public ServiceExecutionException(Throwable e) {
        super(e);
    }

    public Object getParameter(String key) {
        return parameters.get(key);
    }

    public void setParameter(String key, Object data) {
        parameters.put(key, data);
    }
}
