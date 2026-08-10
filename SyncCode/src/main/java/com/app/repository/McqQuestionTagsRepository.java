package com.app.repository;

import com.app.entity.McqQuestionTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface McqQuestionTagsRepository extends JpaRepository<McqQuestionTag, String> {
    List<McqQuestionTag> findByMcqQuestionId(String mcqQuestionId);
}
