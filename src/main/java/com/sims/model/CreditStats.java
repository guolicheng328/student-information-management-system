package com.sims.model;


public class CreditStats {

    private double completedCompulsory;
    private double completedElective;
    private double uncompletedCompulsory;
    private double uncompletedElective;

    public double getCompletedCompulsory() { return completedCompulsory; }
    public void setCompletedCompulsory(double v) { this.completedCompulsory = v; }

    public double getCompletedElective() { return completedElective; }
    public void setCompletedElective(double v) { this.completedElective = v; }

    public double getUncompletedCompulsory() { return uncompletedCompulsory; }
    public void setUncompletedCompulsory(double v) { this.uncompletedCompulsory = v; }

    public double getUncompletedElective() { return uncompletedElective; }
    public void setUncompletedElective(double v) { this.uncompletedElective = v; }


    public double completedTotal() {
        return completedCompulsory + completedElective;
    }


    public double uncompletedTotal() {
        return uncompletedCompulsory + uncompletedElective;
    }


    public double planCompulsory() {
        return completedCompulsory + uncompletedCompulsory;
    }


    public double planElective() {
        return completedElective + uncompletedElective;
    }


    public double planTotal() {
        return planCompulsory() + planElective();
    }


    public double completionRate() {
        double plan = planTotal();
        return plan == 0 ? 0.0 : completedTotal() / plan;
    }
}
