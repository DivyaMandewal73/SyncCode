package com.app.service;

import com.app.dto.RoomInvitationDTO;
import com.app.entity.Room;
import com.app.entity.User;
import com.app.exception.EmailSendingException;

public interface RoomInvitationService {

    /**
     * Send room invitation to a specific email
     */
    void sendRoomInvitation(RoomInvitationDTO invitationDTO) throws EmailSendingException;

    /**
     * Send room invitation to multiple emails
     */
    void sendBulkRoomInvitations(int roomCode, String[] recipientEmails, String inviterName) throws EmailSendingException;

    /**
     * Send invitation to all friends/contacts of the current user
     */
    void sendInvitationToFriends(int roomCode) throws EmailSendingException;
}