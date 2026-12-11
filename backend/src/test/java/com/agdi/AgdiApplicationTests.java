package com.agdi;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.repository.ClientProfileRepository;
import com.agdi.scheduler.OverdueJob;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:agdi_test",
        "agdi.billing.cron=-",
        "agdi.demo.admin-password=local-test-admin-password",
        "agdi.demo.trainer-password=local-test-trainer-password",
        "agdi.demo.nutritionist-password=local-test-nutritionist-password",
        "agdi.demo.client-password=local-test-client-password"
})
@AutoConfigureMockMvc
class AgdiApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired AdjustableClock clock;
    @Autowired OverdueJob overdueJob;
    @Autowired ClientProfileRepository clients;

    @BeforeEach
    void setBusinessTime() {
        clock.set("2026-12-09T15:00:00Z");
    }

    @Test
    void authenticatesEveryRoleAndKeepsFinancialDataOutOfStaffEndpoints() throws Exception {
        String trainer = trainerToken();
        String nutritionist = nutritionistToken();
        String admin = adminToken();
        String client = login("mariana.jimenez@example.com", "local-test-client-password");
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, bearer(trainer + "invalid")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.age").value(31));
        mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.payments[0].method").value("CARD"));
        mvc.perform(get("/api/admin/clients/5/billing").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.payments", hasSize(2)));
        mvc.perform(get("/api/clients/7").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isNotFound());

        for (String staff : List.of(trainer, nutritionist)) {
            mvc.perform(get("/api/clients/5").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("CLIENT"))
                    .andExpect(jsonPath("$.payments").doesNotExist()).andExpect(jsonPath("$.membershipStatus").doesNotExist())
                    .andExpect(jsonPath("$.overdueOverride").doesNotExist()).andExpect(jsonPath("$.packageId").doesNotExist());
            mvc.perform(get("/api/clients").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].payments").doesNotExist())
                    .andExpect(jsonPath("$[0].restricted").doesNotExist());
            mvc.perform(get("/api/clients/7").header(HttpHeaders.AUTHORIZATION, bearer(staff))).andExpect(status().isNotFound());
            mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, bearer(staff))).andExpect(status().isForbidden());
            mvc.perform(get("/api/admin/clients/5/billing").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/admin/clients/5/payments").header(HttpHeaders.AUTHORIZATION, bearer(staff))
                    .contentType(MediaType.APPLICATION_JSON).content("""
                            {"method":"CASH"}
                            """)).andExpect(status().isForbidden());
            mvc.perform(put("/api/admin/clients/5/overdue-override").header(HttpHeaders.AUTHORIZATION, bearer(staff))
                    .contentType(MediaType.APPLICATION_JSON).content("""
                            {"mode":"WAIVED"}
                            """)).andExpect(status().isForbidden());
        }
    }

    @Test
    void assignsStaffToSeveralBranchesAndUsesTheAssignmentForAccessAndAttendance() throws Exception {
        String admin = bearer(adminToken());
        String email = "multibranch-trainer@example.com";
        String password = "multibranch-test-password";
        String response = mvc.perform(post("/api/admin/staff").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"firstName":"Alex","lastName":"Mora","email":"%s","password":"%s",
                                 "role":"TRAINER","branchIds":[2,1,2]}
                                """.formatted(email, password)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchIds[0]").value(1))
                .andExpect(jsonPath("$.branchIds[1]").value(2))
                .andExpect(jsonPath("$.branchIds", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        int staffId = JsonPath.read(response, "$.id");
        String staffPath = "/api/admin/staff/" + staffId;
        String trainer = bearer(login(email, password));
        String checkIn = "/api/attendance/check-in";

        mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.branchIds", hasSize(2)));
        for (int clientId : List.of(5, 7)) {
            mvc.perform(get("/api/clients/" + clientId).header(HttpHeaders.AUTHORIZATION, trainer))
                    .andExpect(status().isOk());
        }
        mvc.perform(post(checkIn).header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isBadRequest());
        mvc.perform(post(checkIn).param("branchId", "2").header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.branchId").value(2));

        String onlyFirstBranch = """
                {"branchIds":[1],"enabled":true}
                """;
        mvc.perform(put(staffPath).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(onlyFirstBranch))
                .andExpect(status().isConflict());
        clock.set("2026-12-09T16:00:00Z");
        mvc.perform(post("/api/attendance/check-out").header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isOk());
        mvc.perform(put(staffPath).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"branchIds":[],"enabled":true}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(put(staffPath).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(onlyFirstBranch))
                .andExpect(status().isOk()).andExpect(jsonPath("$.branchIds", hasSize(1)));
        mvc.perform(get("/api/clients/7").header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isNotFound());
        mvc.perform(post(checkIn).param("branchId", "2").header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isBadRequest());
    }

    @Test
    void isolatesPersonalRoutineDaysAndRetainsReadAccessWhenOverdue() throws Exception {
        clock.set("2026-12-05T15:00:00Z");
        String client = register("personal-routine@example.com", 1);
        String other = register("routine-neighbor@example.com", 1);
        String routine = "/api/profile/personal-routine";
        String day = routine + "/2";
        String exercises = """
                {"exercises":"Sentadillas, 3 series"}
                """;

        mvc.perform(put(day).header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON).content(exercises))
                .andExpect(status().isOk()).andExpect(jsonPath("$.isoDayOfWeek").value(2));
        mvc.perform(get(routine).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/clients/" + profileId(client) + "/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        clock.set("2026-12-06T15:00:00Z");
        mvc.perform(put(day).header(HttpHeaders.AUTHORIZATION, bearer(client))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"exercises\":\"\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(routine).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].exercises").value("Sentadillas, 3 series"));
    }

    @Test
    void movesFromGracePeriodToOverdueAndRecordsLatePayment() throws Exception {
        clock.set("2026-12-06T05:59:00Z");
        String client = register("billing@example.com", 1);
        String admin = adminToken();
        long clientId = profileId(client);
        String billing = "/api/admin/clients/" + clientId + "/billing";
        String override = "/api/admin/clients/" + clientId + "/overdue-override";
        String payment = "/api/admin/clients/" + clientId + "/payments";
        mvc.perform(get(billing).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.restricted").value(false)).andExpect(jsonPath("$.payments", hasSize(0)));

        clock.set("2026-12-06T06:00:00Z");
        overdueJob.refreshMemberships();
        overdueJob.refreshMemberships();
        assertThat(clients.findById(clientId).orElseThrow().membershipStatus).isEqualTo(MembershipStatus.OVERDUE);
        mvc.perform(get(billing).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.restricted").value(true))
                .andExpect(jsonPath("$.payments", hasSize(1))).andExpect(jsonPath("$.payments[0].status").value("OVERDUE"));
        mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(client))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"branchId":1,"date":"2026-12-10","startsAt":"10:30"}
                        """)).andExpect(status().isForbidden());
        mvc.perform(put(override).header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"mode":"WAIVED"}
                        """)).andExpect(status().isOk()).andExpect(jsonPath("$.restricted").value(false));
        mvc.perform(put("/api/profile/personal-routine/1").header(HttpHeaders.AUTHORIZATION, bearer(client))
                .contentType(MediaType.APPLICATION_JSON).content("{\"exercises\":\"Squats\"}"))
                .andExpect(status().isOk());
        overdueJob.refreshMemberships();
        mvc.perform(put(override).header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"mode":"AUTOMATIC"}
                        """)).andExpect(status().isOk()).andExpect(jsonPath("$.restricted").value(true));

        String receipt = """
                {"method":"SINPE_MOBILE"}
                """;
        mvc.perform(post(payment).header(HttpHeaders.AUTHORIZATION, bearer(admin)).contentType(MediaType.APPLICATION_JSON).content(receipt))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.method").value("SINPE_MOBILE"))
                .andExpect(jsonPath("$.status").value("PAID")).andExpect(jsonPath("$.paidOn").value("2026-12-06"));
        mvc.perform(post(payment).header(HttpHeaders.AUTHORIZATION, bearer(admin)).contentType(MediaType.APPLICATION_JSON).content(receipt))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.restricted").value(false)).andExpect(jsonPath("$.payments", hasSize(1)));
    }

    @Test
    void keepsSuspendedAccountsReadOnlyUntilReactivation() throws Exception {
        String email = "suspension@example.com";
        long id = profileId(register(email, 1));
        String admin = bearer(adminToken());
        String base = "/api/admin/clients/" + id;
        mvc.perform(put(base + "/overdue-override").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"ENFORCED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUSPENDED"));
        mvc.perform(post(base + "/payments").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"CASH\"}"))
                .andExpect(status().isCreated());
        overdueJob.refreshMemberships();
        assertThat(clients.findById(id).orElseThrow().membershipStatus).isEqualTo(MembershipStatus.SUSPENDED);

        String client = bearer(login(email, "registered-client-password"));
        mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, client)).andExpect(status().isOk());
        mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, client))
                .andExpect(status().isOk()).andExpect(jsonPath("$.restricted").value(true));
        for (String path : List.of("/api/reservations", "/api/profile/personal-routine", "/api/features/nutrition")) {
            mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, client)).andExpect(status().isForbidden());
        }
        mvc.perform(put(base + "/overdue-override").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"AUTOMATIC\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get("/api/reservations").header(HttpHeaders.AUTHORIZATION, client)).andExpect(status().isOk());
    }

    @Test
    void honorsSchedulesAndExceptionClosureAndSerializesTheLastSlot() throws Exception {
        String admin = adminToken();
        String availability = """
                {"slotCapacity":1,"schedules":[
                  {"isoDayOfWeek":1,"opensAt":"06:00","closesAt":"21:00"},
                  {"isoDayOfWeek":2,"opensAt":"06:00","closesAt":"21:00"},
                  {"isoDayOfWeek":3,"opensAt":"06:00","closesAt":"21:00"},
                  {"isoDayOfWeek":4,"opensAt":"06:00","closesAt":"21:00"},
                  {"isoDayOfWeek":5,"opensAt":"06:00","closesAt":"21:00"},
                  {"isoDayOfWeek":6,"opensAt":"07:00","closesAt":"15:00"},
                  {"isoDayOfWeek":7,"opensAt":"08:00","closesAt":"12:00"}]}
                """;
        mvc.perform(put("/api/admin/branches/2/availability").header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(availability)).andExpect(status().isOk());
        String first = register("first-slot@example.com", 2);
        String second = register("second-slot@example.com", 2);
        for (String token : List.of(first, second)) {
            mvc.perform(put("/api/admin/clients/" + profileId(token) + "/overdue-override")
                    .header(HttpHeaders.AUTHORIZATION, bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"mode":"WAIVED"}
                            """)).andExpect(status().isOk());
        }
        String booking = """
                {"branchId":2,"date":"2026-12-10","startsAt":"10:00"}
                """;
        mvc.perform(get("/api/branches")).andExpect(status().isOk()).andExpect(jsonPath("$[1].status").value("OPEN"));
        closeBranch(admin, true);
        mvc.perform(get("/api/branches")).andExpect(status().isOk()).andExpect(jsonPath("$[1].status").value("CLOSED"));
        mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(first))
                .contentType(MediaType.APPLICATION_JSON).content(booking)).andExpect(status().isConflict());
        closeBranch(admin, false);
        mvc.perform(get("/api/branches/2/slots?weekOf=2026-12-10").header(HttpHeaders.AUTHORIZATION, bearer(first)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.weekStartsOn").value("2026-12-07"));

        try (var executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            var original = executor.submit(bookAtOnce(first, booking, start));
            var concurrent = executor.submit(bookAtOnce(second, booking, start));
            start.countDown();
            assertThat(List.of(original.get(10, TimeUnit.SECONDS), concurrent.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
            String winner = original.get() == 201 ? first : second;
            String loser = original.get() == 201 ? second : first;
            String payload = mvc.perform(get("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(winner)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            int reservation = JsonPath.read(payload, "$[0].id");
            mvc.perform(delete("/api/reservations/" + reservation).header(HttpHeaders.AUTHORIZATION, bearer(loser)))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/reservations/" + reservation).header(HttpHeaders.AUTHORIZATION, bearer(winner)))
                    .andExpect(status().isNoContent());
            mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(loser))
                    .contentType(MediaType.APPLICATION_JSON).content(booking)).andExpect(status().isCreated());
        }
        clock.set("2026-12-10T03:00:00Z");
        mvc.perform(get("/api/branches")).andExpect(status().isOk()).andExpect(jsonPath("$[1].status").value("CLOSED"));
    }

    @Test
    void appliesApprovedChangesAndPreservesRejectedMembership() throws Exception {
        String admin = adminToken();
        String client = register("changes@example.com", 1);
        long clientId = profileId(client);
        Number branch = submitChange(client, "BRANCH", 2);
        reviewChange(admin, branch, true);
        mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.branchId").value(2));
        mvc.perform(get("/api/clients/" + clientId).header(HttpHeaders.AUTHORIZATION, bearer(trainerToken())))
                .andExpect(status().isNotFound());

        reviewChange(admin, submitChange(client, "MEMBERSHIP", 2), false);
        mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.packageId").value(1));
        reviewChange(admin, submitChange(client, "MEMBERSHIP", 2), true);
        mvc.perform(get("/api/billing").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.packageId").value(2));
    }

    @Test
    void managesCatalogAndDailyRoutineAssignmentsAndAppendsMeasurements() throws Exception {
        String trainer = trainerToken();
        String client = register("training@example.com", 1);
        long clientId = profileId(client);
        String exercise = """
                {"name":"Step up","muscleGroup":"Legs","equipment":"Bench","instructions":"Maintain balance"}
                """;
        String createdExercise = mvc.perform(post("/api/exercises").header(HttpHeaders.AUTHORIZATION, bearer(trainer))
                .contentType(MediaType.APPLICATION_JSON).content(exercise))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int exerciseId = JsonPath.read(createdExercise, "$.id");
        mvc.perform(put("/api/exercises/" + exerciseId).header(HttpHeaders.AUTHORIZATION, bearer(trainer))
                .contentType(MediaType.APPLICATION_JSON).content(exercise.replace("Bench", "Platform")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.equipment").value("Platform"));
        String routinePath = "/api/clients/" + clientId + "/routines";
        String routine = """
                {"name":"Daily strength","goal":"Balance","startsOn":"2026-12-09","exercises":[
                    {"exerciseId":%d,"isoDayOfWeek":3,"exerciseOrder":1,"setCount":3,"repetitionCount":8,"restSeconds":60}]}
                """.formatted(exerciseId);
        String createdRoutine = mvc.perform(post(routinePath).header(HttpHeaders.AUTHORIZATION, bearer(trainer))
                .contentType(MediaType.APPLICATION_JSON).content(routine))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.exercises[0].isoDayOfWeek").value(3))
                .andReturn().getResponse().getContentAsString();
        int routineId = JsonPath.read(createdRoutine, "$.id");
        mvc.perform(put("/api/routines/" + routineId).header(HttpHeaders.AUTHORIZATION, bearer(trainer))
                .contentType(MediaType.APPLICATION_JSON).content(routine.replace("Balance", "Control")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.exercises", hasSize(1)));
        mvc.perform(get(routinePath).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].goal").value("Control"));
        mvc.perform(get("/api/training-rules").header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == 'WARM_UP')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.code == 'REST')]", hasSize(1)));
        mvc.perform(delete("/api/exercises/" + exerciseId).header(HttpHeaders.AUTHORIZATION, bearer(trainer)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/routines/" + routineId).header(HttpHeaders.AUTHORIZATION, bearer(trainer)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/exercises/" + exerciseId).header(HttpHeaders.AUTHORIZATION, bearer(trainer)))
                .andExpect(status().isNoContent());

        String measurements = "/api/clients/" + clientId + "/measurements";
        for (int weight : List.of(70, 71)) {
            mvc.perform(post(measurements).header(HttpHeaders.AUTHORIZATION, bearer(trainer))
                    .contentType(MediaType.APPLICATION_JSON).content("""
                            {"measuredOn":"2026-12-09","heightCm":170,"weightKg":%d}
                            """.formatted(weight))).andExpect(status().isCreated());
        }
        mvc.perform(get(measurements).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].weightKg").value(70.0)).andExpect(jsonPath("$[1].weightKg").value(71.0));
    }

    @Test
    void protectsTheReportAndPublishesBranchAndLandingChanges() throws Exception {
        String admin = bearer(adminToken());
        String trainer = bearer(trainerToken());
        String report = "/api/admin/report?month=2026-11";
        mvc.perform(get(report).header(HttpHeaders.AUTHORIZATION, trainer))
                .andExpect(status().isForbidden());
        mvc.perform(get(report).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.income.CRC").value(99000))
                .andExpect(jsonPath("$.memberships[0].status").isString());

        String branch = """
                {"name":"New branch","address":"Temporary address","phone":"4000-0000",
                 "timeZone":"America/Costa_Rica","mapsUrl":"https://www.google.com/maps/search/?query=Escazu",
                 "exceptionallyClosed":false,"availability":{"slotCapacity":10,
                 "schedules":[{"isoDayOfWeek":1,"opensAt":"06:00","closesAt":"18:00"}]}}
                """;
        String created = mvc.perform(post("/api/admin/branches").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(branch))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.schedules", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        int branchId = JsonPath.read(created, "$.id");
        mvc.perform(put("/api/admin/branches/" + branchId).header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(branch.replace("New branch", "Edited branch")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Edited branch"));
        mvc.perform(delete("/api/admin/branches/" + branchId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/branches/1").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/branches")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 1)].schedules[*].opensAt").isNotEmpty());

        String landing = "/api/admin/landing/entries";
        String original = mvc.perform(get(landing + "/hero_title").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        mvc.perform(put(landing).header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"hero_title\":\"Updated slogan\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/landing")).andExpect(status().isOk())
                .andExpect(jsonPath("$.hero.title").value("Updated slogan"));
        String previousTitle = JsonPath.read(original, "$.value");
        mvc.perform(put(landing + "/hero_title").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(new tools.jackson.databind.ObjectMapper()
                        .writeValueAsString(java.util.Map.of("value", previousTitle)))).andExpect(status().isOk());
    }

    @Test
    void publishesCarouselImagesWithFixedBrandColors() throws Exception {
        String admin = bearer(adminToken());
        String entries = "/api/admin/landing/entries";
        String images = "brand/training.jpg | Strength training\nhttps://example.com/cardio.jpg | Cardio training";
        String payload = new tools.jackson.databind.ObjectMapper().writeValueAsString(java.util.Map.of(
                "hero_images", images));

        try {
            mvc.perform(put(entries).header(HttpHeaders.AUTHORIZATION, admin)
                    .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isNoContent());
            mvc.perform(get(entries + "/hero_images").header(HttpHeaders.AUTHORIZATION, admin))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.value").value(images));
            mvc.perform(get("/api/landing")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.heroImages").value(images))
                    .andExpect(jsonPath("$.theme").doesNotExist());
        } finally {
            mvc.perform(delete(entries + "/hero_images").header(HttpHeaders.AUTHORIZATION, admin))
                    .andExpect(status().isNoContent());
        }
    }

    @Test
    void gatesNutritionPlansWithGlobalOrClientFlagAndShowsOnlyActivePlansToClient() throws Exception {
        String admin = adminToken();
        String nutritionist = nutritionistToken();
        String client = register("nutrition@example.com", 1);
        long id = profileId(client);
        String plans = "/api/clients/" + id + "/nutrition-plans";
        String global = "/api/admin/features/nutrition";
        String individual = "/api/admin/clients/" + id + "/features/nutrition";
        String roster = "/api/staff/clients";
        String measurements = "/api/clients/" + id + "/measurements";
        String rosterEntry = "$[?(@.id == " + id + ")]";
        mvc.perform(get(roster).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist)))
                .andExpect(status().isOk()).andExpect(jsonPath(rosterEntry, hasSize(0)));
        mvc.perform(get(measurements).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist)))
                .andExpect(status().isForbidden());
        String draft = """
                {"title":"Meal plan","guidance":"Weekly structure","mealSchedule":"Breakfast: oats",
                 "startsOn":"2026-12-01","status":"DRAFT"}
                """;
        mvc.perform(post(plans).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist))
                .contentType(MediaType.APPLICATION_JSON).content(draft)).andExpect(status().isForbidden());
        setFlag(admin, global, true);
        setFlag(admin, individual, false);
        mvc.perform(get(plans).header(HttpHeaders.AUTHORIZATION, bearer(client))).andExpect(status().isForbidden());
        mvc.perform(delete(individual).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true));
        mvc.perform(get(roster).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist)))
                .andExpect(status().isOk()).andExpect(jsonPath(rosterEntry, hasSize(1)));
        mvc.perform(get(plans).header(HttpHeaders.AUTHORIZATION, bearer(client))).andExpect(status().isOk());
        setFlag(admin, individual, true);
        setFlag(admin, global, false);
        mvc.perform(get(roster).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist)))
                .andExpect(status().isOk()).andExpect(jsonPath(rosterEntry, hasSize(1)));
        mvc.perform(post(measurements).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"measuredOn":"2026-12-09","heightCm":170,"weightKg":70,"musclePercent":36.75}
                        """)).andExpect(status().isCreated());
        mvc.perform(get(measurements).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].musclePercent").value(36.75));
        String saved = mvc.perform(post(plans).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist))
                .contentType(MediaType.APPLICATION_JSON).content(draft))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int planId = JsonPath.read(saved, "$.id");
        mvc.perform(get(plans).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(put("/api/nutrition-plans/" + planId).header(HttpHeaders.AUTHORIZATION, bearer(nutritionist))
                .contentType(MediaType.APPLICATION_JSON).content(draft.replace("DRAFT", "ACTIVE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get(plans).header(HttpHeaders.AUTHORIZATION, bearer(client)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].mealSchedule").value("Breakfast: oats"));
        setFlag(admin, individual, false);
        mvc.perform(get(plans).header(HttpHeaders.AUTHORIZATION, bearer(client))).andExpect(status().isForbidden());
    }

    @Test
    void letsTrainersUpdateGeneralRestWithoutGrantingNutritionistsTheSameAccess() throws Exception {
        String path = "/api/staff/training-rules/REST";
        String rule = """
                {"title":"Rest","instructions":"Recover between sets","setRestSeconds":45,"exerciseRestSeconds":75}
                """;
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, bearer(nutritionistToken()))
                .contentType(MediaType.APPLICATION_JSON).content(rule)).andExpect(status().isForbidden());
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, bearer(trainerToken()))
                .contentType(MediaType.APPLICATION_JSON).content(rule))
                .andExpect(status().isOk()).andExpect(jsonPath("$.setRestSeconds").value(45));
        mvc.perform(get("/api/training-rules").header(HttpHeaders.AUTHORIZATION, bearer(trainerToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'REST' && @.exerciseRestSeconds == 75)]", hasSize(1)));
    }

    @Test
    void reportsStaffAttendanceAndPublishesStructuredLandingEntries() throws Exception {
        String staff = trainerToken();
        String admin = adminToken();
        clock.set("2026-12-10T05:30:00Z");
        mvc.perform(post("/api/attendance/check-in").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.workedOn").value("2026-12-09"));
        mvc.perform(post("/api/attendance/check-in").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                .andExpect(status().isConflict());
        clock.set("2026-12-10T07:30:00Z");
        mvc.perform(post("/api/attendance/check-out").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.workedSeconds").value(7200));
        mvc.perform(get("/api/attendance/latest").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.branchId").value(1))
                .andExpect(jsonPath("$.checkedOutAt").value("2026-12-10T07:30:00Z"));
        mvc.perform(get("/api/attendance/latest").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/attendance?month=2026-12&branchId=1").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shifts", hasSize(3)));
        mvc.perform(get("/api/admin/attendance?month=2026-12").header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                .andExpect(status().isForbidden());

        String entries = "/api/admin/landing/entries";
        mvc.perform(delete(entries + "/hero_title").header(HttpHeaders.AUTHORIZATION, bearer(admin))).andExpect(status().isNoContent());
        mvc.perform(post(entries).header(HttpHeaders.AUTHORIZATION, bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"key":"hero_title","value":"Your gym"}
                        """)).andExpect(status().isCreated());
        mvc.perform(put(entries + "/hero_title").header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"value":"Training together"}
                        """)).andExpect(status().isOk());
        mvc.perform(get(entries + "/hero_title").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.value").value("Training together"));
        mvc.perform(get("/api/landing")).andExpect(status().isOk()).andExpect(jsonPath("$.hero.title").value("Training together"));
    }

    private Callable<Integer> bookAtOnce(String token, String booking, CountDownLatch start) {
        return () -> {
            start.await();
            return mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .contentType(MediaType.APPLICATION_JSON).content(booking)).andReturn().getResponse().getStatus();
        };
    }

    private void closeBranch(String admin, boolean closed) throws Exception {
        mvc.perform(put("/api/admin/branches/2/closure").header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"closed":%b}
                        """.formatted(closed))).andExpect(status().isOk());
    }

    private void setFlag(String admin, String path, boolean enabled) throws Exception {
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"enabled":%b}
                        """.formatted(enabled))).andExpect(status().isOk());
    }

    private Number submitChange(String client, String type, int target) throws Exception {
        String payload = mvc.perform(post("/api/change-requests").header(HttpHeaders.AUTHORIZATION, bearer(client))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"type":"%s","targetId":%d,"details":"Requested change"}
                        """.formatted(type, target))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(payload, "$.id");
    }

    private void reviewChange(String admin, Number request, boolean approved) throws Exception {
        mvc.perform(put("/api/admin/change-requests/" + request + "/review").header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"approved":%b}
                        """.formatted(approved))).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(approved ? "APPROVED" : "REJECTED"));
    }

    private String register(String email, int branch) throws Exception {
        String response = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"registered-client-password","firstName":"Casey","lastName":"Client",
                 "birthDate":"1990-02-20","branchId":%d,"packageId":1}
                """.formatted(email, branch))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CLIENT")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private long profileId(String token) throws Exception {
        String response = mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    private String adminToken() throws Exception {
        return login("sofia.mora@vidafitness.example", "local-test-admin-password");
    }

    private String trainerToken() throws Exception {
        return login("diego.solano@vidafitness.example", "local-test-trainer-password");
    }

    private String nutritionistToken() throws Exception {
        return login("andrea.chaves@vidafitness.example", "local-test-nutritionist-password");
    }

    private String login(String email, String password) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(email, password))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        AdjustableClock testClock() {
            return new AdjustableClock();
        }
    }

    static class AdjustableClock extends Clock {
        private static final ZoneId ZONE = ZoneId.of("America/Costa_Rica");
        private volatile Instant instant = Instant.parse("2026-12-09T15:00:00Z");

        void set(String value) {
            instant = Instant.parse(value);
        }

        @Override
        public ZoneId getZone() {
            return ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
