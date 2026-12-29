package com.canteen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 周食谱生成规则实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("menu_rule")
public class MenuRule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 餐次（早/中/晚） */
    private String mealType;

    /** 类别（荤/半荤/素/汤） */
    private String category;

    /** 抽取数量 */
    private Integer quantity;
}
