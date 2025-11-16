package com.example.hcrpoints.client;

import com.example.hcrpoints.model.CapturePoint;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ClientCapturePointManager {
    private static final Map<String, CapturePoint> clientCapturePoints = new HashMap<>();
    private static final Gson gson = new Gson();
    private static final Type POINT_MAP_TYPE = new TypeToken<Map<String, CapturePoint>>(){}.getType();
    
    public static Collection<CapturePoint> getAllPoints() {
        return clientCapturePoints.values();
    }
    
    public static CapturePoint getPointByName(String name) {
        return clientCapturePoints.get(name);
    }
    
    // 获取所有据点信息用于HUD显示
    public static Map<String, CapturePoint> getAllPointsMap() {
        return new HashMap<>(clientCapturePoints);
    }
    
    public static void handleSyncPacket(String pointData) {
        try {
            // 解析JSON数据并更新客户端据点信息
            Map<String, CapturePoint> points = gson.fromJson(pointData, POINT_MAP_TYPE);
            
            // 重新创建每个据点的包围盒
            for (CapturePoint point : points.values()) {
                point.recreateBoundingBox();
            }
            
            clientCapturePoints.clear();
            clientCapturePoints.putAll(points);
        } catch (Exception e) {
            System.err.println("Failed to parse capture point data: " + e.getMessage());
            e.printStackTrace();
        }
    }
}