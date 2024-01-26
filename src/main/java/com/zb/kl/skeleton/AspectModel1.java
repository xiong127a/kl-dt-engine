package com.zb.kl.skeleton;


import com.zb.kl.kldtcommons.metadata.annotations.KLAspectModel;
import com.zb.kl.kldtcommons.metadata.annotations.KLPropertyDefinition;
import com.zb.kl.kldtcommons.metadata.annotations.KLPropertyDefinitions;

@KLPropertyDefinitions(properties = {
        @KLPropertyDefinition(name = "strProp", description = "属性strProp", dataType = "STRING", extraInfos = {"propertyType:Constant", "isReadOnly:true", "isBuiltIn:true"}),
        @KLPropertyDefinition(name = "intProp", description = "属性intProp", dataType = "INT", extraInfos = {"propertyType:Constant", "isReadOnly:true", "isBuiltIn:true"})
})
@KLAspectModel(name = "AspectModel1")
public class AspectModel1 extends AspectModel {

}
