package com.zb.kl.handlers;

import com.zb.kl.managers.AspectModelManager;
import com.zb.kl.managers.DigitalTwinManager;
import org.mozilla.javascript.Undefined;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public final class JavaScriptScopeBuilder {

    private static Logger LOG = LoggerFactory.getLogger(JavaScriptScopeBuilder.class);

    private static final String PARAMETERS = "parameters";
    private static final String LOGGER = "logger";
    private static final String PRINCIPAL = "principal";
    private static final String DIGITAL_TWINS = "DititalTwins";
    private static final String ASPECT_MODELS = "DigitailModels";

    private static ScriptableObject expandedScope;

    public static final String THIZ = "thiz";

    private JavaScriptScopeBuilder() {
    }

    static ScriptableObject createExpandedScope(Context context) {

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
        ScriptableObject.putProperty(expandedScope, LOGGER, Context.javaToJS(LOG, expandedScope));

        ScriptableObject.putProperty(expandedScope, DIGITAL_TWINS,
                Context.javaToJS(DigitalTwinManager.getInstance().getEntityCollection(), expandedScope));

        ScriptableObject.putProperty(expandedScope, ASPECT_MODELS,
                Context.javaToJS(AspectModelManager.getInstance().getEntityCollection(), expandedScope));

        return expandedScope;
    }

}
