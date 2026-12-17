package com.smartwaste;

/** The signed-in user, kept in the HTTP session. */
public class User {
    public final int id;
    public final String name;
    public final String role;

    public User(int id, String name, String role) {
        this.id = id;
        this.name = name;
        this.role = role;
    }
}
