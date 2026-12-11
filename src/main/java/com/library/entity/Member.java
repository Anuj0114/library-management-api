package com.library.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/** A person who can borrow books. Stored in the "members" table. */
@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    private String phone;

    @Column(nullable = false)
    private LocalDate joinedDate;

    protected Member() {
    }

    public Member(String name, String email, String phone, LocalDate joinedDate) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.joinedDate = joinedDate;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public LocalDate getJoinedDate() { return joinedDate; }
}
