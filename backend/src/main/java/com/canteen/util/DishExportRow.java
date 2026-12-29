package com.canteen.util;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 菜品配方导出模型（只导出有业务意义的列）
 */
@Data
@ColumnWidth(16)
public class DishExportRow {

    @ExcelProperty("材料名称")
    @ColumnWidth(20)
    private String materialName;

    @ExcelProperty("用量")
    private BigDecimal quantity;

    @ExcelProperty("单位")
    @ColumnWidth(8)
    private String unit;

    @ExcelProperty("单位价格(元)")
    private BigDecimal unitPrice;

    @ExcelProperty("小计(元)")
    private BigDecimal amount;
}
