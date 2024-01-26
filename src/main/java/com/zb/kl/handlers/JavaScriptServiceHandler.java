package com.zb.kl.handlers;

import java.util.List;

import com.zb.kl.handlers.adapters.DtDataSetAdapter;
import com.zb.kl.handlers.adapters.JavaScriptWrapFactory;
import com.zb.kl.kldtcommons.common.exceptions.GenericHTTPException;
import com.zb.kl.kldtcommons.common.utils.DataSetInstanceFactory;
import com.zb.kl.kldtcommons.metadata.FieldDefinition;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.DataType;
import com.zb.kl.kldtcommons.types.basictypes.BasicDataSet;
import com.zb.kl.kldtcommons.types.basictypes.IBasicType;
import com.zb.kl.kldtcommons.types.collections.KVCollection;

import com.zb.kl.service.IServiceProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ErrorReporter;
import org.mozilla.javascript.Script;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.Undefined;
import org.mozilla.javascript.WrapFactory;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.WrappedException;


/**
 *  java script 服务处理器
 *
 * @author demo2
 * @since 2019-08-15
 */
public class JavaScriptServiceHandler extends AbstractServiceHandler {
    private static final Logger LOG = LoggerFactory.getLogger(JavaScriptServiceHandler.class);

    private String scriptContent;

    private String serviceImplName;

    private Scriptable preparedScope;

    private Script compiledScript;

    private JavaScriptWrapFactory wrapFactory;

    @Override
    protected void initializeHandler() {
        this.scriptContent = (String) getServiceImpl().getExtraInfos().get("code");

        this.serviceImplName = getServiceImpl().getName();

        wrapFactory = new JavaScriptWrapFactory();

        prepare();
    }

    @Override
    protected DataSet internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        try {
            Context context = Context.enter();
            context.setErrorReporter(JavaScriptErrorReporter.getInstance());
            context.setWrapFactory(wrapFactory);
            context.setOptimizationLevel(0);

            Scriptable scope = context.newObject(preparedScope);
            scope.setPrototype(preparedScope);
            scope.setParentScope(null);

            if (null != serviceProvider) {

                ScriptableObject.putProperty(scope, JavaScriptScopeBuilder.THIZ, Context.javaToJS(serviceProvider, scope));

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Setting me to [{}] in [{}].", serviceProvider.getName(), serviceImplName);
                }
            }

            /*add param to scope when exists*/
            if (null != params) {
                List<FieldDefinition> fieldDefs = getServiceDefinition().getParameters();

                for (FieldDefinition inputParam : fieldDefs) {
                    String paramName = inputParam.getName();
                    Object value = params.getValue(paramName);

                    if (null != value) {
                        if (LOG.isDebugEnabled()) {
                            LOG.debug("Setting parameter [{}] to [{}] in [{}]", paramName,
                                    params.getStringValue(paramName), serviceImplName);
                        }

                        scope.put(paramName, scope, Context.javaToJS(value, scope));
                    } else {
                        IBasicType defaultValue = inputParam.getDefaultValue();

                        if (null != defaultValue) {

                            if (LOG.isDebugEnabled()) {
                                LOG.debug("Setting parameter [{}] to [{}] in [{}]", paramName,
                                        defaultValue.getStringValue(), serviceImplName);
                            }

                            scope.put(paramName, scope, Context.javaToJS(defaultValue.getValue(), scope));
                        } else {

                            if (LOG.isDebugEnabled()) {
                                LOG.debug("Setting parameter [{}] to undefined in [{}]", paramName, serviceImplName);
                            }

                            scope.put(paramName, scope, Undefined.instance);
                        }
                    }
                }
            }

            /* execute script*/
            Object result = compiledScript.exec(context, scope);
            Object resultVar = scope.get("result", scope);

            if (null != resultVar) {
                result = resultVar;
            } else if (LOG.isDebugEnabled()) {
                LOG.debug("Result was null in [{}]", serviceImplName);
            }

            /*handle the result*/
            FieldDefinition resultDef = getServiceDefinition().getResults();

            if (null == resultDef) {
                if (LOG.isDebugEnabled()) {
                    LOG.debug("No result type was defined for [{}]", serviceImplName);
                }

                return new DataSet();
            }

            if (null == result) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a null value in [{}]", serviceImplName);
                }

                return new DataSet();
            }

            if (result instanceof Undefined) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a undefined value in [{}]", serviceImplName);
                }

                return new DataSet();
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Result has a value in [{}]", serviceImplName);
            }

            if (DataType.NOTHING == DataType.fromFriendlyName(resultDef.getDataType())) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result type was NOTHING in [{}]", serviceImplName);
                }

                return new DataSet();
            }

            if (!(result instanceof DtDataSetAdapter) && !(result instanceof DataSet)) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result value was a native objcet in [{}]", serviceImplName);
                }

                result = DSLConverter.convert(result, scope);

                return convertToDatasetResult(result, resultDef);
            }

            if (DataType.DATASET == DataType.fromFriendlyName(resultDef.getDataType())) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result type was an DATASET in [{}]", serviceImplName);
                }

                DataSet itResult = (DataSet) Context.jsToJava(result, DataSet.class);

                return itResult;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Result type was an [{}] in [{}] Object[{}]", resultDef.getDataType(), serviceImplName, result);
            }

            DataSet table = ((DtDataSetAdapter) result).getDataSet();
            if (table.getRowCount() <= 0) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result Dataset had no datas in [{}]", serviceImplName);
                }

                return new DataSet();
            }

            List<FieldDefinition> fieldNames = table.getDataSchema().getFields();
            if (fieldNames.isEmpty()) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result Dataset had no fields in [{}]", serviceImplName);
                }

                return new DataSet();
            }

            Object innerValue = table.getRow(0).getValue(fieldNames.get(0).getName());

            return convertToDatasetResult(innerValue, resultDef);

        } catch (Exception e) {
            //LOG.error("Process script sercive exception.", e);

            String errorMsg = null;
            String scriptMsg = null;
            if (e instanceof RhinoException) {

                if (e instanceof WrappedException) {
                    WrappedException we = (WrappedException) e;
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

            boolean writeToScript = false;
            if (!(e instanceof ServiceExecutionException)) {
                writeToScript = true;
            } else {

                ServiceExecutionException see = (ServiceExecutionException) e;
                if (see.getParameter("isLogged") == null) {

                    see.setParameter("isLogged", true);
                    writeToScript = true;
                }
            }

            if (writeToScript) {
                String source = (serviceProvider == null ? "Unknown" : serviceProvider.getName()) + "#"
                        + (getServiceDefinition() == null ? "Unknown" : getServiceDefinition().getName());

                LOG.error("Service [" + source + "] " + scriptMsg);
            }

            throw e;
        } finally {
            Context.exit();
        }
    }

    private DataSet convertToDatasetResult(Object result, FieldDefinition resultDefinition) throws Exception {
        if (null == resultDefinition) {
            return null;
        }

        DataSet itResult = DataSetInstanceFactory.createDataSetFromFieldDefinition(resultDefinition);
        DataType resultType = DataType.fromFriendlyName(resultDefinition.getDataType());
        IBasicType resultPrimitive = DataType.convertToPrimitive(result, resultType);

        if (LOG.isDebugEnabled()) {
            String returnValue = (resultPrimitive == null) ? null : resultPrimitive.getStringValue();
            LOG.debug("Result value was [{}] in [{}]", returnValue, serviceImplName);
        }

        if (resultType == DataType.DATASET
                && resultPrimitive instanceof BasicDataSet) {
            return ((BasicDataSet) resultPrimitive).getValue();
        }

        KVCollection results = new KVCollection();
        results.put(resultDefinition.getName(), resultPrimitive);
        itResult.addRow(results);

        return itResult;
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

        compiledScript = context.compileString(scriptContent, getServiceDefinition().getName(), 1, null);
        scriptContent = null;

        return scope;
    }

}


