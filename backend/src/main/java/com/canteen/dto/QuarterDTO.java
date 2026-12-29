package com.canteen.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 季度新增/修改请求
 */
@Data
public class QuarterDTO {

    private Long id;

    /** 季度名称 */
    private String name;

    /** 起始周（任意一天，后端自动对齐到周一） */
    private LocalDate startWeekDate;

    /** 结束周（任意一天，后端自动对齐到周一） */
    private LocalDate endWeekDate;

    private String remark;
}
