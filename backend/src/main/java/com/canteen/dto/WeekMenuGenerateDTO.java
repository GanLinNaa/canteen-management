package com.canteen.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 周食谱生成请求
 */
@Data
public class WeekMenuGenerateDTO {

    /** 指定周的周一日期（不传则生成下一周） */
    private LocalDate weekStartDate;
}
