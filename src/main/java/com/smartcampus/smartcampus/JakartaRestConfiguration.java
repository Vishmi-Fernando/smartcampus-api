package com.smartcampus.smartcampus;

import com.smartcampus.smartcampus.exception.*;
import com.smartcampus.smartcampus.filter.LoggingFilter;
import com.smartcampus.smartcampus.resource.DiscoveryResource;
import com.smartcampus.smartcampus.resource.RoomResource;
import com.smartcampus.smartcampus.resource.SensorResource;
import org.glassfish.jersey.jackson.JacksonFeature;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;
import java.util.HashSet;
import java.util.Set;

@ApplicationPath("/api/v1")
public class JakartaRestConfiguration extends Application {

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();

        // Resources
        classes.add(DiscoveryResource.class);
        classes.add(RoomResource.class);
        classes.add(SensorResource.class);

        // Exception Mappers
        classes.add(RoomNotEmptyExceptionMapper.class);
        classes.add(LinkedResourceNotFoundExceptionMapper.class);
        classes.add(SensorUnavailableExceptionMapper.class);
        classes.add(GlobalExceptionMapper.class);
        classes.add(NotSupportedExceptionMapper.class);

        // Filters
        classes.add(LoggingFilter.class);

        // Jackson JSON support
        classes.add(JacksonFeature.class);

        return classes;
    }
}