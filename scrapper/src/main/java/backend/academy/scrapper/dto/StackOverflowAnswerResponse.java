package backend.academy.scrapper.dto;

import java.util.List;

public record StackOverflowAnswerResponse(List<Item> items) {
    public record Item(long answer_id, long creation_date, String body, Owner owner) {}

    public record Owner(String display_name) {}
}
