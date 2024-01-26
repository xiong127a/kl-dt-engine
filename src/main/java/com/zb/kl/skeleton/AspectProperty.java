package com.zb.kl.skeleton;


import com.zb.kl.kldtcommons.metadata.PropertyDefinition;
import com.zb.kl.kldtcommons.types.TimeValue;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;


/**
 * 数字模型属性
 *
 * @author lenovo
 */
public class AspectProperty {
    private String thingName;

    private PropertyDefinition definition;

    private TimeValue localTimeValue = null;

    public AspectProperty(String thingName, PropertyDefinition definition) {
        this.thingName = thingName;
        this.definition = definition;
    }

    public PropertyDefinition getPropertyDefinition() {
        return this.definition;
    }

    public TimeValue getTimeValue() {
        if (this.localTimeValue != null) {
            return this.localTimeValue;
        }

        TimeValue tmpTimeValue;
        IBasicType defaultValue = definition.getDefaultValue();

        if (defaultValue != null) {
            tmpTimeValue = new TimeValue(System.currentTimeMillis(), defaultValue);
            setTimeValue(tmpTimeValue);

            return tmpTimeValue;
        }

        tmpTimeValue = new TimeValue(null, null);
        setTimeValue(tmpTimeValue);

        return tmpTimeValue;
    }

    public void setTimeValue(TimeValue newTimeValue) {
        this.localTimeValue = newTimeValue.clone();
    }

}
