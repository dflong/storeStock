package com.dflong.storestock.controller;

import com.dflong.storestock.service.VehicleStockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 车型库存控制器
 */
@RestController
@RequestMapping("/api/vehicle-stock")
public class VehicleStockController {

    @Autowired
    private VehicleStockService vehicleStockService;

    /**
     * 创建库存记录
     */
    @PostMapping("/create")
    public Map<String, Object> createStock(@RequestParam long vehicleModelId, @RequestParam int startTime,
                                           @RequestParam int endTime, @RequestParam int stockNum) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = vehicleStockService.createStock(vehicleModelId, startTime, endTime, stockNum);
            result.put("success", success);
            result.put("message", success ? "创建成功" : "创建失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建异常: " + e.getMessage());
        }
        return result;
    }

    /**
     * 查询所有库存
     */
    @GetMapping("/stock-enough")
    public Map<String, Object> stockEnough(@RequestParam Long vehicleModelId,
                                           @RequestParam Integer startDay,
                                           @RequestParam Integer endDay,
                                           @RequestParam Integer stockNum) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean stockEnough = vehicleStockService.stockEnough(vehicleModelId, startDay, endDay, stockNum);
            result.put("success", true);
            result.put("data", stockEnough);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "查询异常: " + e.getMessage());
        }
        return result;
    }

    /**
     * 扣减库存
     */
    @PostMapping("/deduct")
    public Map<String, Object> deductStock(@RequestParam Long vehicleModelId,
                                           @RequestParam Integer startDay,
                                           @RequestParam Integer endDay,
                                           @RequestParam Integer deductNum) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = vehicleStockService.deductStock(vehicleModelId, startDay, endDay, deductNum);
            result.put("success", success);
            result.put("message", success ? "扣减成功" : "扣减失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "扣减异常: " + e.getMessage());
        }
        return result;
    }
}
