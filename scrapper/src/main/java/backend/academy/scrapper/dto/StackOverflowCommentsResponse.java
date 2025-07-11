package backend.academy.scrapper.dto;

import java.util.List;

public record StackOverflowCommentsResponse(List<Item> items) {
    public record Item(long comment_id, long creation_date, String body, Owner owner) {}

    public record Owner(String display_name) {}
}
