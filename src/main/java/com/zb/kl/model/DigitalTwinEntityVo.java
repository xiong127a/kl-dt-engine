package com.zb.kl.model;

import lombok.Getter;
import lombok.Setter;

/**
 * @Author: wyt
 * @CreateTime: 2024-09-26  16:25
 * @Description: TODO
 */
@Getter
@Setter
public class DigitalTwinEntityVo extends TwinEntityVo{
    private String twinId;
    private String twinCode;
    private String twinName;
}
