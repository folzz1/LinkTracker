package backend.academy.scrapper;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TestUpdatesController {
    @GetMapping("/updates")
    public String updates() {
        return "ok";
    }
}
