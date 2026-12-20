package com.hustleboardai.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.hustleboardai.exception.CustomExceptions.PitchDeckGenerationLimitException;
import com.hustleboardai.model.PitchDeckUsage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PitchDeckUsageService {

    private static final int GENERATION_LIMIT_PER_IDEA = 3;

    private final MongoTemplate mongoTemplate;

    public int reserveGeneration(String ideaId, String userId) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(ideaId),
                Criteria.where("userId").is(userId),
                Criteria.where("count").lt(GENERATION_LIMIT_PER_IDEA)));
        Update increment = new Update()
                .setOnInsert("userId", userId)
                .inc("count", 1);

        PitchDeckUsage usage;
        try {
            usage = mongoTemplate.findAndModify(
                    query,
                    increment,
                    FindAndModifyOptions.options().upsert(true).returnNew(true),
                    PitchDeckUsage.class);
        } catch (DuplicateKeyException concurrentInsert) {
            usage = mongoTemplate.findAndModify(
                    query,
                    increment,
                    FindAndModifyOptions.options().returnNew(true),
                    PitchDeckUsage.class);
        }
        if (usage == null) {
            throw new PitchDeckGenerationLimitException(GENERATION_LIMIT_PER_IDEA);
        }
        return usage.getCount();
    }

    public void releaseGeneration(String ideaId, String userId) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(ideaId),
                Criteria.where("userId").is(userId),
                Criteria.where("count").gt(0)));
        mongoTemplate.updateFirst(query, new Update().inc("count", -1), PitchDeckUsage.class);
    }

    public void deleteUsage(String ideaId, String userId) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(ideaId),
                Criteria.where("userId").is(userId)));
        mongoTemplate.remove(query, PitchDeckUsage.class);
    }

    public int getGenerationCount(String ideaId, String userId) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(ideaId),
                Criteria.where("userId").is(userId)));
        PitchDeckUsage usage = mongoTemplate.findOne(query, PitchDeckUsage.class);
        return usage == null ? 0 : usage.getCount();
    }

    public Map<String, Integer> getGenerationCounts(String userId, List<String> ideaIds) {
        if (ideaIds.isEmpty()) {
            return Map.of();
        }

        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").in(ideaIds),
                Criteria.where("userId").is(userId)));
        return mongoTemplate.find(query, PitchDeckUsage.class).stream()
                .collect(Collectors.toMap(PitchDeckUsage::getId, PitchDeckUsage::getCount));
    }
}
