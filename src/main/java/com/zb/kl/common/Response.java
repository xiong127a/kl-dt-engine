package com.zb.kl.common;

import com.zb.kl.kldtmetadata.types.DataSet;
import lombok.Data;
import org.json.JSONObject;


@Data
public class Response<T> {
    public static final int COMMON_SUCCESS = 100000;
    public static final int COMMON_FAILED = 200500;

    private int code;

    private String message;

    private T data;

    public Response(int code, String message) {
        this(code, message, null);
    }

    public Response(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Response<T> success() {
        return success("请求成功！");
    }

    public static <T> Response<T> success(T data) {
        return success(COMMON_SUCCESS, "请求成功", data);
    }

    public static <T> Response<T> success(String message) {
        return success(COMMON_SUCCESS, message);
    }

    public static <T> Response<T> success(int code, String message) {
        return success(code, message, null);
    }

    public static <T> Response<T> success(String message, T data) {
        return success(COMMON_SUCCESS, message, data);
    }

    public static <T> Response<T> success(int code, String message, T data) {
        return new Response<>(code, message, data);
    }

    public static <T> Response<T> failure() {
        return failure("请求失败！");
    }

    public static <T> Response<T> failure(String message) {
        return failure(COMMON_FAILED, message);
    }

    public static <T> Response<T> failure(T data) {
        return failure(COMMON_FAILED, "请求失败！", data);
    }

    public static <T> Response<T> failure(int code, String message) {
        return failure(code, message, null);
    }

    public static <T> Response<T> failure(int code, String message, T data) {
        return new Response<>(code, message, data);
    }

    public JSONObject toJSON() {
        JSONObject jsonObj = new JSONObject();
        jsonObj.put("code", code);
        jsonObj.put("message", message);
        if (null != data) {

            if (data instanceof DataSet) {
                try {
                    jsonObj.put("data", ((DataSet) data).toJSON());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            } else {
                jsonObj.put("data", data);
            }

        }
        return jsonObj;
    }
}
