package com.zb.kl.common;

import cn.hutool.json.JSONUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;


@ApiModel(value = "接口统一返回值", description = "接口统一返回值")
public class Response<T> {
    @ApiModelProperty(value = "返回值码0成功 1失败")
    private String code;

    private T data;

    @ApiModelProperty(value = "code非零时候失败提示消息")
    private String msg;

    public Response() {
    }

    public Response(String code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }


    public String toJsonString() {
        return JSONUtil.parse(this).toString();
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public static Response buildSuccess(Object data) {
        return new Response("0", "", data);
    }

    public static Response buildFalse(String msg) {
        return new Response("1", msg, "");
    }

    public static Response build(boolean flag, Object data) {
        String code = flag ? "0" : "1";
        String msg = flag ? "" : String.valueOf(data);
        Object obj = flag ? data : null;
        return new Response(code, msg, obj);
    }

    public static Response build(Object flag) {
        if (flag instanceof Boolean) {
            return (Boolean) flag ? build(true, "true") : build(false, "");
        }
        return flag == null ? build(false, "") : build(true, flag);
    }

    public static void main(String[] args) {
        Object term = null;
        System.out.println(String.valueOf(term));
    }
}
