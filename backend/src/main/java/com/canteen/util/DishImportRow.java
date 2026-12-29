package com.canteen.util;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * Excel 导入 - Sheet1 菜品基础信息
 */
@Data
public class DishImportRow {

    @ExcelProperty("菜品名称")
    private String name;

    @ExcelProperty("类别")
    private String category;

    @ExcelProperty("备注")
    private String remark;
}
