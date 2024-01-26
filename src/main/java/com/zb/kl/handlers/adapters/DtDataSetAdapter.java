package com.zb.kl.handlers.adapters;


import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtcommons.common.utils.JSONUtilities;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.BasicDataSet;
import com.zb.kl.kldtcommons.types.basictypes.BasicJSON;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.HashSet;

public final class DtDataSetAdapter extends NativeJavaObject {

    private static final HashSet<String> BUILTIN_FUNCTIONS;
    private static Logger LOG = LoggerFactory.getLogger(DtDataSetAdapter.class);

    static {

        BUILTIN_FUNCTIONS = new HashSet<String>(Arrays.asList("addField", "addRow", "removeField", "removeRow", "removeAllRows", "rowCount", "sort", "filter", "find", "delete", "reverse", "toJSON"));
    }

    DtDataSetAdapter(Scriptable scope, Object javaObject, Class staticType) {

        super(scope, javaObject, staticType);
    }

    public DataSet getDataSet() {

        return (DataSet) javaObject;
    }

    @Override
    public boolean has(int index, Scriptable start) {

        return index >= 0 && index < getDataSet().getRows().size();
    }

    @Override
    public boolean has(String name, Scriptable start) {

        return super.has(name, start) || null != getDataSet().getField(name);
    }

    @Override
    public void delete(int index) {

        try {

            getDataSet().getRows().remove(index);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public Object get(int index, Scriptable start) {

        Context cx = Context.getCurrentContext();

        try {

            return cx.getWrapFactory().wrap(cx, (Scriptable) this, getDataSet().getRows().get(index), null);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx(e);
        }
    }

    @Override
    public Object get(String name, Scriptable start) {

        if (DtDataSetAdapter.BUILTIN_FUNCTIONS.contains(name)) {

            return new BaseFunction(getDataSet(), name);
        }

        if (LOG.isDebugEnabled()) {

            LOG.debug("Getting field [{}] from dataset.", name);
        }

        if (null == getDataSet().getField(name)) {

            if (LOG.isDebugEnabled()) {

                LOG.debug("Field [{}] was not found in dataset schema, will found in dataset owner.", name);
            }

            return super.get(name, start);
        }

        if (getDataSet().getRowCount() <= 0) {

            if (LOG.isDebugEnabled()) {

                LOG.debug("In get, field [{}] was found, but the DataSet had no rows.", name);
            }

            return null;
        }

        try {

            if (LOG.isDebugEnabled()) {
                LOG.debug("In get, field [{}] was found with a value of [{}].", name,
                        ((KVCollection) getDataSet().getRows().get(0)).getStringValue(name));
            }

            Context cx = Context.getCurrentContext();

            return cx.getWrapFactory().wrap(cx, (Scriptable) this, ((KVCollection) getDataSet().getRows().get(0)).getValue(name), null);
        } catch (RuntimeException e) {

            throw Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public void put(String name, Scriptable start, Object value) {

        if (LOG.isDebugEnabled()) {

            DtDataSetAdapter.LOG.debug("Putting field [{}] with a value of [{}].", name, value.toString());
        }

        FieldDefinition fieldDefinition = getDataSet().getField(name);
        if (null == fieldDefinition) {

            throw Context.throwAsScriptRuntimeEx(new Exception("Invalid Field Name: " + name));
        }


        DataType dataType = DataType.fromFriendlyName(fieldDefinition.getDataType());
        if (LOG.isDebugEnabled()) {
            LOG.debug("In put, field [{}] was of type [{}].", name, dataType.name());
        }

        if (getDataSet().getRowCount() <= 0) {

            if (LOG.isDebugEnabled()) {
                LOG.debug("In put of [{}], the table had no rows, so a row is being added.", name);
            }

            KVCollection values = new KVCollection();
            getDataSet().addRow(values);
        }

        try {

            if (value instanceof DataSet) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("In put of [{}], the value being assigned was an DataSet", name);
                }

                if (DataType.DATASET != dataType) {
                    throw new Exception("Unable To Assign DataSet To Field " + name);
                }

                DataSet table = (DataSet) value;
                getDataSet().getRow(0).put(fieldDefinition.getName(), new BasicDataSet(table));

                return;
            }

            if (DataType.JSON == dataType) {

                if (value instanceof NativeObject) {

                    if (LOG.isDebugEnabled()) {
                        LOG.debug("In put of [{}], the value being assigned was a NativeObject", name);
                    }

                    JSONObject jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) value, start);
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("In put of [{}], the value being assigned was converted to [{}]",
                                name, JSONUtilities.writeJSON(jsonObject));
                    }

                    getDataSet().getRow(0).put(fieldDefinition.getName(), new BasicJSON(jsonObject));

                    return;
                }

                if (value instanceof NativeArray) {

                    if (LOG.isDebugEnabled()) {
                        LOG.debug("In put of [{}], the value being assigned was a NativeArray.", name);
                    }

                    JSONArray jsonArray = ValueConverter.nativeArrayToJSON((NativeArray) value, start);
                    if (LOG.isDebugEnabled()) {
                        DtDataSetAdapter.LOG.debug("In put of [{}], the value being assigned was converted to [{}]",
                                name, jsonArray.toString(4));
                    }

                    getDataSet().getRow(0).put(fieldDefinition.getName(), new BasicJSON(JSONUtilities.wrapJSONArray(jsonArray)));

                    return;
                }

                Object rawValue = Context.jsToJava(value, ScriptRuntime.ObjectClass);
                if (LOG.isDebugEnabled()) {
                    LOG.debug("In put of [{}], the value being assigned was a generic Object.", name);
                }

                rawValue = DSLConverter.convert(rawValue, start);
                BasicJSON convertedValue = (BasicJSON) DataType.convertToPrimitive(rawValue, dataType);
                if (LOG.isDebugEnabled()) {
                    LOG.debug("In put of [{}], the value being assigned was converted to [{}].",
                            name, JSONUtilities.writeJSON(convertedValue.getValue()));
                }
                getDataSet().getRow(0).put(fieldDefinition.getName(), convertedValue);

                return;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("In put, trying to fromRelationshipTypes the value of [{}].", name);
            }

            Object rawValue = Context.jsToJava(value, ScriptRuntime.ObjectClass);
            rawValue = DSLConverter.convert(rawValue, start);
            IBasicType convertedValue2 = DataType.convertToPrimitive(rawValue, dataType);

            if (LOG.isDebugEnabled()) {
                LOG.debug("In put, the value is being assigned from an DataSet to an DataSet");
            }

            getDataSet().getRow(0).put(fieldDefinition.getName(), convertedValue2);

        } catch (Exception e) {

            throw Context.throwAsScriptRuntimeEx((Throwable) e);
        }
    }

    @Override
    public void put(int index, Scriptable start, Object value) {

        if (LOG.isDebugEnabled()) {

            LOG.debug("Putting row [{}] to table with a value of [{}]", index, value.toString());
        }

        try {

            getDataSet().getRows().set(index, (KVCollection) Context.jsToJava(value, ScriptRuntime.ObjectClass));
        } catch (RuntimeException e) {

            Context.throwAsScriptRuntimeEx(e);
        }
    }

    public String getClassName() {

        return "DataSet";
    }

    public Object[] getIds() {

        return new Object[0];
    }

    public String toString() {

        return javaObject.toString();
    }

}
