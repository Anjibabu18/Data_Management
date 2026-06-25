package com.adtms.backend.util;

import com.adtms.backend.entity.Purchase;
import com.adtms.backend.entity.Sale;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

public class ExcelExportUtil {

    public static ByteArrayInputStream purchasesToExcel(List<Purchase> purchases) throws IOException {
        String[] columns = {"ID", "Purchase Number", "Date", "Supplier", "Subtotal", "Discount", "GST", "Grand Total", "Payment Mode", "Status"};
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Purchases Report");

            // Header Font & Style
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerCellStyle.setAlignment(HorizontalAlignment.CENTER);

            // Row for Header
            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerCellStyle);
            }

            // Cell Styles for Data
            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("yyyy-mm-dd"));

            int rowIdx = 1;
            for (Purchase purchase : purchases) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(purchase.getId());
                row.createCell(1).setCellValue(purchase.getPurchaseNumber());
                
                Cell dateCell = row.createCell(2);
                dateCell.setCellValue(purchase.getPurchaseDate().toString());
                
                row.createCell(3).setCellValue(purchase.getSupplier().getName());
                row.createCell(4).setCellValue(purchase.getSubtotal().doubleValue());
                row.createCell(5).setCellValue(purchase.getDiscount().doubleValue());
                row.createCell(6).setCellValue(purchase.getGst().doubleValue());
                row.createCell(7).setCellValue(purchase.getGrandTotal().doubleValue());
                row.createCell(8).setCellValue(purchase.getPaymentMode());
                row.createCell(9).setCellValue(purchase.getStatus());
            }

            for (int col = 0; col < columns.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    public static ByteArrayInputStream salesToExcel(List<Sale> sales) throws IOException {
        String[] columns = {"ID", "Invoice Number", "Date", "Customer", "Subtotal", "Discount", "GST", "Transport Charges", "Grand Total", "Payment Mode", "Status"};
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sales Report");

            // Header Style
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerCellStyle.setAlignment(HorizontalAlignment.CENTER);

            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;
            for (Sale sale : sales) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(sale.getId());
                row.createCell(1).setCellValue(sale.getInvoiceNumber());
                row.createCell(2).setCellValue(sale.getSaleDate().toString());
                row.createCell(3).setCellValue(sale.getCustomer().getName());
                row.createCell(4).setCellValue(sale.getSubtotal().doubleValue());
                row.createCell(5).setCellValue(sale.getDiscount().doubleValue());
                row.createCell(6).setCellValue(sale.getGst().doubleValue());
                row.createCell(7).setCellValue(sale.getTransportCharges() != null ? sale.getTransportCharges().doubleValue() : 0.0);
                row.createCell(8).setCellValue(sale.getGrandTotal().doubleValue());
                row.createCell(9).setCellValue(sale.getPaymentMode());
                row.createCell(10).setCellValue(sale.getStatus());
            }

            for (int col = 0; col < columns.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }
}
