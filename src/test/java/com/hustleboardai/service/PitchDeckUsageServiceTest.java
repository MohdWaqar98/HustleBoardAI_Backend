package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.hustleboardai.exception.CustomExceptions.PitchDeckGenerationLimitException;
import com.hustleboardai.model.PitchDeckUsage;

@ExtendWith(MockitoExtension.class)
class PitchDeckUsageServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;

    @Test
    void reserveGenerationReturnsAtomicallyUpdatedCount() {
        PitchDeckUsageService service = new PitchDeckUsageService(mongoTemplate);
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(PitchDeckUsage.class)))
                .thenReturn(PitchDeckUsage.builder().count(2).build());

        assertEquals(2, service.reserveGeneration("idea-1", "user-1"));
    }

    @Test
    void reserveGenerationRejectsWhenIdeaHasReachedItsLimit() {
        PitchDeckUsageService service = new PitchDeckUsageService(mongoTemplate);
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(PitchDeckUsage.class)))
                .thenReturn(null);

        assertThrows(
                PitchDeckGenerationLimitException.class,
                () -> service.reserveGeneration("idea-1", "user-1"));
    }

    @Test
    void releaseGenerationDecrementsReservedCount() {
        PitchDeckUsageService service = new PitchDeckUsageService(mongoTemplate);

        service.releaseGeneration("idea-1", "user-1");

        verify(mongoTemplate).updateFirst(any(Query.class), any(Update.class), eq(PitchDeckUsage.class));
    }

    @Test
    void deleteUsageRemovesTheUserScopedUsageRecord() {
        PitchDeckUsageService service = new PitchDeckUsageService(mongoTemplate);

        service.deleteUsage("idea-1", "user-1");

        verify(mongoTemplate).remove(any(Query.class), eq(PitchDeckUsage.class));
    }
}
