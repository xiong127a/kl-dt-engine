package com.zb.kl.vvl.resouces;


import com.zb.kl.kldtmetadata.metadata.ResourceDefinition;

import java.util.List;

/**
 * .
 *
 * @author qianyue
 * @since 2024-04-26
 */
public class ResourceCollections {
    private String version;


    private List<FunctionLibraryDocument> functionLibs;

    private List<ResourceDefinition> resources;

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public List<FunctionLibraryDocument> getFunctionLibs() {
        return functionLibs;
    }

    public void setFunctionLibs(List<FunctionLibraryDocument> functionLibs) {
        this.functionLibs = functionLibs;
    }

    public List<ResourceDefinition> getResources() {
        return resources;
    }

    public void setResources(List<ResourceDefinition> resources) {
        this.resources = resources;
    }
}
