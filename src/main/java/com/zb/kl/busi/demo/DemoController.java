package com.zb.kl.busi.demo;

import com.zb.kl.busi.demo.Entity.DemoVo;
import com.zb.kl.busi.demo.service.impl.DemoServiceImpl;
import com.zb.kl.common.RequestPage;
import com.zb.kl.common.Response;
import com.zb.kl.common.MyPage;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Api(value = "示例", tags = "示例")
@RestController
@RequestMapping(value = "/demo")
public class DemoController {

    @Autowired
    private DemoServiceImpl demoServiceImpl;

    @ApiOperation(value = "根据id查询")
    @GetMapping (value = "/find")
    public Response<DemoVo> find(@ApiParam(name = "id", value = "根据id加载详情", required = true)@RequestParam String  id) {
        DemoVo vo  = new DemoVo();
        vo.setId(id);
        return Response.build(demoServiceImpl.find(vo));
    }


    @ApiOperation(value = "新增")
    @PostMapping(value = "/add")
    public Response add(@RequestBody DemoVo demoVo) {
        return Response.build(demoServiceImpl.add(demoVo));
    }
    @ApiOperation(value = "分页查询")
    @PostMapping(value = "/selectPageList")
    public Response<MyPage<DemoVo>> selectPageList(@RequestBody RequestPage<DemoVo> param) {
        return Response.build(MyPage.build(demoServiceImpl.pageList(param)));
    }

}
