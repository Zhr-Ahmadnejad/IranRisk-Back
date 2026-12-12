package ir.riskstrategy.cms;

import ir.riskstrategy.cms.dto.AboutContent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/v1/pages/about")
public class PublicAboutController {

    private final AboutPageService aboutPageService;

    public PublicAboutController(AboutPageService aboutPageService) {
        this.aboutPageService = aboutPageService;
    }

    @GetMapping
    public AboutContent get() {
        return aboutPageService.getPublished();
    }
}
