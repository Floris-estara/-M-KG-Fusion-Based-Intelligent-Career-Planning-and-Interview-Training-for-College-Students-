package com.course.c202312010708.coursedesign.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * Node 侧画像表（与 server.js user_graph_portrait 对齐），用于管理端只读列表。
 */
@Mapper
public interface UserGraphPortraitAdminMapper {

    List<Map<String, Object>> listActiveSummary(@Param("limit") int limit);
}
