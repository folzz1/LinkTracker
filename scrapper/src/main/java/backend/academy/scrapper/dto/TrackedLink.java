package backend.academy.scrapper.dto;

public class TrackedLink {
    private final Long id;
    private final String url;
    private String lastUpdated;

    public TrackedLink(Long id, String url, String lastUpdated) {
        this.id = id;
        this.url = url;
        this.lastUpdated = lastUpdated;
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
