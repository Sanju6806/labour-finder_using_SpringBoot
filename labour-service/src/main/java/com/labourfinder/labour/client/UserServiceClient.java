package com.labourfinder.labour.client;

import com.labourfinder.labour.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * REST client for user-service.
 */
@Component
public class UserServiceClient {

    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

    private final RestClient restClient;

    public UserServiceClient(@Qualifier("userRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Finds or creates the LABOUR account for this email in user-service.
     *
     * @throws ServiceUnavailableException if user-service is down or failing
     * @throws IllegalArgumentException    if user-service rejects the data
     */
    public UserAccount ensureLabourAccount(String fullName, String email, String phone, String city) {
        Map<String, String> body = Map.of("fullName", fullName, "email", email, "phone", phone, "city", city);
        try {
            UserAccount account = restClient.post()
                    .uri("/api/users/labour-accounts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(UserAccount.class);
            if (account == null || account.id() == null) {
                throw new ServiceUnavailableException("User service returned an empty account");
            }
            return account;
        } catch (HttpClientErrorException e) {
            throw new IllegalArgumentException("User service rejected the account: " + e.getResponseBodyAsString());
        } catch (ResourceAccessException | HttpServerErrorException e) {
            log.warn("user-service call failed for {}: {}", email, e.getMessage());
            throw new ServiceUnavailableException("User service is currently unavailable, please try again shortly");
        }
    }
}
