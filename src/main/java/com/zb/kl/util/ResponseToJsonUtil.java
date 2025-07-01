package com.zb.kl.util;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.types.DataSet;

import java.util.HashMap;
import java.util.Map;

/**
 * @date 2024/7/9 15:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Deprecated
public class ResponseToJsonUtil {
    public static <T> Map<String, Object> toJSON(Response<T> response) {
        Map<String,Object> jsonObj = new HashMap<>();
        jsonObj.put("code", response.getCode());
        jsonObj.put("message", response.getMessage());
        T data = response.getData();
        if (null != response.getData()) {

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
