package com.zb.kl.busi.demo.Entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@ApiModel("示例demo的接口交互实体")
@Getter
@Setter
public class DemoVo  implements Serializable {

    private static final long serialVersionUID = -6515355025424622609L;

    @ApiModelProperty("id")
    private String id;


    @ApiModelProperty("名称")
    private String name;

}