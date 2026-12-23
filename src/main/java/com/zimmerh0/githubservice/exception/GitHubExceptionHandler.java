package com.zimmerh0.githubservice.exception;

import com.zimmerh0.githubservice.dto.ErrorMessageDto;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GitHubExceptionHandler {

    @ExceptionHandler(FeignException.NotFound.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorMessageDto handleNotFound(FeignException.NotFound exception) {
        return new ErrorMessageDto("Repository not found");
    }

    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorMessageDto handleGitHubError(FeignException exception) {
        log.warn("GitHub request failed with status {}", exception.status());
        return new ErrorMessageDto("Unable to retrieve repository from GitHub");
    }

    @ExceptionHandler(GitHubUnavailableException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorMessageDto handleUnavailable(GitHubUnavailableException exception) {
        return new ErrorMessageDto(exception.getMessage());
    }

    @ExceptionHandler(LocalRepositoryNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorMessageDto handleLocalNotFound(LocalRepositoryNotFoundException exception){
        return new ErrorMessageDto(exception.getMessage());
    }
}
