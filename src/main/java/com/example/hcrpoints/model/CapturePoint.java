package com.example.hcrpoints.model;

import com.google.gson.annotations.SerializedName;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public class CapturePoint {
    @SerializedName("name")
    private String name; // A, B, C
    
    @SerializedName("pos1")
    private BlockPos pos1;
    
    @SerializedName("pos2")
    private BlockPos pos2;
    
    private transient AABB boundingBox;
    
    @SerializedName("owner")
    private String owner; // 玩家名称，null表示中立
    
    @SerializedName("captureProgress")
    private int captureProgress; // 0-100
    
    @SerializedName("state")
    private CaptureState state; // 中立、争夺中、已占领

    public CapturePoint(String name, BlockPos pos1, BlockPos pos2) {
        this.name = name;
        this.pos1 = pos1;
        this.pos2 = pos2;
        
        // 创建包围盒
        this.boundingBox = new AABB(
            Math.min(pos1.getX(), pos2.getX()),
            Math.min(pos1.getY(), pos2.getY()),
            Math.min(pos1.getZ(), pos2.getZ()),
            Math.max(pos1.getX(), pos2.getX()) + 1,
            Math.max(pos1.getY(), pos2.getY()) + 1,
            Math.max(pos1.getZ(), pos2.getZ()) + 1
        );
        
        this.owner = null;
        this.captureProgress = 0;
        this.state = CaptureState.NEUTRAL;
    }

    public String getName() {
        return name;
    }

    public BlockPos getPos1() {
        return pos1;
    }

    public BlockPos getPos2() {
        return pos2;
    }

    public AABB getBoundingBox() {
        return boundingBox;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public int getCaptureProgress() {
        return captureProgress;
    }

    public void setCaptureProgress(int captureProgress) {
        this.captureProgress = captureProgress;
    }

    public CaptureState getState() {
        return state;
    }

    public void setState(CaptureState state) {
        this.state = state;
    }

    public boolean isInside(BlockPos pos) {
        return boundingBox.contains(pos.getX(), pos.getY(), pos.getZ());
    }

    // 用于反序列化后重新创建包围盒
    public void recreateBoundingBox() {
        if (pos1 != null && pos2 != null) {
            this.boundingBox = new AABB(
                Math.min(pos1.getX(), pos2.getX()),
                Math.min(pos1.getY(), pos2.getY()),
                Math.min(pos1.getZ(), pos2.getZ()),
                Math.max(pos1.getX(), pos2.getX()) + 1,
                Math.max(pos1.getY(), pos2.getY()) + 1,
                Math.max(pos1.getZ(), pos2.getZ()) + 1
            );
        }
    }

    public enum CaptureState {
        NEUTRAL,        // 中立
        CONTESTED,      // 争夺中
        CAPTURED        // 已占领
    }
}