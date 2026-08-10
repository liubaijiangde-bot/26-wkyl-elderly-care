package com.wkyl.common.utils;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * PDF 文件内容提取工具类
 * 基于 Apache PDFBox 实现
 *
 * @author alexis
 * @date 2026-07-10
 */
public class PDFUtil {

    private static final Logger log = LoggerFactory.getLogger(PDFUtil.class);

    /**
     * 从 PDF 字节数组中提取文本内容
     *
     * @param pdfBytes PDF 文件的字节数组
     * @return 提取的文本内容
     */
    public static String extractText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            log.warn("PDF 文件内容为空");
            return "";
        }

        try (InputStream inputStream = new ByteArrayInputStream(pdfBytes);
             PDDocument document = PDDocument.load(inputStream)) {

            PDFTextStripper stripper = new PDFTextStripper();
            // 按段落排列文本
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);

            log.info("PDF 提取成功，共 {} 页，{} 字符", document.getNumberOfPages(), text.length());
            return text;

        } catch (IOException e) {
            log.error("PDF 文本提取失败", e);
            throw new RuntimeException("PDF 提取失败: " + e.getMessage(), e);
        }
    }
}
