package com.canteen.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 季度内某一周的状态信息
 */
@Data
public class QuarterWeekVO {

    /** 季度内第几周（从 1 开始） */
    private Integer weekNo;

    /** 周一日期 */
    private LocalDate weekStartDate;

    /** 周日日期 */
    private LocalDate weekEndDate;

    /** empty 未生成 / draft 草稿 / published 已发布 */
    private String status;

    /** 菜品数 */
    private Integer dishCount;

    /** 成本合计 */
    private BigDecimal cost;
}
