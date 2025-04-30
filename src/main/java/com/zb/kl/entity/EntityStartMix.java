package com.zb.kl.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zb.kl.kldtcommons.entity.dto.Alias;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(title = "实体融合-根据主实体、副实体编码查询并组织返回给前端的对象", description = "实体融合-根据主实体、副实体编码查询并组织返回给前端的对象")
public class EntityStartMix {

    @JsonProperty("baseInfo")
    @Schema(description = "基本信息")
    private BaseInfoDTO baseInfo;
    @JsonProperty("relation")
    @Schema(description = "关系信息")
    private RelationDTO relation;
    @JsonProperty("propInfo")
    @Schema(description = "属性信息")
    private Map<String,Object> propInfo;

    @AllArgsConstructor
    @Builder
    @NoArgsConstructor
    @Data
    public static class BaseInfoDTO {
        @Schema(description = "icon")
        @JsonProperty("icon")
        private IconDTO icon;
        @Schema(description = "entityName")
        @JsonProperty("entityName")
        private EntityNameDTO entityName;
        @Schema(description = "entityCode")
        @JsonProperty("entityCode")
        private EntityCodeDTO entityCode;
        @Schema(description = "能力中心")
        @JsonProperty("abilityCode")
        private String abilityCode;
        @Schema(description = "孪生体编码")
        @JsonProperty("twinCode")
        private String twinCode;
        @Schema(description = "孪生体名称")
        @JsonProperty("twinName")
        private String twinName;
        @Schema(description = "组织id")
        @JsonProperty("organizationId")
        private OrganizationIdDTO organizationId;
        @JsonProperty("organizationCode")
        @Schema(description = "组织编码")
        private OrganizationCodeDTO organizationCode;
        @JsonProperty("organizationName")
        @Schema(description = "组织名称")
        private OrganizationNameDTO organizationName;
        @JsonProperty("aliasList")
        @Schema(description = "别名集合")
        private AliasListDTO aliasList;
        @JsonProperty("description")
        @Schema(description = "描述")
        private DescriptionDTO description;

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class IconDTO {
            @Schema(description = "主实体icon url")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体icon url")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class EntityNameDTO {
            @Schema(description = "主实体实体名称")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体实体名称")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class EntityCodeDTO {
            @Schema(description = "主实体实体编码")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体实体编码")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationIdDTO {
            @Schema(description = "主实体")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationCodeDTO {
            @Schema(description = "主实体")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class OrganizationNameDTO {
            @Schema(description = "主实体")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体")
            @JsonProperty("deputy")
            private String deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class AliasListDTO {
            @Schema(description = "主实体")
            @JsonProperty("master")
            private List<Alias> master;
            @Schema(description = "副实体")
            @JsonProperty("deputy")
            private List<Alias> deputy;
        }

        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        @Data
        public static class DescriptionDTO {
            @Schema(description = "主实体")
            @JsonProperty("master")
            private String master;
            @Schema(description = "副实体")
            @JsonProperty("deputy")
            private String deputy;
        }
    }

    @NoArgsConstructor
    @Data
    public static class RelationDTO {
        @Schema(description = "实体编码")
        @JsonProperty("entityCode")
        private String entityCode;
        @Schema(description = "关系子数据")
        @JsonProperty("children")
        private List<ChildrenDTO> children;

        @AllArgsConstructor
        @Builder
        @NoArgsConstructor
        @Data
        public static class ChildrenDTO {
            @Schema(description = "实体id")
            @JsonProperty("entityId")
            private String entityId;
            @Schema(description = "实体编码")
            @JsonProperty("entityCode")
            private String entityCode;
            @Schema(description = "实体名称")
            @JsonProperty("entityName")
            private String entityName;
            @Schema(description = "关联孪生体id")
            @JsonProperty("relationTwinId")
            private String relationTwinId;
            @Schema(description = "关联孪生体编码")
            @JsonProperty("relationCode")
            private String relationCode;
            @Schema(description = "关系类型")
            @JsonProperty("relationType")
            private String relationType;
            @Schema(description = "关系名称")
            @JsonProperty("relationName")
            private String relationName;
            @Schema(description = "来源")
            @JsonProperty("source")
            private SourceDTO source;

            @NoArgsConstructor
            @Data
            public static class SourceDTO {
                @Schema(description = "实体编码")
                @JsonProperty("entityCode")
                private String entityCode;
                @Schema(description = "实体名称")
                @JsonProperty("entityName")
                private String entityName;
            }
        }
    }
}
