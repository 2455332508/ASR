package com.zt.asrmiddleware.server.httpServer.impl;

import com.zt.asrmiddleware.server.httpServer.HTTPServer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

//@Component
@RequiredArgsConstructor
public class RestHTTP implements HTTPServer<String> {

    private final RestTemplate restTemplate;

    @Override
    public String get(String url) {
        return restTemplate.getForObject(url, String.class);
    }

    @Override
    public <C> String post(String url, C body, MediaType type) {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(type);

        HttpEntity<C> entity = new HttpEntity<>(body, headers);
        return restTemplate.postForObject(url, entity, String.class);
    }


}
