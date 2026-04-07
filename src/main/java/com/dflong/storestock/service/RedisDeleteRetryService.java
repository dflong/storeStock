package com.dflong.storestock.service;

/**
 * Redis删除重试服务接口
 */
public interface RedisDeleteRetryService {

    /**
     * 记录Redis删除失败的重试任务
     */
    void recordDeleteFailure(Integer taskType, String key, String errorMessage);

    /**
     * 获取重试记录统计信息
     */
    String getRetryStatistics();
}