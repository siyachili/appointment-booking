package za.co.capitec.booking.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The React app is bundled into the same jar (see the root Dockerfile).
 * Its client-side routes must return index.html so a browser refresh on e.g. /manage still works.
 */
@Controller
public class SpaForwardingController {

    @GetMapping({"/", "/manage", "/admin"})
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
