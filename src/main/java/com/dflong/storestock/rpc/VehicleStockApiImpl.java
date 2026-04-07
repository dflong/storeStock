package com.dflong.storestock.rpc;

import com.dflong.storeapi.api.stock.VehicleStockApi;
import com.dflong.storestock.service.VehicleStockService;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 车型库存Dubbo接口实现
 */
@DubboService
public class VehicleStockApiImpl implements VehicleStockApi {

    private static final Logger logger = LoggerFactory.getLogger(VehicleStockApiImpl.class);

    @Autowired
    private VehicleStockService vehicleStockService;

    @Override
    public boolean deductStock(long vehicleModelId, int startDay, int endDay, int deductNum) {
        logger.info("扣减库存, vehicleModelId={}, startDay={}, endDay={}, deductNum={}",
                vehicleModelId, startDay, endDay, deductNum);

        return vehicleStockService.deductStock(vehicleModelId, startDay, endDay, deductNum);
    }

    @Override
    public boolean releaseStock(long vehicleModelId, int startDay, int endDay, int deductNum) {
        logger.info("释放库存, vehicleModelId={}, startDay={}, endDay={}, deductNum={}",
                vehicleModelId, startDay, endDay, deductNum);

        return vehicleStockService.createStock(vehicleModelId, startDay, endDay, deductNum);
    }

    @Override
    public boolean checkStock(long vehicleModelId, int startDay, int endDay, int requiredNum) {
        logger.info("检查库存, vehicleModelId={}, startDay={}, endDay={}, requiredNum={}", 
                vehicleModelId, startDay, endDay, requiredNum);
        return vehicleStockService.stockEnough(vehicleModelId, startDay, endDay, requiredNum);
    }
}
