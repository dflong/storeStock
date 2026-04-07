package com.dflong.storestock.service.impl;


import com.dflong.storestock.api.RedisDeleteRetry;
import com.dflong.storestock.mapper.RedisDeleteRetryMapper;
import com.dflong.storestock.service.RedisDeleteRetryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * Redis删除重试服务实现类
 */
@Service
public class RedisDeleteRetryServiceImpl implements RedisDeleteRetryService {

    private static final Logger logger = LoggerFactory.getLogger(RedisDeleteRetryServiceImpl.class);

    @Autowired
    private RedisDeleteRetryMapper redisDeleteRetryMapper;

    @Override
    public void recordDeleteFailure(Integer taskType, String key, String errorMessage) {
        try {
            RedisDeleteRetry retryRecord = new RedisDeleteRetry();
            retryRecord.setTaskType(taskType);
            retryRecord.setKey(key);
            retryRecord.setErrorMessage(errorMessage);
            retryRecord.setCreator("system");
            retryRecord.setUpdater("system");
            retryRecord.setNextRetryTime(new Date()); // 立即重试
            
            redisDeleteRetryMapper.insert(retryRecord);
            
            logger.info("记录Redis删除失败重试任务: taskType={}, key={}, error={}", 
                    taskType, key, errorMessage);
                    
        } catch (Exception e) {
            logger.error("记录Redis删除失败重试任务异常: key={}", key, e);
        }
    }

    @Override
    public String getRetryStatistics() {
        try {
            List<RedisDeleteRetryMapper.StatusCount> statusCounts = redisDeleteRetryMapper.countByStatus();
            
            StringBuilder statistics = new StringBuilder();
            statistics.append("Redis删除重试统计:\n");
            
            for (RedisDeleteRetryMapper.StatusCount statusCount : statusCounts) {
                String statusName = getStatusName(statusCount.getStatus());
                statistics.append(String.format("  %s: %d条\n", statusName, statusCount.getCount()));
            }
            
            return statistics.toString();
            
        } catch (Exception e) {
            logger.error("获取Redis删除重试统计信息异常", e);
            return "获取统计信息失败: " + e.getMessage();
        }
    }

    /**
     * 根据状态码获取状态名称
     */
    private String getStatusName(Integer status) {
        if (status == null) return "未知";
        
        switch (status) {
            case 0: return "待处理";
            case 1: return "处理中";
            case 2: return "处理成功";
            case 3: return "处理失败";
            default: return "未知(" + status + ")";
        }
    }
}