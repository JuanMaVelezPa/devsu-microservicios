package dev.jotaeme.eventbank.account.api.controller;

import dev.jotaeme.eventbank.account.domain.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/api/_platform")
public class PlatformTestController {

    @GetMapping("/not-found")
    public void notFound() {
        throw new ResourceNotFoundException("CUENTA_NOT_FOUND", "Cuenta no encontrada");
    }
}
