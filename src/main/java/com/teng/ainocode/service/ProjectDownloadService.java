package com.teng.ainocode.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/30 22:13
 */
public interface ProjectDownloadService {
    void downloadProjectAsZip(String projectPath, String downloadFileName, HttpServletResponse response);
}
