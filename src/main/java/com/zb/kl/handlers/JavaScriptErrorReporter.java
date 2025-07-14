package com.zb.kl.handlers;

import org.mozilla.javascript.ErrorReporter;
import org.mozilla.javascript.EvaluatorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JavaScriptErrorReporter implements ErrorReporter {

    private static final Logger LOG = LoggerFactory.getLogger(JavaScriptErrorReporter.class);
    private static final JavaScriptErrorReporter INSTANCE;

    static {
        INSTANCE = new JavaScriptErrorReporter();
    }

    public static JavaScriptErrorReporter getInstance() {
        return JavaScriptErrorReporter.INSTANCE;
    }

    protected String getMessage(final String message, final String sourceName, final int line, final int lineOffset) {
        String formattedMessage = message;
        if (line > 0) {
            if (sourceName != null) {
                formattedMessage = String.format("Execution error in service script [%s] :: %s (%s#%s#%s)", sourceName, message, sourceName, line, lineOffset);
            } else {
                formattedMessage = String.format("%s (Line#%s)", message, line);
            }
        }
        return formattedMessage;
    }

    @Override
    public void warning(final String message, final String sourceName, final int line, final String lineSource, final int lineOffset) {
        LOG.warn(this.getMessage(message, sourceName, line, lineOffset));
    }

    @Override
    public void error(final String message, final String sourceName, final int line, final String lineSource, final int lineOffset) {
        LOG.error(this.getMessage(message, sourceName, line, lineOffset));
        //语法校验错误直接抛出异常，可以抛出具体的偏移量 lineOffset
        throw new RuntimeException(this.getMessage(message, sourceName, line, lineOffset));
    }

    @Override
    public EvaluatorException runtimeError(final String message, final String sourceName, final int line, final String lineSource, final int lineOffset) {
        LOG.error(this.getMessage(message, sourceName, line, lineOffset));
        return new EvaluatorException(message, sourceName, line, lineSource, lineOffset);
    }
}
