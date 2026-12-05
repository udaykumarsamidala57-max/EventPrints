package com.eventprints.bean;

import java.io.Serializable;

/** Logged-in user, created from the Office Central SSO token. */
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** GLOBAL: full control; EDITOR: create artworks + upload; VIEWER: view and download only. */
    public enum Role { GLOBAL, EDITOR, VIEWER }

    private final String username;
    private final String displayName;
    private final Role role;

    public SessionUser(String username, String displayName, Role role) {
        this.username = username;
        this.displayName = displayName;
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public Role getRole() { return role; }

    public boolean isGlobal() { return role == Role.GLOBAL; }
    public boolean isCanUpload() { return role == Role.GLOBAL || role == Role.EDITOR; }
}
