package com.hustleboardai.service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.hustleboardai.exception.CustomExceptions.AnalysisLimitExceededException;
import com.hustleboardai.model.AiAnalysisUsage;

@Service
public class AiAnalysisUsageService {

    private final MongoTemplate mongoTemplate;
    private final int dailyLimit;
    private final ZoneId timeZone;

    public AiAnalysisUsageService(
            MongoTemplate mongoTemplate,
            @Value("${app.ai.analysis.daily-request-limit:5}") int dailyLimit,
            @Value("${app.ai.analysis.time-zone:Asia/Kolkata}") String timeZone) {
        if (dailyLimit < 1) {
            throw new IllegalArgumentException("AI analysis daily limit must be at least 1");
        }
        this.mongoTemplate = mongoTemplate;
        this.dailyLimit = dailyLimit;
        this.timeZone = ZoneId.of(timeZone);
    }

    public void ensureCanRequest(String userId) {
        String usageId = usageId(userId);
        AiAnalysisUsage usage = mongoTemplate.findById(usageId, AiAnalysisUsage.class);
        if (usage != null && usage.getCount() >= dailyLimit) {
            throw new AnalysisLimitExceededException(dailyLimit);
        }
    }

    public void reserveRequest(String userId) {
        LocalDate today = LocalDate.now(timeZone);
        String usageId = userId + ":" + today;
        Query underLimit = Query.query(
                Criteria.where("_id").is(usageId).and("count").lt(dailyLimit));
        Update increment = new Update()
                .setOnInsert("userId", userId)
                .setOnInsert("date", today.toString())
                .inc("count", 1);

        AiAnalysisUsage usage;
        try {
            usage = mongoTemplate.findAndModify(
                    underLimit,
                    increment,
                    FindAndModifyOptions.options().upsert(true).returnNew(true),
                    AiAnalysisUsage.class);
        } catch (DuplicateKeyException concurrentInsert) {
            usage = mongoTemplate.findAndModify(
                    underLimit,
                    increment,
                    FindAndModifyOptions.options().returnNew(true),
                    AiAnalysisUsage.class);
        }

        if (usage == null) {
            throw new AnalysisLimitExceededException(dailyLimit);
        }
    }

    private String usageId(String userId) {
        return userId + ":" + LocalDate.now(timeZone);
    }
}
