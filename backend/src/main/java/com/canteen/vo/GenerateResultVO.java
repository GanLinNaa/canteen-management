package com.canteen.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 周食谱生成结果 VO（含警告信息）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GenerateResultVO {

    /** 生成条数 */
    private int totalCount;

    /** 警告信息（某类别菜品不足等） */
    private java.util.List<String> warnings;
}
