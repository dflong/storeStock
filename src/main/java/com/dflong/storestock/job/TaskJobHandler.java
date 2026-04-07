package com.dflong.storestock.job;

import com.dflong.storestock.api.RedisDeleteRetry;
import com.dflong.storestock.mapper.RedisDeleteRetryMapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 任务处理器
 */
@Component
public class TaskJobHandler {

    private static final Logger logger = LoggerFactory.getLogger(TaskJobHandler.class);

    @Autowired
    private RedisDeleteRetryMapper redisDeleteRetryMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * Redis删除重试任务
     * 执行频率：每分钟执行一次
     */
    @XxlJob("redisDeleteRetryJobHandler")
    public void redisDeleteRetryJobHandler() throws Exception {
        XxlJobHelper.log("开始执行Redis删除重试任务...");
        
        try {
            // 查询待处理的重试记录，每次最多处理100条
            List<RedisDeleteRetry> pendingRecords = redisDeleteRetryMapper.selectPendingRecords(100);
            
            if (pendingRecords.isEmpty()) {
                XxlJobHelper.log("未发现待处理的Redis删除重试记录");
                return;
            }
            
            XxlJobHelper.log("发现 {} 条待处理的Redis删除重试记录", pendingRecords.size());
            
            int successCount = 0;
            int failureCount = 0;
            
            for (RedisDeleteRetry record : pendingRecords) {
                try {
                    // 更新记录状态为处理中
                    redisDeleteRetryMapper.updateStatusToProcessing(record.getId(), "XXL-JOB");
                    
                    // 执行Redis删除操作
                    Boolean deleteResult = redisTemplate.delete(record.getKey());
                    
                    if (Boolean.TRUE.equals(deleteResult) || !redisTemplate.hasKey(record.getKey())) {
                        // 删除成功，更新状态为成功
                        redisDeleteRetryMapper.updateToSuccess(record.getId(), "XXL-JOB");
                        successCount ++;
                        XxlJobHelper.log("成功删除Redis Key: {}, 记录ID: {}", record.getKey(), record.getId());
                    } else {
                        // 删除失败，更新状态为失败并记录错误信息
                        String errorMessage = "Redis Key不存在或删除失败: " + record.getKey();
                        Date nextRetryTime = calculateNextRetryTime(record.getRetryCount() + 1);
                        redisDeleteRetryMapper.updateToFailure(record.getId(), errorMessage, nextRetryTime, "XXL-JOB");
                        failureCount ++;
                        XxlJobHelper.log("删除Redis Key失败: {}, 记录ID: {}", record.getKey(), record.getId());
                    }
                    
                } catch (Exception e) {
                    // 处理过程中发生异常
                    String errorMessage = "处理异常: " + e.getMessage();
                    Date nextRetryTime = calculateNextRetryTime(record.getRetryCount() + 1);
                    redisDeleteRetryMapper.updateToFailure(record.getId(), errorMessage, nextRetryTime, "XXL-JOB");
                    failureCount++;
                    XxlJobHelper.log("处理记录ID: {} 时发生异常: {}", record.getId(), e.getMessage());
                    logger.error("处理Redis删除重试记录异常, 记录ID: " + record.getId(), e);
                }
            }
            
            // 清理已成功的记录
            int deletedCount = redisDeleteRetryMapper.deleteSuccessRecords();
            
            XxlJobHelper.log("Redis删除重试任务执行完成: 成功 {} 条, 失败 {} 条, 清理成功记录 {} 条", 
                    successCount, failureCount, deletedCount);
                    
        } catch (Exception e) {
            XxlJobHelper.log("Redis删除重试任务执行失败: " + e.getMessage());
            logger.error("Redis删除重试任务执行失败", e);
            throw e;
        }
    }

    /**
     * 计算下次重试时间（指数退避策略）
     */
    private Date calculateNextRetryTime(int retryCount) {
        long delay = (long) Math.pow(2, retryCount) * 1000; // 2^retryCount 秒
        return new Date(System.currentTimeMillis() + delay);
    }
}