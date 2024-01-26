package com.zb.kl.handlers.adapters;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;

import java.util.Map;

public final class MapAdapter extends NativeJavaObject {

    MapAdapter(Scriptable scope, Object javaObject, Class staticType) {
        super(scope, javaObject, staticType);
    }

    private Map getMap() {
        return (Map) javaObject;
    }

    @Override
    public void delete(String name) {
        try {

            getMap().remove(name);
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public Object get(String name, Scriptable start) {

        Object value = getMap().get(name);
        if (value == null) {

            return super.get(name, start);
        }

        Context cx = Context.getCurrentContext();

        return cx.getWrapFactory().wrap(cx, this, value, null);
    }

    @Override
    public String getClassName() {

        return "NativeMap";
    }

    @Override
    public Object[] getIds() {

        return getMap().keySet().toArray();
    }

    @Override
    public boolean has(String name, Scriptable start) {

        return getMap().containsKey(name) || super.has(name, start);
    }

    @Override
    public void put(String name, Scriptable start, Object value) {

        try {

            getMap().put(name, Context.jsToJava(value, ScriptRuntime.ObjectClass));
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public String toString() {
        return javaObject.toString();
    }
}
