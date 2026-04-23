package com.smartcampus.smartcampus.resource;

import com.smartcampus.smartcampus.DataStore;
import com.smartcampus.smartcampus.exception.LinkedResourceNotFoundException;
import com.smartcampus.smartcampus.model.Room;
import com.smartcampus.smartcampus.model.Sensor;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.*;
import java.util.stream.Collectors;

@Path("/sensors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorResource {

    @GET
    public Response getAllSensors(@QueryParam("type") String type) {
        List<Sensor> list = new ArrayList<>(DataStore.sensors.values());
        if (type != null && !type.isBlank()) {
            list = list.stream()
                    .filter(s -> s.getType().equalsIgnoreCase(type))
                    .collect(Collectors.toList());
        }
        return Response.ok(list).build();
    }

    @POST
    public Response createSensor(Sensor sensor) {
        if (sensor.getId() == null || sensor.getId().isBlank())
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(errorBody("Sensor id is required.")).build();
        if (DataStore.sensors.containsKey(sensor.getId()))
            return Response.status(Response.Status.CONFLICT)
                    .entity(errorBody("Sensor already exists.")).build();

        String roomId = sensor.getRoomId();
        if (roomId == null || !DataStore.rooms.containsKey(roomId))
            throw new LinkedResourceNotFoundException(
                    "Room '" + roomId + "' does not exist.");

        if (sensor.getStatus() == null || sensor.getStatus().isBlank())
            sensor.setStatus("ACTIVE");

        DataStore.sensors.put(sensor.getId(), sensor);
        DataStore.readings.put(sensor.getId(), new ArrayList<>());

        Room room = DataStore.rooms.get(roomId);
        room.getSensorIds().add(sensor.getId());

        return Response.status(Response.Status.CREATED).entity(sensor).build();
    }

    @GET
    @Path("/{sensorId}")
    public Response getSensor(@PathParam("sensorId") String sensorId) {
        Sensor sensor = DataStore.sensors.get(sensorId);
        if (sensor == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Sensor not found.")).build();
        return Response.ok(sensor).build();
    }

    @DELETE
    @Path("/{sensorId}")
    public Response deleteSensor(@PathParam("sensorId") String sensorId) {
        Sensor sensor = DataStore.sensors.get(sensorId);
        if (sensor == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Sensor not found.")).build();
        Room room = DataStore.rooms.get(sensor.getRoomId());
        if (room != null) room.getSensorIds().remove(sensorId);
        DataStore.sensors.remove(sensorId);
        DataStore.readings.remove(sensorId);
        Map<String, String> msg = new HashMap<>();
        msg.put("message", "Sensor '" + sensorId + "' deleted.");
        return Response.ok(msg).build();
    }

    @Path("/{sensorId}/readings")
    public SensorReadingResource getSensorReadings(@PathParam("sensorId") String sensorId) {
        return new SensorReadingResource(sensorId);
    }

    private Map<String, String> errorBody(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return error;
    }
}