package com.zb.kl.skeleton;

import java.util.*;
import java.util.stream.Collectors;

import com.zb.kl.handlers.IServiceHandler;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtcommons.common.utils.EntityUtilities;
import com.zb.kl.kldtcommons.metadata.*;
import com.zb.kl.kldtcommons.metadata.annotations.*;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.ModelType;
import com.zb.kl.kldtcommons.types.TimeValue;
import com.zb.kl.kldtcommons.types.basictypes.BasicString;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.service.IPropertyProvider;
import com.zb.kl.service.IServiceProvider;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@KLPropertyDefinitions(properties = {
        @KLPropertyDefinition(name = "name", description = "AspectModel name", dataType = "STRING", extraInfos = {"propertyType:Constant", "isReadOnly:true", "isBuiltIn:true"}),
        @KLPropertyDefinition(name = "displayName", description = "AspectModel display name", dataType = "STRING", extraInfos = {"propertyType:Constant", "isReadOnly:true", "isBuiltIn:true"}),
        @KLPropertyDefinition(name = "description", description = "AspectModel description", dataType = "STRING", extraInfos = {"propertyType:Constant", "isReadOnly:true", "isBuiltIn:true"})
})
@KLAspectModel(name = "AspectModel")
public class AspectModel extends BaseSkeleton implements IServiceProvider, IPropertyProvider {
    private static final Logger LOG = LoggerFactory.getLogger(AspectModel.class);

    private static final Set<String> INNER_PROPERTIES;

    private AspectDefinition aspectDefinition;

    private Map<String, PropertyDefinition> propertyDefinitionMap;

    private Map<String, ServiceDefinition> serviceDefinitionsMap;

    private Map<String, ServiceImplementationDefinition> serviceImplementationDefinitionMap;

    /*AspectModel properties*/
    private LinkedHashMap<String, AspectProperty> propertyCollection;

    /*Handler collection*/
    private Map<String, IServiceHandler> serviceHandlerCollection;

    static {
        INNER_PROPERTIES = new HashSet<>(3);
        INNER_PROPERTIES.add("name");
        INNER_PROPERTIES.add("displayName");
        INNER_PROPERTIES.add("description");
    }

    public AspectModel() {
    }

    @Override
    public final ModelType getModelType() {
        return ModelType.AspectModel;
    }

    /**
     * API for lifecycle
     */
    @Override
    public final void initializeEntity() {
        initializeProperties();
    }

    @Override
    public final void initializeDigitalTwin() {
        initializeHandlers();
    }

    @Override
    public void stopDigitalTwin() {

    }

    @Override
    public void cleanupDigitalTwin() {
        this.aspectDefinition = null;
        this.propertyDefinitionMap = null;
        this.serviceDefinitionsMap = null;
        this.serviceImplementationDefinitionMap = null;
        this.propertyCollection = null;
        this.serviceHandlerCollection = null;
    }

    public final void initializeHandlers() {
        try {
            Class<? extends AspectModel> clazz = getSkeletonClass(aspectDefinition);

            /* 1.initialize service handler*/
            if (null != serviceHandlerCollection) {
                LOG.warn("AspectModel [{}] [{}] service handler already initialized.", getName(), serviceHandlerCollection.size());
            } else {
                serviceHandlerCollection = initializeHandlers(this, clazz, serviceImplementationDefinitionMap);
            }

        } catch (Exception ex) {
            LOG.error("AspectModel [{}] initialize failed.", getName());

            throw new RuntimeException(ex);
        }
    }

    private void initializeProperties() {
        Map<String, PropertyDefinition> propertyDefinitions = getPropertyDefinitionMap();

        if (null == propertyDefinitions || propertyDefinitions.isEmpty()) {
            return;
        }

        propertyCollection = new LinkedHashMap<>(propertyDefinitions.size());

        for (PropertyDefinition propertyDefinition : propertyDefinitions.values()) {
            String propName = propertyDefinition.getName();

            AspectProperty prop = new AspectProperty(getName(), propertyDefinition);
            // get the binding information for property
            if (isInnerProperty(propName)) {
                TimeValue tv;
                switch (propName) {
                    case "name":
                        tv = new TimeValue(null, new BasicString(getName()));
                        break;
                    case "displayName":
                        tv = new TimeValue(null, new BasicString(getDisplayName()));
                        break;
                    case "description":
                        tv = new TimeValue(null, new BasicString(getDescription()));
                        break;
                    default:
                        continue;
                }

                // inner property's value only saved in memory, and will save to RDB in batch for performance
                prop.setTimeValue(tv);
            }

            propertyCollection.put(propertyDefinition.getName(), prop);
        }
    }

    /**
     * Get the property value by property name.
     *
     * @param propertyName property name
     * @return The value of the property
     * @throws Exception when the given propertyName is not exists
     */
    @Override
    public IBasicType getPropertyValue(String propertyName) throws Exception {
        return getPropertyTimeValue(propertyName).getValue();
    }

    public TimeValue getPropertyTimeValue(String propertyName) throws Exception {
        AspectProperty prop = internalGetProperty(propertyName);

        if (null == prop) {
            throw new StatusCodeException(StatusCode.E_NOT_FOUND, "Property [" + propertyName + "] not found in [" + getName() + "]");
        }

        return prop.getTimeValue();
    }

    /**
     * Set the property value to a property
     * Attention: the setting will be ignored if the thing is not in the running status
     *
     * @param propertyName  property name to be set
     * @param propertyValue property value to be set
     * @throws Exception when the give propertyName is not exists or propertyValue is invalid
     *                   or it is  a readonly property.
     */
    @Override
    public void setPropertyValue(String propertyName, IBasicType propertyValue) throws Exception {
        setPropertyValue(propertyName, propertyValue, System.currentTimeMillis());
    }

    /**
     * Set the property value to a property
     * Attention: the setting will be ignored if the thing is not in the running status
     *
     * @param propertyName  property name to be set
     * @param propertyValue property value to be set
     * @param utcMillis timestamp of property value
     * @throws Exception when the give propertyName is not exists or propertyValue is invalid
     *                   or it is  a readonly property.
     */
    public void setPropertyValue(String propertyName, IBasicType propertyValue, long utcMillis) throws Exception {
        AspectProperty property = getProperties().get(propertyName);

        if (property == null) {
            throw new StatusCodeException(StatusCode.E_NOT_FOUND, "Property [" + propertyName + "] not found in [" + getName() + "]");
        }

        if (propertyValue == null || propertyValue.getValue() == null) {
            throw new StatusCodeException(StatusCode.E_BAD_REQUEST, "Property [" + propertyName + "] in [" + getName() + "] can not set to null");
        }

        internalSetProperty(property, propertyValue, utcMillis);
    }

    public Map<String, AspectProperty> getProperties() {
        if (null == propertyCollection) {
            return null;
        }

        return propertyCollection;
    }

    public AspectProperty internalGetProperty(String propertyName) {
        if (null == propertyCollection) {
            return null;
        }

        return propertyCollection.get(propertyName);
    }

    private AspectProperty getProperty(String propertyName) {
        return internalGetProperty(propertyName);
    }

    private Object getPropertyValue(String propertyName, DataType type) throws Exception {
        IBasicType<?, ?> stringPrimitive = getPropertyValue(propertyName);
        if (stringPrimitive == null) {
            return null;
        }

        try {
            IBasicType<?, ?> basicValue = DataType.convertToPrimitive(stringPrimitive, type);
            return basicValue == null ? null : basicValue.getValue();
        } catch (Exception ex) {
            throw new StatusCodeException(StatusCode.E_DATA_CONVERT, StatusCode.E_DATA_CONVERT.getMessage()
                    + ": Get property [" + getName() + "#" + propertyName + "] error.", ex);
        }
    }

    /**
     * Get the property definition list, include those defined in parent template.
     *
     * @return The collection of the property definitions
     */
    public Map<String, PropertyDefinition> getPropertyDefinitions() {
        return propertyDefinitionMap;
    }


    /**
     * Get the property's definition by property name, include the one defined in parent template.
     *
     * @param propertyName The property name
     * @return Definition of the property
     */

    public PropertyDefinition getPropertyDefinition(String propertyName) {
        return propertyDefinitionMap.get(propertyName);
    }

    /**
     * Whether the property name is exists, include the existence in parent template.
     *
     * @param propertyName The property name
     * @return true: exists; false: not exists
     */
    @Override
    public boolean hasProperty(String propertyName) {
        if (null == propertyCollection) {
            return false;
        }

        return propertyCollection.containsKey(propertyName);
    }

    /**
     * Get the property type of a property, and include the one in parent template.
     *
     * @param propertyName The property name
     * @return The type of the property.
     */
    @Override
    public DataType getPropertyType(String propertyName) {
        if (null == propertyCollection) {
            return DataType.NOTHING;
        }

        AspectProperty prop = propertyCollection.get(propertyName);

        if (null != prop) {
            return DataType.valueOf(prop.getPropertyDefinition().getDataType());
        }

        return DataType.NOTHING;
    }

    /**
     * Get STRING value for the specified property
     * @param propertyName property name
     * @return the value
     * @throws Exception the give property is not exist or internal error
     */
    @KLServiceDefinition(name = "GetStringPropertyValue", description = "Get STRING value for the specified property")
    @KLServiceResult(name = "result", description = "Property value", dataType = "STRING")
    public String GetStringPropertyValue(@KLServiceParameter(name = "propertyName", description = "Property name", dataType = "STRING", extraInfos = {"isRequired:true"}) String propertyName) throws Exception {
        return (String) getPropertyValue(propertyName, DataType.STRING);
    }

    /**
     * Set value and timestamp for a property. The value of any data type can be set through string value.
     * @param value property value's in <code>DataSet</code> format
     * @throws Exception the give property is not exist or internal error
     */
    @KLServiceDefinition(name = "SetPropertyValue", description = "Set current property value and timestamp for a property")
    public void setPropertyValue(
            @KLServiceParameter(name = "propertyName", description = "Property name", dataType = "STRING", extraInfos = {"isRequired:true"}) String propertyName,
            @KLServiceParameter(name = "timestamp", description = "Timestamp in milliseconds that defaults to the current time of the server", dataType = "LONG") Long timestamp,
            @KLServiceParameter(name = "value", description = "Property value", dataType = "STRING", extraInfos = {"isRequired:true"}) String value
    ) throws Exception {
        if (StringUtils.isBlank(propertyName)) {
            throw new StatusCodeException(StatusCode.E_BAD_REQUEST, "Parameter \"propertyName\" + must be set.");
        }

        PropertyDefinition definition = getPropertyDefinition(propertyName);

        if (definition == null) {
            throw new StatusCodeException(StatusCode.E_NOT_FOUND, "Property [" + propertyName + "] not found in [" + getName() + "]");
        }

        long currentTime;

        if (timestamp == null) {
            currentTime = System.currentTimeMillis();
        } else {
            currentTime = timestamp;
        }

        IBasicType defValue = null;

        if (null != value) {
            defValue = DataType.convertToPrimitive(value, DataType.valueOf(definition.getDataType()));
        }

        setPropertyValue(propertyName, defValue, currentTime);
    }

    /**
     * Get the value of multiple specified properties
     * @param propertyNames Comma-separated property names, and blank for all properties. For example : prop1,prop2
     * @return the value
     * @throws Exception the give property is not exist or internal error
     */
    @KLServiceDefinition(name = "GetMultiPropertyValue", description = "Get the value of multiple specified properties")
    @KLServiceResult(name = "result", description = "Property values", dataType = "DATASET")
    public DataSet getMultiPropertyValue(@KLServiceParameter(name = "propertyNames", description = "Comma-separated property names, and blank for all properties", dataType = "STRING") String propertyNames) throws Exception {
        //Set<String> names = AspectModelUtils.getPropertyNamesFromCSVWithDefault(this, propertyNames);
        //return getPropertyValues(names);
        return null;
    }

    private DataSet getPropertyValues(Set<String> propertyNames) throws Exception {
        DataSet it = new DataSet();
        KVCollection values = new KVCollection();

        for (String propertyName : propertyNames) {
            AspectProperty prop = getProperty(propertyName);

            if (prop == null) {
                throw new StatusCodeException(StatusCode.E_NOT_FOUND, "Property [" + propertyName + "] not found in [" + getName() + "]");
            }

            it.addField(prop.getPropertyDefinition());

            IBasicType value = prop.getTimeValue().getValue();
            values.put(propertyName, value == null ? null : value.clone());
        }

        it.addRow(values);

        return it;
    }

    protected void internalSetProperty(AspectProperty property, IBasicType value, long utcMillis) throws Exception {
        PropertyDefinition definition = property.getPropertyDefinition();
        String propertyName = definition.getName();
        DataType defDataType = DataType.valueOf(definition.getDataType());

        if (LOG.isDebugEnabled()) {
            LOG.debug("Set property. {}#{} = {}", getName(), propertyName,
                    value == null || value.getValue() == null ? "null" : value.getValue());
        }

        IBasicType newValue;
        if (value != null && value.getDataType() != defDataType) {
            newValue = DataType.convertToPrimitive(value.getValue(), defDataType);
        } else {
            newValue = value;
        }

        // Set value if it is timestamp is same or new
        TimeValue newTimeValue = new TimeValue(utcMillis, newValue);
        Map<String, TimeValue> timeValueMap = new LinkedHashMap<>();
        timeValueMap.put(propertyName, newTimeValue);

        TimeValue oldTimeValue = property.getTimeValue();
        long oldTimestamp = oldTimeValue == null || oldTimeValue.getTimestamp() == null ? 0 : oldTimeValue.getTimestamp();

        if (utcMillis >= oldTimestamp) {
            property.setTimeValue(newTimeValue);
        } else {
            String oldStrValue = oldTimeValue == null || oldTimeValue.getValue() == null ? "NULL" : oldTimeValue.getStringValue();
            String newStrValue = value == null || value.getValue() == null ? "null" : value.getStringValue();

            LOG.warn("Property persistence ignore because timestamp is earlier than the latest. {}#{}. latest: {}#{}, current: {}#{}",
                    getName(), propertyName,
                    oldTimestamp, oldStrValue, utcMillis, newStrValue);
        }

    }

    /**
     * Execute service by name and parameters.
     *
     * @param serviceName the service name
     * @param params      parameter list
     * @return The service result in <code>DataSet</code>
     * @throws Exception the given service name not exist or thing is not in start status.
     */
    @Override
    public DataSet executeService(String serviceName, KVCollection params) throws Exception {
        ServiceDefinition serviceDefinition = getServiceDefinition(serviceName);

        if (LOG.isDebugEnabled()) {
            StringBuilder sb = new StringBuilder();
            if (params != null) {

                Set<String> paramSet = params.keySet();
                for (String param : paramSet) {
                    sb.append(param).append("=").append(params.getStringValue(param)).append("; ");
                }
            }

            LOG.debug("[{}] Process service start: {}({})", getName(), serviceName, params == null ? "NULL..." : sb.toString());
        }

        if (null == serviceDefinition) {
            throw new StatusCodeException(StatusCode.E_NOT_IMPLEMENTED,
                    "AspectModel [" + getName() + "] does not implement service [" + serviceName + "]");
        }

        if (params == null) {
            params = new KVCollection();
        }

        for (FieldDefinition parameter : serviceDefinition.getParameters()) {
            if (!params.containsKey(parameter.getName())) {
                IBasicType<?, ?> defaultValue = parameter.getDefaultValue();

                if (defaultValue != null) {
                    params.put(parameter.getName(), defaultValue);
                }
            }
        }

        IServiceHandler handler = serviceHandlerCollection.get(serviceName);

        if (handler != null) {
            return handler.processService(this, params);
        }

        throw new StatusCodeException(StatusCode.E_NOT_IMPLEMENTED, "No service handler defined for service "
                + serviceName + "] on thing [" + getName() + "]");
    }

    /**
     * Get the service definition list, include those defined in parent template.
     *
     * @return The service definition list
     */
    public Map<String, ServiceDefinition> getServiceDefinitions() {
        return serviceDefinitionsMap;
    }

    /**
     * Get the service definition by service name, include the one defined in parent template.
     *
     * @param serviceName The service name
     * @return Definition of the service
     */
    @Override
    public ServiceDefinition getServiceDefinition(String serviceName) {
        return serviceDefinitionsMap.get(serviceName);
    }

    public Map<String, ServiceImplementationDefinition> getServiceImplDefinitions() {
        return serviceImplementationDefinitionMap;
    }

    public IServiceHandler getServiceHandler(String serviceName) {
        if (null == serviceHandlerCollection) {
            throw new RuntimeException("AspectModel[" + getName() + "] service handler not initialize.");
        }

        return serviceHandlerCollection.get(serviceName);
    }

    public static AspectModel fromDocument(final AspectDefinition document) throws Exception {
        if (null == document) {
            throw new StatusCodeException(StatusCode.E_BAD_REQUEST, "Cannot create AspectModel due to Document is NULL");
        }

        EntityUtilities.validateEntityName(document.getName());

        AspectModel entity = createAspectModelInstance(document);

        if (entity == null) {
            throw new StatusCodeException(StatusCode.E_BAD_REQUEST, "Cannot create AspectModel due to skeleton not exists.");
        }


        entity.setId(document.getId());
        entity.setName(document.getName());
        entity.setDescription(document.getDescription());
        entity.setAspectDefinition(document);
        entity.setPropertyDefinitionMap(document.getProperties());
        entity.setServiceDefinitionsMap(document.getServices());
        entity.setServiceImplementationDefinitionMap(document.getServiceImplementations());

        return entity;
    }

    private static AspectModel createAspectModelInstance(AspectDefinition document) throws Exception {
        Class<? extends AspectModel> skeleton = getSkeletonClass(document);

        if (null == skeleton) {
            return null;
        }

        return skeleton.newInstance();
    }

    private static Class<? extends AspectModel> getSkeletonClass(AspectDefinition document) throws ClassNotFoundException {
        if (null == document) {
            return null;
        }

        ClassLoader classLoader = AspectModel.class.getClassLoader();

        if (null == document.getSkeleton()) {
            return null;
        }

        return Class.forName(document.getSkeleton(), true, classLoader).asSubclass(AspectModel.class);
    }

    public static boolean isInnerProperty(String name) {
        return INNER_PROPERTIES.contains(name);
    }

    public Map<String, PropertyDefinition> getPropertyDefinitionMap() {
        return propertyDefinitionMap;
    }

    public void setPropertyDefinitionMap(List<PropertyDefinition> properties) {
        if (null == properties || properties.isEmpty()) {
            this.propertyDefinitionMap = null;
            return;
        }

        propertyDefinitionMap = properties.stream().collect(Collectors.toMap(PropertyDefinition::getName, p -> p));
    }

    public Map<String, ServiceDefinition> getServiceDefinitionsMap() {
        return serviceDefinitionsMap;
    }

    public void setServiceDefinitionsMap(List<ServiceDefinition> ServiceDefinitions) {
        if (null == ServiceDefinitions || ServiceDefinitions.isEmpty()) {
            this.serviceDefinitionsMap = null;
            return;
        }

        serviceDefinitionsMap = ServiceDefinitions.stream().collect(Collectors.toMap(ServiceDefinition::getName, p -> p));
    }

    public Map<String, ServiceImplementationDefinition> getServiceImplementationDefinitionMap() {
        return serviceImplementationDefinitionMap;
    }

    public void setServiceImplementationDefinitionMap(List<ServiceImplementationDefinition> ServiceImplementationDefinitions) {
        if (null == ServiceImplementationDefinitions || ServiceImplementationDefinitions.isEmpty()) {
            this.serviceImplementationDefinitionMap = null;
            return;
        }

        serviceImplementationDefinitionMap = ServiceImplementationDefinitions.stream().collect(Collectors.toMap(ServiceImplementationDefinition::getName, p -> p));
    }

    public LinkedHashMap<String, AspectProperty> getPropertyCollection() {
        return propertyCollection;
    }

    public void setPropertyCollection(LinkedHashMap<String, AspectProperty> propertyCollection) {
        this.propertyCollection = propertyCollection;
    }

    public Map<String, IServiceHandler> getServiceHandlerCollection() {
        return serviceHandlerCollection;
    }

    public void setServiceHandlerCollection(Map<String, IServiceHandler> serviceHandlerCollection) {
        this.serviceHandlerCollection = serviceHandlerCollection;
    }

    public AspectDefinition getAspectDefinition() {
        return aspectDefinition;
    }

    public void setAspectDefinition(AspectDefinition AspectDefinition) {
        this.aspectDefinition = AspectDefinition;
    }

    public void setPropertyDefinitionMap(Map<String, PropertyDefinition> PropertyDefinitionMap) {
        this.propertyDefinitionMap = PropertyDefinitionMap;
    }

    public void setServiceDefinitionsMap(Map<String, ServiceDefinition> ServiceDefinitionsMap) {
        this.serviceDefinitionsMap = ServiceDefinitionsMap;
    }

    public void setServiceImplementationDefinitionMap(Map<String, ServiceImplementationDefinition> ServiceImplementationDefinitionMap) {
        this.serviceImplementationDefinitionMap = ServiceImplementationDefinitionMap;
    }
}
