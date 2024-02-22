//package com.zb.kl.parser;
//
//import com.alibaba.fastjson.JSONObject;
//import com.zb.kl.kldtcommons.metadata.PropertyBindingDefinition;
//import com.zb.kl.kldtcommons.metadata.TwinningDefinition;
//import com.zb.kl.kldtcommons.metadata.annotations.KLDigitalTwin;
//import com.zb.kl.kldtcommons.metadata.annotations.KLPropertyBinding;
//import com.zb.kl.kldtcommons.metadata.annotations.KLPropertyBindings;
//import com.zb.kl.skeleton.DigitalTwin;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Component;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Objects;
//
//@Slf4j
//@Component
//public class TwinningParser extends AnnotationParser<DigitalTwin, TwinningDefinition> {
//    public Map<String, TwinningDefinition> twinningCache = new HashMap<>();
//
//    private static TwinningParser singleton;
//
//    public static void main(String[] args) {
//        TwinningParser twinningParser = new TwinningParser();
//        twinningParser.init();
//        System.out.println(JSONObject.toJSONString(twinningParser.twinningCache));
//
//    }
//
//    public static TwinningParser getInstance() {
//        if (singleton == null) {
//            synchronized (TwinningParser.class) {
//                if (singleton == null) {
//                    singleton = new TwinningParser();
//                }
//            }
//        }
//        return singleton;
//    }
//
//    public void init() {
//        Class<DigitalTwin> aspectModel = (Class<DigitalTwin>) forClazz("com.zb.kl.skeleton.DigitalTwin");
//        createInternalShape(aspectModel);
//        Class<DigitalTwin> aspectModel1 = (Class<DigitalTwin>) forClazz("com.zb.kl.skeleton.DigitalTwin1");
//        createInternalShape(aspectModel1);
//    }
//
//    @Override
//    public Map<String, TwinningDefinition> getCacheMap() {
//        return twinningCache;
//    }
//
//
//    @Override
//    public void fillParentId(TwinningDefinition document, Class<? extends DigitalTwin> clazz) {
//        Class<?> superclass = clazz.getSuperclass();
//
//        KLDigitalTwin annotation = superclass.getAnnotation(KLDigitalTwin.class);
//        if (null != annotation) {
//
//            document.setParentId(annotation.name());
//        }
//
//    }
//
//    @Override
//    public TwinningDefinition getDocument() {
//        return new TwinningDefinition();
//    }
//
//    /**
//     * 填充属性绑定信息
//     * @param TwinningDefinition document
//     * @param clazz 类class
//     */
//    @Override
//    public void fillPropertyBinding(TwinningDefinition TwinningDefinition, Class<? extends DigitalTwin> clazz) {
//
//        KLPropertyBindings bindingDefinitions = clazz.getAnnotation(KLPropertyBindings.class);
//        if (Objects.isNull(bindingDefinitions)) {
//            return;
//        }
//        for (KLPropertyBinding binding : bindingDefinitions.properties()) {
//
//            PropertyBindingDefinition bindingDocument = new PropertyBindingDefinition();
//            bindingDocument.setName(binding.name());
//            bindingDocument.setDescription(binding.description());
//            bindingDocument.setAspectId(binding.aspectID());
//            TwinningDefinition.getPropertyBindings().add(bindingDocument);
//        }
//
//    }
//
//    @Override
//    public String getName(Class<? extends DigitalTwin> clazz) {
//        KLDigitalTwin klAspectModel = clazz.getAnnotation(KLDigitalTwin.class);
//        if (Objects.isNull(klAspectModel)) {
//            return null;
//        }
//        return klAspectModel.name();
//    }
//
//}
