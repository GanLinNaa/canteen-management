package com.canteen.util;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Excel 导入 - Sheet2 配方明细
 */
@Data
public class MaterialImportRow {

    @ExcelProperty("菜品名称")
    private String dishName;

    @ExcelProperty("材料名称")
    private String materialName;

    @ExcelProperty("用量")
    private BigDecimal quantity;

    @ExcelProperty("单位")
    private String unit;

    @ExcelProperty("单位价格")
    private BigDecimal unitPrice;
}
