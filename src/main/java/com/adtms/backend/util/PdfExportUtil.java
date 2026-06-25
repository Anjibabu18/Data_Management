package com.adtms.backend.util;

import com.adtms.backend.entity.Purchase;
import com.adtms.backend.entity.PurchaseItem;
import com.adtms.backend.entity.Sale;
import com.adtms.backend.entity.SaleItem;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.awt.Color;

public class PdfExportUtil {

    private static String formatAmount(java.math.BigDecimal amount) {
        if (amount == null) return "0.00";
        java.text.DecimalFormat formatter = new java.text.DecimalFormat("##,##,##0.00");
        return formatter.format(amount);
    }

    public static ByteArrayInputStream saleInvoiceToPdf(Sale sale) {
        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            // Font styles
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, Color.DARK_GRAY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            // Title / Header
            try (java.io.InputStream logoStream = PdfExportUtil.class.getResourceAsStream("/logo.png")) {
                if (logoStream != null) {
                    byte[] logoBytes = logoStream.readAllBytes();
                    Image logoImg = Image.getInstance(logoBytes);
                    logoImg.setAlignment(Element.ALIGN_CENTER);
                    logoImg.scaleToFit(120, 60);
                    logoImg.setSpacingAfter(10);
                    document.add(logoImg);
                }
            } catch (Exception e) {
                System.err.println("Could not load logo image for PDF: " + e.getMessage());
            }

            Paragraph title = new Paragraph("ANUSHA BAZAAR", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph gstPara = new Paragraph("GSTIN: 36AIJPN3614J1Z4", boldFont);
            gstPara.setAlignment(Element.ALIGN_CENTER);
            document.add(gstPara);

            Paragraph addressPara = new Paragraph("FCV7+7Q8Rd Number 5, Plot No 11, Laxminagar Colony, Vivekananda Nagar Extension, Kukatpally, Hyderabad, Telangana 500072", normalFont);
            addressPara.setAlignment(Element.ALIGN_CENTER);
            document.add(addressPara);

            Paragraph contactPara = new Paragraph("Contact: 85229 18866", boldFont);
            contactPara.setAlignment(Element.ALIGN_CENTER);
            contactPara.setSpacingAfter(10);
            document.add(contactPara);

            Paragraph subtitle = new Paragraph("SALES INVOICE / RECEIPT", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            // Invoice Details Table
            PdfPTable detailsTable = new PdfPTable(2);
            detailsTable.setWidthPercentage(100);
            detailsTable.setSpacingAfter(15);
            detailsTable.getDefaultCell().setPadding(6);
            detailsTable.getDefaultCell().setBorderColor(new Color(200, 200, 200));

            PdfPCell cell = new PdfPCell(new Paragraph("Invoice Details", boldFont));
            cell.setColspan(2);
            cell.setBackgroundColor(new Color(220, 230, 242));
            cell.setPadding(6);
            cell.setBorderColor(new Color(200, 200, 200));
            detailsTable.addCell(cell);

            detailsTable.addCell(new Paragraph("Invoice Number: " + sale.getInvoiceNumber(), normalFont));
            detailsTable.addCell(new Paragraph("Sale Date: " + sale.getSaleDate().toString(), normalFont));
            detailsTable.addCell(new Paragraph("Customer Name: " + sale.getCustomer().getName(), normalFont));
            detailsTable.addCell(new Paragraph("Customer GST: " + (sale.getCustomer().getGst() != null ? sale.getCustomer().getGst() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Mobile: " + (sale.getCustomer().getMobile() != null ? sale.getCustomer().getMobile() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Email: " + (sale.getCustomer().getEmail() != null ? sale.getCustomer().getEmail() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Payment Mode: " + sale.getPaymentMode(), normalFont));
            detailsTable.addCell(new Paragraph("Status: " + sale.getStatus(), normalFont));

            document.add(detailsTable);

            // Vehicle / Transport Details (only if any field is present)
            boolean hasVehicleInfo = (sale.getVehicleNumber() != null && !sale.getVehicleNumber().isBlank())
                    || (sale.getDriverName() != null && !sale.getDriverName().isBlank())
                    || (sale.getDriverNumber() != null && !sale.getDriverNumber().isBlank());

            if (hasVehicleInfo) {
                PdfPTable vehicleTable = new PdfPTable(2);
                vehicleTable.setWidthPercentage(100);
                vehicleTable.setSpacingAfter(15);
                vehicleTable.getDefaultCell().setPadding(6);
                vehicleTable.getDefaultCell().setBorderColor(new Color(200, 200, 200));

                PdfPCell vHeader = new PdfPCell(new Paragraph("Vehicle / Transport Details", boldFont));
                vHeader.setColspan(2);
                vHeader.setBackgroundColor(new Color(220, 230, 242));
                vHeader.setPadding(6);
                vHeader.setBorderColor(new Color(200, 200, 200));
                vehicleTable.addCell(vHeader);

                vehicleTable.addCell(new Paragraph("Vehicle No.: "
                        + (sale.getVehicleNumber() != null && !sale.getVehicleNumber().isBlank()
                            ? sale.getVehicleNumber() : "N/A"), normalFont));
                vehicleTable.addCell(new Paragraph("Driver Name: "
                        + (sale.getDriverName() != null && !sale.getDriverName().isBlank()
                            ? sale.getDriverName() : "N/A"), normalFont));
                vehicleTable.addCell(new Paragraph("Driver Number: "
                        + (sale.getDriverNumber() != null && !sale.getDriverNumber().isBlank()
                            ? sale.getDriverNumber() : "N/A"), normalFont));
                // Dummy cell to keep the 2-col layout even
                PdfPCell blankCell = new PdfPCell(new Paragraph("", normalFont));
                blankCell.setBorderColor(new Color(200, 200, 200));
                vehicleTable.addCell(blankCell);

                document.add(vehicleTable);
            }

            // Items Table
            PdfPTable itemsTable = new PdfPTable(5);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{1f, 4f, 1.5f, 2f, 2f});
            itemsTable.setSpacingAfter(15);

            // Table Headers (Professional Navy Blue background with White text)
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            String[] headers = {"S.No", "Product Name", "Qty", "Selling Price", "Amount"};
            for (String header : headers) {
                PdfPCell hCell = new PdfPCell(new Paragraph(header, headerFont));
                hCell.setBackgroundColor(new Color(13, 71, 161)); // Dark blue
                hCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                hCell.setPadding(6);
                hCell.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(hCell);
            }

            int count = 1;
            for (SaleItem item : sale.getSaleItems()) {
                PdfPCell cell1 = new PdfPCell(new Paragraph(String.valueOf(count++), normalFont));
                cell1.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell1.setPadding(5);
                cell1.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell1);

                PdfPCell cell2 = new PdfPCell(new Paragraph(item.getProduct().getName() + " (" + item.getProduct().getProductCode() + ")", normalFont));
                cell2.setPadding(5);
                cell2.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell2);

                PdfPCell cell3 = new PdfPCell(new Paragraph(item.getQuantity() + " " + item.getUnit(), normalFont));
                cell3.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell3.setPadding(5);
                cell3.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell3);

                PdfPCell cell4 = new PdfPCell(new Paragraph("₹ " + formatAmount(item.getSellingPrice()), normalFont));
                cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell4.setPadding(5);
                cell4.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell4);

                PdfPCell cell5 = new PdfPCell(new Paragraph("₹ " + formatAmount(item.getAmount()), normalFont));
                cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell5.setPadding(5);
                cell5.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell5);
            }

            document.add(itemsTable);

            // Summary Totals
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(40);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.getDefaultCell().setPadding(6);
            summaryTable.getDefaultCell().setBorderColor(new Color(200, 200, 200));

            summaryTable.addCell(new Paragraph("Subtotal:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(sale.getSubtotal()), normalFont));

            summaryTable.addCell(new Paragraph("Discount:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(sale.getDiscount()), normalFont));

            summaryTable.addCell(new Paragraph("GST Amount:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(sale.getGst()), normalFont));

            summaryTable.addCell(new Paragraph("Transport Charges:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(sale.getTransportCharges()), normalFont));

            summaryTable.addCell(new Paragraph("Grand Total:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(sale.getGrandTotal()), boldFont));

            document.add(summaryTable);

            // Signature Section
            PdfPTable sigTable = new PdfPTable(1);
            sigTable.setWidthPercentage(40);
            sigTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            sigTable.setSpacingBefore(30);

            PdfPCell sigCell = new PdfPCell();
            sigCell.setBorder(Rectangle.NO_BORDER);
            sigCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            
            Paragraph sigCompany = new Paragraph("For ANUSHA BAZAAR\n\n\n\n", boldFont);
            sigCompany.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(sigCompany);
            
            Paragraph sigLine = new Paragraph("_________________________\nAuthorized Signatory", boldFont);
            sigLine.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(sigLine);
            
            sigTable.addCell(sigCell);
            document.add(sigTable);

            // Footer notes
            Paragraph footer = new Paragraph("\n\nThank you for doing business with us!", subtitleFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
        } catch (DocumentException e) {
            e.printStackTrace();
        }

        return new ByteArrayInputStream(out.toByteArray());
    }

    public static ByteArrayInputStream purchaseInvoiceToPdf(Purchase purchase) {
        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, Color.DARK_GRAY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            try (java.io.InputStream logoStream = PdfExportUtil.class.getResourceAsStream("/logo.png")) {
                if (logoStream != null) {
                    byte[] logoBytes = logoStream.readAllBytes();
                    Image logoImg = Image.getInstance(logoBytes);
                    logoImg.setAlignment(Element.ALIGN_CENTER);
                    logoImg.scaleToFit(120, 60);
                    logoImg.setSpacingAfter(10);
                    document.add(logoImg);
                }
            } catch (Exception e) {
                System.err.println("Could not load logo image for PDF: " + e.getMessage());
            }

            Paragraph title = new Paragraph("ANUSHA BAZAAR", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph gstPara = new Paragraph("GSTIN: 36AIJPN3614J1Z4", boldFont);
            gstPara.setAlignment(Element.ALIGN_CENTER);
            document.add(gstPara);

            Paragraph addressPara = new Paragraph("FCV7+7Q8Rd Number 5, Plot No 11, Laxminagar Colony, Vivekananda Nagar Extension, Kukatpally, Hyderabad, Telangana 500072", normalFont);
            addressPara.setAlignment(Element.ALIGN_CENTER);
            document.add(addressPara);

            Paragraph contactPara = new Paragraph("Contact: 85229 18866", boldFont);
            contactPara.setAlignment(Element.ALIGN_CENTER);
            contactPara.setSpacingAfter(10);
            document.add(contactPara);

            Paragraph subtitle = new Paragraph("PURCHASE INVOICE RECORD", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            // Purchase Details Table
            PdfPTable detailsTable = new PdfPTable(2);
            detailsTable.setWidthPercentage(100);
            detailsTable.setSpacingAfter(15);
            detailsTable.getDefaultCell().setPadding(6);
            detailsTable.getDefaultCell().setBorderColor(new Color(200, 200, 200));

            PdfPCell cell = new PdfPCell(new Paragraph("Purchase Details", boldFont));
            cell.setColspan(2);
            cell.setBackgroundColor(new Color(240, 240, 240));
            cell.setPadding(6);
            cell.setBorderColor(new Color(200, 200, 200));
            detailsTable.addCell(cell);

            detailsTable.addCell(new Paragraph("Purchase Number: " + purchase.getPurchaseNumber(), normalFont));
            detailsTable.addCell(new Paragraph("Purchase Date: " + purchase.getPurchaseDate().toString(), normalFont));
            detailsTable.addCell(new Paragraph("Supplier Name: " + purchase.getSupplier().getName(), normalFont));
            detailsTable.addCell(new Paragraph("Supplier GST: " + (purchase.getSupplier().getGst() != null ? purchase.getSupplier().getGst() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Supplier Mobile: " + (purchase.getSupplier().getMobile() != null ? purchase.getSupplier().getMobile() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Supplier Email: " + (purchase.getSupplier().getEmail() != null ? purchase.getSupplier().getEmail() : "N/A"), normalFont));
            detailsTable.addCell(new Paragraph("Payment Mode: " + purchase.getPaymentMode(), normalFont));
            detailsTable.addCell(new Paragraph("Status: " + purchase.getStatus(), normalFont));

            document.add(detailsTable);

            // Items Table
            PdfPTable itemsTable = new PdfPTable(5);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{1f, 4f, 1.5f, 2f, 2f});
            itemsTable.setSpacingAfter(15);

            // Table Headers (Professional Navy Blue background with White text)
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            String[] headers = {"S.No", "Product Name", "Qty", "Purchase Price", "Amount"};
            for (String header : headers) {
                PdfPCell hCell = new PdfPCell(new Paragraph(header, headerFont));
                hCell.setBackgroundColor(new Color(13, 71, 161)); // Dark blue
                hCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                hCell.setPadding(6);
                hCell.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(hCell);
            }

            int count = 1;
            for (PurchaseItem item : purchase.getPurchaseItems()) {
                PdfPCell cell1 = new PdfPCell(new Paragraph(String.valueOf(count++), normalFont));
                cell1.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell1.setPadding(5);
                cell1.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell1);

                PdfPCell cell2 = new PdfPCell(new Paragraph(item.getProduct().getName() + " (" + item.getProduct().getProductCode() + ")", normalFont));
                cell2.setPadding(5);
                cell2.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell2);

                PdfPCell cell3 = new PdfPCell(new Paragraph(item.getQuantity() + " " + item.getUnit(), normalFont));
                cell3.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell3.setPadding(5);
                cell3.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell3);

                PdfPCell cell4 = new PdfPCell(new Paragraph("₹ " + formatAmount(item.getPurchasePrice()), normalFont));
                cell4.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell4.setPadding(5);
                cell4.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell4);

                PdfPCell cell5 = new PdfPCell(new Paragraph("₹ " + formatAmount(item.getAmount()), normalFont));
                cell5.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cell5.setPadding(5);
                cell5.setBorderColor(new Color(200, 200, 200));
                itemsTable.addCell(cell5);
            }

            document.add(itemsTable);

            // Summary Totals
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(40);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.getDefaultCell().setPadding(6);
            summaryTable.getDefaultCell().setBorderColor(new Color(200, 200, 200));

            summaryTable.addCell(new Paragraph("Subtotal:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(purchase.getSubtotal()), normalFont));

            summaryTable.addCell(new Paragraph("Discount:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(purchase.getDiscount()), normalFont));

            summaryTable.addCell(new Paragraph("GST Amount:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(purchase.getGst()), normalFont));

            summaryTable.addCell(new Paragraph("Grand Total:", boldFont));
            summaryTable.addCell(new Paragraph("₹ " + formatAmount(purchase.getGrandTotal()), boldFont));

            document.add(summaryTable);

            // Signature Section
            PdfPTable sigTable = new PdfPTable(1);
            sigTable.setWidthPercentage(40);
            sigTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            sigTable.setSpacingBefore(30);

            PdfPCell sigCell = new PdfPCell();
            sigCell.setBorder(Rectangle.NO_BORDER);
            sigCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            
            Paragraph sigCompany = new Paragraph("For ANUSHA BAZAAR\n\n\n\n", boldFont);
            sigCompany.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(sigCompany);
            
            Paragraph sigLine = new Paragraph("_________________________\nAuthorized Signatory", boldFont);
            sigLine.setAlignment(Element.ALIGN_CENTER);
            sigCell.addElement(sigLine);
            
            sigTable.addCell(sigCell);
            document.add(sigTable);

            document.close();
        } catch (DocumentException e) {
            e.printStackTrace();
        }

        return new ByteArrayInputStream(out.toByteArray());
    }
}
