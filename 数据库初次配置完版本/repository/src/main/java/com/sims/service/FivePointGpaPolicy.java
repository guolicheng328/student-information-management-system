package com.sims.service;

/**
 * 五分制绩点折算策略（默认实现，5.0 满绩）。
 * <p>
 * 折算规则（分段线性，不及格为 0）：
 * <pre>
 *   [90, 100] → 4.0 + (score - 90) / 10      （90 分 = 4.0，100 分 = 5.0）
 *   [80,  90) → 3.0 + (score - 80) / 10
 *   [70,  80) → 2.0 + (score - 70) / 10
 *   [60,  70) → 1.0 + (score - 60) / 10      （60 分 = 1.0）
 *   [0,   60) → 0.0
 * </pre>
 */
public class FivePointGpaPolicy implements GpaPolicy {

    @Override
    public double toGradePoint(double score) {
        if (!Double.isFinite(score) || score < 0 || score > 100) {
            throw new IllegalArgumentException("成绩必须在 0-100 之间");
        }
        if (score < 60) {
            return 0.0;
        }
        if (score < 70) {
            return 1.0 + (score - 60) / 10;
        }
        if (score < 80) {
            return 2.0 + (score - 70) / 10;
        }
        if (score < 90) {
            return 3.0 + (score - 80) / 10;
        }
        return 4.0 + (score - 90) / 10;
    }

    @Override
    public String name() {
        return "五分制绩点";
    }
}
