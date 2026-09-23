package org.dspace.app.rest;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.dspace.app.rest.model.CollectionContentStatsRest;
import org.dspace.app.rest.repository.CollectionContentStatsRestRepository;
import org.dspace.app.rest.utils.ContextUtil;
import org.dspace.core.Context;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics/collectioncontentstats")
public class CollectionContentStatsExportController {

    @Autowired
    private CollectionContentStatsRestRepository repository;

    @GetMapping("/{collectionId}/export")
    @PreAuthorize("isAuthenticated()")
    public void export(@PathVariable UUID collectionId,
                       HttpServletRequest request,
                       HttpServletResponse response) throws Exception {

        Context context = ContextUtil.obtainCurrentRequestContext();
        CollectionContentStatsRest stats = repository.findOne(context, collectionId);

        if (stats == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            String sheetName = stats.getCollectionName() != null ? stats.getCollectionName() : "Stats";
            XSSFSheet sheet = workbook.createSheet(sheetName.length() > 31 ? sheetName.substring(0, 31) : sheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] headers = {"Collection ID", "Collection Name", "Archived Count",
                                 "Workflow Count", "Total Items", "Total Page Count"};
            XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 6000);
            }

            XSSFRow dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue(stats.getCollectionId());
            dataRow.createCell(1).setCellValue(stats.getCollectionName());
            dataRow.createCell(2).setCellValue(stats.getArchivedCount());
            dataRow.createCell(3).setCellValue(stats.getWorkflowCount());
            dataRow.createCell(4).setCellValue(stats.getTotalItems());
            dataRow.createCell(5).setCellValue(stats.getTotalPageCount());

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=\"collection_content_stats.xlsx\"");
            workbook.write(response.getOutputStream());
        }
    }
}
