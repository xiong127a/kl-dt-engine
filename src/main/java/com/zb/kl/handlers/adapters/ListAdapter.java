package com.zb.kl.handlers.adapters;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;

import java.util.List;

public final class ListAdapter extends NativeJavaObject {

    ListAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
    }

    private List getList() {

        return (List) javaObject;
    }

    @Override
    public void delete(int index) {

        try {

            getList().remove(index);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public Object get(int index, Scriptable start) {

        Context cx = Context.getCurrentContext();
        try {

            return cx.getWrapFactory().wrap(cx, this, getList().get(index), null);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public String getClassName() {

        return "NativeList";
    }

    @Override
    public Object[] getIds() {

        int size = getList().size();
        Integer[] ids = new Integer[size];

        for (int i = 0; i < size; ++i) {

            ids[i] = i;
        }

        return ids;
    }

    @Override
    public boolean has(int index, Scriptable start) {

        return index >= 0 && index < getList().size();
    }

    @Override
    public void put(int index, Scriptable start, Object value) {

        try {

            getList().set(index, Context.jsToJava(value, ScriptRuntime.ObjectClass));
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public String toString() {

        return javaObject.toString();
    }

}
