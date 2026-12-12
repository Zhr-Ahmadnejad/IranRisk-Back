package ir.riskstrategy.cms;

import ir.riskstrategy.cms.dto.AboutAdminResponse;
import ir.riskstrategy.cms.dto.AboutContent;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/pages/about")
public class AboutPageController {

    private final AboutPageService aboutPageService;

    public AboutPageController(AboutPageService aboutPageService) {
        this.aboutPageService = aboutPageService;
    }

    @GetMapping
    public AboutAdminResponse get() {
        return aboutPageService.getAdmin();
    }

    @PutMapping
    public AboutAdminResponse update(@Valid @RequestBody AboutContent draft) {
        return aboutPageService.updateDraft(draft);
    }

    @PostMapping("/publish")
    public AboutAdminResponse publish() {
        return aboutPageService.publish();
    }
}
