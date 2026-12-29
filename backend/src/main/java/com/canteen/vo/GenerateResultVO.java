package com.canteen.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 周食谱生成结果 VO（含警告信息）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GenerateResultVO {

    /** 生成条数 */
    private int totalCount;

    /** 实际生成的周起始日（周一），前端据此自动切换展示的周 */
    private LocalDate weekStartDate;

    /** 警告信息（某类别菜品不足等） */
    private List<String> warnings;
}
