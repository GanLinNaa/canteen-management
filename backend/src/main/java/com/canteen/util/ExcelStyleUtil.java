package com.canteen.util;

import com.alibaba.excel.write.handler.context.CellWriteHandlerContext;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.excel.write.style.column.AbstractColumnWidthStyleStrategy;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.VerticalAlignment;

/**
 * Excel 导出公共样式工具：表头浅橙底加粗、内容细边框自动换行、固定列宽
 */
public final class ExcelStyleUtil {

    private ExcelStyleUtil() {
    }

    /**
     * 表头 + 内容样式（内容左对齐、自动换行、细边框）
     */
    public static HorizontalCellStyleStrategy buildStyle() {
        WriteCellStyle headStyle = new WriteCellStyle();
        headStyle.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        headStyle.setFillForegroundColor(IndexedColors.LIGHT_ORANGE.getIndex());
        headStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        headStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        headStyle.setWrapped(true);
        headStyle.setBorderTop(BorderStyle.THIN);
        headStyle.setBorderBottom(BorderStyle.THIN);
        headStyle.setBorderLeft(BorderStyle.THIN);
        headStyle.setBorderRight(BorderStyle.THIN);
        WriteFont headFont = new WriteFont();
        headFont.setBold(true);
        headFont.setFontHeightInPoints((short) 12);
        headStyle.setWriteFont(headFont);

        WriteCellStyle contentStyle = new WriteCellStyle();
        contentStyle.setWrapped(true);
        contentStyle.setHorizontalAlignment(HorizontalAlignment.LEFT);
        contentStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        contentStyle.setBorderTop(BorderStyle.THIN);
        contentStyle.setBorderBottom(BorderStyle.THIN);
        contentStyle.setBorderLeft(BorderStyle.THIN);
        contentStyle.setBorderRight(BorderStyle.THIN);

        return new HorizontalCellStyleStrategy(headStyle, contentStyle);
    }

    /**
     * 固定列宽策略（单位：字符数）
     */
    public static class FixedColumnWidthStrategy extends AbstractColumnWidthStyleStrategy {
        private final int[] widths;

        public FixedColumnWidthStrategy(int[] widths) {
            this.widths = widths;
        }

        @Override
        protected void setColumnWidth(CellWriteHandlerContext context) {
            int col = context.getCell().getColumnIndex();
            if (col < widths.length) {
                context.getWriteSheetHolder().getSheet().setColumnWidth(col, widths[col] * 256);
            }
        }
    }
}
