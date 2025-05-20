package com.zb.kl.handlers;

import com.zb.kl.kldtskeleton.managers.*;
import com.zb.kl.kldtskeleton.skeleton.ScriptFunctionLibrary;
import com.zb.kl.kldtskeleton.utils.JsLogger;
import com.zb.kl.kldtskeleton.utils.LoggerUtils;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JavaScriptScopeBuilder {

    public static final String THIZ = "thiz";
    private static final Logger LOG = LoggerFactory.getLogger(JavaScriptScopeBuilder.class);
    private static final JsLogger SCRIPT_LOG = LoggerUtils.getScriptLogger(JavaScriptScopeBuilder.class);
    private static final String PARAMETERS = "parameters";
    private static final String LOGGER = "logger";
    private static final String PRINCIPAL = "principal";
    private static final String RESOURCES = "Resources";
    private static final String DATA_SOURCES = "DataSources";
    private static final String DIGITAL_THREADS = "DigitalThreads";
    private static final String DIGITAL_TWINS = "DigitalTwins";
    private static final String DIGITAL_ENTITIES = "DigitalEntities";
    private static ScriptableObject expandedScope;

    private JavaScriptScopeBuilder() {
    }

    public static ScriptableObject createExpandedScope(Context context) {

        if (null != expandedScope) {

            return expandedScope;
        }

        expandedScope = context.initStandardObjects();

        expandedScope.delete("Packages");
        expandedScope.delete("getClass");
        expandedScope.delete("JavaAdapter");
        expandedScope.delete("JavaImporter");
        expandedScope.delete("Continuation");
        expandedScope.delete("java");
        expandedScope.delete("javax");
        expandedScope.delete("org");
        expandedScope.delete("com");
        expandedScope.delete("edu");
        expandedScope.delete("net");

        ScriptableObject.putProperty(expandedScope, THIZ, Undefined.instance);
        ScriptableObject.putProperty(expandedScope, PRINCIPAL, Undefined.instance);
        ScriptableObject.putProperty(expandedScope, PARAMETERS, Undefined.instance);
        ScriptableObject.putProperty(expandedScope, LOGGER, Context.javaToJS(SCRIPT_LOG, expandedScope));

        ScriptableObject.putProperty(expandedScope, RESOURCES,
                Context.javaToJS(ResourceManager.getInstance().getEntityCollection(), expandedScope));

        ScriptableObject.putProperty(expandedScope, DATA_SOURCES,
                Context.javaToJS(DigitalSystemManager.getInstance().getEntityCollection(), expandedScope));

        ScriptableObject.putProperty(expandedScope, DIGITAL_THREADS,
                Context.javaToJS(DigitalThreadManager.getInstance().getEntityCollection(), expandedScope));

        ScriptableObject.putProperty(expandedScope, DIGITAL_TWINS,
                Context.javaToJS(DigitalTwinManager.getInstance().getEntityCollection(), expandedScope));

        ScriptableObject.putProperty(expandedScope, DIGITAL_ENTITIES,
                Context.javaToJS(DigitalEntitiesManager.getInstance().getEntityCollection(), expandedScope));

        for (ScriptFunctionLibrary funcLib : ScriptFunctionLibraryManager.getInstance().getEntityCollection().values()) {

            try {

                expandedScope.defineFunctionProperties(funcLib.getFunctionNames().toArray(new String[0]), funcLib.getClazz(), 2);
            } catch (Exception e) {

                LOG.error("@@@Add function library[" + funcLib.getCode() + "] to scope failed.", e);
            }

        }

        return expandedScope;
    }

}
