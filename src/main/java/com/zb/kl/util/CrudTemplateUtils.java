package com.zb.kl.util;


import com.zb.util.generatorcrud.GenUtils;
import com.zb.util.generatorcrud.GeneratorBuilder;
import com.zb.util.generatorcrud.TemplateConfig;

public class CrudTemplateUtils {

    public static void main(String[] args){

        //构建配置属性
        GeneratorBuilder builder = GeneratorBuilder.builder()
                .driverName(TemplateConfig.DRIVERNAME)
                .url("jdbc:mysql://192.168.5.163:3306/kl_dt_scheduler?useUnicode=true&characterEncoding=UTF-8&useSSL=true&allowMultiQueries=true&&serverTimezone=GMT%2b8")
                .username("kunlun")
                .password("Jd2019")
                .author("qianyue")
//                .outPutPath(TemplateConfig.OUTPUTPATH)
                .outPutPath("D:\\sources2\\kl-dt-engine")
//                .classComment("自定义模型的事件订阅信息")
                .packages("com.xxl.job.schedule")
                .tablename("scheduled_job_info")
                .schema("kl_dt_engine")
                .build();

        //生成CRUD以及导入导出文件

        GenUtils genUtils=new GenUtils();
        genUtils.generatorCrud(builder);

    }
}
