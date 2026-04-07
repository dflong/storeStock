-- 任务重试表
CREATE TABLE IF NOT EXISTS `task_retry` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `task_type` tinyint(4) NOT NULL DEFAULT 0 COMMENT '任务类型：1-库存删除，2-订单删除，3-用户删除，4-其他',
  `key` varchar(512) NOT NULL DEFAULT '' COMMENT '待删除的 Key',
  `retry_count` int(11) NOT NULL DEFAULT 0 COMMENT '重试次数',
  `max_retry_count` int(11) NOT NULL DEFAULT 100 COMMENT '最大重试次数',
  `status` tinyint(4) NOT NULL DEFAULT 0 COMMENT '状态：0-待处理，1-处理中，2-处理成功，3-处理失败',
  `error_message` text COMMENT '错误信息',
  `last_retry_time` datetime DEFAULT NULL COMMENT '最后重试时间',
  `next_retry_time` datetime DEFAULT NULL COMMENT '下次重试时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator` varchar(64) NOT NULL DEFAULT '' COMMENT '创建人',
  `updater` varchar(64) NOT NULL DEFAULT '' COMMENT '更新人',
  PRIMARY KEY (`id`),
  KEY `idx_retry_time_status` (`next_retry_time`, `status`),
  unique KEY `idx_key_task_type` (`key`(128), `task_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Redis删除重试表';