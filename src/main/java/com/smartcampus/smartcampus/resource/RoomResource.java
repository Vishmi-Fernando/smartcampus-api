package com.smartcampus.smartcampus.resource;

import com.smartcampus.smartcampus.DataStore;
import com.smartcampus.smartcampus.exception.RoomNotEmptyException;
import com.smartcampus.smartcampus.model.Room;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomResource {

    @GET
    public Response getAllRooms() {
        List<Room> roomList = new ArrayList<>(DataStore.rooms.values());
        return Response.ok(roomList).build();
    }

    @POST
    public Response createRoom(Room room) {
        if (room.getId() == null || room.getId().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(errorBody("Room id is required.")).build();
        }
        if (DataStore.rooms.containsKey(room.getId())) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(errorBody("Room already exists.")).build();
        }
        if (room.getSensorIds() == null) room.setSensorIds(new ArrayList<>());
        DataStore.rooms.put(room.getId(), room);
        return Response.status(Response.Status.CREATED).entity(room).build();
    }

    @GET
    @Path("/{roomId}")
    public Response getRoom(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);
        if (room == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Room not found.")).build();
        return Response.ok(room).build();
    }

    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);
        if (room == null) return Response.status(Response.Status.NOT_FOUND)
                .entity(errorBody("Room not found.")).build();
        if (!room.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException("Room '" + roomId + "' still has "
                    + room.getSensorIds().size() + " sensor(s). Remove them first.");
        }
        DataStore.rooms.remove(roomId);
        Map<String, String> msg = new HashMap<>();
        msg.put("message", "Room '" + roomId + "' deleted.");
        return Response.ok(msg).build();
    }

    private Map<String, String> errorBody(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return error;
    }
}