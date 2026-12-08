package by.javaguru.users.service.dto;

//  DTO for an audit event.
public record UserAuditEvent(
        String targetUserId,    //  Whose data is affected (to whom the notification is addressed).
        String action,          //  "READ", "UPDATED", "DELETED".
        String actorId,         //  Who performed the action (optional).
        UserDto userData        //  Current data (null upon deletion).
) {}
