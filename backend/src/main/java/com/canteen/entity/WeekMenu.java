package com.canteen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 周食谱明细实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("week_menu")
public class WeekMenu extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 本周起始日（周一） */
    private LocalDate weekStartDate;

    /** 星期：1 周一 ~ 7 周日 */
    private Integer dayOfWeek;

    /** 餐次（早/中/晚） */
    private String mealType;

    /** 类别（荤/半荤/素/汤） */
    private String category;

    /** 菜品 ID */
    private Long dishId;

    /** 菜品名称（冗余） */
    private String dishName;

    /** 状态：draft 草稿 / published 已发布 */
    private String status;
}
