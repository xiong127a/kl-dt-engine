package com.zb.kl.util;

import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.types.DataSet;
import org.json.JSONObject;

/**
 * @date 2024/7/9 15:07
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class ResponseToJsonUtil {
    public static <T> JSONObject toJSON(Response<T> response) {
        JSONObject jsonObj = new JSONObject();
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
