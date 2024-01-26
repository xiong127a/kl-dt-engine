package com.zb.kl.handlers.adapters;

import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtcommons.common.utils.JSONUtilities;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.service.IServiceProvider;
import org.json.JSONObject;
import org.mozilla.javascript.*;
import org.mozilla.javascript.json.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class VirtualFunction implements Function {

    private static Logger LOG = LoggerFactory.getLogger(VirtualFunction.class);

    private String name;
    private IServiceProvider target;

    VirtualFunction(IServiceProvider target, String name) {
        this.target = target;
        this.name = name;
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {

        if (LOG.isDebugEnabled()) {

            LOG.debug("Calling service[{}] on [{}].", name, target.getName());
        }

        try {

            ServiceDefinition serviceDefinition = target.getServiceDefinition(name);
            if (null == serviceDefinition) {

                throw new Exception("Service : [" + name + "] not found on " + target.getName());
            }

            /*0. transit tracking information */
            KVCollection values = new KVCollection();

            /*1. parser the arguments*/
            List<FieldDefinition> parameters = serviceDefinition.getParameters();
            if (parameters.size() > 0 && args.length > 0) {

                if (args.length != 1) {

                    throw new Exception("Too many parameters for service [" + name + "] on [" + target.getName() + "].");
                }

                Object paramValue = Context.jsToJava(args[0], ScriptRuntime.ObjectClass);
                if (null != paramValue) {

                    if (paramValue instanceof NativeObject) {

                        JSONObject jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) paramValue, scope);
                        if (LOG.isDebugEnabled()) {

                            LOG.debug("Calling service [{}] on [{}]  with data [{}].",
                                    name, target.getName(), JSONUtilities.writeJSON(jsonObject));
                        }

                        for (FieldDefinition parameter : parameters) {

                            String paramName = parameter.getName();
                            Object oValue = jsonObject.opt(paramName);
                            if (null == oValue || oValue == JSONObject.NULL) {

                                if (LOG.isDebugEnabled()) {

                                    LOG.debug("When calling service [{}] on [{}] parameter [{}] had no value assigned.",
                                            name, target.getName(), paramName);
                                }

                                continue;
                            }

                            oValue = DSLConverter.convert(oValue, scope);
                            IBasicType convertedValue = DataType.convertToPrimitive(oValue, DataType.fromFriendlyName(parameter.getDataType()));

                            if (LOG.isDebugEnabled()) {

                                LOG.debug("When calling service [{}] on [{}] parameter [{}] had a value of [{}]",
                                        name, target.getName(), paramName, convertedValue.getStringValue());
                            }

                            values.put(paramName, convertedValue);
                        }

                    } else {

                        if (!(paramValue instanceof NativeArray)) {

                            throw new Exception("Invalid parameter type for service : [" + name + "] on " + target.getName());
                        }

                        JSONObject jsonObject = JSONUtilities.wrapJSONArray(ValueConverter.nativeArrayToJSON((NativeArray) paramValue, scope));

                        if (LOG.isDebugEnabled()) {

                            LOG.debug("Calling service [{}] on [{}] with data [{}].",
                                    name, target.getName(), JSONUtilities.writeJSON(jsonObject));
                        }

                        for (FieldDefinition parameter : parameters) {

                            String paramName = parameter.getName();
                            Object oValue = jsonObject.opt(paramName);
                            if (null == oValue || oValue == JSONObject.NULL) {

                                if (LOG.isDebugEnabled()) {

                                    LOG.debug("When calling service [{}] on [{}] parameter [{}] had no value assigned.",
                                            name, target.getName(), paramName);
                                }

                                continue;
                            }

                            IBasicType convertedValue = DataType.convertToPrimitive(oValue, DataType.fromFriendlyName(parameter.getDataType()));

                            if (LOG.isDebugEnabled()) {

                                LOG.debug("When calling service [{}] on [{}] parameter [{}] had a value of [{}].",
                                        name, target.getName(), paramName, convertedValue.getStringValue());
                            }

                            values.put(paramName, convertedValue);
                        }
                    }
                }
            }

            /*2. execute service*/
            DataSet serviceResult = target.executeService(name, values);

      /*if (LOG.isDebugEnabled()) {
        if (null == serviceResult) {

          LOG.debug("Service [{}] on [{}] had a null raw result value.", name, target.getName());
        } else {

          JSONObject jsonObject = serviceResult.toJSON();

          LOG.debug("Service [{}] on [{}] had a raw result value of [{}].", name, target.getName(), JSONUtilities.writeJSON(jsonObject));
        }
      }*/

            /*3. process the result*/
            FieldDefinition fd = serviceDefinition.getResults();
            if (LOG.isDebugEnabled()) {
                LOG.debug("Service [{}] on [{}] has a return type of [{}]",
                        name, target.getName(), fd.getDataType());
            }

            if (DataType.fromFriendlyName(fd.getDataType()) == DataType.NOTHING) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Service [{}] on [{}] had no return type (was NOTHING)", name, target.getName());
                }

                return null;
            }

            if (DataType.fromFriendlyName(fd.getDataType()) == DataType.DATASET) {

                return cx.getWrapFactory().wrap(cx, scope, serviceResult, null);
            }

            int rows = serviceResult.getRowCount();
            if (rows <= 0) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Service [{}] on [{}] had no rows in the result dataset, so null is being returned.",
                            name, target.getName());
                }

                return null;
            }

            KVCollection returnValues = serviceResult.getRow(0);
            IBasicType returnValuePrimitives = (IBasicType) returnValues.get(fd.getName());
            if (null == returnValuePrimitives) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Service [{}] on [{}] had a result value of null.", name, target.getName());
                }

                return null;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Service [{}] on [{}] had a result value of {}",
                        name, target.getName(), returnValuePrimitives.getStringValue());
            }

            if (DataType.fromFriendlyName(fd.getDataType()) == DataType.JSON) {

                return new JsonParser(cx, scope).parseValue(returnValuePrimitives.getStringValue());
            }

            return cx.getWrapFactory().wrap(cx, scope, returnValuePrimitives.getValue(), null);
        } catch (Exception e) {

            //TODO: when has exception, how can we do?
            Context.throwAsScriptRuntimeEx(e);
            return null;

            // change to service execution error exception
      /*if (e instanceof ServiceExecutionException) {
        throw (ServiceExecutionException) e;
      } else {
        throw new ServiceExecutionException(e);
      }*/
        }
    }

    @Override
    public Scriptable construct(final Context cx, final Scriptable scope, final Object[] args) {
        return null;
    }

    @Override
    public void delete(final String name) {
    }

    @Override
    public void delete(final int index) {
    }

    @Override
    public Object get(final String name, final Scriptable start) {
        return null;
    }

    @Override
    public Object get(final int index, final Scriptable start) {
        return null;
    }

    @Override
    public String getClassName() {
        return null;
    }

    @Override
    public Object getDefaultValue(final Class<?> hint) {
        return null;
    }

    @Override
    public Object[] getIds() {
        return null;
    }

    @Override
    public Scriptable getParentScope() {
        return null;
    }

    @Override
    public Scriptable getPrototype() {
        return null;
    }

    @Override
    public boolean has(final String name, final Scriptable start) {
        return false;
    }

    @Override
    public boolean has(final int index, final Scriptable start) {
        return false;
    }

    @Override
    public boolean hasInstance(final Scriptable instance) {
        return false;
    }

    @Override
    public void put(final String name, final Scriptable start, final Object value) {
    }

    @Override
    public void put(final int index, final Scriptable start, final Object value) {
    }

    @Override
    public void setParentScope(final Scriptable parent) {
    }

    @Override
    public void setPrototype(final Scriptable prototype) {
    }

}
