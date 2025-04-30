package com.zb.kl.common;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(title = "分页参数统一定义", description = "分页参数统一定义")
public class RequestPage<T> {

    @Schema(description = "每页多少条", example = "20")
    protected Integer pageSize = 20;

    @Schema(description = "当前页", example = "1")
    protected Integer pageNum = 1;

    @Schema(description = "查询参数")
    private T param;

    @Schema(description = "模糊查询")
    private String keyword = "";

    @Schema(description = "是否分页", example = "true")
    public Integer getPageSize() {
        if (this.pageSize == null) {
            this.pageSize = 20;
        }
        return this.pageSize;
    }

    public Integer getPageNum() {
        if (this.pageNum == null || this.pageNum < 1) {
            this.pageNum = 1;
        }
        return this.pageNum;
    }

    public void setKeyword(String keyword) {
        if (null == keyword || "".equals(keyword)) {
            this.keyword = null;
        } else {
            this.keyword = keyword;
        }
    }

    public Page<Object> startPage() {
        return PageHelper.startPage(this.getPageNum(), this.getPageSize());
    }

    public Page<Object> startPage(int pageNum, int pageSize) {
        return PageHelper.startPage(pageNum, pageSize);
    }
}
