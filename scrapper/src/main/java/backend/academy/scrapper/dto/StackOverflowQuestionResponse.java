package backend.academy.scrapper.dto;

import java.util.List;

public record StackOverflowQuestionResponse(List<Item> items) {
    public record Item(String title, long last_activity_date, Owner owner) {}

    public record Owner(String display_name) {}
}
