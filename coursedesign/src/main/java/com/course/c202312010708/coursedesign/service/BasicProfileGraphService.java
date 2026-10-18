package com.course.c202312010708.coursedesign.service;

import java.util.Map;

public interface BasicProfileGraphService {

    Map<String, Object> generatePortraitFromBasicInfo(Integer userId);

    Map<String, Object> getUserGraphPortrait(Integer userId);

    Map<String, Object> buildAssessmentContext(Integer userId);
}
