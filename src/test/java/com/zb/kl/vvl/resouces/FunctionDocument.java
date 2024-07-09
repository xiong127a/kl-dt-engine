package com.zb.kl.vvl.resouces;

import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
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
public class FunctionDocument {

    private String name;

    private String description;

    private List<FieldDefinition> parameters;

    private FieldDefinition result;

}
