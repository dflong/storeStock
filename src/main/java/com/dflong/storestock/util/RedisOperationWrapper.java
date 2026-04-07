package com.dflong.storestock.util;

import com.dflong.storestock.service.RedisDeleteRetryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis操作包装器，自动处理删除失败的重试逻辑
 */
@Component
public class RedisOperationWrapper {

    private static final Logger logger = LoggerFactory.getLogger(RedisOperationWrapper.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RedisDeleteRetryService redisDeleteRetryService;


    /**
     * 安全的Redis删除操作，失败时自动记录重试任务
     */
    public boolean safeDelete(Integer taskType, String key) {
        try {
            Boolean result = redisTemplate.delete(key);
            
            if (Boolean.TRUE.equals(result)) {
                logger.debug("Redis删除成功: key={}", key);
                return true;
            } else {
                // 删除失败，记录重试任务
                String errorMessage = "Redis Key不存在或删除失败: " + key;
                redisDeleteRetryService.recordDeleteFailure(taskType, key, errorMessage);
                logger.warn("Redis删除失败，已记录重试任务: key={}", key);
                return false;
            }
            
        } catch (Exception e) {
            // 删除操作异常，记录重试任务
            String errorMessage = "Redis删除异常: " + e.getMessage();
            redisDeleteRetryService.recordDeleteFailure(taskType, key, errorMessage);
            logger.error("Redis删除异常，已记录重试任务: key={}", key, e);
            return false;
        }
    }

}