package com.teatro.sicuro.biglietteria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String home() {
        // Cerca il file index.html nella cartella templates
        return "index";
    }
}
