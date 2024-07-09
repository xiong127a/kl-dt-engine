package com.zb.kl.resource;


import com.zb.kl.kldtmetadata.metadata.annotations.KLResources;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceResult;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.data.filters.*;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import org.json.JSONObject;

import java.util.Arrays;

@KLResources(name = "DataSetUtils", description = "DataSet utils")
public class DataSetUtils extends ResourceModel {
    private static final String INVALID_LOG = "Invalid Field Name In Filter: ";

    @KLServiceDefinition(name = "createDataSet", description = "Create an empty DataSet")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet createDataSet() {

        return new DataSet();
    }

    @KLServiceDefinition(name = "fromJSON", description = "Convert JSON into a DataSet")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet fromJSON(@KLServiceParameter(name = "json", description = "JSON content", dataType = "JSON") JSONObject json) throws Exception {

        return DataSet.fromJSON(json);
        //return JSONObject.parseObject(JSONObject.toJSONString(json), DataSet.class);
    }

    @KLServiceDefinition(name = "clone", description = "Clone a data set")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet clone(@KLServiceParameter(name = "dataset", description = "Data set to clone", dataType = "DATASET") DataSet dataset) throws Exception {

        if (null != dataset) {

            return dataset.clone();
        }

        return new DataSet();
    }

    @KLServiceDefinition(name = "topN", description = "Returns the top n rows")
    @KLServiceResult(name = "result", description = "Resultant data set", dataType = "DATASET")
    public DataSet topN(
            @KLServiceParameter(name = "dataset", description = "Data set to truncate", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "maxItems", description = "Number of rows to return", dataType = "INT", extraInfos = {"defaultValue:10"}) Integer maxItems) throws Exception {

        return dataset.topNToNewDataSet(maxItems.intValue());
    }

    @KLServiceDefinition(name = "setFilter", description = "Set of values filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet setFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "matchValues", description = "Semicolon separated list of values to match", dataType = "STRING") String matchValues,
            @KLServiceParameter(name = "inclusive", description = "Include or exclude matching rows", dataType = "BOOLEAN", extraInfos = {"defaultValue:true"}) Boolean inclusive) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new SetFilter(fieldName, Arrays.asList(matchValues.split(";")), inclusive));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "likeFilter", description = "Pattern matching filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet likeFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "pattern", description = "Pattern to match", dataType = "STRING") String pattern,
            @KLServiceParameter(name = "inclusive", description = "Include or exclude matching rows", dataType = "BOOLEAN", extraInfos = {"defaultValue:true"}) Boolean inclusive) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new LikeFilter(fieldName, pattern, true, inclusive, false));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "regexFilter", description = "Pattern matching filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet regexFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "pattern", description = "Pattern to match", dataType = "STRING") String pattern,
            @KLServiceParameter(name = "inclusive", description = "Include or exclude matching rows", dataType = "BOOLEAN", extraInfos = {"defaultValue:true"}) Boolean inclusive) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new LikeFilter(fieldName, pattern, false, inclusive, true));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "betweenFilter", description = "Range filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet betweenFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "minValue", description = "Minimum value for range", dataType = "STRING") String minValue,
            @KLServiceParameter(name = "maxValue", description = "Maximum value for range", dataType = "STRING") String maxValue,
            @KLServiceParameter(name = "inclusive", description = "Include or exclude matching rows", dataType = "BOOLEAN", extraInfos = {"defaultValue:true"}) Boolean inclusive) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }
        filters.addFilter(new BetweenFilter(fieldName,
                DataType.convertToPrimitive(minValue, dataset.getField(fieldName).getDataType()).getValue(),
                DataType.convertToPrimitive(maxValue, dataset.getField(fieldName).getDataType()).getValue(),
                inclusive));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "geFilter", description = "Greater than or equal filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet geFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.GE, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue()));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "gtFilter", description = "Greater than filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet gtFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.GT, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue()));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "leFilter", description = "Less than or equal filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet leFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.LE, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue()));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "ltFilter", description = "Less than filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet ltFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.LT, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue()));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "eqFilter", description = "Equality filter with case sensitivity flag")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet eqFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value,
            @KLServiceParameter(name = "isCaseSensitive", description = "Flag to turn case sensitivity on/off", dataType = "BOOLEAN", extraInfos = {"defaultValue:false"}) Boolean isCaseSensitive) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.EQ, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue(), isCaseSensitive));

        return dataset.filterRowsToNewTable(filters);
    }

    @KLServiceDefinition(name = "neFilter", description = "Not equal filter")
    @KLServiceResult(name = "result", description = "Resultant data", dataType = "DATASET")
    public DataSet neFilter(
            @KLServiceParameter(name = "dataset", description = "Data set to filter", dataType = "DATASET") DataSet dataset,
            @KLServiceParameter(name = "fieldName", description = "Field name on which to filter", dataType = "STRING") String fieldName,
            @KLServiceParameter(name = "value", description = "Value to compare", dataType = "STRING") String value) throws Exception {

        AndFilterCollection filters = new AndFilterCollection();
        if (dataset.getField(fieldName) == null) {

            throw new Exception(INVALID_LOG + fieldName);
        }

        filters.addFilter(new RangeFilter(fieldName, RangeFilter.Type.NE, DataType.convertToPrimitive(value, dataset.getField(fieldName).getDataType()).getValue()));

        return dataset.filterRowsToNewTable(filters);
    }

}
