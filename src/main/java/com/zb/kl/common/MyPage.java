package com.zb.kl.common;

import com.github.pagehelper.PageInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;


@ApiModel(value = "分页返回值",description = "分页返回值")
@Getter
@Setter
public class MyPage<T> {


    @ApiModelProperty(  value = "总纪录数"  )
    private Long total ;

    @ApiModelProperty( value = "每页多少条" )
    private Integer pageSize ;

    @ApiModelProperty( value = "当前页")
    private Integer pageNum ;

    @ApiModelProperty( value = "总页数"  )
    private Integer pages ;


    @ApiModelProperty(value = "数据列表"    )
    private List<T> list ;

    public MyPage( PageInfo pageInfo) {
        this.total = pageInfo.getTotal();
        this.pageSize = pageInfo.getPageSize();
        this.pageNum = pageInfo.getPageNum();
        this.pages = pageInfo.getPages();
        this.list = pageInfo.getList();
    }




    public static MyPage build(PageInfo pageInfo) {
        MyPage responsePage = new MyPage( pageInfo);
        return responsePage;
    }

}
