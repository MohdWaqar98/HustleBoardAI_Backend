package com.hustleboardai.exception;

import org.springframework.http.HttpStatus;

public class CustomExceptions {
    public static class UserAlreadyExistsException extends RuntimeException {
        public UserAlreadyExistsException(String message) {
            super(message);
        }
    }
    public static class InvalidCredentialsException extends RuntimeException {
        public InvalidCredentialsException(String message) {
            super(message);
        }
    }
    
    public static class TokenExpiredException extends RuntimeException {
        public TokenExpiredException(String message) {
            super(message);
        }
    }
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) {
            super(message);
        }
    }

    public static class AnalysisLimitExceededException extends RuntimeException {
        public AnalysisLimitExceededException(int dailyLimit) {
            super("Daily Gemini request limit of " + dailyLimit + " reached. Try again tomorrow.");
        }
    }

    public static class PitchDeckGenerationException extends RuntimeException {
        private final HttpStatus status;

        public PitchDeckGenerationException(HttpStatus status, String message) {
            super(message);
            this.status = status;
        }

        public HttpStatus getStatus() {
            return status;
        }
    }

    public static class KanbanGenerationException extends RuntimeException {
        private final HttpStatus status;

        public KanbanGenerationException(HttpStatus status, String message) {
            super(message);
            this.status = status;
        }

        public HttpStatus getStatus() {
            return status;
        }
    }

    public static class PitchDeckGenerationLimitException extends RuntimeException {
        public PitchDeckGenerationLimitException(int limit) {
            super("This idea has reached its limit of " + limit + " pitch deck generations.");
        }
    }
    
}
