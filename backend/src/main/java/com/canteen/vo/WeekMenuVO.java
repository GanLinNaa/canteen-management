package com.canteen.vo;

import com.canteen.entity.WeekMenu;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 周食谱明细 VO
 */
@Data
public class WeekMenuVO {

    private Long id;

    private LocalDate weekStartDate;

    private Integer dayOfWeek;

    private String mealType;

    private String category;

    private Long dishId;

    private String dishName;

    /** 菜品价格（冗余，用于成本统计） */
    private BigDecimal price;

    private String status;

    public static WeekMenuVO from(WeekMenu m, BigDecimal price) {
        WeekMenuVO vo = new WeekMenuVO();
        vo.setId(m.getId());
        vo.setWeekStartDate(m.getWeekStartDate());
        vo.setDayOfWeek(m.getDayOfWeek());
        vo.setMealType(m.getMealType());
        vo.setCategory(m.getCategory());
        vo.setDishId(m.getDishId());
        vo.setDishName(m.getDishName());
        vo.setPrice(price);
        vo.setStatus(m.getStatus());
        return vo;
    }
}
