package com.zb.kl.handlers.adapters;


import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONObject;
import org.mozilla.javascript.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public final class BaseFunction implements Function {

    private static final Logger LOG = LoggerFactory.getLogger(BaseFunction.class);

    private final Object target;
    private final String method;


    BaseFunction(Object target, String method) {

        this.target = target;
        this.method = method;
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {

        try {

            Class thingClass = target.getClass();
            String clazzName = thingClass.getCanonicalName();
            int argsLen = args.length;

            if (LOG.isDebugEnabled()) {

                LOG.debug("Calling BaseFunction [{}] with [{}] parameters on [{}]", method, argsLen, clazzName);
            }

            /*lookup and execute no arguments method*/
            if (argsLen <= 0) {

                Method m = thingClass.getMethod(method, new Class[0]);
                if (null == m) {

                    throw new Exception(String.format("Cannot find no arguments BaseFunction [%s] on [%s].", method, clazzName));
                }

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Calling BaseFunction [{}] with no arguments on [{}].", method, clazzName);
                }

                return m.invoke(target);
            }


            /*check the arguments must be only one*/
            if (argsLen != 1) {

                throw new Exception(String.format("Too many parameters for BaseFunction [%s] on [%s].", method, clazzName));
            }

            /*lookup and execute have arguments method*/
            Object paramValue = Context.jsToJava(args[0], ScriptRuntime.ObjectClass);
            if (null == paramValue) {
                return null;
            }

            Method m = null;
            try {

                m = thingClass.getMethod(method, JSONObject.class);
            } catch (Exception ex) {
            }

            if (m != null) {

                JSONObject jsonObject = null;
                if (paramValue instanceof JSONObject) {

                    jsonObject = (JSONObject) paramValue;

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Calling BaseFunction [{}] on [{}] argument was a JSONObject [{}] ",
                                method, clazzName, JSONUtilities.writeJSON(jsonObject));
                    }
                } else if (paramValue instanceof NativeObject) {

                    jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) paramValue, scope);

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Calling BaseFunction [{}] on [{}] argument was a Native Object [{}] ",
                                method, clazzName, JSONUtilities.writeJSON(jsonObject));
                    }
                } else if (paramValue instanceof NativeArray) {

                    jsonObject = JSONUtilities.wrapJSONArray(ValueConverter.nativeArrayToJSON((NativeArray) paramValue, scope));

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Calling BaseFunction [{}] on [{}] argument was a Native Array [{}] ",
                                method, clazzName, JSONUtilities.writeJSON(jsonObject));
                    }
                } else if (paramValue instanceof KVCollection) {

                    jsonObject = ((KVCollection) paramValue).toJSON();

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Calling BaseFunction [{}] on [{}] argument was a KVCollection [{}] ",
                                method, clazzName, JSONUtilities.writeJSON(jsonObject));
                    }
                } else if (paramValue instanceof DataSet) {

                    jsonObject = ((DataSet) paramValue).toJSON();

                    if (LOG.isDebugEnabled()) {

                        LOG.debug("Calling BaseFunction [{}] on [{}] argument was a DataSet [{}] ",
                                method, clazzName, JSONUtilities.writeJSON(jsonObject));
                    }
                }

                if (jsonObject != null) {

                    return m.invoke(target, jsonObject);
                }

                return null;
            }

            try {

                m = thingClass.getMethod(method, Double.class);
            } catch (Exception ex2) {
            }

            if (m != null) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Calling BaseFunction [{}] on [{}] with Double [{}] ",
                            method, clazzName, paramValue);
                }

                return m.invoke(target, paramValue);
            }

            try {

                m = thingClass.getMethod(method, Integer.class);
            } catch (Exception ex3) {
            }

            if (m != null) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Calling BaseFunction [{}] on [{}] with Integer [{}] ",
                            method, clazzName, ((Double) paramValue).intValue());
                }

                return m.invoke(target, ((Double) paramValue).intValue());
            }

            try {

                m = thingClass.getMethod(method, String.class);
            } catch (Exception ex4) {
            }

            if (m != null) {

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Calling BaseFunction [{}] on [{}] with String [{}] ",
                            method, clazzName, paramValue);
                }

                return m.invoke(target, paramValue);
            }

            throw new Exception(String.format("Cannot find match function [%s] on [%s] with param[%s].", method, clazzName, paramValue));

        } catch (Exception e) {

            Context.throwAsScriptRuntimeEx(e);

            return null;
        }
    }

    @Override
    public Scriptable construct(Context cx, Scriptable scope, Object[] args) {
        return null;
    }

    @Override
    public void delete(String name) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void delete(int index) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Object get(String name, Scriptable start) {
        return null;
    }

    @Override
    public Object get(int index, Scriptable start) {
        return null;
    }

    @Override
    public String getClassName() {
        return null;
    }

    @Override
    public Object getDefaultValue(Class<?> hint) {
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
    public void setParentScope(Scriptable parent) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Scriptable getPrototype() {
        return null;
    }

    @Override
    public void setPrototype(Scriptable prototype) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean has(String name, Scriptable start) {
        return false;
    }

    @Override
    public boolean has(int index, Scriptable start) {
        return false;
    }

    @Override
    public boolean hasInstance(Scriptable instance) {
        return false;
    }

    @Override
    public void put(String name, Scriptable start, Object value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void put(int index, Scriptable start, Object value) {
        throw new UnsupportedOperationException();
    }

}
