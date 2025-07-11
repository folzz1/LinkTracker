package backend.academy.scrapper.dto;

public record StackOverflowComment(String body, StackOverflowUser owner, long creationDate, String link) {}
