package com.zb.kl.skeleton;

import com.zb.kl.kldtcommons.metadata.annotations.*;
import com.zb.kl.kldtcommons.types.basictypes.BasicDouble;
import com.zb.kl.kldtcommons.types.basictypes.BasicInteger;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;

@KLPropertyDefinitions(properties = {
        @KLPropertyDefinition(name = "aspect1", description = "属性1", dataType = "ASPECT"),
        @KLPropertyDefinition(name = "aspect2", description = "属性2", dataType = "ASPECT")
})
@KLPropertyBindings(properties = {
        @KLPropertyBinding(name = "aspect1", aspectID = "AspectModel1", description = "数字模型1"),
        @KLPropertyBinding(name = "aspect2", aspectID = "Aspect-2", description = "数字模型2")
})
@KLDigitalTwin(name = "DigitalTwin1")
public class DigitalTwin1 extends DigitalTwin {


    @KLServiceDefinition(name = "parentService", description = "获取父节点的所有服务")
    public void parentService() throws Exception {
        System.out.println("服务调用成功");
    }

    @KLServiceDefinition(name = "setAspectProp", description = "设置数字模型参数")
    public void setAspectProp(@KLServiceParameter(name = "aspect", description = "属性名称", dataType = "STRING", extraInfos = {"isRequired:true"}) String aspect,
                              @KLServiceParameter(name = "prop", description = "Property name", dataType = "STRING", extraInfos = {"isRequired:true"}) String prop,
                              @KLServiceParameter(name = "value", description = "Property name", dataType = "STRING", extraInfos = {"isRequired:true"}) IBasicType value) throws Exception {
        setPropertyValue(aspect, prop, value);
    }

    @KLServiceDefinition(name = "sumAspectProp", description = "求和")
    @KLServiceResult(name = "result", description = "template", dataType = "DOUBLE")
    public Double sumAspectProp() throws Exception {
        IBasicType intProp = getPropertyValue("aspect1", "intProp");
        IBasicType doubleProp = getPropertyValue("aspect2", "doubleProp");
        return ((BasicInteger) intProp).getValue() + ((BasicDouble) doubleProp).getValue();
    }

}
