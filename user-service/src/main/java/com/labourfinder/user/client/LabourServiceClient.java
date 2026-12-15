package com.labourfinder.user.client;

import com.labourfinder.user.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

/**
 * REST client for labour-service.
 */
@Component
public class LabourServiceClient {

    private static final Logger log = LoggerFactory.getLogger(LabourServiceClient.class);

    private final RestClient restClient;

    public LabourServiceClient(@Qualifier("labourRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * @return the labour profile linked to the user, or empty if the user has none
     * @throws ServiceUnavailableException if labour-service cannot be reached
     */
    public Optional<LabourProfile> findByUserId(Long userId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/labours/by-user/{userId}", userId)
                    .retrieve()
                    .body(LabourProfile.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            log.warn("labour-service unreachable while fetching profile for user {}: {}", userId, e.getMessage());
            throw new ServiceUnavailableException("Labour service is currently unavailable");
        }
    }

    /**
     * Removes the labour profile linked to the user. A missing profile is not an error.
     */
    public void deleteByUserId(Long userId) {
        try {
            restClient.delete()
                    .uri("/api/labours/by-user/{userId}", userId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() != HttpStatus.NOT_FOUND) {
                throw e;
            }
        } catch (RestClientException e) {
            log.warn("labour-service unreachable while deleting profile for user {}: {}", userId, e.getMessage());
            throw new ServiceUnavailableException("Labour service is currently unavailable");
        }
    }
}
