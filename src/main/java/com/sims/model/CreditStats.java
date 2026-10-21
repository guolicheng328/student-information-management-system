package com.sims.model;

/**
 * 学分统计结果（学生课程模块）：按课程类别统计已修/未修学分。
 * 口径：已修 = 选课记录中 completed=true；未修 = completed=false。
 */
public class CreditStats {

    private double completedCompulsory;   // 已修必修学分
    private double completedElective;     // 已修选修学分
    private double uncompletedCompulsory; // 未修必修学分
    private double uncompletedElective;   // 未修选修学分

    public double getCompletedCompulsory() { return completedCompulsory; }
    public void setCompletedCompulsory(double v) { this.completedCompulsory = v; }

    public double getCompletedElective() { return completedElective; }
    public void setCompletedElective(double v) { this.completedElective = v; }

    public double getUncompletedCompulsory() { return uncompletedCompulsory; }
    public void setUncompletedCompulsory(double v) { this.uncompletedCompulsory = v; }

    public double getUncompletedElective() { return uncompletedElective; }
    public void setUncompletedElective(double v) { this.uncompletedElective = v; }

    /** 已修学分合计 */
    public double completedTotal() {
        return completedCompulsory + completedElective;
    }

    /** 未修学分合计 */
    public double uncompletedTotal() {
        return uncompletedCompulsory + uncompletedElective;
    }

    /** 必修计划总学分（已修 + 未修） */
    public double planCompulsory() {
        return completedCompulsory + uncompletedCompulsory;
    }

    /** 选修计划总学分（已修 + 未修） */
    public double planElective() {
        return completedElective + uncompletedElective;
    }

    /** 学分计划总合计 */
    public double planTotal() {
        return planCompulsory() + planElective();
    }

    /** 已修学分占计划总学分的比例（0-1） */
    public double completionRate() {
        double plan = planTotal();
        return plan == 0 ? 0.0 : completedTotal() / plan;
    }
}
