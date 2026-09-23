package org.dspace.app.rest;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.dspace.app.rest.model.CollectionItemListRest;
import org.dspace.app.rest.model.CollectionItemListRest.ItemRow;
import org.dspace.app.rest.repository.CollectionItemListRestRepository;
import org.dspace.app.rest.utils.ContextUtil;
import org.dspace.core.Context;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics/collectionitemlist")
public class CollectionItemListExportController {

    @Autowired
    private CollectionItemListRestRepository repository;

    @GetMapping("/{collectionId}/export")
    @PreAuthorize("isAuthenticated()")
    public void export(@PathVariable UUID collectionId,
                       HttpServletRequest request,
                       HttpServletResponse response) throws Exception {

        Context context = ContextUtil.obtainCurrentRequestContext();
        CollectionItemListRest result = repository.findOne(context, collectionId);

        if (result == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            String sheetName = result.getCollectionName() != null ? result.getCollectionName() : "Items";
            XSSFSheet sheet = workbook.createSheet(sheetName.length() > 31 ? sheetName.substring(0, 31) : sheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] headers = {"Item ID", "Handle", "Title", "Status",
                                 "Submission Date", "File Count", "Page Count"};
            XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 6000);
            }

            int rowNum = 1;
            for (ItemRow item : result.getItems()) {
                XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(item.getItemId());
                row.createCell(1).setCellValue(item.getHandle());
                row.createCell(2).setCellValue(item.getTitle());
                row.createCell(3).setCellValue(item.getStatus());
                row.createCell(4).setCellValue(item.getSubmissionDate());
                row.createCell(5).setCellValue(item.getFileCount());
                row.createCell(6).setCellValue(item.getPageCount());
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=\"collection_item_list.xlsx\"");
            workbook.write(response.getOutputStream());
        }
    }
}
