-- 车型库存表
CREATE TABLE IF NOT EXISTS `vehicle_stock` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键id',
  `vehicle_model_id` bigint(20) NOT NULL DEFAULT 0 COMMENT '车型id',
  `day` int(11) NOT NULL DEFAULT 0 COMMENT '库存开始时间(格式:yyyyMMdd)',
  `stock_num` int(11) NOT NULL DEFAULT 0 COMMENT '库存数量',
  `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '状态:1-正常,2-注销',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator` varchar(64) NOT NULL DEFAULT '' COMMENT '创建人',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater` varchar(64) NOT NULL DEFAULT '' COMMENT '更新人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_model_day` (`vehicle_model_id`, `day`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型库存表';
