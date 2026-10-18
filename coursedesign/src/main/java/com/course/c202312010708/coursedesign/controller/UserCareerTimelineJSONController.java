package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.model.UserCareerEvent;
import com.course.c202312010708.coursedesign.model.UserCareerSnapshot;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户职业快照与时间线查询（供前端画像/大屏）。
 */
@Slf4j
@CrossOrigin
@RestController
@RequestMapping("careerTimeline")
public class UserCareerTimelineJSONController {

    @Autowired
    private UserCareerTimelineService userCareerTimelineService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("snapshot")
    public Result getSnapshot(@RequestParam("userId") Integer userId) {
        try {
            if (userId == null || userId <= 0) {
                return Result.error("userId无效");
            }
            UserCareerSnapshot snap = userCareerTimelineService.getSnapshot(userId);
            if (snap == null) {
                return Result.ok().put("data", null);
            }
            Map<String, Object> out = new HashMap<>();
            out.put("user_id", snap.getUser_id());
            out.put("schema_version", snap.getSchema_version());
            out.put("created_at", snap.getCreated_at());
            out.put("updated_at", snap.getUpdated_at());
            try {
                if (snap.getSnapshot_json() != null && !snap.getSnapshot_json().isEmpty()) {
                    out.put("snapshot", objectMapper.readValue(snap.getSnapshot_json(), new TypeReference<Map<String, Object>>() {
                    }));
                } else {
                    out.put("snapshot", Map.of());
                }
            } catch (Exception e) {
                out.put("snapshot_raw", snap.getSnapshot_json());
            }
            return Result.ok().put("data", out);
        } catch (Exception e) {
            log.error("查询职业快照失败", e);
            return Result.error("查询失败");
        }
    }

    @GetMapping("events")
    public Result listEvents(@RequestParam("userId") Integer userId,
                             @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        try {
            if (userId == null || userId <= 0) {
                return Result.error("userId无效");
            }
            List<UserCareerEvent> list = userCareerTimelineService.listRecentEvents(userId, limit == null ? 50 : limit);
            return Result.ok().put("data", list);
        } catch (Exception e) {
            log.error("查询职业事件失败", e);
            return Result.error("查询失败");
        }
    }
}
