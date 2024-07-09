package com.zb.kl.handlers;


import com.zb.kl.handlers.adapters.DtDataSetAdapter;
import com.zb.kl.handlers.adapters.VirtualFunction;
import com.zb.kl.kldtskeleton.skeleton.BaseSkeleton;
import com.zb.kl.kldtcommons.common.RESTAPIConstants;
import com.zb.kl.kldtcommons.common.exceptions.InvalidRequestException;
import org.mozilla.javascript.*;

public final class DSLConverter {
    private static final String INVALID_REFERENCE = "Invalid Reference to Function";

    private DSLConverter() {
    }

    /**
     * conver the js object to java object
     *
     */
    public static Object convert(Object result, Scriptable scope) throws Exception {

        if (null == result) {

            return result;
        }

        if (result instanceof ConsString) {

            return result.toString();
        }

        if (result instanceof NativeJavaObject) {

            result = Context.jsToJava(result, Object.class);

            if (result instanceof BaseSkeleton) {

                throw new InvalidRequestException("Invalid Reference to Dt Entity", RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
            }

            if (result.getClass().getName().startsWith("org.mozilla.javascript.gen")) {

                throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
            }

            if (result instanceof BaseFunction) {

                throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
            }

            if (result instanceof VirtualFunction) {

                throw new InvalidRequestException(INVALID_REFERENCE, RESTAPIConstants.StatusCode.STATUS_FORBIDDEN);
            }

            return result;

        } else {

            if (result instanceof NativeObject) {

                return ValueConverter.nativeObjectToJSON((NativeObject) result, scope);
            }

            if (result instanceof NativeArray) {

                return ValueConverter.nativeArrayToJSON((NativeArray) result, scope);
            }

            if (result instanceof DtDataSetAdapter) {

                return ((DtDataSetAdapter) result).getDataSet();
            }

            if (result.getClass().getName().endsWith("NativeDate")) {

                return Long.valueOf(new Double(ScriptRuntime.toNumber(result)).longValue());
            }

            return result;
        }
    }

    public static void convertValues(Object[] values, Scriptable scope) throws Exception {

        if (values != null) {

            for (int nValues = values.length, i = 0; i < nValues; ++i) {

                values[i] = convert(values[i], scope);
            }
        }
    }

}
