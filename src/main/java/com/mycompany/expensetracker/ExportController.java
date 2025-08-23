package com.mycompany.expensetracker;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Row;
// Remove import of org.apache.poi.ss.usermodel.Font to avoid conflict
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

@Controller
public class ExportController {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    private static final DateTimeFormatter CSV_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Export transactions as CSV
    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        List<Transaction> transactions = transactionRepository.findByUser(user);

        StringBuilder sb = new StringBuilder();
        sb.append("Description,Amount,Date,Type,Category\n");

        for (Transaction t : transactions) {
            String desc = t.getDescription() != null ? t.getDescription().replace("\"", "\"\"") : "";
            String categoryName = t.getCategory() != null && t.getCategory().getName() != null
                    ? t.getCategory().getName().replace("\"", "\"\"") : "";
            String dateStr = t.getTransactionDate() != null ? t.getTransactionDate().format(CSV_DATE_FORMATTER) : "";

            sb.append("\"").append(desc).append("\",");
            sb.append(t.getAmount() != null ? t.getAmount() : "").append(",");
            sb.append("\"").append(dateStr).append("\",");
            sb.append(t.getType() != null ? t.getType() : "").append(",");
            sb.append("\"").append(categoryName).append("\"\n");
        }

        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=transactions.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(data);
    }

    // Export transactions as PDF
    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        List<Transaction> transactions = transactionRepository.findByUser(user);

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            com.itextpdf.text.Font fontHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD);
            fontHeader.setSize(14);
            Paragraph title = new Paragraph("Transaction History", fontHeader);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new int[]{4, 2, 3, 2, 3});

            Stream.of("Description", "Amount", "Date", "Type", "Category")
                    .forEach(headerTitle -> {
                        PdfPCell header = new PdfPCell();
                        header.setBackgroundColor(BaseColor.LIGHT_GRAY);
                        header.setPhrase(new Phrase(headerTitle, fontHeader));
                        table.addCell(header);
                    });

            DateTimeFormatter pdfDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            for (Transaction t : transactions) {
                table.addCell(t.getDescription() != null ? t.getDescription() : "");
                table.addCell(t.getAmount() != null ? t.getAmount().toString() : "");
                table.addCell(t.getTransactionDate() != null ? pdfDateFormatter.format(t.getTransactionDate()) : "");
                table.addCell(t.getType() != null ? t.getType() : "");
                table.addCell(t.getCategory() != null && t.getCategory().getName() != null ? t.getCategory().getName() : "");
            }

            document.add(table);
            document.close();

        } catch (DocumentException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }

        byte[] data = out.toByteArray();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=transactions.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }

    // Export transactions as Excel XLSX file using Apache POI
    @GetMapping("/export/xlsx")
    public ResponseEntity<byte[]> exportXlsx(Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        List<Transaction> transactions = transactionRepository.findByUser(user);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Transactions");

            // Fully qualified Apache POI Font to avoid ambiguity
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 12);

            org.apache.poi.ss.usermodel.CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);

            // Create header row
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            String[] columns = {"Description", "Amount", "Date", "Type", "Category"};

            for (int i = 0; i < columns.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            // Date cell style
            org.apache.poi.ss.usermodel.CellStyle dateCellStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.CreationHelper createHelper = workbook.getCreationHelper();
            short dateFormat = createHelper.createDataFormat().getFormat("yyyy-mm-dd");
            dateCellStyle.setDataFormat(dateFormat);

            // Fill data rows
            int rowNum = 1;
            for (Transaction t : transactions) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(t.getDescription() != null ? t.getDescription() : "");
                if (t.getAmount() != null) {
                    row.createCell(1).setCellValue(t.getAmount().doubleValue());
                } else {
                    row.createCell(1).setCellValue("");
                }

                org.apache.poi.ss.usermodel.Cell dateCell = row.createCell(2);
                if (t.getTransactionDate() != null) {
                    dateCell.setCellValue(java.sql.Date.valueOf(t.getTransactionDate()));
                    dateCell.setCellStyle(dateCellStyle);
                } else {
                    dateCell.setCellValue("");
                }

                row.createCell(3).setCellValue(t.getType() != null ? t.getType() : "");
                row.createCell(4).setCellValue(t.getCategory() != null && t.getCategory().getName() != null ? t.getCategory().getName() : "");
            }

            // Autosize columns
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=transactions.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
