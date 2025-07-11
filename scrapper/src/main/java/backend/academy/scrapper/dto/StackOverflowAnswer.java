package backend.academy.scrapper.dto;

public record StackOverflowAnswer(String body, StackOverflowUser owner, long creationDate, String link) {}
