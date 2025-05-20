package com.zb.kl.handlers;

import com.zb.kl.kldtcommons.common.exceptions.GenericHTTPException;
import com.zb.kl.kldtcommons.common.exceptions.StatusCode;
import com.zb.kl.kldtcommons.common.exceptions.StatusCodeException;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicDataSet;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.DataSetInstanceFactory;
import com.zb.kl.kldtskeleton.handlers.AbstractServiceHandler;
import com.zb.kl.kldtskeleton.handlers.DSLConverter;
import com.zb.kl.kldtskeleton.handlers.JavaScriptServiceHandlerAble;
import com.zb.kl.kldtskeleton.handlers.adapters.DtDataSetAdapter;
import com.zb.kl.kldtskeleton.handlers.adapters.JavaScriptWrapFactory;
import com.zb.kl.kldtskeleton.service.IServiceProvider;
import com.zb.kl.kldtskeleton.skeleton.DigitalTwin;
import com.zb.kl.kldtskeleton.utils.IgniteCacheAble;
import com.zb.kl.kldtskeleton.utils.SpringContextUtil;
import org.mozilla.classfile.ClassFileWriter.ClassFileFormatException;
import org.mozilla.javascript.*;
import org.mozilla.javascript.ast.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.List;
import java.lang.reflect.Method;


/**
 *  java script 服务处理器
 *
 * @author demo2
 * @since 2019-08-15
 */
public class JavaScriptServiceHandler extends AbstractServiceHandler implements JavaScriptServiceHandlerAble {
    private static final Logger LOG = LoggerFactory.getLogger(JavaScriptServiceHandler.class);

    private String scriptContent;

    private String serviceImplCode;

    private Scriptable preparedScope;

    private Script compiledScript;

    private JavaScriptWrapFactory wrapFactory;

    private static final IgniteCacheAble igniteCacheAble = SpringContextUtil.getBean(IgniteCacheAble.class);

    @Override
    protected void initializeHandler() {
        this.scriptContent = (String) getServiceImpl().getExtraInfos().get("source");

        this.serviceImplCode = getServiceImpl().getCode();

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
                ScriptableObject.putProperty(scope, "thiz", Context.javaToJS(serviceProvider, scope));

                if (serviceProvider instanceof DigitalTwin digitalTwin) {
                    addAssociationEntities(digitalTwin.getCode(), scope);

                    digitalTwin.recordTwinScopeRelation(scope);
                }

                if (LOG.isDebugEnabled()) {

                    LOG.debug("Setting me to [{}] in [{}].", serviceProvider.getCode(), serviceImplCode);
                }
            }

            /*add param to scope when exists*/
            if (null != params) {
                List<FieldDefinition> fieldDefs = getServiceDefinition().getParameters();

                for (FieldDefinition inputParam : fieldDefs) {
                    String paramCode = inputParam.getCode();
                    Object value = params.getValue(paramCode);

                    if (null != value) {
                        if (LOG.isDebugEnabled()) {
                            LOG.debug("Setting parameter [{}] to [{}] in [{}]", paramCode,
                                    params.getStringValue(paramCode), serviceImplCode);
                        }

                        scope.put(paramCode, scope, Context.javaToJS(value, scope));
                    } else {
                        IBasicType defaultValue = inputParam.getDefaultValue();

                        if (null != defaultValue) {

                            if (LOG.isDebugEnabled()) {
                                LOG.debug("Setting parameter [{}] to [{}] in [{}]", paramCode,
                                        defaultValue.getStringValue(), serviceImplCode);
                            }

                            scope.put(paramCode, scope, Context.javaToJS(defaultValue.getValue(), scope));
                        } else {

                            if (LOG.isDebugEnabled()) {
                                LOG.debug("Setting parameter [{}] to undefined in [{}]", paramCode, serviceImplCode);
                            }

                            scope.put(paramCode, scope, Undefined.instance);
                        }
                    }
                }
            }

            FieldDefinition resultDef = getServiceDefinition().getResult();

            /* execute script*/
            compiledScript.exec(context, scope);
            /*handle the result*/
            if (null == resultDef) {
                if (LOG.isDebugEnabled()) {
                    LOG.debug("No result type was defined for [{}]", serviceImplCode);
                }

                return new DataSet();
            }

            if (DataType.NOTHING == DataType.fromFriendlyName(resultDef.getDataType())) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result type was NOTHING in [{}]", serviceImplCode);
                }

                return new DataSet();
            }

            Object result = scope.get(resultDef.getCode(), scope);
            if (result instanceof Undefined) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a undefined value in [{}]", serviceImplCode);
                }

                throw new StatusCodeException(StatusCode.E_RESULT_VAR_UNEFINED, serviceImplCode + " execute ERROR !");
            }

            if (null == result) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result had a null value in [{}]", serviceImplCode);
                }

                return new DataSet();
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Result has a value in [{}]", serviceImplCode);
            }

            if (!(result instanceof DtDataSetAdapter) && !(result instanceof DataSet)) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result value was a native objcet in [{}]", serviceImplCode);
                }

                result = DSLConverter.convert(result, scope);

                return convertToDatasetResult(result, resultDef);
            }

            if (DataType.DATASET == DataType.fromFriendlyName(resultDef.getDataType())) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result type was an DATASET in [{}]", serviceImplCode);
                }

                DataSet itResult = (DataSet) Context.jsToJava(result, DataSet.class);

                return itResult;
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Result type was an [{}] in [{}] Object[{}]", resultDef.getDataType(), serviceImplCode, result);
            }

            DataSet table = ((DtDataSetAdapter) result).getDataSet();
            if (table.getRowCount() <= 0) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result Dataset had no datas in [{}]", serviceImplCode);
                }

                return new DataSet();
            }

            List<FieldDefinition> fieldNames = table.getSchema().getFields();
            if (fieldNames.isEmpty()) {

                if (LOG.isDebugEnabled()) {
                    LOG.debug("Result Dataset had no fields in [{}]", serviceImplCode);
                }

                return new DataSet();
            }

            Object innerValue = table.getRow(0).getValue(fieldNames.get(0).getName());

            return convertToDatasetResult(innerValue, resultDef);

        } catch (Exception e) {
            //LOG.error("Process script service exception.", e);

            String errorMsg = null;
            String scriptMsg = null;
            if (e instanceof RhinoException) {
                // 记录js代码中具体报错行数
                MDC.put("jsLine",String.valueOf(((RhinoException) e).lineNumber()));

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

            boolean writeToScript = false;
            if (!(e instanceof ServiceExecutionException see)) {
                writeToScript = true;
            } else {

                if (see.getParameter("isLogged") == null) {

                    see.setParameter("isLogged", true);
                    writeToScript = true;
                }
            }

            if (writeToScript) {
                String source = (serviceProvider == null ? "Unknown" : serviceProvider.getCode()) + "#"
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
            LOG.debug("Result value was [{}] in [{}]", returnValue, serviceImplCode);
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
        //context.setOptimizationLevel(0);
        context.setInterpretedMode(false);
        //context.setGeneratingDebug(true);

        preparedScope = prepareScope(context);

        Context.exit();
    }

    private Scriptable prepareScope(Context context) {
        ScriptableObject scope = JavaScriptScopeBuilder.createExpandedScope(context);

        //compiledScript = context.compileString(scriptContent, getServiceDefinition().getName(), 1, null);
  
        CompilerEnvirons compilerEnv = new CompilerEnvirons();
        compilerEnv.initFromContext(context);

        ErrorReporter compilationErrorReporter = compilerEnv.getErrorReporter();

        ScriptNode tree = parse(scriptContent, getServiceDefinition().getCode(), 1, compilerEnv,
              compilationErrorReporter, context.isStrictMode());

        Object bytecode;
        Evaluator compiler = null;
        try {

            Method method = context.getClass().getDeclaredMethod("createCompiler");
            method.setAccessible(true);
            compiler = (Evaluator) method.invoke(context);

            bytecode = compiler.compile(compilerEnv, tree, scriptContent, false);
        } catch (ClassFileFormatException e) {
            // we hit some class file limit, fall back to interpreter or report

            // we have to recreate the tree because the compile call might have changed the tree
            // already
            tree = parse(scriptContent, getServiceDefinition().getName(), 1, compilerEnv,
                compilationErrorReporter, context.isStrictMode());

            try {
              Method method = context.getClass().getDeclaredMethod("createInterpreter");
              method.setAccessible(true);
              compiler = (Evaluator) method.invoke(context);
            } catch (Exception err) {

              LOG.error("Service[" + serviceImplCode + "] compile failed.", err);
              throw new RuntimeException(err);
            }

            bytecode = compiler.compile(compilerEnv, tree, scriptContent, false);
        } catch (Exception err) {

           LOG.error("Service[" + serviceImplCode + "] compile failed.", err);
           throw new RuntimeException(err);
        }

        compiledScript = compiler.createScriptObject(bytecode, null);

        scriptContent = null;

        return scope;
    }

    private ScriptNode parse(
            String sourceString,
            String sourceName,
            int lineno,
            CompilerEnvirons compilerEnv,
            ErrorReporter compilationErrorReporter,
            boolean isStrictMode) {

        Parser p = new Parser(compilerEnv, compilationErrorReporter);
        if (isStrictMode) {
            p.setDefaultUseStrictDirective(true);
        }

        AstRoot ast = p.parse(sourceString, sourceName, lineno);
        //AST编译时注入行号
        ast.visit(new NodeVisitor() {

          @Override
          public boolean visit(AstNode node) {

            if (!(node instanceof FunctionCall)) {

              return true;
            }

            FunctionCall call = (FunctionCall) node;
            AstNode target = call.getTarget();
            if (!(target instanceof PropertyGet)) {

              return true;
            }

            PropertyGet propGet = (PropertyGet) target;
            AstNode obj = propGet.getTarget();
            if (!(obj instanceof Name)) {

              return true;
            }

            if (!((Name) obj).getIdentifier().equals("logger")) {

              return true;
            }

            AstNode method = propGet.getProperty();
            if (!(method instanceof Name)) {

              return true;
            }

            String methodName = ((Name) method).getIdentifier();
            if (!isLogMethod(methodName)) {

              return true;
            }

            int lineNumber = node.getLineno();
            if (LOG.isDebugEnabled()) {

              LOG.debug("before Logger find in [{}] at line [{}] source [{}]", sourceName, lineNumber, call.toSource());
            }

            //NumberLiteral lineArg = new NumberLiteral();
            StringLiteral lineArg = new StringLiteral();
            lineArg.setValue(String.valueOf(lineNumber));
            //lineArg.setValue(lineNumber);
            call.getArguments().add(0, lineArg);
            //LOG.info("after Logger find in [{}] at line [{}] source [{}]", sourceName, lineNumber, call.toSource());

            return true;
          }

          private boolean isLogMethod(String methodName) {

            return methodName.equals("info") || 
              methodName.equals("debug") || 
              methodName.equals("warn") || 
              methodName.equals("trace") || 
              methodName.equals("error");
          }
        });

        IRFactory irf =
                new IRFactory(compilerEnv, sourceName, sourceString, compilationErrorReporter);
        ScriptNode tree = irf.transformTree(ast);

        if (compilerEnv.isGeneratingSource()) {
            tree.setRawSource(sourceString);
            tree.setRawSourceBounds(0, sourceString.length());
        }

        return tree;
    }

    @Override
    public void testCompilation(final String script) throws Exception {

        Context localContext = Context.enter();
        localContext.setErrorReporter(JavaScriptErrorReporter.getInstance());
        localContext.setWrapFactory(new JavaScriptWrapFactory());

        try {

            localContext.compileString(script, "Line", 1, null);
        } catch (Exception e) {

            String errorMessage = e.getMessage();
            if (errorMessage != null) {

                if (errorMessage.contains("Program too complex: too big jump offset") || errorMessage.contains("generated bytecode for method exceeds 64K limit.")) {

                    errorMessage = "Javascript has failed conversion to Java bytecode.  Please refactor your script by reducing its number of lines and splitting it into several functions, each in their own com.zb.kl.kldtcommons.service.  Javascript to Java compiler error was '" + errorMessage + "'";
                }
            } else {

                errorMessage = "Unknown error occurred while compiling script.";
            }

            throw new Exception(errorMessage, e);

        } finally {

            Context.exit();
        }
    }

    /*public static void testCompilation(final String script) throws Exception {

        Context localContext = Context.enter();
        localContext.setErrorReporter((ErrorReporter) JavaScriptErrorReporter.getInstance());
        localContext.setWrapFactory(new JavaScriptWrapFactory());

        try {

            localContext.compileString(script, "Line", 1, null);
        } catch (Exception e) {

            String errorMessage = e.getMessage();
            if (errorMessage != null) {

                if (errorMessage.contains("Program too complex: too big jump offset") || errorMessage.contains("generated bytecode for method exceeds 64K limit.")) {

                    errorMessage = "Javascript has failed conversion to Java bytecode.  Please refactor your script by reducing its number of lines and splitting it into several functions, each in their own com.zb.kl.kldtcommons.service.  Javascript to Java compiler error was '" + errorMessage + "'";
                }
            } else {

                errorMessage = "Unknown error occurred while compiling script.";
            }

            throw new Exception(errorMessage, e);

        } finally {

            Context.exit();
        }
    }*/


}


