package com.zb.kl.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zb.kl.kldtcommons.entity.dto.Alias;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @date 2024/12/25 16:36
 * @author chenghuikang
 * @version 1.0
 * @description 实体融合-根据主实体、副实体编码查询并组织返回给前端的对象
 **/


@NoArgsConstructor
@Data
@ApiModel(value = "实体融合-根据主实体、副实体编码查询并组织返回给前端的对象")
public class EntityStartMix {

    @JsonProperty("baseInfo")
    @ApiModelProperty(value = "基本信息")
    private BaseInfoDTO baseInfo;
    @JsonProperty("relation")
    @ApiModelProperty(value = "关系信息")
    private RelationDTO relation;
    @JsonProperty("propInfo")
    @ApiModelProperty(value = "属性信息")
    private Map<String,Object> propInfo;

    @AllArgsConstructor
    @Builder
    @NoArgsConstructor
    @Data
    public static class BaseInfoDTO {
        @ApiModelProperty(value = "icon")
        @JsonProperty("icon")
        private IconDTO icon;
        @ApiModelProperty(value = "entityName")
        @JsonProperty("entityName")
        private EntityNameDTO entityName;
        @ApiModelProperty(value = "entityCode")
        @JsonProperty("entityCode")
        private EntityCodeDTO entityCode;
        @ApiModelProperty(value = "能力中心")
        @JsonProperty("abilityCode")
        private String abilityCode;
        @ApiModelProperty(value = "孪生体编码")
        @JsonProperty("twinCode")
        private String twinCode;
        @ApiModelProperty(value = "孪生体名称")
        @JsonProperty("twinName")
        private String twinName;
        @ApiModelProperty(value = "组织id")
        @JsonProperty("organizationId")
        private OrganizationIdDTO organizationId;
        @JsonProperty("organizationCode")
        @ApiModelProperty(value = "组织编码")
        private OrganizationCodeDTO organizationCode;
        @JsonProperty("organizationName")
        @ApiModelProperty(value = "组织名称")
        private OrganizationNameDTO organizationName;
        @JsonProperty("aliasList")
        @ApiModelProperty(value = "别名集合")
        private AliasListDTO aliasList;
        @JsonProperty("description")
        @ApiModelProperty(value = "描述")
        private DescriptionDTO description;

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class IconDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体icon url")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体icon url")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class EntityNameDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体实体名称")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体实体名称")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class EntityCodeDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体实体编码")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体实体编码")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationIdDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationCodeDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationNameDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class AliasListDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体")
            private List<Alias> master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体")
            private List<Alias> deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class DescriptionDTO {
            @JsonProperty("master")
            @ApiModelProperty("主实体")
            private String master;
            @JsonProperty("deputy")
            @ApiModelProperty("副实体")
            private String deputy;
        }
    }

    @NoArgsConstructor
    @Data
    public static class RelationDTO {
        @JsonProperty("entityCode")
        @ApiModelProperty("实体编码")
        private String entityCode;
        @JsonProperty("children")
        @ApiModelProperty("关系子数据")
        private List<ChildrenDTO> children;

        @AllArgsConstructor
        @Builder
        @NoArgsConstructor
        @Data
        public static class ChildrenDTO {
            @JsonProperty("entityId")
            @ApiModelProperty("实体id")
            private String entityId;
            @JsonProperty("entityCode")
            @ApiModelProperty("实体编码")
            private String entityCode;
            @JsonProperty("entityName")
            @ApiModelProperty("实体名称")
            private String entityName;
            @JsonProperty("relationTwinId")
            @ApiModelProperty("关联孪生体id")
            private String relationTwinId;
            @ApiModelProperty("关联孪生体编码")
            @JsonProperty("relationCode")
            private String relationCode;
            @ApiModelProperty("关系类型")
            @JsonProperty("relationType")
            private String relationType;
            @JsonProperty("relationName")
            @ApiModelProperty("关系名称")
            private String relationName;
            @JsonProperty("source")
            @ApiModelProperty("来源")
            private SourceDTO source;

            @NoArgsConstructor
            @Data
            public static class SourceDTO {
                @JsonProperty("entityCode")
                @ApiModelProperty("实体编码")
                private String entityCode;
                @JsonProperty("entityName")
                @ApiModelProperty("实体名称")
                private String entityName;
            }
        }
    }
}
