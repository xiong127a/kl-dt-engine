package com.zb.kl.handlers;

import com.zb.kl.handlers.adapters.DtJSONArrayAdapter;
import com.zb.kl.handlers.adapters.DtJSONObjectAdapter;
import com.zb.kl.handlers.adapters.VirtualFunction;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtcommons.common.RESTAPIConstants;
import com.zb.kl.kldtcommons.common.exceptions.InvalidRequestException;
import org.joda.time.DateTime;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.*;


public final class ValueConverter {
    private static final String INVALID_REFERENCE = "Invalid Reference to Function";

    private ValueConverter() {
    }

    /**
     * convert js object to JSON
     *
     */
    public static JSONObject nativeObjectToJSON(NativeObject nativeObject,
                                                Scriptable scope) throws Exception {

        JSONObject json = JSONUtilities.createJSON();

        Object[] propertyID = nativeObject.getIds();
        for (Object property : propertyID) {

            if (property instanceof String) {

                Object oRawValue = nativeObject.get((String) property, null);
                if (!(oRawValue instanceof Undefined)) {

                    Object oPropertyValue = null;
                    if (oRawValue instanceof Integer) {

                        oPropertyValue = Context.jsToJava(oRawValue, ScriptRuntime.IntegerClass);
                    } else {

                        oPropertyValue = Context.jsToJava(oRawValue, ScriptRuntime.ObjectClass);
                    }

                    if (oPropertyValue != null) {

                        json.put((String) property, valueToJSONObject(oPropertyValue, scope));
                    }
                }
            } else if (property instanceof Integer) {

                Object oRawValue = nativeObject.get((int) property, null);
                if (!(oRawValue instanceof Undefined)) {

                    Object oPropertyValue = Context.jsToJava(oRawValue, ScriptRuntime.ObjectClass);
                    if (oPropertyValue != null) {

                        json.put(Integer.toString((int) property), valueToJSONObject(oPropertyValue, scope));
                    }
                }
            }
        }
        return json;
    }

    public static Object valueToJSONObject(Object oPropertyValue, Scriptable scope) throws Exception {

        if (oPropertyValue instanceof NativeObject) {

            return nativeObjectToJSON((NativeObject) oPropertyValue, scope);
        }

        if (oPropertyValue instanceof NativeArray) {

            return nativeArrayToJSON((NativeArray) oPropertyValue, scope);
        }

        if (oPropertyValue instanceof DtJSONObjectAdapter) {

            return ((DtJSONObjectAdapter) oPropertyValue).getJSONObject();
        }

        if (oPropertyValue instanceof DtJSONArrayAdapter) {

            return ((DtJSONArrayAdapter) oPropertyValue).getJSONArray();
        }

        if (oPropertyValue.getClass().getName().endsWith("NativeDate")) {

            return Long.valueOf(new Double(ScriptRuntime.toNumber(oPropertyValue)).longValue());
        }

        if (oPropertyValue instanceof DateTime) {

            return Long.valueOf(((DateTime) oPropertyValue).getMillis());
        }

    /*if (oPropertyValue instanceof DataSet) {

      return ((DataSet) oPropertyValue).toJSON();
    }*/

        if (oPropertyValue.getClass().getName().startsWith("org.mozilla.javascript.gen")) {

            throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
        }

        if (oPropertyValue instanceof BaseFunction) {

            throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
        }

        if (oPropertyValue instanceof VirtualFunction) {

            throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
        }

        return oPropertyValue;
    }

    public static JSONArray nativeArrayToJSON(NativeArray array, Scriptable scope) throws Exception {

        JSONArray jsonArray = new JSONArray();
        int nItems = (int) array.getLength();
        for (int i = 0; i < nItems; ++i) {

            Object item = array.get(i, scope);
            jsonArray.put(valueToJSONObject(item, scope));
        }

        return jsonArray;
    }

}
