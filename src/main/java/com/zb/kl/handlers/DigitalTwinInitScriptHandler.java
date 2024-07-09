package com.zb.kl.handlers;

import com.zb.kl.kldtskeleton.handlers.adapters.JavaScriptWrapFactory;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtskeleton.handlers.DigitalTwinInitScriptHandlerAble;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtcommons.common.exceptions.GenericHTTPException;
import org.mozilla.javascript.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 *  java script 服务处理器
 *
 * @author demo2
 * @since 2019-08-15
 */
public class DigitalTwinInitScriptHandler implements DigitalTwinInitScriptHandlerAble {
    private static final Logger LOG = LoggerFactory.getLogger(DigitalTwinInitScriptHandler.class);

    private static final String SERVICE_IMPL_NAME = "DigitalTwinInitScriptService";

    private String scriptContent;

    private Scriptable preparedScope;

    private Script compiledScript;

    private JavaScriptWrapFactory wrapFactory;

    //TODO
    @Override
    public void initializeHandler(String source) {
        this.scriptContent = source;

        wrapFactory = new JavaScriptWrapFactory();

        prepare();
    }

    //TODO
    @Override
    public String generateDigitalEntityID(DigitalTwin twin) throws Exception {
        try {
            Context context = Context.enter();
            context.setErrorReporter(JavaScriptErrorReporter.getInstance());
            context.setWrapFactory(wrapFactory);
            context.setOptimizationLevel(0);

            Scriptable scope = context.newObject(preparedScope);
            scope.setPrototype(preparedScope);
            scope.setParentScope(null);

            ScriptableObject.putProperty(scope, "thiz", Context.javaToJS(twin, scope));
            ScriptableObject.putProperty(scope, "Aspects", Context.javaToJS(twin.getPropName2AspectCollection(), scope));

            /* execute script*/
            Object result = compiledScript.exec(context, scope);
            Object resultVar = scope.get("result", scope);

            if (null != resultVar && resultVar != UniqueTag.NOT_FOUND) {
                result = resultVar;
            } else if (LOG.isDebugEnabled()) {
                LOG.debug("Result was null in [{}]", SERVICE_IMPL_NAME);
            }

            if (null == result) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a null value in [{}]", SERVICE_IMPL_NAME);
                }

                return null;
            }

            if (result instanceof Undefined) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a undefined value in [{}]", SERVICE_IMPL_NAME);
                }

                return null;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Result has a value in [{}]", SERVICE_IMPL_NAME);
            }

            return DataType.convertToPrimitive(result, DataType.STRING).getStringValue();

        } catch (Exception e) {
            //LOG.error("Process script sercive exception.", e);

            String errorMsg = null;
            String scriptMsg = null;
            if (e instanceof RhinoException) {

                if (e instanceof WrappedException we) {
                    Throwable unwrappedException = we.getWrappedException();
                    if (null != unwrappedException) {

                        if (unwrappedException instanceof GenericHTTPException) {
                            errorMsg = ((GenericHTTPException) unwrappedException).getWebStatusMessage();
                            scriptMsg = unwrappedException.getMessage();
                        } else {
                            errorMsg = unwrappedException.getMessage();
                        }
                    }
                }

                if (null == errorMsg) {
                    errorMsg = ((RhinoException) e).details();
                    scriptMsg = e.getMessage();
                }
            } else {
                errorMsg = e.getMessage();
            }

            if (null == scriptMsg) {
                scriptMsg = errorMsg;
            }

            String source = twin.getCode() + "#" + SERVICE_IMPL_NAME;
            LOG.error("Service [" + source + "] " + scriptMsg);

            throw e;
        } finally {
            Context.exit();
        }
    }

    private void prepare() {
        Context context = Context.enter();
        context.setErrorReporter(JavaScriptErrorReporter.getInstance());
        context.setWrapFactory(wrapFactory);
        context.setOptimizationLevel(0);

        preparedScope = prepareScope(context);

        Context.exit();
    }

    private Scriptable prepareScope(Context context) {
        ScriptableObject scope = JavaScriptScopeBuilder.createExpandedScope(context);

        compiledScript = context.compileString(scriptContent, SERVICE_IMPL_NAME, 1, null);
        scriptContent = null;

        return scope;
    }

}


