package com.eventprints.bean;

import java.io.Serializable;

/** Logged-in user, created from the Office Central SSO token. */
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * GLOBAL: full control + Settings; EDITOR: upload; VIEWER: view and download all events;
     * APPROVER: any other Office Central / PHRMS login (no UAMS EventPrints right) - sees only the events whose
     * approval flow has their name (none until added).
     */
    public enum Role { GLOBAL, EDITOR, VIEWER, APPROVER }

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
    /** Sees every event; otherwise only events whose approval flow includes the user. */
    public boolean isSeesAllEvents() { return role != Role.APPROVER; }
}
