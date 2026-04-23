package com.smartcampus.smartcampus.resource;

import com.smartcampus.smartcampus.DataStore;
import com.smartcampus.smartcampus.exception.SensorUnavailableException;
import com.smartcampus.smartcampus.model.Sensor;
import com.smartcampus.smartcampus.model.SensorReading;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.*;

@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorReadingResource {

    private final String sensorId;

    public SensorReadingResource(String sensorId) {
        this.sensorId = sensorId;
    }

    @GET
    public Response getReadings() {
        Sensor sensor = DataStore.sensors.get(sensorId);
        if (sensor == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Sensor not found.")).build();
        List<SensorReading> history = DataStore.readings.getOrDefault(sensorId, new ArrayList<>());
        return Response.ok(history).build();
    }

    @POST
    public Response addReading(SensorReading reading) {
        Sensor sensor = DataStore.sensors.get(sensorId);
        if (sensor == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Sensor not found.")).build();
        if ("MAINTENANCE".equalsIgnoreCase(sensor.getStatus()))
            throw new SensorUnavailableException("Sensor '" + sensorId + "' is under MAINTENANCE.");
        if ("OFFLINE".equalsIgnoreCase(sensor.getStatus()))
            throw new SensorUnavailableException("Sensor '" + sensorId + "' is OFFLINE.");

        SensorReading newReading = new SensorReading(reading.getValue());
        DataStore.readings.computeIfAbsent(sensorId, k -> new ArrayList<>()).add(newReading);
        sensor.setCurrentValue(newReading.getValue());

        return Response.status(Response.Status.CREATED).entity(newReading).build();
    }

    private Map<String, String> errorBody(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return error;
    }
}