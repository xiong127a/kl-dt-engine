package com.zb.kl.handlers.adapters;

import cn.hutool.core.convert.Convert;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtcommons.utils.response.Response;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ServiceDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import com.zb.kl.kldtskeleton.utils.DigitalEntityReserver;
import com.zb.kl.kldtskeleton.utils.ThreadLocalUtil;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

public final class RemoteFunction implements Function {
    private static final Logger LOG = LoggerFactory.getLogger(RemoteFunction.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String name;
    private final RemoteDigitalTwin target;

    RemoteFunction(RemoteDigitalTwin target, String name) {
        this.target = target;
        this.name = name;
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("Calling service[{}] on [{}].", name, target.getCode());
        }

        try {
            ServiceDefinition serviceDefinition = target.getServiceDefinition(name);
            if (null == serviceDefinition) {

                throw new Exception("Service : [" + name + "] not found on " + target.getCode());
            }

            /*0. transit tracking information */
            Map<String, Object> requestParams = Maps.newHashMap();

            /*1. parser the arguments*/
            List<FieldDefinition> parameters = serviceDefinition.getParameters();
            if (parameters.size() > 0 && args.length > 0) {

                if (args.length != 1) {

                    throw new Exception("Too many parameters for service [" + name + "] on [" + target.getCode() + "].");
                }

                Object paramValue = Context.jsToJava(args[0], ScriptRuntime.ObjectClass);
                if (null != paramValue) {

                    if (paramValue instanceof NativeObject) {

                        JSONObject jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) paramValue, scope);
                        if (LOG.isDebugEnabled()) {

                            LOG.debug("Calling service [{}] on [{}]  with data [{}].",
                                    name, target.getCode(), JSONUtilities.writeJSON(jsonObject));
                        }

                        for (FieldDefinition parameter : parameters) {

                            String paramName = parameter.getCode();
                            Object oValue = jsonObject.opt(paramName);
                            if (null == oValue || oValue == JSONObject.NULL) {

                                if (LOG.isDebugEnabled()) {

                                    LOG.debug("When calling service [{}] on [{}] parameter [{}] had no value assigned.",
                                            name, target.getCode(), paramName);
                                }

                                continue;
                            }

                            oValue = DSLConverter.convert(oValue, scope);
                            IBasicType convertedValue = DataType.convertToPrimitive(oValue, DataType.fromFriendlyName(parameter.getDataType()));

                            if (LOG.isDebugEnabled()) {

                                LOG.debug("When calling service [{}] on [{}] parameter [{}] had a value of [{}]",
                                        name, target.getCode(), paramName, convertedValue.getStringValue());
                            }

                            requestParams.put(paramName, convertedValue.getValue());
                        }

                    } else {

                        if (!(paramValue instanceof NativeArray)) {

                            throw new Exception("Invalid parameter type for service : [" + name + "] on " + target.getCode());
                        }

                        JSONObject jsonObject = JSONUtilities.wrapJSONArray(ValueConverter.nativeArrayToJSON((NativeArray) paramValue, scope));

                        if (LOG.isDebugEnabled()) {

                            LOG.debug("Calling service [{}] on [{}] with data [{}].",
                                    name, target.getCode(), JSONUtilities.writeJSON(jsonObject));
                        }

                        for (FieldDefinition parameter : parameters) {

                            String paramName = parameter.getCode();
                            Object oValue = jsonObject.opt(paramName);
                            if (null == oValue || oValue == JSONObject.NULL) {

                                if (LOG.isDebugEnabled()) {

                                    LOG.debug("When calling service [{}] on [{}] parameter [{}] had no value assigned.",
                                            name, target.getCode(), paramName);
                                }

                                continue;
                            }

                            IBasicType convertedValue = DataType.convertToPrimitive(oValue, DataType.fromFriendlyName(parameter.getDataType()));

                            if (LOG.isDebugEnabled()) {

                                LOG.debug("When calling service [{}] on [{}] parameter [{}] had a value of [{}].",
                                        name, target.getCode(), paramName, convertedValue.getStringValue());
                            }

                            requestParams.put(paramName, convertedValue.getValue());
                        }
                    }
                }
            }

            String responseStr;
            try (DigitalEntityReserver reserver = new DigitalEntityReserver(target)) {

                requestParams.put("entityCode", ThreadLocalUtil.getEntityCode());
                requestParams.put("abilityId", ThreadLocalUtil.getAbilityCode());

                /*2. execute service*/
                responseStr = HttpUtil.post(target.getHostAddress() + ":7667/kunlun/dt/api/entity/" + target.getCode() + "/Services/" + name, objectMapper.writeValueAsString(requestParams));
            }

            Map<String, Object> responseMap = objectMapper.readValue(responseStr, new TypeReference<>() {
            });

            DataSet serviceResult = new DataSet();
            if (Response.COMMON_SUCCESS == Convert.toInt(responseMap.get("code"))) {

                Map<String, Object> data = (Map<String, Object>) responseMap.get("data");
                JSONObject jsonObject = new JSONObject();

                JSONArray schemaJSONArray = new JSONArray();
                List<Map<String, Object>> schemaMaps = (List<Map<String, Object>>) data.get("schema");
                for (Map<String, Object> schemaMap : schemaMaps) {
                    schemaJSONArray.put(schemaMap);
                }
                jsonObject.put("schema", schemaJSONArray);

                JSONArray dataJSONArray = new JSONArray();
                List<Map<String, Object>> dataMaps = (List<Map<String, Object>>) data.get("data");
                for (Map<String, Object> dataMap : dataMaps) {
                    dataJSONArray.put(dataMap);
                }
                jsonObject.put("data", dataJSONArray);

                serviceResult = DataSet.fromJSON(jsonObject);
            }

            /*3. process the result*/
            FieldDefinition fd = serviceDefinition.getResult();
            if (LOG.isDebugEnabled()) {
                LOG.debug("Service [{}] on [{}] has a return type of [{}]",
                        name, target.getCode(), fd.getDataType());
            }

            if (DataType.fromFriendlyName(fd.getDataType()) == DataType.NOTHING) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Service [{}] on [{}] had no return type (was NOTHING)", name, target.getCode());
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
                            name, target.getCode());
                }

                return null;
            }

            KVCollection returnValues = serviceResult.getRow(0);
            IBasicType returnValuePrimitives = returnValues.get(fd.getCode());
            if (null == returnValuePrimitives) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Service [{}] on [{}] had a result value of null.", name, target.getCode());
                }

                return null;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Service [{}] on [{}] had a result value of {}",
                        name, target.getCode(), returnValuePrimitives.getStringValue());
            }

            /*if (DataType.fromFriendlyName(fd.getDataType()) == DataType.JSON) {

                return new JsonParser(cx, scope).parseValue(returnValuePrimitives.getStringValue());
            }*/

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
        throw new UnsupportedOperationException();
    }

    @Override
    public void delete(final int index) {
        throw new UnsupportedOperationException();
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
    public void setParentScope(final Scriptable parent) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Scriptable getPrototype() {
        return null;
    }

    @Override
    public void setPrototype(final Scriptable prototype) {
        throw new UnsupportedOperationException();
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
        throw new UnsupportedOperationException();
    }

    @Override
    public void put(final int index, final Scriptable start, final Object value) {
        throw new UnsupportedOperationException();
    }

}
