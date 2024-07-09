package com.zb.kl.resource;

import com.zb.kl.functions.JalgUtilsLibrary;
import com.zb.kl.kldtmetadata.metadata.annotations.KLResources;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceResult;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import org.json.JSONObject;
import org.locationtech.jts.io.ParseException;
import org.opengis.referencing.FactoryException;
import org.opengis.referencing.operation.TransformException;

import java.util.List;

@KLResources(name = "JalgServices", description = "Jalg system services")
public class JalgServices extends ResourceModel {

    /**
     * 接近计算：已知两个运动目标，以及其中一个运动目标的轨迹，计算另一个运动目标与其在轨迹上的会合位置以及时间点
     * Trajectory[] coords, Coordinate bStartPt, long bTimeStamp, double bSpeed, double stepSize, double joinedRadius
     *
     * @param coords       预测的轨迹点 包含（经纬度，高度，时间戳，等其他属性信息）
     * @param bStartPt     w方飞行器出发位置点 单位：经纬度
     * @param bTimeStamp   w方飞行器出发时间 单位：秒级时间戳
     * @param bSpeed       w方飞行器出发速度  单位：米/秒
     * @param stepSize     计算时在预测轨迹上采样的间隔距离 单位：米
     * @param joinedRadius 接d距离阈值
     * @return
     * @throws Exception
     */
    @KLServiceDefinition(name = "joinedLocationTime", description = "接近计算：已知两个运动目标，以及其中一个运动目标的轨迹，计算另一个运动目标与其在轨迹上的会合位置以及时间点")
    @KLServiceResult(name = "result", description = "计算两个运动目标在轨迹上的会合位置以及时间点", dataType = "DATASET")
    public DataSet joinedLocationTime(
            @KLServiceParameter(name = "coords", description = "预测的轨迹点 包含（经纬度，高度，时间戳，等其他属性信息）,如：[{X:横坐标,Y:纵坐标,time:时间,alt:高度},{...}]",
                    dataType = "JSON_ARRAY", extraInfos = {"isRequired:true"}) final List<JSONObject> coords,
            @KLServiceParameter(name = "bStartPt", description = "w方飞行器出发位置点 单位：经纬度,如：{x:横坐标,y:纵坐标}",
                    dataType = "JSON", extraInfos = {"isRequired:true"}) final JSONObject bStartPt,
            @KLServiceParameter(name = "bTimeStamp", description = "w方飞行器出发时间 单位：秒级时间戳,如：12333333",
                    dataType = "LONG", extraInfos = {"isRequired:true"}) final Long bTimeStamp,
            @KLServiceParameter(name = "bSpeed", description = "w方飞行器出发速度  单位：米/秒,如：1000.33",
                    dataType = "DOUBLE", extraInfos = {"isRequired:true"}) final Double bSpeed,
            @KLServiceParameter(name = "stepSize", description = "计算时在预测轨迹上采样的间隔距离 单位：米,如：1000.33",
                    dataType = "DOUBLE", extraInfos = {"isRequired:true"}) final Double stepSize,
            @KLServiceParameter(name = "joinedRadius", description = "接d距离阈值,如：5000.33",
                    dataType = "DOUBLE", extraInfos = {"isRequired:true"}) final Double joinedRadius
    ) throws FactoryException, TransformException {

//        JSONArray jaCoords = new JSONArray(coords);

        return JalgUtilsLibrary.joinedLocationTime(coords, bStartPt, bTimeStamp, bSpeed, stepSize, joinedRadius);

    }

    /**
     * 计算不同雷达群扫描漏洞（盲区），并根据推荐雷达设备，给出填补漏洞的建议
     *
     * @param radars                  现有雷达
     * @param ldzbListByZbbhJsonArray 推荐雷达装备列表
     * @param height                  计算高度
     * @return
     */
    @KLServiceDefinition(name = "radarBlindSpotInformation", description = "计算不同雷达群扫描漏洞（盲区），并根据推荐雷达设备，给出填补漏洞的建议")
    @KLServiceResult(name = "result", description = "填补漏洞的建议", dataType = "DATASET")
    public DataSet radarBlindSpotInformation(
            @KLServiceParameter(name = "radars",
                    description = "现有雷达，如：[{name:雷达名称,lon:雷达经度,lat:雷达纬度,radius:雷达探测距离,sightDistanceRadius:雷达视距探测范围}]",
                    dataType = "JSON_ARRAY") final List<JSONObject> radars,
            @KLServiceParameter(name = "ldzbListByZbbhJsonArray",
                    description = "推荐雷达装备列表，如：[{LDPTLX:雷达型号，分地面雷达和机载雷达，FJFW：俯角范围，GC：高程，DKZDZYJL：探测纵深 ，雷达扫描半径，MC：雷达名称}]",
                    dataType = "JSON_ARRAY") final List<JSONObject> ldzbListByZbbhJsonArray,
            @KLServiceParameter(name = "joinedRadius", description = "计算高度,如：123.655", dataType = "STRING") final String height
    ) {

        return JalgUtilsLibrary.getRadarBlindSpotInformation(radars, ldzbListByZbbhJsonArray, height);

    }

    /**
     * 判断目标点是否在目标区域内
     *
     * @param region 目标区域 单位需要与目标点统一（统一为米或者度）
     * @param destPt 目标点位 单位需要与目标区域统一（统一为米或者度）
     * @return
     * @throws ParseException
     */
    @KLServiceDefinition(name = "relation", description = "判断目标点是否在目标区域内")
    @KLServiceResult(name = "result", description = "目标点是否在目标区域内", dataType = "BOOLEAN")
    public Boolean relation(@KLServiceParameter(name = "region", description = "目标区域 单位需要与目标点统一（统一为米或者度）如：POLYGON((20 10, 30 0, 40 10, 30 20, 20 10))", dataType = "STRING") final String region,
                            @KLServiceParameter(name = "destPt", description = "目标点位 单位需要与目标区域统一（统一为米或者度）如：POINT (20.013388 30.715519)", dataType = "STRING") final String destPt) throws ParseException {

        return JalgUtilsLibrary.contained(region, destPt);
    }


}
