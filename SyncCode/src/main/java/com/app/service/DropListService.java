package com.app.service;

import com.app.dto.DropListDTO;
import com.app.entity.DropList;

import java.util.List;

public interface DropListService {
    DropListDTO createDropList(DropListDTO dropListDTO);

    List<DropListDTO> findByLabelKey(String labelKey);
}
