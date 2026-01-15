package com.example.chitapp.util;

import com.example.chitapp.dto.PlanExportDto;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;

public class ExcelUtil {

    public static byte[] generatePlanExcel(PlanExportDto dto) throws Exception {

        Workbook wb = new XSSFWorkbook();

        Sheet planSheet = wb.createSheet("Plan Info");
        Row r = planSheet.createRow(0);
        r.createCell(0).setCellValue("Plan Name");
        r.createCell(1).setCellValue(dto.getPlanName());

        // MEMBERS
        Sheet memberSheet = wb.createSheet("Members");
        int rowIdx = 0;
        Row h = memberSheet.createRow(rowIdx++);
        h.createCell(0).setCellValue("Name");
        h.createCell(1).setCellValue("Phone");
        h.createCell(2).setCellValue("Status");
        h.createCell(3).setCellValue("Lifted");

        for (var m : dto.getMembers()) {
            Row row = memberSheet.createRow(rowIdx++);
            row.createCell(0).setCellValue(m.name());
            row.createCell(1).setCellValue(m.phone());
            row.createCell(2).setCellValue(m.status());
            row.createCell(3).setCellValue(m.hasLifted());
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        wb.close();

        return out.toByteArray();
    }
}
