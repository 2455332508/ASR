package com.zt.asrmiddleware.server.httpServer;

import org.springframework.http.MediaType;

public interface HTTPServer<T>{

    public T get(String url);

    public <C> String post(String url, C body, MediaType type);

}
