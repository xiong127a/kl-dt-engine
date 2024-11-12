package com.zb.kl.test;

import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONObject;

/**
 * @date 2024/11/11 16:01
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class MainTest {
    public static void test() throws Exception {
        String dataSetStr = "{\"schema\":[{\"code\":\"propertyCode\",\"name\":\"属性编码\",\"dataType\":\"STRING\",\"ordinal\":1},{\"code\":\"oldValue\",\"name\":\"旧值\",\"dataType\":\"VARIANT\",\"ordinal\":2},{\"code\":\"newValue\",\"name\":\"新值\",\"dataType\":\"VARIANT\",\"ordinal\":3}],\"data\":[{\"propertyCode\":\"name\",\"oldValue\":\"c\",\"newValue\":\"d\"}]}";

        JSONObject jsonObject = JSONUtilities.readJSON(dataSetStr);

        DataSet dataSet = DataSet.fromJSON(jsonObject);
        System.out.println(dataSet);
    }

    public static void main(String[] args) throws Exception {
        testDataType();

    }

    public static void testDataType(){
        Boolean b = true;
        Character character = 'a';
        Byte by = -128;
        Short sh = -32768;
        Integer in = 1;
        Long lo = 1L;
        Float fl = 1.23323333332222F;

        System.out.println(fl);

    }
}
