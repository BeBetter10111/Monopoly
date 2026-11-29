package com.monopoly.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * React Router handles these URLs in the browser. When someone refreshes or opens a shared link,
 * the server must still return index.html.
 */
@Controller
public class SpaController {

    @GetMapping({"/create", "/join", "/join/{code}", "/room/{code}", "/login", "/signup"})
    public String forwardToApp() {
        return "forward:/index.html";
    }
}
