package com.agdi;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class LandingController {
    private final LandingService landing;

    LandingController(LandingService landing) {
        this.landing = landing;
    }

    @GetMapping("/api/landing")
    LandingDtos.Landing landing() {
        return landing.landing();
    }

    @GetMapping("/api/admin/landing/entries")
    List<LandingDtos.Entry> entries() {
        return landing.entries();
    }

    @GetMapping("/api/admin/landing/entries/{key}")
    LandingDtos.Entry entry(@PathVariable String key) {
        return landing.entry(key);
    }

    @PostMapping("/api/admin/landing/entries")
    @ResponseStatus(HttpStatus.CREATED)
    LandingDtos.Entry create(@Valid @RequestBody LandingDtos.Create input) {
        return landing.create(input);
    }

    @PutMapping("/api/admin/landing/entries/{key}")
    LandingDtos.Entry update(@PathVariable String key, @Valid @RequestBody LandingDtos.Update input) {
        return landing.update(key, input);
    }

    @DeleteMapping("/api/admin/landing/entries/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String key) {
        landing.delete(key);
    }
}
