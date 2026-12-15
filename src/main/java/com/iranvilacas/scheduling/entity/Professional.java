package com.iranvilacas.scheduling.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "professionals")
public class Professional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false, length = 120)
    private String specialty;

    @Column(nullable = false)
    private boolean active;

    protected Professional() {
    }

    public Professional(String name, String email, String phone, String specialty, boolean active) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.specialty = specialty;
        this.active = active;
    }

    public void update(String name, String email, String phone, String specialty, boolean active) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.specialty = specialty;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getSpecialty() {
        return specialty;
    }

    public boolean isActive() {
        return active;
    }
}
