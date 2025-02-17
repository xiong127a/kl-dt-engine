package com.zb.kl.filter;

import com.google.common.collect.Lists;
import com.zb.kl.kldtmetadata.metadata.DataSchemaDefinition;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicInteger;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtmetadata.types.collections.KVCollectionList;
import com.zb.kl.kldtmetadata.types.data.filters.AndFilterCollection;
import com.zb.kl.kldtmetadata.types.data.filters.LikeFilter;
import com.zb.kl.kldtmetadata.types.data.filters.RangeFilter;
import com.zb.kl.kldtmetadata.types.data.sorters.GenericSorter;
import com.zb.kl.kldtmetadata.types.data.sorters.SortCollection;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONObject;
import org.junit.Test;

import java.util.List;

/**
 * @date 2024/12/26 16:09
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class DatasetFilterTest {

    @Test
    public void mainTest() throws Exception {
        String s = "{\"schema\":[{\"code\":\"Attr_age\",\"dataType\":\"INT\",\"name\":\"年龄\",\"description\":\"年龄\",\"ordinal\":0},{\"code\":\"Attr_gender\",\"dataType\":\"STRING\",\"name\":\"性别\",\"description\":\"性别\",\"ordinal\":0},{\"code\":\"Attr_name\",\"dataType\":\"STRING\",\"name\":\"姓名\",\"description\":\"姓名\",\"ordinal\":0}],\"data\":[{\"Attr_age\":24}]}";

        DataSet dataSet = DataSet.fromJSON(JSONUtilities.readJSON(s));

        System.out.println(dataSet);

        // pageNum = 1; pageSize = 2;
        List<Integer> integers = Lists.newArrayList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

        long pageNum = 3, pageSize = 4;


        List<Integer> collect = integers.stream().skip(pageNum == 1 ? 0 : (pageNum - 1) * pageSize).limit(pageSize).toList();
        JSONObject result = new JSONObject();
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("totalNum", integers.size());

        result.put("totalPage", (int) Math.ceil((double) integers.size() / pageSize));
        System.out.println(JSONUtilities.writeJSON(result));
        System.out.println(collect);
    }

    @Test
    public void testEQ() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("sex", DataType.STRING)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("age", new BasicString("男"));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("sex", new BasicString("女"));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

//        JSONObject jsonObject = new JSONObject();
//        jsonObject.put("sex","女");
        String str = "{\"sex\":\"男\"}";
        JSONObject jsonObject = new JSONObject(str);

        dataSet.filter(jsonObject);
        System.out.println(dataSet.toJSON());
    }

    @Test
    public void testBetween() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("sex", DataType.STRING)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("date", new BasicString("2025-01-15 12:30"));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("date", new BasicString("2025-01-15 13"));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

//        BetweenFilter betweenFilter = new BetweenFilter("date", "2025-01-15 12:00:00", "2025-01-16 00:00:00", true);
//        dataSet.filterRows(betweenFilter);
        AndFilterCollection and = new AndFilterCollection();
        RangeFilter ge = new RangeFilter("date", RangeFilter.Type.GE, "2025-01-15 00:00:00");
        RangeFilter le = new RangeFilter("date", RangeFilter.Type.LE, "2025-01-16 00:00:00");
        and.addFilter(ge);
        and.addFilter(le);
        dataSet.filterRows(and);
        System.out.println(dataSet.toJSON());
    }

    @Test
    public void testGE() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(new FieldDefinition("age", DataType.STRING)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("age", new BasicInteger(20));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("age", new BasicInteger(18));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

//        JSONObject jsonObject = new JSONObject();
//        jsonObject.put("sex","女");
        String str = "{\"age\":18}";
        JSONObject jsonObject = new JSONObject(str);

        dataSet.filter(jsonObject);
        System.out.println(dataSet.toJSON());
    }

    @Test
    public void testComplexCondition() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(
                new FieldDefinition("age", DataType.INT),
                new FieldDefinition("sex", DataType.STRING),
                new FieldDefinition("name", DataType.STRING),
                new FieldDefinition("weight", DataType.INT)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("小明"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(18));
        kvCollection.put("weight", new BasicInteger(80));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("小红"));
        kvCollection.put("sex", new BasicString("女"));
        kvCollection.put("age", new BasicInteger(20));
        kvCollection.put("weight", new BasicInteger(50));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("andy"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(15));
        kvCollection.put("weight", new BasicInteger(70));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

        String str = "[{\"relation\":\"&&\",\"condition\":[{\"age\":18,\"compareType\":\"=\"},{\"sex\":\"女\",\"compareType\":\"=\"}]},{\"relation\":\"||\",\"condition\":[{\"sex\":\"男\",\"compareType\":\"=\"},{\"name\":\"小明\",\"compareType\":\"=\"}]},{\"relation\":\"&&\",\"condition\":[{\"weight\":60,\"compareType\":\"<\"},{\"name\":\"小红\",\"compareType\":\"!\"}]}]";

        System.out.println(dataSet.toJSON());

    }

    @Test
    public void test() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(
                new FieldDefinition("age", DataType.INT),
                new FieldDefinition("sex", DataType.STRING),
                new FieldDefinition("name", DataType.STRING),
                new FieldDefinition("weight", DataType.INT)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("小明"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(18));
        kvCollection.put("weight", new BasicInteger(80));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("dada小红dafad"));
        kvCollection.put("sex", new BasicString("女"));
        kvCollection.put("age", new BasicInteger(20));
        kvCollection.put("weight", new BasicInteger(50));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("andy"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(15));
        kvCollection.put("weight", new BasicInteger(70));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

        AndFilterCollection andFilterCollection = new AndFilterCollection();
//        BetweenFilter betweenFilter = new BetweenFilter("weight", 50, 60, true);
//        andFilterCollection.addFilter(betweenFilter);
//
//        RangeFilter rangeFilter = new RangeFilter("name", RangeFilter.Type.NE, "小红");
//        andFilterCollection.addFilter(rangeFilter);

        LikeFilter likeFilter = new LikeFilter("name", "%小红%", true, true, false);
        andFilterCollection.addFilter(likeFilter);

//        SetFilter setFilter = new SetFilter("name", Lists.newArrayList("a", "b"), true);
//        andFilterCollection.addFilter(setFilter);

        System.out.println("andFilterCollection: " + andFilterCollection.toJSON());
        dataSet.filterRows(andFilterCollection);

        System.out.println(dataSet.toJSON());

//        OrFilterCollection orFilterCollection = new OrFilterCollection();
//        RangeFilter rangeFilter1 = new RangeFilter("age", RangeFilter.Type.NE, 12);
//        orFilterCollection.addFilter(rangeFilter1);
//        System.out.println("orFilterCollection: " + orFilterCollection.toJSON());
//
//        String s = "{\"fieldName\":\"name\",\"values\":[\"a\",\"b\"],\"type\":\"IN\"}";
//        JSONObject jsonObject = JSONUtilities.readJSON(s);
//        Object o = jsonObject.get("values");
//        System.out.println(o);

    }

    @Test
    public void testSort() throws Exception {
        DataSet dataSet = new DataSet();

        DataSchemaDefinition schemaDefinition = new DataSchemaDefinition(Lists.newArrayList(
                new FieldDefinition("age", DataType.INT),
                new FieldDefinition("sex", DataType.STRING),
                new FieldDefinition("name", DataType.STRING),
                new FieldDefinition("ageStr", DataType.STRING),
                new FieldDefinition("weight", DataType.INT)));
        dataSet.setSchema(schemaDefinition);

        KVCollectionList kvCollections = new KVCollectionList();
        KVCollection kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("小明"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(18));
        kvCollection.put("weight", new BasicInteger(80));
        kvCollection.put("ageStr", new BasicString("18"));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("dada小红dafad"));
        kvCollection.put("sex", new BasicString("女"));
        kvCollection.put("age", new BasicInteger(20));
        kvCollection.put("ageStr", new BasicString("20"));
        kvCollection.put("weight", new BasicInteger(50));
        kvCollections.add(kvCollection);
        kvCollection = new KVCollection();
        kvCollection.put("name", new BasicString("andy"));
        kvCollection.put("sex", new BasicString("男"));
        kvCollection.put("age", new BasicInteger(15));
        kvCollection.put("ageStr", new BasicString("15"));
        kvCollection.put("weight", new BasicInteger(70));
        kvCollections.add(kvCollection);
        dataSet.setData(kvCollections);

        GenericSorter genericSorter = new GenericSorter("name", true);
        SortCollection sortCollection = new SortCollection();
        sortCollection.addSort(genericSorter);
        dataSet.sortRows(sortCollection);

        System.out.println(dataSet.toJSON());
    }
}
