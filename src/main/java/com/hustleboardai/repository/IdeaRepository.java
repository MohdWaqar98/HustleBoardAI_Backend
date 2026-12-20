package com.hustleboardai.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.hustleboardai.model.Idea;

@Repository
public interface IdeaRepository extends MongoRepository<Idea, String> {
    
    List<Idea> findByUserIdOrderByCreatedAtDesc(String userId);
    
    Optional<Idea> findByIdAndUserId(String id, String userId);
 
    Long countByUserId(String userId);
 
    List<Idea> findByUserIdAndStatus(String userId, String status);
}
