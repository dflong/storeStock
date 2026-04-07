package com.dflong.storestock.mapper;

import com.dflong.storestock.api.RedisDeleteRetry;
import org.apache.ibatis.annotations.*;

import java.util.Date;
import java.util.List;

/**
 * Redis删除重试Mapper接口
 */
@Mapper
public interface RedisDeleteRetryMapper {

    /**
     * 插入重试记录
     */
    @Insert("INSERT INTO task_retry (task_type, key, retry_count, max_retry_count, " +
            "status, error_message, last_retry_time, next_retry_time, creator, updater) " +
            "VALUES (#{taskType}, #{key}, #{retryCount}, #{maxRetryCount}, " +
            "#{status}, #{errorMessage}, #{lastRetryTime}, #{nextRetryTime}, #{creator}, #{updater})")
    int insert(RedisDeleteRetry redisDeleteRetry);

    /**
     * 查询待处理的重试记录
     */
    @Select("SELECT * FROM task_retry " +
            "WHERE status IN (0, 3) " + // 待处理或失败
            "AND retry_count < max_retry_count " + // 未达到最大重试次数
            "AND (next_retry_time IS NULL OR next_retry_time <= NOW()) " + // 到达下次重试时间
            "ORDER BY create_time ASC " +
            "LIMIT #{limit} ")
    List<RedisDeleteRetry> selectPendingRecords(@Param("limit") int limit);

    /**
     * 更新记录状态为处理中
     */
    @Update("UPDATE task_retry SET status = 1, updater = #{updater}, update_time = NOW() WHERE id = #{id}")
    int updateStatusToProcessing(@Param("id") Long id, @Param("updater") String updater);

    /**
     * 更新重试记录为成功状态
     */
    @Update("UPDATE task_retry SET status = 2, retry_count = retry_count + 1, " +
            "last_retry_time = NOW(), updater = #{updater}, update_time = NOW() " +
            "WHERE id = #{id}")
    int updateToSuccess(@Param("id") Long id, @Param("updater") String updater);

    /**
     * 更新重试记录为失败状态
     */
    @Update("UPDATE task_retry SET status = 3, retry_count = retry_count + 1, " +
            "error_message = #{errorMessage}, last_retry_time = NOW(), " +
            "next_retry_time = #{nextRetryTime}, updater = #{updater}, update_time = NOW() " +
            "WHERE id = #{id}")
    int updateToFailure(@Param("id") Long id, @Param("errorMessage") String errorMessage, 
                       @Param("nextRetryTime") Date nextRetryTime, @Param("updater") String updater);

    /**
     * 删除已成功的记录
     */
    @Delete("DELETE FROM task_retry WHERE status = 2")
    int deleteSuccessRecords();

    /**
     * 根据ID查询记录
     */
    @Select("SELECT * FROM task_retry WHERE id = #{id}")
    RedisDeleteRetry selectById(@Param("id") Long id);

    /**
     * 统计各状态记录数量
     */
    @Select("SELECT status, COUNT(*) as count FROM task_retry GROUP BY status")
    List<StatusCount> countByStatus();

    class StatusCount {
        private Integer status;
        private Long count;

        // getter和setter
        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }
        public Long getCount() { return count; }
        public void setCount(Long count) { this.count = count; }
    }
}