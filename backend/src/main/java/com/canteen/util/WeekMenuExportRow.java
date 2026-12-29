package com.canteen.util;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 周食谱导出 - 单条明细行
 */
@Data
@ColumnWidth(20)
public class WeekMenuExportRow {

    @ExcelProperty("星期")
    private String dayOfWeek;

    @ExcelProperty("餐次")
    private String mealType;

    @ExcelProperty("类别")
    private String category;

    @ExcelProperty("菜品名称")
    private String dishName;

    @ExcelProperty("成本(元)")
    private BigDecimal price;
}
