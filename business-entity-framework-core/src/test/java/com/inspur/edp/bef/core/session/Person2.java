package com.inspur.edp.bef.core.session;

public class Person2 {
    private String name;
    private int age;

    public Person2(){

    }
    // 构造方法、getter 和 setter
    public Person2(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public String getName() {
        return name;
    }
    public String getname() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
    public void setname(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    @Override
    public String toString() {
        return "Person{name='" + name + "', age=" + age + "}";
    }
}