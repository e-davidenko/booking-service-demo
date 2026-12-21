package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@SpringBootTest(properties = "spring.mongodb.database=panel")
@ActiveProfiles("demo")
class BookingControllerTest extends MongoIntegrationTest {
    private static final String SLOT = "/api/rooms?from=2026-12-19T14:00&to=2026-12-19T15:00";
    private static final String REQUEST = """
            {"roomCode":"A-101","from":"2026-12-19T14:00","to":"2026-12-19T15:00"}
            """;
    @Autowired ObjectMapper json;
    private MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @Transactional
    void listsIncidentsAndRequeuesOnlyTheSelectedOccurrence() throws Exception {
        var created = mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("2026-12-19", "2026-12-20")))
                .andExpect(status().isCreated()).andReturn().getResponse();
        var bookingId = UUID.fromString(json.readTree(created.getContentAsByteArray()).get("bookingId").asString());
        var eventId = event(eventOf(bookingId, "BookingCreated")).get("_id", UUID.class);
        updateEvent(where("_id").is(eventId), new Update().set("status", "INCIDENT").currentDate("incidentAt")
                .set("attempts", 3).set("lastError", "Service unavailable"));

        mvc.perform(get("/admin/incidents")).andExpect(status().isOk()).andExpect(view().name("incidents"));
        var result = mvc.perform(get("/api/admin/incidents").param("bookingId", bookingId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.items[0].attempts").value(3))
                .andExpect(jsonPath("$.items[0].lastError").value("Service unavailable"))
                .andReturn().getResponse();
        var incidentAt = json.readTree(result.getContentAsByteArray()).get("items").get(0).get("incidentAt");
        var retry = post("/api/admin/incidents/{id}/retry", eventId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"incidentAt\":" + incidentAt + "}");
        mvc.perform(retry).andExpect(status().isNoContent());
        mvc.perform(retry).andExpect(status().isConflict());

        assertEquals("PENDING", event(where("_id").is(eventId)).getString("status"));
        assertEquals(0, event(where("_id").is(eventId)).getInteger("attempts"));
        mvc.perform(get("/api/admin/incidents").param("bookingId", bookingId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    @Transactional
    void manuallyHandlesIncidentAndPreservesDiagnostics() throws Exception {
        var created = mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("2026-12-19", "2026-12-21")))
                .andExpect(status().isCreated()).andReturn().getResponse();
        var bookingId = UUID.fromString(json.readTree(created.getContentAsByteArray()).get("bookingId").asString());
        var eventId = event(eventOf(bookingId, "BookingCreated")).get("_id", UUID.class);
        updateEvent(where("_id").is(eventId), new Update().set("status", "INCIDENT")
                .set("incidentAt", Date.from(Instant.parse("2026-12-21T11:00:00Z")))
                .set("attempts", 3).set("lastError", "Service unavailable"));
        var body = """
                {"incidentAt":"2026-12-21T11:00:00Z"}
                """;
        var handle = post("/api/admin/incidents/{id}/handle", eventId)
                .contentType(MediaType.APPLICATION_JSON).content(body);
        mvc.perform(handle).andExpect(status().isNoContent());
        mvc.perform(handle).andExpect(status().isConflict());
        mvc.perform(post("/api/admin/incidents/{id}/retry", eventId)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());

        mvc.perform(get("/api/admin/incidents").param("bookingId", bookingId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get("/api/admin/incidents").param("bookingId", bookingId.toString()).param("handled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].status").value("HANDLED_MANUALLY"))
                .andExpect(jsonPath("$.items[0].handledAt").isNotEmpty())
                .andExpect(jsonPath("$.items[0].attempts").value(3))
                .andExpect(jsonPath("$.items[0].lastError").value("Service unavailable"));
    }

    @Test
    void createsForDemoUserRejectsOverlapAndReleasesRoomAfterCancellation() throws Exception {
        mvc.perform(get(SLOT)).andExpect(status().isOk()).andExpect(jsonPath("$.rooms.length()").value(6));
        var result = mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated()).andReturn().getResponse();
        var id = json.readTree(result.getContentAsByteArray()).get("bookingId").asString();
        var owner = booking(UUID.fromString(id)).get("ownerId", UUID.class);
        assertEquals("Алексей Морозов", document("employees", where("_id").is(owner)).getString("name"));
        mvc.perform(get("/api/bookings")).andExpect(jsonPath("$.bookings[0].bookingId").value(id))
                .andExpect(jsonPath("$.bookings[0].status").value("CONFIRMED"));
        mvc.perform(get(SLOT)).andExpect(jsonPath("$.rooms.length()").value(5));
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().is(422)).andExpect(jsonPath("$.code").value(BookingError.ROOM_ALREADY_BOOKED));
        mvc.perform(delete("/api/bookings/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/bookings/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/bookings")).andExpect(jsonPath("$.bookings[0].status").value("CANCELLED"));
        mvc.perform(get(SLOT)).andExpect(jsonPath("$.rooms.length()").value(6));
    }

    @Test
    void uses422ForValidationAndMissingResources() throws Exception {
        mvc.perform(get("/api/rooms?from=2026-12-19T14:00&to=2026-12-19T13:00"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value(BookingError.INVALID_TIME_ORDER))
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST.replace("A-101", "missing")))
                .andExpect(status().is(422)).andExpect(jsonPath("$.code").value(RoomError.ROOM_NOT_FOUND));
        mvc.perform(delete("/api/bookings/{id}", UUID.randomUUID()))
                .andExpect(status().is(422)).andExpect(jsonPath("$.code").value(BookingError.BOOKING_NOT_FOUND));
    }
}
