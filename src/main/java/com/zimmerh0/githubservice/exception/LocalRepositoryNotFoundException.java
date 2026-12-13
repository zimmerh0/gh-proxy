package com.zimmerh0.githubservice.exception;

public class LocalRepositoryNotFoundException extends RuntimeException{

    public LocalRepositoryNotFoundException(String fullName){
        super("Repository not saved locally: " + fullName);
    }
}
