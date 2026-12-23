package com.zimmerh0.githubservice.exception;

public class GitHubUnavailableException extends RuntimeException {

    public GitHubUnavailableException(Throwable cause) {
        super("Unable to retrieve repository from GitHub", cause);
    }
}
