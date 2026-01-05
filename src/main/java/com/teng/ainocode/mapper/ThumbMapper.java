package com.teng.ainocode.mapper;

import com.mybatisflex.core.BaseMapper;
import com.teng.ainocode.model.entity.Thumb;

import java.util.List;

/**
 * @author teng
 * @description 针对表【thumb(应用点赞)】的数据库操作Mapper
 * @createDate 2026-01-03 17:49:46
 * @Entity com.teng.ainocode.model.entity.Thumb
 */
public interface ThumbMapper extends BaseMapper<Thumb> {

    void deleteBatch(List<Thumb> thumbListDecr);

    /**
     * 批量查询已存在的 (userId, appId) 点赞记录
     */
    List<Thumb> selectExistList(List<Thumb> thumbList);
}




