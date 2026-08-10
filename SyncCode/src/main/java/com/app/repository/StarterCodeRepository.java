package com.app.repository;

import com.app.entity.Room;
import com.app.entity.StarterCode;
import com.app.util.constant.Language;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StarterCodeRepository extends JpaRepository<StarterCode,String> {
    List<StarterCode> findByCodingQuestionId(String questionId);

    Optional<StarterCode> findByCodingQuestionIdAndLanguage(String questionId, Language language);
}
