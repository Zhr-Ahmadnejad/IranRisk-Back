package ir.riskstrategy.cms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "about_page")
public class AboutPage {

    @Id
    private Short id;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "draft_content", nullable = false)
    private String draftContent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "published_content", nullable = false)
    private String publishedContent;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "draft_updated_at", nullable = false)
    private Instant draftUpdatedAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    protected AboutPage() {
    }

    public Short getId() {
        return id;
    }

    public String getDraftContent() {
        return draftContent;
    }

    public void setDraftContent(String draftContent) {
        this.draftContent = draftContent;
    }

    public String getPublishedContent() {
        return publishedContent;
    }

    public void setPublishedContent(String publishedContent) {
        this.publishedContent = publishedContent;
    }

    public Instant getDraftUpdatedAt() {
        return draftUpdatedAt;
    }

    public void setDraftUpdatedAt(Instant draftUpdatedAt) {
        this.draftUpdatedAt = draftUpdatedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
