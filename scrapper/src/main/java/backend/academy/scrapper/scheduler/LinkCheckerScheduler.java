package backend.academy.scrapper.scheduler;

import backend.academy.scrapper.ScrapperConfig;
import backend.academy.scrapper.client.GitHubClient;
import backend.academy.scrapper.client.StackOverflowClient;
import backend.academy.scrapper.dto.*;
import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import backend.academy.scrapper.service.LinkService;
import backend.academy.scrapper.service.NotificationService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkCheckerScheduler {
    private static Logger log = LoggerFactory.getLogger(LinkCheckerScheduler.class);
    private static final DateTimeFormatter STACKOVERFLOW_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final int PREVIEW_LENGTH = 200;

    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final LinkService linkService;
    private final NotificationService notificationService;
    private final ScrapperConfig scrapperConfig;

    @Scheduled(fixedRate = 60000)
    public void checkLinks() {
        log.info("Запуск проверки изменений...");

        List<UserEntity> users = linkService.getAllUsers();
        if (users.isEmpty()) {
            log.info("Нет пользователей для проверки.");
            return;
        }

        for (UserEntity user : users) {
            int page = 0;
            int size = scrapperConfig.pageSize();
            List<LinkEntity> links;

            do {
                Pageable pageable = PageRequest.of(page, size);
                links = linkService.getLinks(user, pageable);
                log.debug("Проверка ссылок для пользователя {}: {}", user.getChatId(), links.size());

                for (LinkEntity link : links) {
                    try {
                        if (isGitHubLink(link.getUrl())) {
                            checkGitHubLink(user, link);
                        } else if (isStackOverflowLink(link.getUrl())) {
                            checkStackOverflowLink(user, link);
                        } else {
                            log.warn("Неизвестный тип ссылки: {}", link.getUrl());
                        }
                    } catch (Exception e) {
                        log.error("Ошибка при проверке ссылки {}: {}", link.getUrl(), e.getMessage(), e);
                    }
                }
                page++;
            } while (!links.isEmpty());
        }

        log.info("Проверка изменений завершена. Обработано пользователей: {}", users.size());
    }

    private boolean isGitHubLink(String url) {
        return url != null && url.contains("github.com");
    }

    private boolean isStackOverflowLink(String url) {
        return url != null && url.contains("stackoverflow.com");
    }

    private void checkGitHubLink(UserEntity user, LinkEntity link) {
        String[] parts = link.getUrl().split("/");
        if (parts.length < 5) {
            log.warn("Некорректный URL GitHub: {}", link.getUrl());
            return;
        }
        String owner = parts[3];
        String repo = parts[4];

        try {
            GitHubRepoResponse repoInfo = gitHubClient.getRepositoryInfo(owner, repo);
            if (repoInfo == null) return;

            String currentLastUpdated = repoInfo.pushedAt();
            String previousLastUpdated = link.getDescription();

            if (previousLastUpdated == null || !previousLastUpdated.equals(currentLastUpdated)) {
                Instant lastCheckTime =
                        previousLastUpdated != null ? Instant.parse(previousLastUpdated) : Instant.EPOCH;

                List<GitHubPullRequest> pullRequests = gitHubClient.getPullRequests(owner, repo).stream()
                        .filter(pr -> Instant.parse(pr.createdAt()).isAfter(lastCheckTime))
                        .collect(Collectors.toList());

                List<GitHubIssue> issues = gitHubClient.getIssues(owner, repo).stream()
                        .filter(issue -> Instant.parse(issue.createdAt()).isAfter(lastCheckTime))
                        .collect(Collectors.toList());

                for (GitHubPullRequest pr : pullRequests) {
                    String message = String.format(
                            "📌 Новый PR в %s/%s%n" + "🔹 Название: %s%n"
                                    + "👤 Автор: %s%n"
                                    + "⏰ Время создания: %s%n"
                                    + "📝 Описание: %s%n"
                                    + "🔗 Ссылка: %s",
                            owner,
                            repo,
                            pr.title(),
                            pr.user().login(),
                            pr.getFormattedDate(),
                            getPreview(pr.body()),
                            pr.htmlUrl());
                    sendNotification(user.getChatId(), message, pr.htmlUrl());
                }

                for (GitHubIssue issue : issues) {
                    String message = String.format(
                            "📌 Новая Issue в %s/%s%n" + "🔹 Название: %s%n"
                                    + "👤 Автор: %s%n"
                                    + "⏰ Время создания: %s%n"
                                    + "📝 Описание: %s%n"
                                    + "🔗 Ссылка: %s",
                            owner,
                            repo,
                            issue.title(),
                            issue.user().login(),
                            issue.getFormattedDate(),
                            getPreview(issue.body()),
                            issue.htmlUrl());
                    sendNotification(user.getChatId(), message, issue.htmlUrl());
                }

                linkService.updateLinkDescription(user, link.getUrl(), currentLastUpdated);
            }
        } catch (Exception e) {
            log.error("Ошибка при обработке GitHub репозитория {}/{}: {}", owner, repo, e.getMessage());
        }
    }

    private String getPreview(String text) {
        if (text == null || text.isEmpty()) {
            return "нет описания";
        }
        String cleanText = text.replaceAll("[#*`~]", "")
                .replaceAll("<[^>]*>", "")
                .replaceAll("\\r?\\n", " ")
                .trim();
        return cleanText.length() > PREVIEW_LENGTH ? cleanText.substring(0, PREVIEW_LENGTH) + "..." : cleanText;
    }

    private void checkStackOverflowLink(UserEntity user, LinkEntity link) {
        String[] parts = link.getUrl().split("/");
        if (parts.length < 5) {
            log.warn("Некорректный URL StackOverflow: {}", link.getUrl());
            return;
        }

        int questionId;
        try {
            questionId = Integer.parseInt(parts[4]);
        } catch (NumberFormatException e) {
            log.warn("Некорректный ID вопроса: {}", link.getUrl());
            return;
        }

        try {
            StackOverflowQuestionResponse questionResponse = stackOverflowClient.getQuestionInfo(questionId);
            if (questionResponse.items() == null || questionResponse.items().isEmpty()) {
                log.warn("Вопрос {} не найден", questionId);
                return;
            }

            String questionText = questionResponse.items().get(0).title();

            StackOverflowAnswerResponse answersResponse = stackOverflowClient.getAnswers(questionId);
            StackOverflowCommentsResponse commentsResponse = stackOverflowClient.getComments(questionId);

            long previousLastUpdated = link.getDescription() != null ? Long.parseLong(link.getDescription()) : 0;

            List<StackOverflowAnswerResponse.Item> newAnswers = answersResponse.items() != null
                    ? answersResponse.items().stream()
                            .filter(answer -> answer.creation_date() > previousLastUpdated)
                            .collect(Collectors.toList())
                    : Collections.emptyList();

            List<StackOverflowCommentsResponse.Item> newComments = commentsResponse.items() != null
                    ? commentsResponse.items().stream()
                            .filter(comment -> comment.creation_date() > previousLastUpdated)
                            .collect(Collectors.toList())
                    : Collections.emptyList();

            for (StackOverflowAnswerResponse.Item answer : newAnswers) {
                String message = String.format(
                        "💬 Новый ответ на вопрос: %s%n" + "👤 Автор: %s%n"
                                + "⏰ Время: %s%n"
                                + "📝 Превью: %s%n"
                                + "🔗 Ссылка: %s",
                        questionText,
                        answer.owner() != null ? answer.owner().display_name() : "Аноним",
                        STACKOVERFLOW_DATE_FORMATTER.format(Instant.ofEpochSecond(answer.creation_date())),
                        getPreview(answer.body()),
                        link.getUrl() + "#answer-" + answer.answer_id());
                sendNotification(user.getChatId(), message, link.getUrl());
            }

            for (StackOverflowCommentsResponse.Item comment : newComments) {
                String message = String.format(
                        "💭 Новый комментарий к вопросу: %s%n" + "👤 Автор: %s%n"
                                + "⏰ Время: %s%n"
                                + "📝 Превью: %s%n"
                                + "🔗 Ссылка: %s",
                        questionText,
                        comment.owner() != null ? comment.owner().display_name() : "Аноним",
                        STACKOVERFLOW_DATE_FORMATTER.format(Instant.ofEpochSecond(comment.creation_date())),
                        getPreview(comment.body()),
                        link.getUrl() + "#comment-" + comment.comment_id());
                sendNotification(user.getChatId(), message, link.getUrl());
            }

            long maxAnswerTime = newAnswers.stream()
                    .mapToLong(StackOverflowAnswerResponse.Item::creation_date)
                    .max()
                    .orElse(previousLastUpdated);

            long maxCommentTime = newComments.stream()
                    .mapToLong(StackOverflowCommentsResponse.Item::creation_date)
                    .max()
                    .orElse(previousLastUpdated);

            long newLastUpdated = Math.max(maxAnswerTime, maxCommentTime);

            linkService.updateLinkDescription(user, link.getUrl(), String.valueOf(newLastUpdated));

        } catch (Exception e) {
            log.error("Ошибка при обработке вопроса {}: {}", questionId, e.getMessage(), e);
        }
    }

    private void sendNotification(Long chatId, String message, String url) {
        try {
            LinkUpdateRequest request = new LinkUpdateRequest(List.of(chatId), url, message.replace("\n", " "));

            notificationService.send(request);
            log.debug("Уведомление отправлено для chatId: {}", chatId);
        } catch (Exception e) {
            log.error("Ошибка при отправке уведомления: {}", e.getMessage(), e);
        }
    }

    public void setLogger(Logger logger) {
        log = logger;
    }
}
