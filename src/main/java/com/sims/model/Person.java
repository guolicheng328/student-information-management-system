package com.sims.model;

/**
 * 人员抽象基类 —— 抽象层（OOP 抽象）
 * 学生等具体人员实体继承本类，复用编号与姓名属性。
 */
public abstract class Person {

    /** 学号 / 编号 */
    protected String id;

    /** 姓名 */
    protected String name;

    protected Person() {
    }

    protected Person(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /** 抽象方法：子类必须给出自身的角色描述（多态） */
    public abstract String getRole();
}
