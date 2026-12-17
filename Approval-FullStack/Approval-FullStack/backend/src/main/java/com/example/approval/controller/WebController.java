package com.example.approval.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {
    @GetMapping({"/login", "/register", "/requests", "/requests/{id}",
                 "/requests/{id}/edit", "/admin/users"})
    public String reactPage() {
        return "forward:/index.html";
    }
}
