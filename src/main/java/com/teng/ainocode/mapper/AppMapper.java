package com.teng.ainocode.mapper;

import com.mybatisflex.core.BaseMapper;
import com.teng.ainocode.model.entity.App;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * 应用 映射层。
 *
 * @author ~teng~
 */
public interface AppMapper extends BaseMapper<App> {
    void batchUpdateThumbCount(@Param("countMap") Map<Long, Long> countMap);
}
