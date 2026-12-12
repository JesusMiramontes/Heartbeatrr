package xyz.miramontes.heartbeatrr.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Checks the health of a single HTTP endpoint. Network errors and 5xx responses are retried with
 * the {@link RetryTemplate}; when the retries run out the endpoint is reported as {@link
 * HttpStatus#SERVICE_UNAVAILABLE}. 4xx responses count as reachable and are not retried.
 */
@Service
@Slf4j
public class RetryableHealthCheckService {

    private final RetryTemplate retryTemplate;
    private final RestTemplate restTemplate;

    /**
     * @param retryTemplate the retry policy for each check
     * @param connectionTimeout connect and read timeout, in milliseconds
     */
    public RetryableHealthCheckService(
            RetryTemplate retryTemplate,
            @Value("${heartbeatrr.connection.timeout}") int connectionTimeout) {
        this.retryTemplate = retryTemplate;
        this.restTemplate = createRestTemplate(connectionTimeout);
    }

    /**
     * Checks the health of the specified endpoint with retry logic for transient network failures.
     *
     * @param endpointUrl The URL of the service to check.
     * @return ResponseEntity containing the status of the service.
     */
    public ResponseEntity<String> checkEndpoint(String endpointUrl) {
        return retryTemplate.execute(
                context -> {
                    try {
                        ResponseEntity<String> response =
                                restTemplate.getForEntity(endpointUrl, String.class);
                        return handleSuccess(endpointUrl, response);
                    } catch (ResourceAccessException e) {
                        // Log, then re-throw so the RetryTemplate tries again
                        handleFailure(endpointUrl, e);
                        throw e;
                    } catch (HttpClientErrorException e) {
                        return handleClientError(endpointUrl, e);
                    }
                },
                context -> handleRecover(endpointUrl));
    }

    /** Handles the case when the service is successfully reachable. */
    private ResponseEntity<String> handleSuccess(
            String endpointUrl, ResponseEntity<String> response) {
        log.debug("Received status {} from {}", response.getStatusCode(), endpointUrl);
        return new ResponseEntity<>(
                "Service is alive with status: " + response.getStatusCode(),
                response.getStatusCode());
    }

    /** Handles failures when a network error occurs, logs the error for monitoring. */
    private void handleFailure(String endpointUrl, ResourceAccessException exception) {
        log.error("Unable to connect to {}: {}", endpointUrl, exception.getMessage());
    }

    /** Handles client-side errors (4xx responses) from the service. */
    private ResponseEntity<String> handleClientError(
            String endpointUrl, HttpClientErrorException exception) {
        log.debug("Client error on {}: {}", endpointUrl, exception.getStatusCode());
        return new ResponseEntity<>(
                "Service responded with error: " + exception.getStatusCode(),
                exception.getStatusCode());
    }

    /** Handles fallback logic when retries are exhausted. */
    private ResponseEntity<String> handleRecover(String endpointUrl) {
        log.error("Failed to connect to {} after retries", endpointUrl);
        return new ResponseEntity<>(
                "Failed to connect to " + endpointUrl + " after retries",
                HttpStatus.SERVICE_UNAVAILABLE);
    }

    /** Creates a RestTemplate whose connect and read timeouts are both {@code timeout} ms. */
    private static RestTemplate createRestTemplate(int timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return new RestTemplate(factory);
    }
}
