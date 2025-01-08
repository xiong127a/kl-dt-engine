package com.zb.kl.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zb.kl.kldtcommons.entity.dto.Alias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @date 2025/1/7 18:00
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@NoArgsConstructor
@Data
public class EntityEndMix {

    @JsonProperty("baseInfo")
    private BaseInfoDTO baseInfo;
    @JsonProperty("relation")
    private List<RelationDTO> relation;
    @JsonProperty("propInfo")
    private List<PropInfoDTO> propInfo;

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    public static class BaseInfoDTO {
        @JsonProperty("abilityCode")
        private String abilityCode;
        @JsonProperty("entityName")
        private String entityName;
        @JsonProperty("entityCode")
        private String entityCode;
        @JsonProperty("entityType")
        private Integer entityType;
        @JsonProperty("description")
        private String description;
        @JsonProperty("relationCode")
        private String relationCode;
        @JsonProperty("relationName")
        private String relationName;
        @JsonProperty("organizationId")
        private String organizationId;
        @JsonProperty("twinCode")
        private String twinCode;
        @JsonProperty("twinName")
        private String twinName;
        @JsonProperty("twinId")
        private String twinId;
        @JsonProperty("alias")
        private List<Alias> alias;
    }

    @NoArgsConstructor
    @Data
    public static class RelationDTO {
        @JsonProperty("relationCode")
        private String relationCode;
        @JsonProperty("relationEntityCode")
        private List<String> relationEntityCode;
    }

    @NoArgsConstructor
    @Data
    public static class PropInfoDTO {
        @JsonProperty("propertyName")
        private String propertyName;
        @JsonProperty("aspectPropValues")
        private AspectPropValuesDTO aspectPropValues;

        @NoArgsConstructor
        @Data
        public static class AspectPropValuesDTO {
            @JsonProperty("Attr_id")
            private String attrId;
            @JsonProperty("Attr_name")
            private String attrName;
        }
    }
}
