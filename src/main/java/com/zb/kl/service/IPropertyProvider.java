package com.zb.kl.service;


import com.zb.kl.kldtcommons.metadata.PropertyDefinition;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;

public interface IPropertyProvider {

    default IBasicType getPropertyValue(String propertyName) throws Exception {

        throw new UnsupportedOperationException();
    }

    default void setPropertyValue(String propertyName, IBasicType propertyValue) throws Exception {

        throw new UnsupportedOperationException();
    }

    default PropertyDefinition getFamilyPropertyDefinition(String propertyName) {

        throw new UnsupportedOperationException();
    }

    boolean hasProperty(String propertyName);

    default DataType getPropertyType(String propertyName) {

        throw new UnsupportedOperationException();
    }

    String getName();
}
