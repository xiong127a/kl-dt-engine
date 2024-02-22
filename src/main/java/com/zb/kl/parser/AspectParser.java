//package com.zb.kl.parser;
//
//import com.alibaba.fastjson.JSONObject;
//import com.zb.kl.kldtcommons.metadata.AspectDefinition;
//import com.zb.kl.kldtcommons.metadata.annotations.KLAspectModel;
//import com.zb.kl.kldtcommons.skeleton.AspectModel;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Component;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Objects;
//
//@Slf4j
//@Component
//public class AspectParser extends AnnotationParser<AspectModel, AspectDefinition> {
//    public Map<String, AspectDefinition> aspectModelCache = new HashMap<>();
//
//
//    private static AspectParser singleton;
//
//
//    public static void main(String[] args) {
//        AspectParser aspectParser = new AspectParser();
//        aspectParser.init();
//        System.out.println(JSONObject.toJSONString(aspectParser.aspectModelCache));
//
//    }
//
//
//    public static AspectParser getInstance() {
//        if (singleton == null) {
//            synchronized (AspectParser.class) {
//                if (singleton == null) {
//                    singleton = new AspectParser();
//                }
//            }
//        }
//        return singleton;
//    }
//
//    public void init() {
//        Class<AspectModel> aspectModel = (Class<AspectModel>) forClazz("com.zb.kl.skeleton.AspectModel");
//        createInternalShape(aspectModel);
//        Class<AspectModel> aspectModel1 = (Class<AspectModel>) forClazz("com.zb.kl.skeleton.AspectModel1");
//        createInternalShape(aspectModel1);
//    }
//
//    @Override
//    public Map<String, AspectDefinition> getCacheMap() {
//        return aspectModelCache;
//    }
//
//    @Override
//    public AspectDefinition getDocument() {
//        return new AspectDefinition();
//    }
//
//    @Override
//    public String getName(Class<? extends AspectModel> clazz) {
//        KLAspectModel klAspectModel = clazz.getAnnotation(KLAspectModel.class);
//        if (Objects.isNull(klAspectModel)) {
//            return null;
//        }
//        return klAspectModel.name();
//    }
//
//
//}
