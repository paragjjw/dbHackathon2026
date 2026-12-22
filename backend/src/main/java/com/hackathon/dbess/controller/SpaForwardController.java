package com.hackathon.dbess.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards Angular client-side routes to the SPA shell (index.html) so that
 * deep-links / browser refreshes work when the built Angular app is served as
 * static content from Spring Boot (single-container Cloud Run deployment).
 *
 * API routes ({@code /api/**}), Swagger and static assets (any path containing a
 * dot, e.g. main-XXXX.js) are intentionally excluded by the path patterns below.
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {"/", "/{path:[^\\.]*}", "/{path:[^\\.]*}/**"})
    public String forward() {
        return "forward:/index.html";
    }
}

