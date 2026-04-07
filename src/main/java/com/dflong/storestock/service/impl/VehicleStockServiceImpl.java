package com.dflong.storestock.service.impl;

import com.dflong.storeapi.api.stock.VehicleStock;
import com.dflong.storestock.manager.TimeIntervalStockManager;
import com.dflong.storestock.mapper.VehicleStockMapper;
import com.dflong.storestock.service.VehicleStockService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 车型库存服务实现类
 */
@Service
public class VehicleStockServiceImpl implements VehicleStockService {

    private static final Logger logger = LoggerFactory.getLogger(VehicleStockServiceImpl.class);

    public static final String STOCK_CACHE_PREFIX = "2505:stock:";
    public static final String STOCK_LOCK_PREFIX = "2505:lock:";
    private static final long CACHE_EXPIRE_TIME = 300; // 缓存5分钟

    @Autowired
    TimeIntervalStockManager manager;

    @Autowired
    private VehicleStockMapper vehicleStockMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    @Override
    public boolean createStock(long vehicleModelId, int startTime, int endTime, int addStockNum) {
        RLock lock = redissonClient.getLock(STOCK_LOCK_PREFIX + vehicleModelId);
        try {
            // 尝试获取锁，leaseTime = -1 才有看门狗
            boolean isLocked = lock.tryLock(300, - 1, TimeUnit.MILLISECONDS);
            if (isLocked) {
                VehicleStock vehicleStock = vehicleStockMapper.selectByModelId(vehicleModelId);
                String stockNum = manager.addStock(vehicleStock != null ? vehicleStock.getStockNum() : null, startTime, endTime, addStockNum);
                if (vehicleStock == null) {
                    vehicleStock = new VehicleStock();
                    vehicleStock.setVehicleModelId(vehicleModelId);
                    vehicleStock.setDay(startTime);
                    vehicleStock.setStatus(1);
                }
                vehicleStock.setStockNum(stockNum);

                int result = 0;
                // 开启事务，同时插入删除缓存记录表
                if (vehicleStock.getId() == null) {
                    result = vehicleStockMapper.insert(vehicleStock);
                } else {
                    result = vehicleStockMapper.updateById(vehicleStock);
                }
                if (result > 0) {
                    // 删除缓存或者更新缓存，和扣减逻辑一致
                    String cacheKey = STOCK_CACHE_PREFIX + vehicleStock.getVehicleModelId();
                    redisTemplate.delete(cacheKey);
                    return true;
                }
                // 事务执行成功后，删除缓存记录表
            }
        } catch (Exception e) {
            System.out.println("lock 获取失败，稍后重试");
            e.printStackTrace();
        }  finally {
            // 确保锁被释放，只有持有锁的线程才能释放
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return false;
    }

    @Override
    public boolean stockEnough(long vehicleModelId, int startDay, int endDay, int needStockNum) {
        String stockNum = null; // 库存
        String redisKey = STOCK_LOCK_PREFIX + vehicleModelId;
        String cacheKey = STOCK_CACHE_PREFIX + vehicleModelId;
        // 只要发现有锁，就从DB查询
        if (Boolean.TRUE.equals(redisTemplate.hasKey(redisKey))) {
            stockNum = vehicleStockMapper.selectByModelId(vehicleModelId).getStockNum();
            return manager.isStockEnough(stockNum, startDay, endDay, needStockNum);
        } else {
            long luaResult = runLua(cacheKey, startDay + "", endDay + "", needStockNum + "");
            if (luaResult == 1) {
                return true; // 库存充足
            } else if (luaResult == 0) {
                return false; // 库存不足
            } else {
                // 不存在缓存，加锁更新到redis
                stockNum = refreshCache(vehicleModelId, cacheKey);
                return manager.isStockEnough(stockNum, startDay, endDay, needStockNum);
            }
        }
    }

    @Override
    public boolean deductStock(long vehicleModelId, int startDay, int endDay, int deductNum) {
        RLock lock = redissonClient.getLock(STOCK_LOCK_PREFIX + vehicleModelId);
        try {
            // 尝试获取锁，leaseTime = -1 才有看门狗
            boolean isLocked = lock.tryLock(300, - 1, TimeUnit.MILLISECONDS);
            if (isLocked) {
                // 扣减库存时从DB查询
                VehicleStock vehicleStock = vehicleStockMapper.selectByModelId(vehicleModelId);
                String stockNum = manager.deductStock(vehicleStock.getStockNum(), startDay, endDay, deductNum);
                if (stockNum == null) {
                    return false;
                }
                vehicleStock.setStockNum(stockNum);
                // 开启事务，同时插入删除缓存记录表
                int result = vehicleStockMapper.updateById(vehicleStock);

                if (result > 0) {
                    // 删除缓存或者更新缓存都可以
                    String cacheKey = STOCK_CACHE_PREFIX + vehicleStock.getVehicleModelId();
                    redisTemplate.delete(cacheKey);
                    return true;
                }
                // 事务执行成功后，删除缓存记录表
            }
        } catch (Exception e) {
            logger.error("扣减库存异常, vehicleModelId={}, startDay={}, endDay={}, deductNum={}",
                    vehicleModelId, startDay, endDay, deductNum, e);
        }  finally {
            // 确保锁被释放，只有持有锁的线程才能释放
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return false;
    }

    /**
     * 计算两个日期之间的天数(包含起止日期)
     * 日期格式: yyyyMMdd
     */
    private int calculateDays(Integer startDay, Integer endDay) {
        int startYear = startDay / 10000;
        int startMonth = (startDay % 10000) / 100;
        int startDayOfMonth = startDay % 100;
        
        int endYear = endDay / 10000;
        int endMonth = (endDay % 10000) / 100;
        int endDayOfMonth = endDay % 100;
        
        Calendar start = java.util.Calendar.getInstance();
        start.set(startYear, startMonth - 1, startDayOfMonth);
        
        Calendar end = java.util.Calendar.getInstance();
        end.set(endYear, endMonth - 1, endDayOfMonth);
        
        long diff = end.getTimeInMillis() - start.getTimeInMillis();
        return (int) (diff / (24 * 60 * 60 * 1000)) + 1;
    }

    // - 1 无缓存 0 库存不足 1 库存充足
    private long runLua(String redisKey, Object... args) {
        Object result = null;
        try {
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
            redisScript.setResultType(Long.class);//返回类型是Long
            redisScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("redis/redis_stock.lua")));
            result = redisTemplate.execute(redisScript, Collections.singletonList(redisKey), args);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result == null ? - 1 : (long) result;
    }

    private String refreshCache(long vehicleModelId, String cacheKey) {
        RLock lock = redissonClient.getLock(STOCK_LOCK_PREFIX + vehicleModelId);
        String stockNum = null;
        try {
            boolean isLocked = lock.tryLock(0, - 1, TimeUnit.MILLISECONDS);
            if (isLocked) {
                // 再验证一次redis是否有值，防止重复查询DB
                stockNum = redisTemplate.opsForValue().get(cacheKey);
                if (stockNum != null) {
                    return stockNum;
                }
                VehicleStock vehicleStock = vehicleStockMapper.selectByModelId(vehicleModelId);
                if (vehicleStock != null) {
                    stockNum = vehicleStock.getStockNum();
                    redisTemplate.opsForValue().set(cacheKey, stockNum);
                }
            } else {
                VehicleStock vehicleStock = vehicleStockMapper.selectByModelId(vehicleModelId);
                stockNum = vehicleStock.getStockNum();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return stockNum;
    }
}
