package com.zb.kl.handlers.adapters;

import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicDataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicJSON;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.service.IPropertyProvider;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.skeleton.BaseSkeleton;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;


/**
 *
 *
 * @author wangxy
 * @since 2024-03-13
 */
public final class BaseEntityAdapter extends NativeJavaObject {

    private static final Logger LOG = LoggerFactory.getLogger(BaseEntityAdapter.class);
    private static final String LOG_INFO = "In put [{}] on entity [{}], the converted value was [{}].";
    private final transient Object[] ids;

    BaseEntityAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
        this.ids = null;
    }

    @Override
    public void delete(String name) {
        throw new UnsupportedOperationException();
    }

    private BaseSkeleton getEntity() {

        return (BaseSkeleton) javaObject;
    }

    private IPropertyProvider getPropertyProvider() {

        return (IPropertyProvider) javaObject;
    }

    private IServiceProvider getServiceProvider() {

        return (IServiceProvider) javaObject;
    }

    private boolean isPropertyProvider() {

        return javaObject instanceof IPropertyProvider;
    }

    private boolean isServiceProvider() {
        return javaObject instanceof IServiceProvider;
    }

    @Override
    public Object get(String name, Scriptable start) {

        String entityName = getEntity().getCode();
        if (LOG.isDebugEnabled()) {
            LOG.debug("Getting [{}] from entity [{}].", name, entityName);
        }

        try {

            /*Found from service*/
            if (isServiceProvider()) {

                ServiceDefinition serviceDefinition = getServiceProvider().getServiceDefinition(name);
                if (null != serviceDefinition) {

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Found a service [{}] in entity [{}].", name, entityName);
                    }

                    return new VirtualFunction(getServiceProvider(), name);
                }
            }

            /*Found from property*/
            if (isPropertyProvider() && getPropertyProvider().hasProperty(name)) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Found a property [{}] in entity [{}]", name, entityName);
                }

                IBasicType rawValue = getPropertyProvider().getPropertyValue(name);
                if (null != rawValue) {

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("The value for property [{}] in entity was [{}].", name,
                                entityName, rawValue.getStringValue());
                    }

                    Object value = rawValue.getValue();
                    Context cx = Context.getCurrentContext();

                    return cx.getWrapFactory().wrap(cx, this, value, null);
                }
            }

            if (LOG.isDebugEnabled()) {

                LOG.debug("Getting [{}] in entity [{}] was unsuccessful: the name was not found.",
                        name, entityName);
            }

            return Scriptable.NOT_FOUND;

        } catch (Exception e) {

            LOG.error("Get a property [" + name + "] in entity [" + entityName + "] failed.", e);
            Context.throwAsScriptRuntimeEx(e);
        }

        return Scriptable.NOT_FOUND;
    }

    @Override
    public String getClassName() {

        return "BaseEntity";
    }

    @Override
    public Object[] getIds() {

        return ids;
    }

    @Override
    public boolean has(String name, Scriptable start) {

        return super.has(name, start);
    }

    @Override
    public void put(String name, Scriptable start, Object value) {

        if (!isPropertyProvider()) {
            return;
        }

        String entityName = getEntity().getCode();
        if (LOG.isDebugEnabled()) {

            LOG.debug("Putting [{}] on entity [{}].", name, entityName);
        }

        try {

            if (!getPropertyProvider().hasProperty(name)) {

                throw new Exception("Property : [" + name + "] not found on " + getPropertyProvider().getCode());
            }

            DataType dataType = getPropertyProvider().getPropertyType(name);
            if (LOG.isDebugEnabled()) {

                LOG.debug("In put [{}] on entity [{}], the field type was [{}].", name,
                        entityName, dataType.name());
            }

            /*Process the parameter value is a DataSet */
            if (value instanceof DataSet table) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("In put [{}] on entity [{}], the value was a dataset.",
                            name, entityName);
                }

                if (DataType.DATASET == dataType) {

                    getPropertyProvider().setPropertyValue(name, new BasicDataSet(table));
                    return;
                }

                if (table.getRowCount() <= 0) {

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("In put [{}] on entity [{}], the value dataset had no rows",
                                name, entityName);
                    }

                    return;
                }

                List<FieldDefinition> fieldNames = table.getDataSchema().getFields();
                if (fieldNames.isEmpty()) {

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("In put [{}] on entity [{}], the value dataset had no fields.",
                                name, entityName);
                    }

                    return;
                }

                Object rawValue = table.getRow(0).getValue(fieldNames.get(0).getCode());
                rawValue = DSLConverter.convert(rawValue, start);
                IBasicType convertedValue = DataType.convertToPrimitive(rawValue,
                        getPropertyProvider().getPropertyType(name));

                if (LOG.isDebugEnabled()) {
                    LOG.debug(LOG_INFO,
                            name, entityName, convertedValue.getStringValue());
                }

                getPropertyProvider().setPropertyValue(name, convertedValue);

                return;
            }


            /*Process the parameter value is JOSN */
            if (dataType == DataType.JSON) {

                if (value instanceof NativeObject) {

                    JSONObject jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) value, start);
                    if (LOG.isDebugEnabled()) {

                        LOG.debug("In put [{}] on entity [{}], the JSONObject value was [{}].",
                                name, entityName, JSONUtilities.writeJSON(jsonObject));
                    }

                    getPropertyProvider().setPropertyValue(name, new BasicJSON(jsonObject));
                    return;
                }

                if (value instanceof NativeArray) {

                    JSONArray jsonArray = ValueConverter.nativeArrayToJSON((NativeArray) value, start);
                    if (LOG.isDebugEnabled()) {

                        LOG.debug("In put [{}] on entity [{}], the JSONArray value was [{}].",
                                name, entityName, JSONUtilities.writeJSONArray(jsonArray));
                    }

                    getPropertyProvider().setPropertyValue(name, new BasicJSON(JSONUtilities.wrapJSONArray(jsonArray)));
                    return;
                }

                Object rawValue = Context.jsToJava(value, ScriptRuntime.ObjectClass);
                rawValue = DSLConverter.convert(rawValue, start);
                IBasicType convertedValue = DataType.convertToPrimitive(rawValue, dataType);

                if (LOG.isDebugEnabled()) {

                    LOG.debug(LOG_INFO,
                            name, entityName, convertedValue.getStringValue());
                }

                getPropertyProvider().setPropertyValue(name, convertedValue);
                return;
            }

            value = DSLConverter.convert(value, start);
            IBasicType convertedValue = DataType.convertToPrimitive(Context.jsToJava(value, ScriptRuntime.ObjectClass), dataType);

            if (LOG.isDebugEnabled()) {
                LOG.debug(LOG_INFO,
                        name, entityName, (convertedValue == null ? "NULL" : convertedValue.getStringValue()));
            }

            getPropertyProvider().setPropertyValue(name, convertedValue);
        } catch (Exception e) {
            Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public String toString() {

        return javaObject.toString();
    }

}
