package com.canteen.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 周食谱单元格编辑请求：替换/新增/删除某格菜品
 */
@Data
public class WeekMenuCellDTO {

    /** 周一日期 */
    private LocalDate weekStartDate;

    /** 星期：1~7 */
    private Integer dayOfWeek;

    /** 餐次（早/中/晚） */
    private String mealType;

    /** 类别（荤/半荤/素/汤） */
    private String category;

    /** 目标菜品 ID，为 null 表示删除该格 */
    private Long dishId;
}
