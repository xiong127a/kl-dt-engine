package com.zb.kl.test;

import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.*;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.join.trj.JoinedTraj;
import com.zb.kl.kldtskeleton.join.trj.Trajectory;
import com.zb.kl.kldtskeleton.managers.ResourceManager;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

public class ResourceModelTest {

    private static final ResourceManager MANAGER = ResourceManager.getInstance();

    public static void main(String[] args) throws Exception {

//        relation();//位置关系
//        joinedLocationTime();//轨迹接近计算
        radarBlindSpotInformation();

    }


    private static void radarBlindSpotInformation() throws Exception {
        MANAGER.initializeAllEntities();

        ResourceModel jalgServices = MANAGER.getEntity("JalgServices");
        String radar = "[\n" +
                "    {\n" +
                "        \"name\": \"radar-1\",\n" +
                "            \"lon\": 130,\n" +
                "            \"lat\": 25,\n" +
                "            \"radius\": 200,\n" +
                "            \"sightDistanceRadius\": 300\n" +
                "    },\n" +
                "    {\n" +
                "        \"name\": \"radar-2\",\n" +
                "            \"lon\": 120,\n" +
                "            \"lat\": 17,\n" +
                "            \"radius\": 200,\n" +
                "            \"sightDistanceRadius\": 400\n" +
                "    }\n" +
                "        ]";
        JSONArray radars = new JSONArray(radar);

        BasicArray<JSONObject> radarsArray = BasicArray.convertFromObject(
                radars, DataType.JSON, JSONObject.class
        );

        String ldzbs = "[\n" +
                "            {\n" +
                "                \"LDPTLX\": \"机载雷达\",\n" +
                "                \"YJFW\":30,\n" +
                "                \"FJFW\": 30,\n" +
                "                \"GC\": \"1000.123\",\n" +
                "                \"DKZDZYJL\": \"500\",\n" +
                "                \"MC\": \"radar-1\"\n" +
                "            },\n" +
                "            {\n" +
                "                \"LDPTLX\": \"地面雷达\",\n" +
                "                \"YJFW\":30,\n" +
                "                \"FJFW\": 40,\n" +
                "                \"GC\": \"1000.123\",\n" +
                "                \"DKZDZYJL\": \"1900\",\n" +
                "                \"MC\": \"radar-1\"\n" +
                "            }\n" +
                "        ]";
        JSONArray ldzb = new JSONArray(ldzbs);

        BasicArray<JSONObject> ldzbArray = BasicArray.convertFromObject(
                ldzb, DataType.JSON, JSONObject.class
        );


        KVCollection params = new KVCollection();
        params.put("radars", radarsArray);
        params.put("ldzbListByZbbhJsonArray", ldzbArray);
        params.put("joinedRadius", new BasicString("2123.655"));

        try {
            DataSet result = (DataSet) jalgServices.executeService("radarBlindSpotInformation", params);
            System.out.println("result = " + result.getRow(0).toString());
        } catch (Exception e) {
            e.printStackTrace();
        }


    }

    private static void relation() {
        MANAGER.initializeAllEntities();

        ResourceModel jalgServices = MANAGER.getEntity("JalgServices");

        KVCollection params = new KVCollection();
        params.put("region", new BasicString("POLYGON((0 0, 10 0, 10 10, 0 10, 0 0))"));
        params.put("destPt", new BasicString("POINT (5 5)"));
        try {
            DataSet result = (DataSet) jalgServices.executeService("relation", params);
            System.out.println("result = " + result.getRow(0).get("result").getValue());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void joinedLocationTime() throws Exception {
        MANAGER.initializeAllEntities();

        ResourceModel jalgServices = MANAGER.getEntity("JalgServices");

        JSONArray jsonArray = new JSONArray();

        JoinedTraj joinedTraj = new JoinedTraj();
        Trajectory[] coords = new Trajectory[4];
        coords[0] = new Trajectory(130, 25, joinedTraj.getTimestamp(2024, 4, 23, 12, 31, 5), 3000);
        coords[1] = new Trajectory(131, 30, joinedTraj.getTimestamp(2024, 4, 23, 12, 51, 5), 5000);
        coords[2] = new Trajectory(132, 33, joinedTraj.getTimestamp(2024, 4, 23, 13, 31, 5), 7000);
        coords[3] = new Trajectory(127, 45, joinedTraj.getTimestamp(2024, 4, 23, 14, 51, 5), 9000);
        for (Trajectory coord : coords) {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("X", coord.getX());
            jsonObject.put("Y", coord.getY());
            jsonObject.put("time", coord.getTime());
            jsonObject.put("alt", coord.getAlt());
            jsonArray.put(jsonObject);
        }
        BasicArray<JSONObject> basicArray = BasicArray.convertFromObject(
                jsonArray, DataType.JSON, JSONObject.class
        );
        JSONObject bStartPt = new JSONObject();
        bStartPt.put("x", 130);
        bStartPt.put("y", 35);

        Long timestamp = joinedTraj.getTimestamp(2024, 4, 23, 12, 30, 30);
        Double aSpeed = 1000.33;
        Double joinedRadius = 5000.33;
        Double stepSize = 1000.33;
        KVCollection params = new KVCollection();
        params.put("coords", basicArray);
        params.put("bStartPt", new BasicJSON(bStartPt));
        params.put("bTimeStamp", new BasicLong(timestamp));
        params.put("bSpeed", new BasicDouble(aSpeed));
        params.put("stepSize", new BasicDouble(stepSize));
        params.put("joinedRadius", new BasicDouble(joinedRadius));
        try {
            DataSet result = (DataSet) jalgServices.executeService("joinedLocationTime", params);
            System.out.println("result = " + result.getRow(0).toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    public void relationTest() {
        Assert.assertNotNull("MANAGER cannot be null", MANAGER);

        MANAGER.initializeAllEntities();

        ResourceModel jalgServices = MANAGER.getEntity("JalgServices");

        KVCollection params = new KVCollection();
        params.put("region", new BasicString("POLYGON((0 0, 10 0, 10 10, 0 10, 0 0))"));
        params.put("destPt", new BasicString("POINT (5 5)"));
        try {
            DataSet result = (DataSet) jalgServices.executeService("relation", params);
            System.out.println("result = " + result.getRow(0).get("result").getValue());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    public void joinedLocationTimeTest() throws JSONException {
        Assert.assertNotNull("MANAGER cannot be null", MANAGER);

        MANAGER.initializeAllEntities();

        ResourceModel jalgServices = MANAGER.getEntity("JalgServices");

        JSONArray jsonArray = new JSONArray();

        JoinedTraj joinedTraj = new JoinedTraj();
        Trajectory[] coords = new Trajectory[4];
        coords[0] = new Trajectory(130, 25, joinedTraj.getTimestamp(2024, 4, 23, 12, 31, 5), 3000);
        coords[1] = new Trajectory(131, 30, joinedTraj.getTimestamp(2024, 4, 23, 12, 51, 5), 5000);
        coords[2] = new Trajectory(132, 33, joinedTraj.getTimestamp(2024, 4, 23, 13, 31, 5), 7000);
        coords[3] = new Trajectory(127, 45, joinedTraj.getTimestamp(2024, 4, 23, 14, 51, 5), 9000);
        for (Trajectory coord : coords) {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("X", coord.getX());
            jsonObject.put("Y", coord.getY());
            jsonObject.put("time", coord.getTime());
            jsonObject.put("alt", coord.getAlt());
            jsonArray.put(jsonObject);
        }

        JSONObject bStartPt = new JSONObject();
        bStartPt.put("x", 130);
        bStartPt.put("y", 35);

        Long timestamp = joinedTraj.getTimestamp(2024, 4, 23, 12, 30, 30);
        Double aSpeed = 1000.33;
        Double joinedRadius = 5000.33;
        Double stepSize = 1000.33;
        KVCollection params = new KVCollection();
        params.put("coords", new BasicJSONArray(jsonArray));
        params.put("bStartPt", new BasicJSON(bStartPt));
        params.put("bTimeStamp", new BasicLong(timestamp));
        params.put("bSpeed", new BasicDouble(aSpeed));
        params.put("stepSize", new BasicDouble(stepSize));
        params.put("joinedRadius", new BasicDouble(joinedRadius));
        try {
            DataSet result = (DataSet) jalgServices.executeService("joinedLocationTime", params);
            System.out.println("result = " + result.getRow(0).get("result").getValue());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
