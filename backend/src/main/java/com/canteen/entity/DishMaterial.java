package com.canteen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 配方明细实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dish_material")
public class DishMaterial extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属菜品 ID */
    private Long dishId;

    /** 材料名称 */
    private String materialName;

    /** 用量 */
    private BigDecimal quantity;

    /** 单位（kg/g/个/份/毫升等） */
    private String unit;

    /** 单位价格（元） */
    private BigDecimal unitPrice;

    /** 小计金额 = quantity * unit_price */
    private BigDecimal amount;
}
