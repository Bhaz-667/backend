package com.kalos.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @GetMapping("/test")
    public String testConnexion() {
        return "Le backend de KALOS est opérationnel !";
    }
}