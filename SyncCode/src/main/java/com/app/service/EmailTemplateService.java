package com.app.service;

 import com.app.dto.RoomInvitationDTO;
 import com.app.entity.Room;
import com.app.entity.User;

public interface EmailTemplateService {
     String createRoomInvitationHtml(Room room, User inviter, RoomInvitationDTO invitationDTO, String invitationLink);
}