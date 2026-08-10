package com.app.serviceImpl;

import com.app.dto.CodingQuestionDTO;
import com.app.dto.StarterCodeDTO;
import com.app.dto.TestCaseJsonDTO;
import com.app.entity.CodingQuestion;
import com.app.entity.CodingQuestionTags;
import com.app.entity.StarterCode;
import com.app.entity.TestCase;
import com.app.exception.BadRequestException;
import com.app.exception.ResourceNotFoundException;
import com.app.repository.CodingQuestionRepository;
import com.app.repository.CodingQuestionTagsRepository;
import com.app.repository.StarterCodeRepository;
import com.app.repository.TestCaseRepository;
import com.app.service.CodingQuestionService;
//import jakarta.transaction.Transactional;
import com.app.util.constant.Difficulty;
import com.app.util.constant.Language;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional; // ✅ Not jakarta

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class CodingQuestionServiceImpl implements CodingQuestionService {

    // Repositories are injected via Lombok @RequiredArgsConstructor.
    // These repositories handle CRUD operations for questions, test cases, tags, and starter code.
    private final CodingQuestionRepository codingQuestionRepository;
    private final TestCaseRepository testCaseRepository;
    private final CodingQuestionTagsRepository codingQuestionTagsRepository;
    private final StarterCodeRepository starterCodeRepository;


    /**
     * Convert a CodingQuestion entity to a DTO for API responses.
     * This includes the base question fields plus related tags, test cases, and starter code.
     */
    private CodingQuestionDTO toDTO(CodingQuestion question) {
        CodingQuestionDTO dto = new CodingQuestionDTO();
        dto.setId(question.getId());
        dto.setTitle(question.getTitle());
        dto.setDescription(question.getDescription());
        dto.setInputFormat(question.getInputFormat());
        dto.setOutputFormat(question.getOutputFormat());
        dto.setConstraints(question.getConstraints());
        dto.setDifficulty(question.getDifficulty());
        dto.setPoints(question.getPoints());
        dto.setTimeLimit(question.getTimeLimit());
        dto.setMemoryLimit(question.getMemoryLimit());

        // Fetch tags for this question and convert to a list of tag names.
        List<CodingQuestionTags> tags = codingQuestionTagsRepository.findByCodingQuestionId(question.getId());
        dto.setTags(tags.stream().map(CodingQuestionTags::getName).collect(Collectors.toList()));

        // Fetch test cases and map them into JSON-friendly DTO objects.
        List<TestCase> tcs = testCaseRepository.findByCodingQuestionIdOrderByOrderIndexAsc(question.getId());
        dto.setTestCases(tcs.stream().map(tc -> {
            TestCaseJsonDTO tcDto = new TestCaseJsonDTO();
            tcDto.setId(tc.getId());
            tcDto.setInputData(tc.getInputData());
            tcDto.setExpectedOutput(tc.getExpectedOutput());
            tcDto.setSample(tc.isSample());
            tcDto.setOrderIndex(tc.getOrderIndex());
            tcDto.setExplanation(tc.getExplanation());
            return tcDto;
        }).collect(Collectors.toList()));

        // Fetch starter code templates and map them into DTO objects.
        List<StarterCode> scList = starterCodeRepository.findByCodingQuestionId(question.getId());
        dto.setStarterCodes(
                scList.stream().map(sc -> {
                    StarterCodeDTO scDto = new StarterCodeDTO();
                    scDto.setId(sc.getId());
                    scDto.setLanguage(sc.getLanguage().name().toLowerCase());
                    scDto.setVersion(sc.getVersion());
                    scDto.setCodeTemplate(sc.getCodeTemplate());
                    return scDto;
                }).collect(Collectors.toList())
        );

        return dto;
    }

    /**
     * Copy the basic editable fields from the DTO into the entity.
     * This method does not handle related collections like tags, test cases, or starter code.
     */
    private void updateEntityFromDTO(CodingQuestion question, CodingQuestionDTO dto) {
        question.setTitle(dto.getTitle());
        question.setDescription(dto.getDescription());
        question.setInputFormat(dto.getInputFormat());
        question.setOutputFormat(dto.getOutputFormat());
        question.setConstraints(dto.getConstraints());
        question.setDifficulty(dto.getDifficulty());
        question.setPoints(dto.getPoints());
        question.setTimeLimit(dto.getTimeLimit());
        question.setMemoryLimit(dto.getMemoryLimit());
    }

    @Override
    @Transactional
    public CodingQuestionDTO createQuestion(CodingQuestionDTO dto) {
        // Validate required fields before persisting.
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new BadRequestException("Title required");
        }

        // Create the base question entity and copy the primitive fields.
        CodingQuestion question = new CodingQuestion();
        updateEntityFromDTO(question, dto);
        CodingQuestion saved = codingQuestionRepository.save(question);

        // Save tags separately because they are stored as a different entity.
        if (dto.getTags() != null && !dto.getTags().isEmpty()) {
            List<CodingQuestionTags> tags = dto.getTags().stream().map(name -> {
                CodingQuestionTags t = new CodingQuestionTags();
                t.setCodingQuestion(saved);
                t.setName(name);
                return t;
            }).collect(Collectors.toList());
            codingQuestionTagsRepository.saveAll(tags);
        }

        // Save test cases after the question exists to preserve the relationship.
        if (dto.getTestCases() != null && !dto.getTestCases().isEmpty()) {
            List<TestCase> testCases = dto.getTestCases().stream().map(tcDto -> {
                TestCase tc = new TestCase();
                tc.setCodingQuestion(saved);
                tc.setInputData(tcDto.getInputData());
                tc.setExpectedOutput(tcDto.getExpectedOutput());
                tc.setSample(tcDto.isSample());
                tc.setOrderIndex(tcDto.getOrderIndex());
                tc.setExplanation(tcDto.getExplanation());
                return tc;
            }).collect(Collectors.toList());
            testCaseRepository.saveAll(testCases);
        }

        // Save starter code templates if provided.
        if (dto.getStarterCodes() != null && !dto.getStarterCodes().isEmpty()) {
            List<StarterCode> starterCodes = dto.getStarterCodes().stream().map(scDto -> {
                StarterCode sc = new StarterCode();
                sc.setCodingQuestion(saved);
                sc.setLanguage(Language.valueOf(scDto.getLanguage().trim().toUpperCase()));
                sc.setVersion(scDto.getVersion());
                sc.setCodeTemplate(scDto.getCodeTemplate());
                return sc;
            }).collect(Collectors.toList());

            starterCodeRepository.saveAll(starterCodes);
            saved.setStarterCodes(starterCodes);
        }

        // Return the newly created question as a DTO with all related data.
        return toDTO(saved);
    }

    @Override
    @Transactional
    public CodingQuestionDTO updateQuestion(String id, CodingQuestionDTO dto) {
        // Load the existing question from the database.
        CodingQuestion question = codingQuestionRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Coding question not found"));

        // Update basic fields on the question entity.
        updateEntityFromDTO(question, dto);
        CodingQuestion updated = codingQuestionRepository.save(question);

        // Replace existing tags with the updated tag list.
        List<CodingQuestionTags> existingTags = codingQuestionTagsRepository.findByCodingQuestionId(id);
        if (!existingTags.isEmpty()) codingQuestionTagsRepository.deleteAll(existingTags);
        if (dto.getTags() != null) {
            List<CodingQuestionTags> newTags = dto.getTags().stream().map(name -> {
                CodingQuestionTags t = new CodingQuestionTags();
                t.setCodingQuestion(updated);
                t.setName(name);
                return t;
            }).collect(Collectors.toList());
            codingQuestionTagsRepository.saveAll(newTags);
        }

        // Replace existing test cases with the updated set.
        List<TestCase> prev = testCaseRepository.findByCodingQuestionIdOrderByOrderIndexAsc(id);
        if (!prev.isEmpty()) testCaseRepository.deleteAll(prev);
        if (dto.getTestCases() != null) {
            List<TestCase> newTcs = dto.getTestCases().stream().map(tcDto -> {
                TestCase tc = new TestCase();
                tc.setCodingQuestion(updated);
                tc.setInputData(tcDto.getInputData());
                tc.setExpectedOutput(tcDto.getExpectedOutput());
                tc.setSample(tcDto.isSample());
                tc.setOrderIndex(tcDto.getOrderIndex());
                tc.setExplanation(tcDto.getExplanation());
                return tc;
            }).collect(Collectors.toList());
            testCaseRepository.saveAll(newTcs);
        }

        // Return the updated question with refreshed related data.
        return toDTO(updated);
    }

    @Override
    public List<CodingQuestionDTO> getAllQuestions() {
        // Fetch all questions and convert them into DTOs for the API.
        return codingQuestionRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CodingQuestionDTO getQuestionById(String id) {
        // Fetch a single question by ID and return it as a DTO.
        CodingQuestion q = codingQuestionRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Coding question not found"));
        return toDTO(q);
    }

    // Delete a coding question and its related child records.
    @Override
    @Transactional
    public void deleteQuestion(String id) {
        CodingQuestion question = codingQuestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coding Question not found with id: " + id));

        // Delete dependent test cases before deleting the parent question.
        testCaseRepository.deleteByCodingQuestionId(id);

        // Delete tags associated with the question.
        codingQuestionTagsRepository.deleteByCodingQuestion_Id(id);

        // Finally delete the question entity itself.
        codingQuestionRepository.delete(question);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodingQuestionDTO> getByDifficultyAndCount(String difficulty, int count) {
        // Parse the difficulty string and validate it against the Difficulty enum.
        Difficulty level;
        try {
            level = Difficulty.valueOf(difficulty.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid difficulty level: " + difficulty);
        }

        // Retrieve all questions for the requested difficulty.
        List<CodingQuestion> allQuestions = codingQuestionRepository.findByDifficulty(level);
        if (allQuestions.isEmpty())
            throw new BadRequestException("No questions found for difficulty: " + difficulty);

        // Shuffle so the returned questions are random, then limit to count.
        Collections.shuffle(allQuestions);
        List<CodingQuestion> selected = allQuestions.stream()
                .limit(count)
                .toList();

        return selected.stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodingQuestionDTO> getByDifficultyAndTopicAndCount(String difficulty, String topic, int count) {
        // Convert difficulty string to enum and validate it.
        Difficulty level;
        try {
            level = Difficulty.valueOf(difficulty.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid difficulty level: " + difficulty);
        }

        // Retrieve questions that match both the difficulty and the topic.
        List<CodingQuestion> questions = codingQuestionRepository.findByDifficultyAndTopic(level, topic);
        if (questions.isEmpty()) {
            return Collections.emptyList();
        }

        // Shuffle results and limit by requested count.
        Collections.shuffle(questions);

        return questions.stream()
                .limit(count)
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodingQuestionDTO> getMixedQuestions(int count) {

        // Validate the requested number of questions.
        if (count <= 0) {
            throw new BadRequestException("Count must be greater than 0");
        }
        if (count > 10) {
            throw new BadRequestException("Count cannot be greater than 10");
        }

        // Build a mixed set of questions using a fixed ratio.
        // Default ratio: 40% easy, 40% medium, 20% hard.
        int easyCount = (int) Math.ceil(count * 0.40);
        int mediumCount = (int) Math.ceil(count * 0.40);
        int hardCount = count - easyCount - mediumCount;

        // Special casing for a single requested question: return an easy question.
        if (count == 1) {
            easyCount = 1;
            mediumCount = 0;
            hardCount = 0;
        }

        // Fetch questions for each difficulty bucket.
        List<CodingQuestion> easy = codingQuestionRepository.findByDifficulty(Difficulty.EASY);
        List<CodingQuestion> medium = codingQuestionRepository.findByDifficulty(Difficulty.MEDIUM);
        List<CodingQuestion> hard = codingQuestionRepository.findByDifficulty(Difficulty.HARD);

        // Shuffle each bucket to randomize selection.
        Collections.shuffle(easy);
        Collections.shuffle(medium);
        Collections.shuffle(hard);

        List<CodingQuestion> finalList = new ArrayList<>();
        finalList.addAll(easy.stream().limit(easyCount).toList());
        finalList.addAll(medium.stream().limit(mediumCount).toList());
        finalList.addAll(hard.stream().limit(hardCount).toList());

        // Shuffle again so the final mix does not preserve difficulty ordering.
        Collections.shuffle(finalList);

        return finalList.stream()
                .map(this::toDTO)
                .toList();
    }









}
