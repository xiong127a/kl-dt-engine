package com.zb.kl.handlers.adapters;


import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import org.joda.time.DateTime;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;

import java.util.Date;

public final class DtKVCollectionAdapter extends NativeJavaObject {

    DtKVCollectionAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
    }

    private KVCollection getMap() {

        return (KVCollection) javaObject;
    }

    @Override
    public void delete(String name) {

        try {

            getMap().remove(name);
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public Object get(String name, Scriptable start) {

        IBasicType primitive = (IBasicType) getMap().get(name);
        if (primitive != null) {

            Object value = primitive.getValue();
            if (value != null) {

                Context cx = Context.getCurrentContext();

                return cx.getWrapFactory().wrap(cx, (Scriptable) this, value, null);
            }
        }

        return super.get(name, start);
    }

    @Override
    public String getClassName() {

        return "DataSetRow";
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


            Object oValue = Context.jsToJava(value, ScriptRuntime.ObjectClass);
            oValue = DSLConverter.convert(oValue, start);

            IBasicType existingValue = getMap().get(name);
            if (existingValue != null) {

                getMap().put(name, DataType.convertToPrimitive(oValue, existingValue.getDataType()));
                return;
            }

            if (oValue instanceof Boolean) {

                getMap().put(name, DataType.convertToPrimitive(oValue, DataType.BOOLEAN));
                return;
            }

            if (oValue instanceof Number) {
                getMap().put(name, DataType.convertToPrimitive(oValue, DataType.DOUBLE));
                return;
            }

            if (oValue instanceof Integer) {

                getMap().put(name, DataType.convertToPrimitive(oValue, DataType.INT));
                return;
            }

            if (oValue instanceof Long) {
                getMap().put(name, DataType.convertToPrimitive(oValue, DataType.LONG));
                return;
            }

            if (oValue.getClass().getName().endsWith("NativeDate") || oValue instanceof DateTime || oValue instanceof Date) {
                getMap().put(name, DataType.convertToPrimitive(oValue, DataType.DATETIME));
                return;
            }

            getMap().put(name, DataType.convertToPrimitive(oValue, DataType.STRING));

        } catch (Exception e) {
            Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public String toString() {

        return this.javaObject.toString();
    }

}
