package com.zb.kl.vvl.resouces;

import com.zb.kl.kldtmetadata.metadata.BaseDefinition;
import com.zb.kl.kldtmetadata.types.ModelType;
import lombok.Data;

import java.util.List;

/**
 *
 *
 *
 * @author gxc
 * @since 2024-02-01
 */
@Data
public class FunctionLibraryDocument extends BaseDefinition {


    private String className;

    private List<FunctionDocument> functions;

    @Override
    public ModelType getModelType() {
        return ModelType.FunctionLibrary;
    }

}
