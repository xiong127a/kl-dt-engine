package com.zb.kl.resource;


import com.zb.kl.kldtmetadata.metadata.annotations.KLResources;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceResult;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.basictypes.BasicBoolean;
import com.zb.kl.kldtmetadata.types.basictypes.BasicInteger;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.utils.DataSchemaDefinitionFactory;
import com.zb.kl.kldtmetadata.utils.DataSetInstanceFactory;
import com.zb.kl.kldtskeleton.handlers.JavaScriptServiceHandlerAble;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import com.zb.kl.kldtcommons.common.exceptions.CommonException;
import org.mozilla.javascript.EvaluatorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@KLResources(name = "ScriptValidate", description = "Script-related services")
public class ScriptValidateUtils extends ResourceModel {

    private static final String RESULT_TYPE = "GenericResult";
    private static final String RESULT_TYPE_WITH_ROW_COL = "ScriptServiceResult";
    private static final String STATUS = "status";
    private static final String MESSAGE = "message";
    public static Logger LOG = LoggerFactory.getLogger(ScriptValidateUtils.class);
    private JavaScriptServiceHandlerAble javaScriptServiceHandler;

    @KLServiceDefinition(name = "validate", description = "Validate script syntax")
    @KLServiceResult(name = "result", description = "Result of compilation", dataType = "DATASET", extraInfos = {"dataSchema:GenericResult"})
    public DataSet validate(@KLServiceParameter(name = "script", description = "Script content", dataType = "STRING") final String script) throws Exception {
        final DataSet dataSet = DataSetInstanceFactory.createDataSetFromDataSchema(DataSchemaDefinitionFactory.CHECK_SCRIPT_RESULT);
        final KVCollection result = new KVCollection();
        try {
            checkAndInitJavaScripServiceHandler();

            javaScriptServiceHandler.testCompilation(script);

            //todo
//      JavaScriptServiceHandler.testCompilation(script);
            result.put(STATUS, new BasicBoolean(Boolean.valueOf(true)));
            result.put(MESSAGE, new BasicString(""));
        } catch (EvaluatorException eCompile) {
            result.put(STATUS, new BasicBoolean(Boolean.valueOf(false)));
            final String errorMessage = eCompile.details() + " at line " + (eCompile.lineNumber() + 1) + " column " + eCompile.columnNumber() + " source: [" + eCompile.lineSource() + "]";
            result.put(MESSAGE, new BasicString(errorMessage));
            LOG.error(errorMessage, eCompile);
        } catch (Exception eError) {
            result.put(STATUS, new BasicBoolean(Boolean.valueOf(false)));
            result.put(MESSAGE, new BasicString(eError.getMessage()));
            LOG.error(eError.getMessage(), eError);
        }
        dataSet.addRow(result);
        return dataSet;
    }

    @KLServiceDefinition(name = "validateStrict", description = "Strict validate script syntax, returns with the line and column number")
    @KLServiceResult(name = "result", description = "Result of compilation", dataType = "DATASET", extraInfos = {"dataSchema:ScriptServiceResult"})
    public DataSet validateStrict(@KLServiceParameter(name = "script", description = "Script content", dataType = "STRING") final String script) throws Exception {
        final DataSet dataSet = DataSetInstanceFactory.createDataSetFromDataSchema(DataSchemaDefinitionFactory.CHECK_SCRIPT_WITH_ROW_COL_RESULT);
        KVCollection result;
        try {
            checkAndInitJavaScripServiceHandler();

            javaScriptServiceHandler.testCompilation(script);
            //todo
//      JavaScriptServiceHandler.testCompilation(script);
            result = this.buildResult(true, "", 0, 0);
        } catch (EvaluatorException eCompile) {
            final String errorMessage = eCompile.details() + " at line " + (eCompile.lineNumber() + 1) + " column " + eCompile.columnNumber() + " source: [" + eCompile.lineSource() + "]";
            result = this.buildResult(false, errorMessage, eCompile.lineNumber(), eCompile.columnNumber());
            LOG.error(errorMessage, eCompile);
        } catch (Exception eError) {
            final Throwable cause = eError.getCause();
            if (cause instanceof EvaluatorException cause_) {
                result = this.buildResult(false, cause.getMessage(), cause_.lineNumber(), cause_.columnNumber());
            } else {
                result = this.buildResult(false, eError.getMessage(), 0, 0);
            }
            LOG.error(eError.getMessage(), eError);
        }

        dataSet.addRow(result);
        return dataSet;
    }

    public void restore() {
        throw new UnsupportedOperationException();
    }

    private KVCollection buildResult(final boolean status, final String msg, final Integer lineNumber, final Integer columnNumber) {

        final KVCollection result = new KVCollection();
        result.put(STATUS, new BasicBoolean(Boolean.valueOf(status)));
        result.put(MESSAGE, new BasicString(msg));
        result.put("lineNumber", new BasicInteger(lineNumber));
        result.put("columnNumber", new BasicInteger(columnNumber));
        return result;
    }

    private void checkAndInitJavaScripServiceHandler() {
        if (null == javaScriptServiceHandler) {
            try {
                javaScriptServiceHandler = Class.forName("com.zb.kl.handlers.JavaScriptServiceHandler")
                        .asSubclass(JavaScriptServiceHandlerAble.class).getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                LOG.error("Init JavaScriptServiceHandler instance error", e);

                throw CommonException.error(String.format("Init JavaScriptServiceHandler instance error. Error reason is [%s]", e.getMessage()));
            }
        }
    }

}
