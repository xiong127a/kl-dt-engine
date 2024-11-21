package com.zb.kl.test;

import cn.hutool.core.date.DateTime;
import com.google.common.collect.Sets;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicLineString;
import com.zb.kl.kldtmetadata.types.basictypes.BasicPoint;
import com.zb.kl.kldtmetadata.types.basictypes.BasicPolygon;
import com.zb.kl.kldtmetadata.types.basictypes.IBasicType;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtskeleton.digital_system.enums.StringEnum;
import org.json.JSONObject;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.Set;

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
        IBasicType iBasicType = DataType.convertToPrimitive("1732157850000", DataType.TIMESTAMP);
        System.out.println(iBasicType.getValue());
    }

    public static void testDataType(){
        Boolean b = true;
        Character character = 'a';
        Byte by = -128;
        Short sh = -32768;
        Integer in = 1;
        Long lo = 1L;
        Float fl = 2323231.23323333332222F;
        Double dou = 1.2341515323333332222D;
        System.out.println(Arrays.toString(StringEnum.values()));
        BasicPoint basicPoint = new BasicPoint("1,2");
        BasicLineString basicLineString = new BasicLineString("1,2;1,2");
        System.out.println(basicLineString);
        System.out.println(basicLineString.getStringValue());

        BasicPolygon basicPolygon = new BasicPolygon("1,1;2,1;1,3;2,3");
        System.out.println(basicPolygon);
        System.out.println(basicPolygon.getStringValue());
        DateTime now = DateTime.now();
        System.out.println(now);
        Timestamp timestamp = new Timestamp(System.currentTimeMillis());
        System.out.println(timestamp);

        Set<Integer> integers = Sets.newHashSet(1, 2, 3);
        Set<Integer> integers1 = Sets.newHashSet(1, 2);

        System.out.println(integers.containsAll(integers1));
    }
}
