package ai.opencode.core.tool.impl;

import ai.opencode.core.tool.Tool;
import ai.opencode.core.util.MapUtils;
import ai.opencode.core.tool.Tool.ToolResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class WebSearchTool implements Tool {
    
    @Override
    public String getId() {
        return "websearch";
    }
    
    @Override
    public String getDescription() {
        return "Search the web for information. Use this to find current information, " +
               "documentation, APIs, or any information not available in the local codebase. " +
               "Note: This is a simple implementation that fetches URL content directly.";
    }
    
    @Override
    public Map<String, Object> getParameters() {
        Map<String, Object> params = new HashMap<>();
        params.put("query", MapUtils.of(
            "type", "string",
            "description", "Search query or URL to fetch"
        ));
        params.put("url", MapUtils.of(
            "type", "string",
            "description", "Direct URL to fetch (optional, overrides query)"
        ));
        params.put("format", MapUtils.of(
            "type", "string",
            "description", "Format to return content in: text, markdown, html",
            "enum", new String[]{"text", "markdown", "html"},
            "default", "text"
        ));
        params.put("timeout", MapUtils.of(
            "type", "number",
            "description", "Timeout in seconds (max 120)",
            "default", 30
        ));
        return params;
    }
    
    @Override
    public ToolResult execute(Map<String, Object> parameters, ToolContext context) throws ToolExecutionException {
        String query = (String) parameters.get("query");
        String urlParam = (String) parameters.get("url");
        String format = (String) parameters.get("format");
        Number timeout = (Number) parameters.get("timeout");
        
        if ((query == null || query.trim().isEmpty()) && (urlParam == null || urlParam.trim().isEmpty())) {
            throw new ToolExecutionException("Either query or url parameter is required");
        }
        
        String url;
        if (urlParam != null && !urlParam.trim().isEmpty()) {
            url = urlParam.trim();
        } else {
            // Simple URL construction - in real implementation, use a search API
            try {
                String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
                url = "https://www.google.com/search?q=" + encodedQuery;
            } catch (Exception e) {
                throw new ToolExecutionException("Failed to encode query: " + e.getMessage(), e);
            }
        }
        
        log.info("WebSearch tool fetching URL: {}", url);
        
        try {
            URL urlObj = new URL(url);
            HttpURLConnection connection = (HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(timeout != null ? timeout.intValue() * 1000 : 30000);
            connection.setReadTimeout(timeout != null ? timeout.intValue() * 1000 : 30000);
            connection.setRequestProperty("User-Agent", "OpenCode-Java/1.0");
            
            int responseCode = connection.getResponseCode();
            String content;
            
            if (responseCode == 200) {
                content = IOUtils.toString(connection.getInputStream(), StandardCharsets.UTF_8);
            } else {
                content = "HTTP Error " + responseCode + ": " + connection.getResponseMessage();
            }
            
            // Truncate content if too long
            if (content.length() > 50000) {
                content = content.substring(0, 50000) + "\n\n[Content truncated due to length]";
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("url", url);
            metadata.put("responseCode", responseCode);
            metadata.put("format", format);
            metadata.put("truncated", content.length() > 50000);
            
            String title = "WebSearch: " + (urlParam != null ? urlParam : query);
            return new ToolResult(title, content, metadata);
            
        } catch (IOException e) {
            throw new ToolExecutionException("Failed to fetch URL: " + e.getMessage(), e);
        }
    }
}