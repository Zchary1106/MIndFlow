package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.DocumentExtractService;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 文档文本提取服务实现
 * 支持 PDF、Word (doc/docx)、Excel (xls/xlsx)、TXT 等格式
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
public class DocumentExtractServiceImpl implements DocumentExtractService {

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "txt", "md", "csv", "json", "xml"
    );

    private static final Set<String> SUPPORTED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/plain",
            "text/markdown",
            "text/csv",
            "application/json",
            "application/xml",
            "text/xml"
    );

    @Override
    public String extractText(InputStream inputStream, String fileName, String contentType) {
        ExtractionResult result = extractWithDetails(inputStream, fileName, contentType);
        return result.success() ? result.text() : "";
    }

    @Override
    public boolean isSupported(String fileName, String contentType) {
        String extension = getFileExtension(fileName).toLowerCase();
        return SUPPORTED_EXTENSIONS.contains(extension) || 
               SUPPORTED_CONTENT_TYPES.contains(contentType);
    }

    @Override
    public ExtractionResult extractWithDetails(InputStream inputStream, String fileName, String contentType) {
        String extension = getFileExtension(fileName).toLowerCase();
        
        try {
            // 先将输入流读入字节数组，因为某些解析器需要多次读取
            byte[] bytes = inputStream.readAllBytes();
            
            return switch (extension) {
                case "pdf" -> extractFromPdf(new ByteArrayInputStream(bytes));
                case "doc" -> extractFromDoc(new ByteArrayInputStream(bytes));
                case "docx" -> extractFromDocx(new ByteArrayInputStream(bytes));
                case "xls" -> extractFromXls(new ByteArrayInputStream(bytes));
                case "xlsx" -> extractFromXlsx(new ByteArrayInputStream(bytes));
                case "txt", "md", "csv", "json", "xml" -> extractFromText(new ByteArrayInputStream(bytes));
                default -> {
                    // 尝试根据 content type 判断
                    if (contentType != null) {
                        if (contentType.contains("pdf")) {
                            yield extractFromPdf(new ByteArrayInputStream(bytes));
                        } else if (contentType.contains("word") || contentType.contains("msword")) {
                            yield extractFromDocx(new ByteArrayInputStream(bytes));
                        } else if (contentType.contains("excel") || contentType.contains("spreadsheet")) {
                            yield extractFromXlsx(new ByteArrayInputStream(bytes));
                        } else if (contentType.startsWith("text/")) {
                            yield extractFromText(new ByteArrayInputStream(bytes));
                        }
                    }
                    yield ExtractionResult.failure("不支持的文件格式: " + extension);
                }
            };
        } catch (Exception e) {
            log.error("Failed to extract text from {}: {}", fileName, e.getMessage(), e);
            return ExtractionResult.failure("提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 PDF 文件提取文本
     */
    private ExtractionResult extractFromPdf(InputStream inputStream) {
        try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(inputStream.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            
            String text = stripper.getText(document);
            int pageCount = document.getNumberOfPages();
            
            log.info("Extracted {} characters from PDF ({} pages)", text.length(), pageCount);
            return ExtractionResult.success(text.trim(), pageCount, "PDFBox");
            
        } catch (Exception e) {
            log.error("PDF extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("PDF 提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 Word .doc 文件提取文本
     */
    private ExtractionResult extractFromDoc(InputStream inputStream) {
        try (HWPFDocument document = new HWPFDocument(inputStream)) {
            WordExtractor extractor = new WordExtractor(document);
            String text = extractor.getText();
            
            log.info("Extracted {} characters from DOC", text.length());
            return ExtractionResult.success(text.trim(), 1, "Apache POI (HWPF)");
            
        } catch (Exception e) {
            log.error("DOC extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("DOC 提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 Word .docx 文件提取文本
     */
    private ExtractionResult extractFromDocx(InputStream inputStream) {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder text = new StringBuilder();
            
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                text.append(paragraph.getText()).append("\n");
            }
            
            // 也提取表格中的文本
            document.getTables().forEach(table -> {
                table.getRows().forEach(row -> {
                    row.getTableCells().forEach(cell -> {
                        text.append(cell.getText()).append("\t");
                    });
                    text.append("\n");
                });
            });
            
            String result = text.toString();
            log.info("Extracted {} characters from DOCX", result.length());
            return ExtractionResult.success(result.trim(), 1, "Apache POI (XWPF)");
            
        } catch (Exception e) {
            log.error("DOCX extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("DOCX 提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 Excel .xls 文件提取文本
     */
    private ExtractionResult extractFromXls(InputStream inputStream) {
        try (HSSFWorkbook workbook = new HSSFWorkbook(inputStream)) {
            return extractFromWorkbook(workbook, "Apache POI (HSSF)");
        } catch (Exception e) {
            log.error("XLS extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("XLS 提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 Excel .xlsx 文件提取文本
     */
    private ExtractionResult extractFromXlsx(InputStream inputStream) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(inputStream)) {
            return extractFromWorkbook(workbook, "Apache POI (XSSF)");
        } catch (Exception e) {
            log.error("XLSX extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("XLSX 提取失败: " + e.getMessage());
        }
    }

    /**
     * 从 Workbook 提取文本（通用）
     */
    private ExtractionResult extractFromWorkbook(Workbook workbook, String extractor) {
        StringBuilder text = new StringBuilder();
        int sheetCount = workbook.getNumberOfSheets();
        
        for (int i = 0; i < sheetCount; i++) {
            Sheet sheet = workbook.getSheetAt(i);
            text.append("=== Sheet: ").append(sheet.getSheetName()).append(" ===\n");
            
            for (Row row : sheet) {
                for (Cell cell : row) {
                    String cellValue = getCellValueAsString(cell);
                    text.append(cellValue).append("\t");
                }
                text.append("\n");
            }
            text.append("\n");
        }
        
        String result = text.toString();
        log.info("Extracted {} characters from Excel ({} sheets)", result.length(), sheetCount);
        return ExtractionResult.success(result.trim(), sheetCount, extractor);
    }

    /**
     * 获取单元格值为字符串
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield cell.getLocalDateTimeCellValue().toString();
                }
                yield String.valueOf(cell.getNumericCellValue());
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> {
                try {
                    yield cell.getStringCellValue();
                } catch (Exception e) {
                    yield String.valueOf(cell.getNumericCellValue());
                }
            }
            default -> "";
        };
    }

    /**
     * 从纯文本文件提取
     */
    private ExtractionResult extractFromText(InputStream inputStream) {
        try {
            String text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            log.info("Extracted {} characters from text file", text.length());
            return ExtractionResult.success(text, 1, "Plain Text Reader");
        } catch (Exception e) {
            log.error("Text extraction failed: {}", e.getMessage());
            return ExtractionResult.failure("文本提取失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }
}
