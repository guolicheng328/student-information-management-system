package com.sims.service;

/**
 * 绩点折算策略接口（策略模式 + 抽象层）。
 * 不同学校可采用不同折算规则，通过实现本接口即可替换，无需改动业务层。
 */
public interface GpaPolicy {

    /**
     * 百分制成绩 → 绩点
     *
     * @param score 百分制成绩（0-100）
     * @return 绩点
     */
    double toGradePoint(double score);

    /** 策略名称 */
    String name();
}
