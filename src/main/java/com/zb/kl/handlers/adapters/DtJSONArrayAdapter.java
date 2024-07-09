package com.zb.kl.handlers.adapters;

import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONArray;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.Scriptable;

public final class DtJSONArrayAdapter extends NativeJavaObject {

    DtJSONArrayAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
    }

    public JSONArray getJSONArray() {

        return (JSONArray) javaObject;
    }

    @Override
    public boolean has(int index, Scriptable start) {

        return index >= 0 && index < getJSONArray().length();
    }

    @Override
    public void delete(int index) {

        try {

            getJSONArray().remove(index);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public Object get(String name, Scriptable start) {

        try {

            if (name.equals("length")) {

                Context cx = Context.getCurrentContext();
                return cx.getWrapFactory().wrap(cx, this, getJSONArray().length(), null);
            }

            return super.get(name, start);
        } catch (Exception e) {

            Context.throwAsScriptRuntimeEx(e);
            return Scriptable.NOT_FOUND;
        }
    }

    @Override
    public Object get(int index, Scriptable start) {

        Context cx = Context.getCurrentContext();
        try {

            return cx.getWrapFactory().wrap(cx, this, this.getJSONArray().get(index), null);
        } catch (Exception e) {

            throw Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public String getClassName() {

        return "DtJSONArray";
    }

    @Override
    public Object[] getIds() {

        return new Object[0];
    }

    @Override
    public String toString() {

        return JSONUtilities.writeJSONArray(getJSONArray());
//        return javaObject.toString();
    }

} 
