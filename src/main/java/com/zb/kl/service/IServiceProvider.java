package com.zb.kl.service;


import com.zb.kl.kldtcommons.metadata.ServiceDefinition;
import com.zb.kl.kldtcommons.types.DataSet;
import com.zb.kl.kldtcommons.types.collections.KVCollection;

public interface IServiceProvider {

    String getName();

    DataSet executeService(String serviceName, KVCollection params) throws Exception;

    ServiceDefinition getServiceDefinition(String name);
}
