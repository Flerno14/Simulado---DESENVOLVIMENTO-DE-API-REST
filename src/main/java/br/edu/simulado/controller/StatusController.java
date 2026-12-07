package br.edu.simulado.controller;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class StatusController {
    @GetMapping("/status")
    public Map<String, String> status() {
        return Map.of("status", "online");
    }
}
