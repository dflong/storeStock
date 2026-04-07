package com.dflong.storestock.api;

import java.io.Serializable;
import java.util.Date;

/**
 * Redis删除重试实体类
 */
public class RedisDeleteRetry implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 任务类型：1-库存删除，2-订单删除，3-用户删除，4-其他
     */
    private Integer taskType;

    /**
     * 待删除的 Key
     */
    private String key;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetryCount;

    /**
     * 状态：0-待处理，1-处理中，2-处理成功，3-处理失败
     */
    private Integer status;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 最后重试时间
     */
    private Date lastRetryTime;

    /**
     * 下次重试时间
     */
    private Date nextRetryTime;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 更新人
     */
    private String updater;

    // 状态常量
    public static final Integer STATUS_PENDING = 0; // 待处理
    public static final Integer STATUS_PROCESSING = 1; // 处理中
    public static final Integer STATUS_SUCCESS = 2; // 处理成功
    public static final Integer STATUS_FAILED = 3; // 处理失败

    // 默认最大重试次数
    public static final Integer DEFAULT_MAX_RETRY_COUNT = 100;

    public RedisDeleteRetry() {
        this.retryCount = 0;
        this.maxRetryCount = DEFAULT_MAX_RETRY_COUNT;
        this.status = STATUS_PENDING;
    }

    // getter和setter方法
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getTaskType() {
        return taskType;
    }

    public void setTaskType(Integer taskType) {
        this.taskType = taskType;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public Integer getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(Integer maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getLastRetryTime() {
        return lastRetryTime;
    }

    public void setLastRetryTime(Date lastRetryTime) {
        this.lastRetryTime = lastRetryTime;
    }

    public Date getNextRetryTime() {
        return nextRetryTime;
    }

    public void setNextRetryTime(Date nextRetryTime) {
        this.nextRetryTime = nextRetryTime;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }

    public String getUpdater() {
        return updater;
    }

    public void setUpdater(String updater) {
        this.updater = updater;
    }

    /**
     * 判断是否可以重试
     */
    public boolean canRetry() {
        return this.status.equals(STATUS_PENDING) || 
               this.status.equals(STATUS_FAILED) && 
               this.retryCount < this.maxRetryCount;
    }

    /**
     * 增加重试次数
     */
    public void incrementRetryCount() {
        this.retryCount++;
        this.lastRetryTime = new Date();
        // 设置下次重试时间（指数退避策略）
        long delay = (long) Math.pow(2, this.retryCount) * 1000; // 2^retryCount 秒
        this.nextRetryTime = new Date(System.currentTimeMillis() + delay);
    }

    @Override
    public String toString() {
        return "RedisDeleteRetry{" +
                "id=" + id +
                ", taskType=" + taskType +
                ", key='" + key + '\'' +
                ", retryCount=" + retryCount +
                ", maxRetryCount=" + maxRetryCount +
                ", status=" + status +
                ", errorMessage='" + errorMessage + '\'' +
                ", lastRetryTime=" + lastRetryTime +
                ", nextRetryTime=" + nextRetryTime +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                ", creator='" + creator + '\'' +
                ", updater='" + updater + '\'' +
                '}';
    }
}