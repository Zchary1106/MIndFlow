package com.enterprise.knowledge.agent.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网页抓取工具
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class WebScrapeTool implements Tool {

    private static final int TIMEOUT = 10000; // 10秒超时
    private static final int MAX_CONTENT_LENGTH = 500000; // 最大 500KB
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";

    @Override
    public String getName() {
        return "web_scrape";
    }

    @Override
    public String getDescription() {
        return "抓取网页内容。用于获取外部网页信息、提取网页文本内容。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            ToolParameter.builder()
                .name("url")
                .type("string")
                .description("要抓取的网页 URL")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("extract_type")
                .type("string")
                .description("提取类型")
                .required(false)
                .enumValues(Arrays.asList("text", "html", "links", "images"))
                .defaultValue("text")
                .build(),
            ToolParameter.builder()
                .name("max_length")
                .type("integer")
                .description("最大返回内容长度（字符数）")
                .required(false)
                .defaultValue("5000")
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String url = (String) params.get("url");
            String extractType = (String) params.getOrDefault("extract_type", "text");
            int maxLength = params.containsKey("max_length") 
                ? ((Number) params.get("max_length")).intValue() 
                : 5000;
            
            // URL 安全检查
            if (url == null || url.trim().isEmpty()) {
                return ToolResult.failure("URL 不能为空");
            }
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                return ToolResult.failure("仅支持 HTTP/HTTPS URL");
            }
            
            // 检查是否为内网地址（安全限制）
            if (isInternalUrl(url)) {
                return ToolResult.failure("不允许访问内网地址");
            }
            
            log.info("Web scrape: url={}, extractType={}", url, extractType);
            
            // 获取网页内容
            String htmlContent = fetchWebPage(url);
            
            // 根据提取类型处理内容
            String result;
            switch (extractType) {
                case "html":
                    result = truncate(htmlContent, maxLength);
                    break;
                case "links":
                    result = extractLinks(htmlContent, url);
                    break;
                case "images":
                    result = extractImages(htmlContent, url);
                    break;
                case "text":
                default:
                    result = extractText(htmlContent, maxLength);
                    break;
            }
            
            // 提取页面标题
            String title = extractTitle(htmlContent);
            
            String output = String.format("=== 网页抓取结果 ===\n" +
                "URL: %s\n" +
                "标题: %s\n" +
                "提取类型: %s\n" +
                "内容长度: %d 字符\n" +
                "---\n%s",
                url, title, extractType, result.length(), result);
            
            return ToolResult.success(output);
        } catch (Exception e) {
            log.error("Web scrape failed", e);
            return ToolResult.failure("网页抓取失败: " + e.getMessage());
        }
    }

    /**
     * 获取网页内容
     */
    private String fetchWebPage(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        
        try {
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT);
            conn.setReadTimeout(TIMEOUT);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
            conn.setInstanceFollowRedirects(true);
            
            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new RuntimeException("HTTP 错误: " + responseCode);
            }
            
            // 检查内容长度
            int contentLength = conn.getContentLength();
            if (contentLength > MAX_CONTENT_LENGTH) {
                throw new RuntimeException("页面内容过大，超过限制");
            }
            
            // 读取内容
            StringBuilder content = new StringBuilder();
            String charset = getCharset(conn);
            
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), charset))) {
                String line;
                int totalRead = 0;
                while ((line = reader.readLine()) != null && totalRead < MAX_CONTENT_LENGTH) {
                    content.append(line).append("\n");
                    totalRead += line.length();
                }
            }
            
            return content.toString();
        } finally {
            conn.disconnect();
        }
    }

    /**
     * 获取字符编码
     */
    private String getCharset(HttpURLConnection conn) {
        String contentType = conn.getContentType();
        if (contentType != null) {
            String[] parts = contentType.split(";");
            for (String part : parts) {
                part = part.trim();
                if (part.toLowerCase().startsWith("charset=")) {
                    return part.substring(8).trim();
                }
            }
        }
        return StandardCharsets.UTF_8.name();
    }

    /**
     * 提取纯文本内容
     */
    private String extractText(String html, int maxLength) {
        // 移除 script 和 style 标签及其内容
        String text = html.replaceAll("(?is)<script[^>]*>.*?</script>", "");
        text = text.replaceAll("(?is)<style[^>]*>.*?</style>", "");
        text = text.replaceAll("(?is)<head[^>]*>.*?</head>", "");
        
        // 移除所有 HTML 标签
        text = text.replaceAll("<[^>]+>", " ");
        
        // 处理 HTML 实体
        text = text.replaceAll("&nbsp;", " ");
        text = text.replaceAll("&lt;", "<");
        text = text.replaceAll("&gt;", ">");
        text = text.replaceAll("&amp;", "&");
        text = text.replaceAll("&quot;", "\"");
        text = text.replaceAll("&#\\d+;", "");
        
        // 清理多余空白
        text = text.replaceAll("\\s+", " ").trim();
        
        return truncate(text, maxLength);
    }

    /**
     * 提取页面标题
     */
    private String extractTitle(String html) {
        Pattern pattern = Pattern.compile("<title[^>]*>([^<]+)</title>", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(html);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "未知标题";
    }

    /**
     * 提取链接
     */
    private String extractLinks(String html, String baseUrl) {
        List<String> links = new ArrayList<>();
        Pattern pattern = Pattern.compile("<a[^>]+href=[\"']([^\"']+)[\"'][^>]*>([^<]*)</a>", 
            Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(html);
        
        int count = 0;
        while (matcher.find() && count < 50) {
            String href = matcher.group(1);
            String text = matcher.group(2).trim();
            
            // 跳过锚点和空链接
            if (href.startsWith("#") || href.isEmpty()) {
                continue;
            }
            
            // 转换相对路径为绝对路径
            if (!href.startsWith("http")) {
                if (href.startsWith("/")) {
                    try {
                        URL url = new URL(baseUrl);
                        href = url.getProtocol() + "://" + url.getHost() + href;
                    } catch (Exception ignored) {}
                } else {
                    href = baseUrl + "/" + href;
                }
            }
            
            links.add(String.format("- [%s](%s)", 
                text.isEmpty() ? href : text.substring(0, Math.min(50, text.length())), 
                href));
            count++;
        }
        
        return links.isEmpty() ? "未找到链接" : String.join("\n", links);
    }

    /**
     * 提取图片
     */
    private String extractImages(String html, String baseUrl) {
        List<String> images = new ArrayList<>();
        Pattern pattern = Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"'][^>]*>", 
            Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(html);
        
        int count = 0;
        while (matcher.find() && count < 30) {
            String src = matcher.group(1);
            
            // 跳过 data URL
            if (src.startsWith("data:")) {
                continue;
            }
            
            // 转换相对路径
            if (!src.startsWith("http")) {
                if (src.startsWith("/")) {
                    try {
                        URL url = new URL(baseUrl);
                        src = url.getProtocol() + "://" + url.getHost() + src;
                    } catch (Exception ignored) {}
                } else {
                    src = baseUrl + "/" + src;
                }
            }
            
            // 提取 alt 文本
            Pattern altPattern = Pattern.compile("alt=[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE);
            Matcher altMatcher = altPattern.matcher(matcher.group(0));
            String alt = altMatcher.find() ? altMatcher.group(1) : "";
            
            images.add(String.format("- %s\n  %s", src, alt.isEmpty() ? "(无描述)" : alt));
            count++;
        }
        
        return images.isEmpty() ? "未找到图片" : String.join("\n", images);
    }

    /**
     * 检查是否为内网地址
     */
    private boolean isInternalUrl(String urlStr) {
        try {
            URL url = new URL(urlStr);
            String host = url.getHost().toLowerCase();
            
            // 检查常见内网地址
            if (host.equals("localhost") || host.equals("127.0.0.1")) {
                return true;
            }
            if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.16.")) {
                return true;
            }
            if (host.endsWith(".local") || host.endsWith(".internal")) {
                return true;
            }
            
            return false;
        } catch (Exception e) {
            return true; // 解析失败视为不安全
        }
    }

    /**
     * 截断文本
     */
    private String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "\n...(内容已截断)";
    }

    @Override
    public String getExample() {
        return "web_scrape({\"url\": \"https://example.com/article\", \"extract_type\": \"text\"})";
    }
}
