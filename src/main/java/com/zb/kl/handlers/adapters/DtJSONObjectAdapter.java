package com.zb.kl.handlers.adapters;


import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONObject;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;

public final class DtJSONObjectAdapter extends NativeJavaObject {

    DtJSONObjectAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
    }

    public JSONObject getJSONObject() {
        return (JSONObject) this.javaObject;
    }

    @Override
    public void delete(String name) {

        try {

            getJSONObject().remove(name);
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public Object get(String name, Scriptable start) {
        try {

            Object value = getJSONObject().opt(name);
            if (value == null) {

                //Value is null express name is a method
                return super.get(name, start);

//                return Scriptable.NOT_FOUND;
            }

            Context cx = Context.getCurrentContext();

            return cx.getWrapFactory().wrap(cx, this, value, null);

        } catch (Exception e) {

            Context.throwAsScriptRuntimeEx(e);
            return Scriptable.NOT_FOUND;
        }
    }

    @Override
    public String getClassName() {

        return "DtJSONObject";
    }

    @Override
    public Object[] getIds() {

        String[] ids = JSONObject.getNames(getJSONObject());
        if (ids == null) {

            ids = new String[0];
        }

        return ids;
    }

    @Override
    public boolean has(String name, Scriptable start) {

        return getJSONObject().has(name);
    }

    @Override
    public void put(String name, Scriptable start, Object value) {

        try {

            getJSONObject().put(name, Context.jsToJava(value, ScriptRuntime.ObjectClass));

        } catch (Exception e) {

            Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public String toString() {

        return JSONUtilities.writeJSON((JSONObject) javaObject);
    }

}
