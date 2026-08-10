package com.app.service;

import com.app.dto.QuestionFetchDTO;
import com.app.dto.RoomRequestDTO;
import com.app.dto.RoomResponseDTO;
import com.app.entity.Room;

public interface RoomService {
    RoomResponseDTO createRoom(RoomRequestDTO roomRequestDTO);

    RoomResponseDTO joinRoom(int roomCode);

    // ✅ UPDATED: Returns the assigned question details for the joined players
    void startRoom(int roomCode);

    RoomResponseDTO getRoomDetails(int roomCode);

    void endTest(int roomCode);
}