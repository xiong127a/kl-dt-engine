package com.zb.kl.handlers;


import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.metadata.ServiceImplementationDefinition;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.collections.KVCollection;
import com.zb.kl.service.IServiceProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *  抽象服务处理器
 *
 * @author demo2
 * @since 2019-08-15
 */
abstract class AbstractServiceHandler implements IServiceHandler {
    private static final Logger LOG = LoggerFactory.getLogger(AbstractServiceHandler.class);

    private ServiceDefinition serviceDef;

    private ServiceImplementationDefinition serviceImpl;

    /**
     * 初始化服务服务处理器
     */
    protected abstract void initializeHandler();

    @Override
    public void initialize() throws Exception {

        if (null == serviceDef) {
            throw new NullPointerException("Handler " + serviceImpl.getName()
                    + " requires a serviceDefinition.");
        }

        initializeHandler();
    }

    @Override
    public final DataSet processService(IServiceProvider serviceProvider, KVCollection params) throws Exception {
        if (params == null) {
            params = new KVCollection();
        }

        try {
            LOG.info("ServiceProvider:[{}], params[{}]", serviceProvider, params);
            return internalProcessService(serviceProvider, params);
        } catch (Exception e) {
            LOG.warn("ServiceProvider:[{}], params[{}], e[{}]", serviceProvider, params, e);

            throw e;
        }
    }

    /**
     * 内部执行服务
     *
     * @param serviceProvider
     * @param params
     * @return
     * @throws Exception
     */
    protected abstract DataSet internalProcessService(IServiceProvider serviceProvider, KVCollection params) throws Exception;

    @Override
    public void setServiceDefinition(final ServiceDefinition serviceDef) {
        this.serviceDef = serviceDef;
    }

    @Override
    public void setServiceImplementation(final ServiceImplementationDefinition serviceImpl) {
        this.serviceImpl = serviceImpl;
    }

    protected ServiceDefinition getServiceDefinition() {
        return serviceDef;
    }

    protected ServiceImplementationDefinition getServiceImpl() {
        return serviceImpl;
    }

}
