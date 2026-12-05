package com.eventprints.util;

import com.eventprints.bean.SessionUser;
import com.eventprints.dao.FlowDAO;

import java.sql.SQLException;

/** Which events a user may see: UAMS EventPrints users see all; flow-only approvers see only their events. */
public final class EventAccess {
    private EventAccess() {}

    private static final FlowDAO FLOW = new FlowDAO();

    public static boolean canSee(SessionUser u, Integer eventId) throws SQLException {
        if (u == null || eventId == null) return false;
        return u.isSeesAllEvents() || FLOW.eventIdsFor(u.getUsername()).contains(eventId);
    }
}
