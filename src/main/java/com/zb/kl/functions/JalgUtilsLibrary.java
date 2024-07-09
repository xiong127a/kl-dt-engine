package com.zb.kl.functions;


import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import com.zb.kl.kldtmetadata.types.collections.KVCollection;
import com.zb.kl.kldtskeleton.join.radar.Radar;
import com.zb.kl.kldtskeleton.join.radar.RadarDetect;
import com.zb.kl.kldtskeleton.join.relation.WarnContained;
import com.zb.kl.kldtskeleton.join.trj.JoinedTraj;
import com.zb.kl.kldtskeleton.join.trj.Trajectory;
import com.zb.kl.kldtskeleton.utils.geom.GeoUtil;
import org.json.JSONObject;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.io.ParseException;
import org.opengis.referencing.FactoryException;
import org.opengis.referencing.operation.TransformException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;


//@KLScriptFunctionLibrary(name = "JalgUtils", description = "Jalg utils library.")
public final class JalgUtilsLibrary {


    public static DataSet joinedLocationTime(List<JSONObject> jaCoords, JSONObject joBStartPt, long bTimeStamp, double bSpeed, double stepSize, double joinedRadius) throws FactoryException, TransformException {
        DataSet result = new DataSet();
        KVCollection row = new KVCollection();

        Trajectory[] coords = new Trajectory[jaCoords.size()];
        int i = 0;
        for (JSONObject jo : jaCoords) {
//            JSONObject jo = (JSONObject) o;
            if (jo.has("alt")) {
                coords[i] = new Trajectory(jo.getDouble("X"), jo.getDouble("Y"), jo.getLong("time"), jo.getDouble("alt"));
            } else {
                coords[i] = new Trajectory(jo.getDouble("X"), jo.getDouble("Y"), jo.getLong("time"), 0);
            }
//            coords[i] = new Trajectory(jo.getDouble("X"), jo.getDouble("Y"), jo.getLong("time"), jo.getDouble("alt"));
            i++;
        }
        Coordinate bStartPt = new Coordinate(joBStartPt.getDouble("x"), joBStartPt.getDouble("y"));

        Map<String, String> map = new JoinedTraj().joinedLocationTime(coords, bStartPt, bTimeStamp, bSpeed, stepSize, joinedRadius);
        Set<String> keys = map.keySet();
        for (String s : keys) {
            result.addField(new FieldDefinition(s, DataType.STRING));
        }
//        result.addField(new FieldDefinition("time", DataType.STRING));
//        result.addField(new FieldDefinition("region", DataType.STRING));
//        result.addField(new FieldDefinition("hei", DataType.STRING));

        for (String s : keys) {
            row.put(s, new BasicString(map.get(s)));
        }
//        row.put("time", new BasicString(map.get("time")));
//        row.put("region", new BasicString(map.get("region")));
//        row.put("hei", new BasicString(map.get("hei")));
        result.addRow(row);

        return result;

    }

    public static DataSet getRadarBlindSpotInformation(List<JSONObject> jaRadars, List<JSONObject> ldzbListByZbbhJa, String heightStr) {
        DataSet result = new DataSet();
        KVCollection row = new KVCollection();

        BigDecimal height = new BigDecimal(heightStr);
        ArrayList<Radar> radars = new ArrayList<>();
        for (JSONObject jo : jaRadars) {
            radars.add(new Radar(jo.getDouble("lon"), jo.getDouble("lat"), jo.getDouble("radius"), jo.getString("name"), jo.getDouble("sightDistanceRadius")));
        }
        /*com.alibaba.fastjson.JSONArray ldzbListByZbbhJsonArray = com.alibaba.fastjson.JSONArray.parseArray(ldzbListByZbbhJa.toString());
        for (Object o : ldzbListByZbbhJa) {
            ldzbListByZbbhJsonArray.add(o);
        }*/
        Map<String, String> map = RadarDetect.getRadarBlindSpotInformation(radars, ldzbListByZbbhJa, height);
        Set<String> keys = map.keySet();
        for (String key : keys) {
            result.addField(new FieldDefinition(key, DataType.STRING));
        }
        for (String key : keys) {
            row.put(key, new BasicString(map.get(key)));
        }
        result.addRow(row);

        return result;
    }

    public static Boolean contained(String regionWkt, String destPtWkt) throws ParseException {
        Point destPt = GeoUtil.createPointByWKT(destPtWkt);
        Polygon region = GeoUtil.createPolygonByWKT(regionWkt);
        WarnContained warnContained = new WarnContained();

        return warnContained.contained(region, destPt);
    }

}
