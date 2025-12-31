package org.jenkinsci.plugins.prometheus.collectors.builds;

import hudson.console.ConsoleNote;
import hudson.model.Result;
import hudson.model.Run;
import io.prometheus.client.SimpleCollector;
import io.prometheus.client.Summary;
import org.apache.commons.lang3.StringUtils;
import org.jenkinsci.plugins.prometheus.collectors.CollectorType;
import org.jenkinsci.plugins.prometheus.config.PrometheusConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class BuildDurationSummary extends BuildsMetricCollector<Run<?, ?>, Summary> {

    private static final Logger logger = LoggerFactory.getLogger(BuildDurationSummary.class);

    protected BuildDurationSummary(String[] labelNames, String namespace, String subSystem) {
        super(labelNames, namespace, subSystem);
    }

    @Override
    protected CollectorType getCollectorType() {
        return CollectorType.BUILD_DURATION_SUMMARY;
    }

    @Override
    protected String getHelpText() {
        return "Summary of Jenkins build times in milliseconds by Job";
    }

    @Override
    protected SimpleCollector.Builder<?, Summary> getCollectorBuilder() {
        return Summary.build();
    }

    @Override
    public void calculateMetric(Run<?, ?> jenkinsObject, String[] labelValues) {
        if (!jenkinsObject.isBuilding()) {
            Result result = jenkinsObject.getResult();
            String[] errorKeywords = PrometheusConfiguration.get().getErrorConsoleKeywordsAsArray();
            
            // 如果配置了错误关键字
            if (errorKeywords.length > 0) {
                // 只有失败的构建才需要检查关键字匹配
                if (result == Result.FAILURE) {
                    logger.debug("Build [{}] failed, checking error console keywords. Configured keywords: [{}]", 
                        jenkinsObject.getNumber(), String.join(", ", errorKeywords));
                    String matchedKeyword = matchesErrorKeywords(jenkinsObject, errorKeywords);
                    if (matchedKeyword == null) {
                        // 如果失败但日志中不包含关键字，则不写入指标
                        logger.debug("Build [{}] failed but does not match any error console keywords, skipping metric", jenkinsObject.getNumber());
                        return;
                    }
                    // 设置 error_type 标签的值（error_type 总是数组的最后一个元素）
                    if (labelValues.length > 0) {
                        labelValues[labelValues.length - 1] = matchedKeyword;
                        logger.debug("Build [{}] failed and matches error console keywords: '{}', writing metric with error_type", 
                            jenkinsObject.getNumber(), matchedKeyword);
                    }
                } else {
                    // 成功的构建不写入指标（当配置了关键字时）
                    logger.debug("Build [{}] succeeded, skipping metric because error keywords are configured", jenkinsObject.getNumber());
                    return;
                }
            }
            
            long duration = jenkinsObject.getDuration();
            this.collector.labels(labelValues).observe(duration);
        }
    }

    /**
     * 检查构建日志是否包含配置的错误关键字
     * @param run 构建运行对象
     * @param keywords 错误关键字数组
     * @return 如果日志中包含关键字则返回匹配到的关键字，否则返回null
     */
    private String matchesErrorKeywords(Run<?, ?> run, String[] keywords) {
        try {
            // 使用 getLogInputStream() 方法读取 console 日志，这是最可靠的方式
            // 这个方法会返回完整的 console 输出，包括所有日志行
            StringBuilder logContent = new StringBuilder();
            
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(run.getLogInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    // 移除 ConsoleNote 注解，只保留纯文本内容
                    line = ConsoleNote.removeNotes(line);
                    logContent.append(line).append("\n");
                }
            }
            
            String logString = logContent.toString();
            if (logString.isEmpty()) {
                logger.warn("Build [{}] log is empty", run.getNumber());
                return null;
            }
            
            logger.debug("Build [{}] log length: {} characters", run.getNumber(), logString.length());
            
            // 打印日志内容的前500个字符，方便调试
            int previewLength = Math.min(500, logString.length());
            String logPreview = logString.substring(0, previewLength);
            logger.debug("Build [{}] log preview (first {} chars):\n{}", run.getNumber(), previewLength, logPreview);
            
            // 如果日志更长，也打印最后200个字符
            if (logString.length() > 500) {
                int lastChars = Math.min(200, logString.length());
                String logEnd = logString.substring(logString.length() - lastChars);
                logger.debug("Build [{}] log end (last {} chars):\n{}", run.getNumber(), lastChars, logEnd);
            }
            
            // 检查是否包含任一关键字
            for (String keyword : keywords) {
                String trimmedKeyword = keyword.trim();
                if (StringUtils.isNotBlank(trimmedKeyword)) {
                    logger.debug("Build [{}] checking keyword: '{}'", run.getNumber(), trimmedKeyword);
                    if (logString.contains(trimmedKeyword)) {
                        logger.debug("Build [{}] ✓ MATCHED! Log contains error keyword: '{}'", run.getNumber(), trimmedKeyword);
                        return trimmedKeyword;
                    } else {
                        logger.debug("Build [{}] ✗ NOT MATCHED! Log does not contain keyword: '{}'", run.getNumber(), trimmedKeyword);
                    }
                }
            }
            
            logger.debug("Build [{}] log does not match any of the configured error keywords", run.getNumber());
            return null;
        } catch (IOException e) {
            logger.warn("Failed to read log for build [{}]: {}", run.getNumber(), e.getMessage(), e);
            // 如果读取日志失败，默认返回第一个关键字以保持原有行为
            return keywords.length > 0 ? keywords[0].trim() : null;
        }
    }
}
