package com.app.service;


import com.app.dto.MatchResultResponseDTO;
import com.app.entity.Room;
import com.app.entity.User;

import java.util.List;
import java.util.Map;

public interface MatchResultService {

    void saveMatchResults(Room room,
                          Map<User, Integer> scores,
                          Map<User, Long> times);

    List<MatchResultResponseDTO> getRoomResults(String roomId);
}
