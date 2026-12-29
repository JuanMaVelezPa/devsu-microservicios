package dev.jotaeme.eventbank.account.api;

import dev.jotaeme.eventbank.account.domain.exception.ResourceNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoints. This class is not part of the application.
 */
@RestController
@RequestMapping("/api/_platform")
class PlatformTestController {

    @GetMapping("/not-found")
    public void notFound() {
        throw new ResourceNotFoundException("ACCOUNT_NOT_FOUND", "Account not found");
    }
}
