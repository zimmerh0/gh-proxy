package com.zimmerh0.githubservice.client;

import feign.FeignException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

public class GitHubErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String methodKey, Response response) {
        FeignException exception = FeignException.errorStatus(methodKey, response);
        int status = response.status();
        if (status == 502 || status == 503 || status == 504) {
            return new RetryableException(status, exception.getMessage(), response.request().httpMethod(),
                    exception, (Long) null, response.request());
        }
        return exception;
    }
}
