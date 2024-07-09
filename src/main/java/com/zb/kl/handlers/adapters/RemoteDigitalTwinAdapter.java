package com.zb.kl.handlers.adapters;

import com.zb.kl.kldtskeleton.managers.RemoteDigitalTwin;
import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.Scriptable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * @date 2024/5/17 18:18
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class RemoteDigitalTwinAdapter extends NativeJavaObject {
    private static final Logger LOG = LoggerFactory.getLogger(RemoteDigitalTwinAdapter.class);

    private transient final RemoteDigitalTwin remoteDigitalTwin;

    public RemoteDigitalTwinAdapter(Scriptable scope, Object javaObject, Class staticType) {
        super(scope, javaObject, staticType);
        remoteDigitalTwin = (RemoteDigitalTwin) javaObject;
    }

    @Override
    public void delete(String name) {
        throw new UnsupportedOperationException();
    }


    @Override
    public Object get(String serviceCode, Scriptable start) {
        String entityName = remoteDigitalTwin.getCode();

        if (LOG.isDebugEnabled()) {
            LOG.debug("Getting [{}] from entity [{}].", serviceCode, entityName);
        }

        return new RemoteFunction(remoteDigitalTwin, serviceCode);
    }

    @Override
    public String getClassName() {
        return "DigitalTwin";
    }

    @Override
    public boolean has(String name, Scriptable start) {

        return false;
    }

    @Override
    public void put(String name, Scriptable start, Object value) {

        throw new UnsupportedOperationException();
    }

    @Override
    public String toString() {

        return javaObject.toString();
    }

}
