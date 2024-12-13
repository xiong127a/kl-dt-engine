package com.zb.kl;


import com.zb.kl.kldtcommons.jdbckl.DataSourceConf;
import com.zb.kl.kldtcommons.jdbckl.JDBCBootstrap;
import com.zb.kl.kldtcommons.jdbckl.KLJdbc;
import com.zb.kl.kldtskeleton.eventrouting.EventRouter;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

import java.util.Map;

/**
 * @author lenovo
 */
@MapperScan(basePackages = {"com.zb.kl.mapper","com.zb.kl.kldtskeleton.mapper"})
@SpringBootApplication
@EnableSwagger2
@EnableScheduling
public class KlDtEngineApplication {

    public static void main(String[] args) throws Exception {
        SpringApplication.run(KlDtEngineApplication.class, args);

        EventRouter.getInstance().initialize();

        /*TODO：Need revmove when refactor*/
        ResourceManager.getInstance().initializeAllEntities();


//        DataSourceConf conf = new DataSourceConf();
//        conf.setUrl("jdbc:ignite:thin://192.168.6.104/BUILDER");
//        conf.setDriverClassName("org.apache.ignite.IgniteJdbcThinDriver");
//        conf.setLogSql(true);
//        JDBCBootstrap.start(conf);
//
//        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?";
//        Map<String, Object> map = KLJdbc.queryForMap(KLJdbc.currentUse(), sql, "BUILDER","DIGITAL_TWIN_ENTITY");
//        System.out.println(map);
//        System.out.println(map.get("COUNT(*)"));

//        executeAspectModel();

//        executeDigitalTwin();
        System.out.println("KlDtEngineApplication启动成功！");
    }



   /* private static void executeDigitalTwin() throws Exception {
        //构建孪生体document实例
        TwinningParser twinningParser = TwinningParser.getInstance();
        twinningParser.init();

        TwinningDefinition baseDocument = twinningParser.getCacheMap().get("DigitalTwin");
        TwinningDefinition document1 = twinningParser.getCacheMap().get("DigitalTwin1");
        TwinningDefinition document2 = TwinningDefinition.from(TwinningDefinition.text);

        TwinningDefinition modelTwin1 = document1.build(baseDocument);
        TwinningDefinition modelTwin2 = document2.build(modelTwin1);

        //获取孪生体管理器实例
        DigitalTwinManager digitalTwinManager = DigitalTwinManager.getInstance();

        //使用孪生体fromDocument构建孪生体实例，设置一般属性
        DigitalTwin digitalTwinInstance = digitalTwinManager.fromDocument(modelTwin2);

        //将孪生体实例放入manager中进行管理
        digitalTwinManager.createEntity(digitalTwinInstance);

        //处理孪生体属性，将属性构建一个对象（包含属性名称、属性定义、属性值），设置到孪生体实例属性处理集合
        digitalTwinManager.initializeEntity(digitalTwinInstance);

        //激活孪生体实例，将实例所包含方法构建一个对象（包括方法名称、方法定义、方法反射对象）
        digitalTwinManager.initializeDigitalTwin(digitalTwinInstance);

        //执行方法
//        DigitalTwin digitalTwin2 = digitalTwinManager.getEntity(modelTwin2.getCode());

        DigitalTwin digitalTwin2 = digitalTwinManager.getEntity(new DigitalTwin());

        String intProp1 = "intProp";
        KVCollection setParams = new KVCollection();
        setParams.setValue("aspectPropName", intProp1, DataType.STRING);
        setParams.setValue("propertyName", "aspect1", DataType.STRING);
        setParams.setValue("timestamp", System.currentTimeMillis(), DataType.LONG);
        setParams.setValue("value", "456", DataType.INT);

        digitalTwin2.executeService("SetPropertyValue", setParams);

        String doubleProp1 = "doubleProp";
        KVCollection setDoubleParams = new KVCollection();
        setDoubleParams.setValue("aspectPropName", doubleProp1, DataType.STRING);
        setDoubleParams.setValue("propertyName", "aspect2", DataType.STRING);
        setDoubleParams.setValue("timestamp", System.currentTimeMillis(), DataType.LONG);
        setDoubleParams.setValue("value", "0.111", DataType.DOUBLE);

        digitalTwin2.executeService("SetPropertyValue", setDoubleParams);

        KVCollection setDoubleParams2_2 = new KVCollection();
        setDoubleParams2_2.setValue("aspectPropName", doubleProp1, DataType.STRING);
        setDoubleParams2_2.setValue("propertyName", "aspect2_2", DataType.STRING);
        setDoubleParams2_2.setValue("timestamp", System.currentTimeMillis(), DataType.LONG);
        setDoubleParams2_2.setValue("value", "2.24", DataType.DOUBLE);

        digitalTwin2.executeService("SetPropertyValue", setDoubleParams2_2);


        String floatProp = "floatProp";
        KVCollection setFloatParams = new KVCollection();
        setFloatParams.setValue("aspectPropName", floatProp, DataType.STRING);
        setFloatParams.setValue("propertyName", "aspect2_3", DataType.STRING);
        setFloatParams.setValue("timestamp", System.currentTimeMillis(), DataType.LONG);
        setFloatParams.setValue("value", "2.27", DataType.FLOAT);

        digitalTwin2.executeService("SetPropertyValue", setFloatParams);

        KVCollection getParams = new KVCollection();
        DataSet result = digitalTwin2.executeService("sumAll", getParams);
        System.out.println(result.getRow(0).getValue("sumResult"));

//        KVCollection getParams = new KVCollection();
//        DataSet result = digitalTwin.executeService("sumAspectProp", getParams);
//        System.out.println(result.getRow(0).getValue("result"));

//        KVCollection getParams = new KVCollection();
//        getParams.setValue("aspect", "aspect1", DataType.STRING);
//        getParams.setValue("prop", propertyName, DataType.STRING);
//        DataSet result = digitalTwin.executeService("getIntPropertyValue", getParams);
//        System.out.println(result.getRow(0).getValue("result"));
    }

    private static void executeAspectModel() throws Exception {
        //1.初始化数字模型管理器
        AspectModelManager manager = AspectModelManager.getInstance();

        AspectParser aspectParser = AspectParser.getInstance();
        aspectParser.init();

        //2.初始化构建AspectDefinition
        AspectDefinition baseDocument = aspectParser.aspectModelCache.get("AspectModel");

        AspectDefinition document = aspectParser.aspectModelCache.get("AspectModel1");
        AspectDefinition document2 = AspectDefinition.from(AspectDefinition.aspectModel2);
        AspectDefinition document3 = AspectDefinition.from(AspectDefinition.aspectModel3);

        AspectDefinition model = document.build(baseDocument);
        AspectDefinition model2 = document2.build(baseDocument);
        AspectDefinition model3 = document3.build(baseDocument);

        //3.初始化数字模型对象
        AspectModel aspect = manager.fromDocument(model);
        manager.createEntity(aspect);
        manager.initializeEntity(aspect);
        manager.initializeDigitalTwin(aspect);

        AspectModel aspect2 = manager.fromDocument(model2);
        manager.createEntity(aspect2);
        manager.initializeEntity(aspect2);
        manager.initializeDigitalTwin(aspect2);

        AspectModel aspect3 = manager.fromDocument(model3);
        manager.createEntity(aspect3);
        manager.initializeEntity(aspect3);
        manager.initializeDigitalTwin(aspect3);

        //4.执行测试用例
//        AspectModel aspectRun = manager.getEntity(model.getCode());
        AspectModel aspectRun = manager.getEntity(new AspectModel());

        String propertyName = "strProp";
        KVCollection setParams = new KVCollection();
        setParams.setValue("propertyName", propertyName, DataType.STRING);
        setParams.setValue("value", "xxxxx", DataType.STRING);

        aspectRun.executeService("SetPropertyValue", setParams);

        KVCollection getParams = new KVCollection();
        getParams.setValue("propertyName", propertyName, DataType.STRING);
        DataSet result = aspectRun.executeService("GetStringPropertyValue", getParams);
        System.out.println(result.getRow(0).getValue("result"));
    }*/

}
