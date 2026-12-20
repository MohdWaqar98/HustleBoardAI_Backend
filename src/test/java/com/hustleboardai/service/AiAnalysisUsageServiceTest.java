package com.hustleboardai.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.hustleboardai.exception.CustomExceptions.AnalysisLimitExceededException;
import com.hustleboardai.model.AiAnalysisUsage;

@ExtendWith(MockitoExtension.class)
class AiAnalysisUsageServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;

    @Test
    void reserveRequestIncrementsUsageWhenUnderLimit() {
        AiAnalysisUsageService service = new AiAnalysisUsageService(mongoTemplate, 5, "Asia/Kolkata");
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(AiAnalysisUsage.class)))
                .thenReturn(new AiAnalysisUsage("user-1:2026-12-20", "user-1", "2026-12-20", 1));

        service.reserveRequest("user-1");

        verify(mongoTemplate).findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(AiAnalysisUsage.class));
    }

    @Test
    void reserveRequestRejectsWhenDailyLimitIsReached() {
        AiAnalysisUsageService service = new AiAnalysisUsageService(mongoTemplate, 5, "Asia/Kolkata");
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(AiAnalysisUsage.class)))
                .thenThrow(new DuplicateKeyException("Daily limit reached"))
                .thenReturn(null);

        assertThrows(AnalysisLimitExceededException.class, () -> service.reserveRequest("user-1"));

        verify(mongoTemplate, times(2)).findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(AiAnalysisUsage.class));
    }

    @Test
    void ensureCanRequestRejectsWhenDailyLimitIsReached() {
        AiAnalysisUsageService service = new AiAnalysisUsageService(mongoTemplate, 5, "Asia/Kolkata");
        when(mongoTemplate.findById(any(String.class), eq(AiAnalysisUsage.class)))
                .thenReturn(new AiAnalysisUsage("user-1:2026-12-20", "user-1", "2026-12-20", 5));

        assertThrows(AnalysisLimitExceededException.class, () -> service.ensureCanRequest("user-1"));
    }
}
