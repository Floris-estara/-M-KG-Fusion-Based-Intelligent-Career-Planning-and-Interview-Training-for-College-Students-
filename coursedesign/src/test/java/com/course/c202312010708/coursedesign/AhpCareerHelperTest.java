package com.course.c202312010708.coursedesign;

import com.course.c202312010708.coursedesign.service.impl.AhpCareerHelper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AHP 职业匹配辅助类的单元测试（纯逻辑，不依赖 Spring/数据库）
 */
class AhpCareerHelperTest {

    @Test
    void convertCometToAhpScores_shouldMapEightDimsToFive() {
        Map<String, Object> s = new HashMap<>();
        s.put("直观性展示", 80);
        s.put("功能性", 70);
        s.put("使用价值导向", 75);
        s.put("经济性", 65);
        s.put("工作过程导向", 70);
        s.put("社会接受度", 60);
        s.put("环保性", 55);
        s.put("创造性", 85);

        double[] r = AhpCareerHelper.convertCometToAhpScores(s);

        assertEquals(75.0, r[0], 0.001);  // (80+70)/2
        assertEquals(67.5, r[1], 0.001);  // (75+60)/2
        assertEquals(77.5, r[2], 0.001);  // (85+70)/2
        assertEquals(60.0, r[3], 0.001);  // (65+55)/2
        assertEquals(72.5, r[4], 0.001);  // (75+70)/2
    }

    @Test
    void convertCometToAhpScores_shouldReturnDefaultWhenNull() {
        double[] r = AhpCareerHelper.convertCometToAhpScores(null);
        assertArrayEquals(new double[]{70.0, 65.0, 70.0, 65.0, 70.0}, r, 0.001);
    }

    @Test
    void toScore0To100_shouldNormalizePercentLikeValues() {
        assertEquals(82.0, AhpCareerHelper.toScore0To100(0.82, 0), 0.001);   // 0.82 → 82
        assertEquals(100.0, AhpCareerHelper.toScore0To100(1.0, 0), 0.001);   // 1.0 → 100
        assertEquals(85.0, AhpCareerHelper.toScore0To100(85, 0), 0.001);     // 整数保持
        assertEquals(80.0, AhpCareerHelper.toScore0To100("80%", 0), 0.001);  // 字符串去百分号
        assertEquals(70.0, AhpCareerHelper.toScore0To100(null, 70), 0.001);  // null 用默认
    }

    @Test
    void inferCareerType_shouldClassifyByKeywords() {
        assertEquals("开发类", AhpCareerHelper.inferCareerType("算法工程师"));      // 算法+工程师 → 开发类（非数据类）
        assertEquals("开发类", AhpCareerHelper.inferCareerType("后端开发工程师"));
        assertEquals("数据类", AhpCareerHelper.inferCareerType("数据分析师"));
        assertEquals("管理类", AhpCareerHelper.inferCareerType("产品经理"));
        assertEquals("设计类", AhpCareerHelper.inferCareerType("UI设计师"));
        assertEquals("研究类", AhpCareerHelper.inferCareerType("机器学习研究员"));
        assertEquals("默认", AhpCareerHelper.inferCareerType(null));
    }

    @Test
    void calcAhpScore_shouldWeightedSum() {
        // 默认类型等权 0.2，满分相加 = 80
        double[] scores = {80, 70, 90, 60, 100};
        BigDecimal r = AhpCareerHelper.calcAhpScore("默认", scores);
        assertEquals(0, r.compareTo(new BigDecimal("80.00")));
    }

    @Test
    void mergeAhpVectors_shouldConvexCombine() {
        double[] primary = {80, 80, 80, 80, 80};
        double[] resume = {60, 60, 60, 60, 60};
        double[] r = AhpCareerHelper.mergeAhpVectors(primary, resume, 0.5);
        assertArrayEquals(new double[]{70, 70, 70, 70, 70}, r, 0.001);

        // resume 为 null → 返回 primary 拷贝
        double[] r2 = AhpCareerHelper.mergeAhpVectors(primary, null, 0.4);
        assertArrayEquals(primary, r2, 0.001);
    }
}
