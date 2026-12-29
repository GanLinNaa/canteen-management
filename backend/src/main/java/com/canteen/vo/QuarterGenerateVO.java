package com.canteen.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 季度批量生成结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuarterGenerateVO {

    /** 季度总周数 */
    private int weekCount;

    /** 本次生成周数 */
    private int generatedWeeks;

    /** 跳过的已发布周数 */
    private int skippedPublishedWeeks;

    /** 本次生成菜品总条数 */
    private int totalDishes;

    /** 汇总警告（去重） */
    private List<String> warnings;
}
