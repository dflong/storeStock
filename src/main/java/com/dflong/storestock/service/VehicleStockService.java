package com.dflong.storestock.service;

/**
 * 车型库存服务接口
 */
public interface VehicleStockService {

    /**
     * 添加库存
     */
    boolean createStock(long vehicleModelId, int startTime, int endTime, int stockNum);


    /**
     * 是否有库存
     */
    boolean stockEnough(long vehicleModelId, int startDay, int endDay, int stockNum);

    /**
     * 扣减库存
     */
    boolean deductStock(long vehicleModelId, int startDay, int endDay, int deductNum);
}
