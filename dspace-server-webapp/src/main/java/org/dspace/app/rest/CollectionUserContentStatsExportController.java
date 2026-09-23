package org.dspace.app.rest;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.dspace.app.rest.model.CollectionUserContentStatsRest;
import org.dspace.app.rest.model.CollectionUserContentStatsRest.UserRow;
import org.dspace.app.rest.repository.CollectionUserContentStatsRestRepository;
import org.dspace.app.rest.utils.ContextUtil;
import org.dspace.core.Context;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics/collectionusercontentstats")
public class CollectionUserContentStatsExportController {

    @Autowired
    private CollectionUserContentStatsRestRepository repository;

    @GetMapping("/{collectionId}/export")
    @PreAuthorize("isAuthenticated()")
    public void export(@PathVariable UUID collectionId,
                       HttpServletRequest request,
                       HttpServletResponse response) throws Exception {

        Context context = ContextUtil.obtainCurrentRequestContext();
        CollectionUserContentStatsRest result = repository.findOne(context, collectionId);

        if (result == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("User Stats");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] headers = {"User ID", "Full Name", "Email",
                                 "Submitted Count", "Total Page Count"};
            XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 6000);
            }

            int rowNum = 1;
            for (UserRow user : result.getUsers()) {
                XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(user.getUserId());
                row.createCell(1).setCellValue(user.getFullName());
                row.createCell(2).setCellValue(user.getEmail());
                row.createCell(3).setCellValue(user.getSubmittedCount());
                row.createCell(4).setCellValue(user.getTotalPageCount());
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"collection_user_content_stats.xlsx\"");
            workbook.write(response.getOutputStream());
        }
    }
}
