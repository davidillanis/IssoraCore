package com.issora.core.application.model;

public class ApplicationPort {

    private Integer id;

    private String role;

    public ApplicationPort(Integer id, String role) {
        this.id = id;
        this.role = role;
    }

    public ApplicationPort() {
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }
}
