package com.dflong.storestock.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.dflong.storeapi.api.stock.VehicleStock;
import java.util.List;

/**
 * 车型库存Mapper接口
 */
@Mapper
public interface VehicleStockMapper {

    /**
     * 插入库存记录
     *
     * @param vehicleStock 库存信息
     * @return 影响行数
     */
    int insert(VehicleStock vehicleStock);

    /**
     * 根据主键更新库存
     *
     * @param vehicleStock 库存信息
     * @return 影响行数
     */
    int updateById(VehicleStock vehicleStock);

    /**
     * 根据主键查询
     *
     * @param id 主键id
     * @return 库存信息
     */
    VehicleStock selectById(@Param("id") Long id);

    /**
     * 根据车型ID和日期查询库存
     *
     * @param vehicleModelId 车型ID
     * @return 库存信息
     */
    VehicleStock selectByModelId(@Param("vehicleModelId") Long vehicleModelId);

    /**
     * 扣减库存(使用乐观锁)
     *
     * @param id        库存ID
     * @param deductNum 扣减数量
     * @return 影响行数
     */
    int deductStock(@Param("id") Long id, @Param("deductNum") Integer deductNum);


    /**
     * 查询所有库存
     *
     * @return 库存列表
     */
    List<VehicleStock> selectAll();
}
