package com.javalab.service;

import com.javalab.domain.entity.Bookmark;
import com.javalab.domain.entity.Exercise;
import com.javalab.domain.entity.Lesson;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.entity.User;
import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.dto.request.CreateBookmarkRequest;
import com.javalab.dto.response.BookmarkDto;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.exception.UnauthorizedAccessException;
import com.javalab.repository.BookmarkRepository;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.TopicRepository;
import com.javalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public BookmarkService(
            BookmarkRepository bookmarkRepository,
            UserRepository userRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository) {
        this.bookmarkRepository = bookmarkRepository;
        this.userRepository = userRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional(readOnly = true)
    public List<BookmarkDto> listBookmarks(Long userId, BookmarkTargetType filterType) {
        return bookmarkRepository.findAllDetailedByUserId(userId).stream()
                .filter(b -> filterType == null || b.getTargetType() == filterType)
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public BookmarkDto createBookmark(Long userId, CreateBookmarkRequest request) {
        String targetKey = buildTargetKey(request.targetType(), request.targetId());
        var existing = bookmarkRepository.findByUserIdAndTargetKey(userId, targetKey);
        if (existing.isPresent()) {
            Bookmark current = existing.get();
            if (request.note() != null && !request.note().isBlank()) {
                current.setNote(request.note().trim());
                bookmarkRepository.save(current);
            }
            return toDto(current);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setTargetType(request.targetType());
        bookmark.setTargetKey(targetKey);
        bookmark.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
        bookmark.setCreatedAt(Instant.now());

        switch (request.targetType()) {
            case TOPIC -> {
                Topic topic = topicRepository.findById(request.targetId())
                        .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + request.targetId()));
                bookmark.setTopic(topic);
            }
            case LESSON -> {
                Lesson lesson = lessonRepository.findWithTopicById(request.targetId())
                        .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + request.targetId()));
                bookmark.setLesson(lesson);
            }
            case EXERCISE -> {
                Exercise exercise = exerciseRepository.findWithQuizAndTopicById(request.targetId())
                        .orElseThrow(() -> new ResourceNotFoundException("Exercise not found: " + request.targetId()));
                bookmark.setExercise(exercise);
            }
        }

        Bookmark saved = bookmarkRepository.save(bookmark);
        return toDto(saved);
    }

    @Transactional
    public void deleteBookmark(Long userId, Long bookmarkId) {
        Bookmark bookmark = bookmarkRepository.findById(bookmarkId)
                .orElseThrow(() -> new ResourceNotFoundException("Bookmark not found"));
        if (!bookmark.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("Cannot remove another learner's bookmark");
        }
        bookmarkRepository.delete(bookmark);
    }

    public static String buildTargetKey(BookmarkTargetType type, Long targetId) {
        return type.name() + ":" + targetId;
    }

    private BookmarkDto toDto(Bookmark bookmark) {
        return switch (bookmark.getTargetType()) {
            case TOPIC -> {
                Topic topic = bookmark.getTopic();
                yield new BookmarkDto(
                        bookmark.getId(),
                        BookmarkTargetType.TOPIC,
                        topic.getId(),
                        topic.getTitle(),
                        topic.getModuleName() + " • " + topic.getEstimatedMinutes() + " min",
                        "/topics/" + topic.getSlug(),
                        topic.getDifficulty().getLabel(),
                        bookmark.getNote(),
                        bookmark.getCreatedAt()
                );
            }
            case LESSON -> {
                Lesson lesson = bookmark.getLesson();
                yield new BookmarkDto(
                        bookmark.getId(),
                        BookmarkTargetType.LESSON,
                        lesson.getId(),
                        lesson.getTitle(),
                        lesson.getTopic().getTitle() + " • " + lesson.getEstimatedMinutes() + " min read",
                        "/lessons/" + lesson.getId(),
                        "Lesson",
                        bookmark.getNote(),
                        bookmark.getCreatedAt()
                );
            }
            case EXERCISE -> {
                Exercise exercise = bookmark.getExercise();
                String snippetTitle = exercise.getPrompt().length() > 90
                        ? exercise.getPrompt().substring(0, 87) + "..."
                        : exercise.getPrompt();
                yield new BookmarkDto(
                        bookmark.getId(),
                        BookmarkTargetType.EXERCISE,
                        exercise.getId(),
                        snippetTitle,
                        exercise.getQuiz().getTopic().getTitle() + " • " + exercise.getQuiz().getTitle(),
                        "/practice/" + exercise.getQuiz().getId(),
                        exercise.getExerciseType().getLabel(),
                        bookmark.getNote(),
                        bookmark.getCreatedAt()
                );
            }
        };
    }
}
