package com.smartcampus.smartcampus.exception;

import javax.ws.rs.NotSupportedException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.HashMap;
import java.util.Map;

@Provider
public class NotSupportedExceptionMapper implements ExceptionMapper<NotSupportedException> {

    @Override
    public Response toResponse(NotSupportedException exception) {
        Map<String, Object> error = new HashMap<>();
        error.put("status", 415);
        error.put("error", "Unsupported Media Type");
        error.put("message", "Content-Type must be application/json. Received an unsupported format.");
        return Response.status(415)
                .type(MediaType.APPLICATION_JSON)
                .entity(error)
                .build();
    }
}