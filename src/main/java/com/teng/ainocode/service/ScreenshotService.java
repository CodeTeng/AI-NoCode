package com.teng.ainocode.service;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/29 14:31
 */
public interface ScreenshotService {
    /**
     * 生成并上传网页截图
     * @param webUrl 网页地址
     * @return cos对象url
     */
    String generateAndUploadScreenshot(String webUrl);
}
