package com.zb.kl.common;

import com.github.pagehelper.PageInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Schema(title = "分页返回值", description = "分页返回值")
@Getter
@Setter
public class MyPage<T> {

    @Schema(description = "总纪录数")
    private Long total;

    @Schema(description = "每页多少条")
    private Integer pageSize;

    @Schema(description = "当前页")
    private Integer pageNum;

    @Schema(description = "总页数")
    private Integer pages;

    @Schema(description = "数据列表")
    private List<T> list;

    public MyPage(PageInfo pageInfo) {
        this.total = pageInfo.getTotal();
        this.pageSize = pageInfo.getPageSize();
        this.pageNum = pageInfo.getPageNum();
        this.pages = pageInfo.getPages();
        this.list = pageInfo.getList();
    }

    public static MyPage build(PageInfo pageInfo) {
        MyPage responsePage = new MyPage(pageInfo);
        return responsePage;
    }

}
