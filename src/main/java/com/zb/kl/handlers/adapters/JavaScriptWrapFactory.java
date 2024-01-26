package com.zb.kl.handlers.adapters;

import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.skeleton.BaseSkeleton;
import org.joda.time.DateTime;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.WrapFactory;
import org.w3c.dom.Document;

import java.util.List;
import java.util.Map;

public final class JavaScriptWrapFactory extends WrapFactory {

    public JavaScriptWrapFactory() {

        setJavaPrimitiveWrap(false);
    }

    @Override
    public Scriptable wrapAsJavaObject(Context cx, Scriptable scope, Object javaObject, Class staticType) {

        if (javaObject instanceof KVCollection) {

            return new DtKVCollectionAdapter(scope, javaObject, staticType);
        }

        if (javaObject instanceof DataSet) {

            return new DtDataSetAdapter(scope, javaObject, staticType);
        }

        if (javaObject instanceof JSONObject) {

            return new DtJSONObjectAdapter(scope, javaObject, staticType);
        }

        if (javaObject instanceof JSONArray) {

            return new DtJSONArrayAdapter(scope, javaObject, staticType);
        }

        if (javaObject instanceof BaseSkeleton) {

      /*if (((BaseEntity) javaObject).getID() != null) {
        return (Scriptable) new DtEntityAdapter(scope, javaObject, staticType);
      }
      return (Scriptable) new NativeJavaObject(scope, javaObject, staticType);*/
            return new DtEntityAdapter(scope, javaObject, staticType);
        } else {

            if (javaObject instanceof Map) {

                return new MapAdapter(scope, javaObject, staticType);
            }

            if (javaObject instanceof List) {

                return new ListAdapter(scope, javaObject, staticType);
            }

            if (javaObject instanceof Document) {

                Object[] args = {(Document) javaObject};

                return cx.newObject(scope, "XML", args);
            }

            if (javaObject instanceof DateTime) {

                Object[] args = {new Long(((DateTime) javaObject).getMillis())};

                return cx.newObject(scope, "Date", args);
            }

            return new NativeJavaObject(scope, javaObject, staticType);
        }
    }

}
