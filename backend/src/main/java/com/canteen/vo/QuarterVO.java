package com.canteen.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 季度 VO（含统计与各周状态）
 */
@Data
public class QuarterVO {

    private Long id;

    private String name;

    private LocalDate startWeekDate;

    private LocalDate endWeekDate;

    private String remark;

    private LocalDateTime createTime;

    /** 季度总周数 */
    private Integer weekCount;

    /** 已发布周数 */
    private Integer publishedWeeks;

    /** 草稿周数 */
    private Integer draftWeeks;

    /** 未生成周数 */
    private Integer emptyWeeks;

    /** 菜品总数 */
    private Integer totalDishes;

    /** 成本合计 */
    private BigDecimal totalCost;

    /** 各周状态明细 */
    private List<QuarterWeekVO> weeks;
}
