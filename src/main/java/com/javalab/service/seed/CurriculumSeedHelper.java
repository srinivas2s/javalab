package com.javalab.service.seed;

import com.javalab.domain.entity.Exercise;
import com.javalab.domain.entity.Lesson;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.Difficulty;
import com.javalab.domain.enums.ExerciseType;
import com.javalab.dto.response.ChoiceOptionDto;
import com.javalab.dto.response.LessonSectionDto;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.TopicRepository;
import com.javalab.service.JsonContentHelper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CurriculumSeedHelper {

    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final QuizRepository quizRepository;
    private final ExerciseRepository exerciseRepository;
    private final JsonContentHelper json;

    public CurriculumSeedHelper(
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            QuizRepository quizRepository,
            ExerciseRepository exerciseRepository,
            JsonContentHelper json) {
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.quizRepository = quizRepository;
        this.exerciseRepository = exerciseRepository;
        this.json = json;
    }

    public Topic upsertTopic(
            String slug,
            String title,
            String moduleName,
            int moduleOrder,
            int sortOrder,
            String description,
            Difficulty difficulty,
            int estimatedMinutes,
            Topic prerequisite,
            String accentColor) {

        Topic topic = topicRepository.findBySlug(slug).orElseGet(Topic::new);
        topic.setSlug(slug);
        topic.setTitle(title);
        topic.setModuleName(moduleName);
        topic.setModuleOrder(moduleOrder);
        topic.setSortOrder(sortOrder);
        topic.setDescription(description);
        topic.setDifficulty(difficulty);
        topic.setEstimatedMinutes(estimatedMinutes);
        topic.setPrerequisiteTopic(prerequisite);
        topic.setAccentColor(accentColor);
        return topicRepository.save(topic);
    }

    public Lesson upsertLesson(
            Topic topic,
            String slug,
            String title,
            int sortOrder,
            int estimatedMinutes,
            String summary,
            List<String> objectives,
            List<LessonSectionDto> sections,
            String kcPrompt,
            String kcCode,
            List<ChoiceOptionDto> kcOptions,
            String kcAnswer,
            String kcExplanation) {

        Lesson lesson = lessonRepository.findBySlug(slug).orElseGet(Lesson::new);
        lesson.setTopic(topic);
        lesson.setSlug(slug);
        lesson.setTitle(title);
        lesson.setSortOrder(sortOrder);
        lesson.setEstimatedMinutes(estimatedMinutes);
        lesson.setSummary(summary);
        lesson.setLearningObjectives(String.join("\n", objectives));
        lesson.setContentSectionsJson(json.toJson(sections));
        lesson.setKnowledgeCheckPrompt(kcPrompt);
        lesson.setKnowledgeCheckCode(kcCode);
        lesson.setKnowledgeCheckOptionsJson(json.toJson(kcOptions));
        lesson.setKnowledgeCheckAnswer(kcAnswer);
        lesson.setKnowledgeCheckExplanation(kcExplanation);
        return lessonRepository.save(lesson);
    }

    public Quiz upsertQuiz(
            Topic topic,
            String slug,
            String title,
            String description,
            Difficulty difficulty,
            int passPercentage,
            int estimatedMinutes,
            List<ExerciseSpec> exerciseSpecs) {

        Quiz quiz = quizRepository.findBySlug(slug).orElseGet(Quiz::new);
        quiz.setTopic(topic);
        quiz.setSlug(slug);
        quiz.setTitle(title);
        quiz.setDescription(description);
        quiz.setDifficulty(difficulty);
        quiz.setPassPercentage(passPercentage);
        quiz.setEstimatedMinutes(estimatedMinutes);
        Quiz savedQuiz = quizRepository.save(quiz);

        List<Exercise> existing = exerciseRepository.findByQuizIdOrderBySortOrderAsc(savedQuiz.getId());
        if (existing.isEmpty()) {
            int order = 1;
            for (ExerciseSpec spec : exerciseSpecs) {
                Exercise ex = new Exercise();
                ex.setQuiz(savedQuiz);
                ex.setSortOrder(order++);
                ex.setExerciseType(spec.type());
                ex.setPrompt(spec.prompt());
                ex.setCodeSnippet(spec.codeSnippet());
                ex.setOptionsJson(spec.options() == null ? null : json.toJson(spec.options()));
                ex.setCorrectAnswer(spec.correctAnswer());
                ex.setAcceptedAnswersJson(spec.acceptedAnswers() == null ? null : json.toJson(spec.acceptedAnswers()));
                ex.setAnswerHint(spec.hint());
                ex.setExplanation(spec.explanation());
                exerciseRepository.save(ex);
            }
        }
        return savedQuiz;
    }

    public static LessonSectionDto section(String heading, List<String> paragraphs, String codeTitle, String codeSnippet) {
        return new LessonSectionDto(heading, paragraphs, codeTitle, codeSnippet, null, null);
    }

    public static LessonSectionDto section(
            String heading,
            List<String> paragraphs,
            String codeTitle,
            String codeSnippet,
            String calloutType,
            String calloutText) {
        return new LessonSectionDto(heading, paragraphs, codeTitle, codeSnippet, calloutType, calloutText);
    }

    public static ChoiceOptionDto opt(String key, String text) {
        return new ChoiceOptionDto(key, text);
    }

    public static List<ChoiceOptionDto> opts(String a, String b, String c, String d) {
        return List.of(opt("A", a), opt("B", b), opt("C", c), opt("D", d));
    }

    public static ExerciseSpec mc(String prompt, String code, List<ChoiceOptionDto> options, String correctKey, String explanation) {
        return new ExerciseSpec(ExerciseType.MULTIPLE_CHOICE, prompt, code, options, correctKey, null, null, explanation);
    }

    public static ExerciseSpec findError(String prompt, String numberedCode, List<ChoiceOptionDto> options, String correctKey, String explanation) {
        return new ExerciseSpec(ExerciseType.FIND_ERROR, prompt, numberedCode, options, correctKey, null, null, explanation);
    }

    public static ExerciseSpec predict(String prompt, String code, String expectedOutput, List<String> alternates, String hint, String explanation) {
        return new ExerciseSpec(ExerciseType.PREDICT_OUTPUT, prompt, code, null, expectedOutput, alternates, hint, explanation);
    }

    public static ExerciseSpec shortAnswer(String prompt, String code, String expectedAnswer, List<String> alternates, String hint, String explanation) {
        return new ExerciseSpec(ExerciseType.SHORT_ANSWER, prompt, code, null, expectedAnswer, alternates, hint, explanation);
    }

    public record ExerciseSpec(
            ExerciseType type,
            String prompt,
            String codeSnippet,
            List<ChoiceOptionDto> options,
            String correctAnswer,
            List<String> acceptedAnswers,
            String hint,
            String explanation
    ) {
    }
}
