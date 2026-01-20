package com.enterprise.knowledge.service;

import java.io.InputStream;

/**
 * 文档文本提取服务接口
 *
 * @author Enterprise AI Team
 */
public interface DocumentExtractService {

    /**
     * 从文档中提取文本
     *
     * @param inputStream 文档输入流
     * @param fileName 文件名（用于判断类型）
     * @param contentType 内容类型
     * @return 提取的文本内容
     */
    String extractText(InputStream inputStream, String fileName, String contentType);

    /**
     * 检查是否支持该文件类型
     *
     * @param fileName 文件名
     * @param contentType 内容类型
     * @return 是否支持
     */
    boolean isSupported(String fileName, String contentType);

    /**
     * 提取结果
     */
    record ExtractionResult(
            String text,
            int pageCount,
            long charCount,
            String extractorUsed,
            boolean success,
            String errorMessage
    ) {
        public static ExtractionResult success(String text, int pageCount, String extractor) {
            return new ExtractionResult(text, pageCount, text.length(), extractor, true, null);
        }

        public static ExtractionResult failure(String errorMessage) {
            return new ExtractionResult(null, 0, 0, null, false, errorMessage);
        }
    }

    /**
     * 提取文本并返回详细结果
     */
    ExtractionResult extractWithDetails(InputStream inputStream, String fileName, String contentType);
}
