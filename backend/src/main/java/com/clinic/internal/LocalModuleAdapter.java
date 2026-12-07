package com.clinic.internal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

/** Maps the existing module DTO contracts without making network requests. */
public abstract class LocalModuleAdapter {
    @Autowired private ObjectMapper objectMapper;

    protected <T> T map(Object source, Class<T> type) {
        return objectMapper.copy().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).convertValue(source, type);
    }

    protected <T> List<T> list(List<?> source, Class<T> type) {
        return source.stream().map(item -> map(item, type)).toList();
    }

    protected <T> T body(ResponseEntity<T> response) {
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new ResponseStatusException(response.getStatusCode(), String.valueOf(response.getBody()));
        }
        return response.getBody();
    }
}
