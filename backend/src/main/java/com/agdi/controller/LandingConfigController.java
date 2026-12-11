package com.agdi.controller;

import java.util.List;
import java.util.Map;
import com.agdi.dto.request.LandingRequest;
import com.agdi.dto.response.LandingResponse;
import com.agdi.service.LandingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
class LandingConfigController {
    private final LandingService landing;

    LandingConfigController(LandingService landing) {
        this.landing = landing;
    }

    @GetMapping("/api/landing")
    LandingResponse.Landing landing() {
        return landing.landing();
    }

    @GetMapping("/api/admin/landing/entries")
    List<LandingResponse.Entry> entries() {
        return landing.entries();
    }

    @GetMapping("/api/admin/landing/entries/{key}")
    LandingResponse.Entry entry(@PathVariable String key) {
        return landing.entry(key);
    }

    @PostMapping("/api/admin/landing/entries")
    @ResponseStatus(HttpStatus.CREATED)
    LandingResponse.Entry create(@Valid @RequestBody LandingRequest.Create input) {
        return landing.create(input);
    }

    @PutMapping("/api/admin/landing/entries/{key}")
    LandingResponse.Entry update(@PathVariable String key, @Valid @RequestBody LandingRequest.Update input) {
        return landing.update(key, input);
    }

    @DeleteMapping("/api/admin/landing/entries/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String key) {
        landing.delete(key);
    }

    @PutMapping("/api/admin/landing/entries")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveLanding(@RequestBody @Valid Map<
            @NotBlank @Size(max = 60) String, @Size(max = 2000) String> entries) {
        landing.saveEntries(entries);
    }
}
