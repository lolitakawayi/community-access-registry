package com.community.registry.common.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Excel 导出公共工具（阶段一地基公共组件，对应集成点 I6）。
 * 以 .xlsx（POI）输出查询结果，供 B3（牟山松）在 R4-2「三种查询每次导出一个 Excel 文件」中对接。
 */
public final class ExcelExportUtil {

    private ExcelExportUtil() {
    }

    /**
     * 将表头 + 行数据导出为 .xlsx 并写入输出流。
     *
     * @param sheetName 工作表名
     * @param headers   表头列名
     * @param rows      数据行（每行与 headers 等长）
     * @param out       输出流（调用方负责关闭，通常为 HttpServletResponse.getOutputStream()）
     */
    public static void export(String sheetName, List<String> headers, List<List<Object>> rows,
                              OutputStream out) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(sheetName == null || sheetName.isEmpty() ? "查询结果" : sheetName);

            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }

            if (rows != null) {
                for (int r = 0; r < rows.size(); r++) {
                    Row row = sheet.createRow(r + 1);
                    List<Object> values = rows.get(r);
                    for (int c = 0; c < values.size(); c++) {
                        Object v = c < values.size() ? values.get(c) : null;
                        row.createCell(c).setCellValue(v == null ? "" : String.valueOf(v));
                    }
                }
            }

            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }

            wb.write(out);
        }
    }
}