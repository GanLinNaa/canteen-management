package com.canteen.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜品导入结果项
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportResultVO {

    /** 成功导入条数 */
    private int successCount;

    /** 失败条数 */
    private int failCount;

    /** 失败详情（行号 + 原因） */
    private java.util.List<String> failMessages;
}
