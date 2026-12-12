package ir.riskstrategy.cms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ir.riskstrategy.cms.dto.AboutAdminResponse;
import ir.riskstrategy.cms.dto.AboutContent;
import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class AboutPageService {

    private static final short PAGE_ID = 1;

    private final AboutPageRepository pages;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AboutPageService(AboutPageRepository pages, ObjectMapper objectMapper, Clock clock) {
        this.pages = pages;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AboutAdminResponse getAdmin() {
        AboutPage page = load();
        return new AboutAdminResponse(
                !readTree(page.getDraftContent()).equals(readTree(page.getPublishedContent())),
                page.getDraftUpdatedAt(),
                page.getPublishedAt(),
                read(page.getDraftContent()),
                read(page.getPublishedContent())
        );
    }

    @Transactional(readOnly = true)
    public AboutContent getPublished() {
        return read(load().getPublishedContent());
    }

    @Transactional
    public AboutAdminResponse updateDraft(AboutContent draft) {
        AboutPage page = load();
        page.setDraftContent(write(draft));
        page.setDraftUpdatedAt(Instant.now(clock));
        return getAdmin();
    }

    @Transactional
    public AboutAdminResponse publish() {
        AboutPage page = load();
        page.setPublishedContent(page.getDraftContent());
        page.setPublishedAt(Instant.now(clock));
        return getAdmin();
    }

    private AboutPage load() {
        return pages.findById(PAGE_ID).orElseThrow(() ->
                new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "About page content is not available."));
    }

    private AboutContent read(String json) {
        try {
            return objectMapper.readValue(json, AboutContent.class);
        } catch (JsonProcessingException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "About page content is not available.");
        }
    }

    private JsonNode readTree(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "About page content is not available.");
        }
    }

    private String write(AboutContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (JsonProcessingException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "About page content could not be saved.");
        }
    }
}
