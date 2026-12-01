package com.saida.claims.claims;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:claim-api-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ClaimApiTests {
    @Autowired MockMvc mvc;
    @Autowired ClaimRepository claims;
    @Autowired ObjectMapper json;

    @BeforeEach
    void clearClaims() {
        claims.deleteAll();
    }

    @ParameterizedTest
    @CsvSource({
            "MALAYSIA,MYR", "SINGAPORE,SGD", "THAILAND,THB",
            "INDONESIA,IDR", "PHILIPPINES,PHP", "VIETNAM,VND"
    })
    void submissionUsesMarketCurrencyAndRecordsInitialHistory(String market, String currency) throws Exception {
        mvc.perform(post("/api/claims").with(claimant()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload("PROPERTY", market, "100")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.claim.type").value("PROPERTY"))
                .andExpect(jsonPath("$.claim.currency").value(currency))
                .andExpect(jsonPath("$.claim.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.claimant").value("claimant"))
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.history[0].status").value("SUBMITTED"))
                .andExpect(jsonPath("$.history[0].occurredAt").isString());
    }

    @Test
    void claimantCanSeeOnlyOwnClaimsAndOfficerCanSeeDetails() throws Exception {
        String own = submitClaim(claimant());
        String other = submitClaim(user("other").roles("CLAIMANT"));

        mvc.perform(get("/api/claims").with(claimant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(Integer.parseInt(own.substring(own.lastIndexOf('/') + 1))));
        mvc.perform(get(own).with(claimant())).andExpect(status().isOk());
        mvc.perform(get(other).with(claimant()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get(other).with(officer())).andExpect(status().isOk());
    }

    @Test
    void rolesAreEnforcedOnServer() throws Exception {
        mvc.perform(get("/api/claims"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/officer/claims").with(claimant())).andExpect(status().isForbidden());
        mvc.perform(post("/api/officer/claims/1/pickup").with(claimant()).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/claims").with(officer()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload("MOTOR", "MALAYSIA", "20")))
                .andExpect(status().isForbidden());
    }

    @Test
    void browserWriteRequiresTokenAndAcceptsTokenFromEndpoint() throws Exception {
        mvc.perform(post("/api/claims").with(claimant())
                        .contentType(MediaType.APPLICATION_JSON).content(payload("MOTOR", "MALAYSIA", "20")))
                .andExpect(status().isForbidden());

        var csrfResponse = mvc.perform(get("/api/csrf").with(claimant()))
                .andExpect(status().isOk()).andReturn();
        var token = json.readTree(csrfResponse.getResponse().getContentAsString());
        var session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(post("/api/claims").with(claimant()).session(session)
                        .header(token.get("headerName").asText(), token.get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(payload("MOTOR", "MALAYSIA", "20")))
                .andExpect(status().isCreated());
    }

    @Test
    void sequentialWritesRequireFreshCsrfTokens() throws Exception {
        var response = mvc.perform(get("/api/csrf").with(claimant()))
                .andExpect(status().isOk()).andReturn();
        var csrfToken = json.readTree(response.getResponse().getContentAsString());
        var session = (MockHttpSession) response.getRequest().getSession(false);
        String header = csrfToken.get("headerName").asText();
        String firstToken = csrfToken.get("token").asText();
        String body = payload("MOTOR", "MALAYSIA", "20");

        mvc.perform(post("/api/claims").with(claimant()).session(session).header(header, firstToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/claims").with(claimant()).session(session).header(header, firstToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("CSRF token missing or invalid."));
        var refreshed = mvc.perform(get("/api/csrf").with(claimant()).session(session))
                .andExpect(status().isOk()).andReturn();
        String nextToken = json.readTree(refreshed.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/claims").with(claimant()).session(session).header(header, nextToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        assertThat(claims.count()).isEqualTo(2);
    }

    @Test
    void invalidClaimsAndClientSuppliedCurrenciesAreRejected() throws Exception {
        mvc.perform(post("/api/claims").with(claimant()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(4));
        expectInvalid(payload("MOTOR", "UNKNOWN", "10"));
        expectInvalid(payload("MOTOR", "MALAYSIA", "10").replace("\"MOTOR\"", "0"));
        expectInvalid(payload("MOTOR", "MALAYSIA", "-10"));
        expectInvalid(payload("MOTOR", "MALAYSIA", "10.001"));
        expectInvalid(payload("PROPERTY", "VIETNAM", "10.50"));
        expectInvalid(payload("PROPERTY", "MALAYSIA", "10").replace("{", "{\"currency\":\"USD\","));
        assertThat(claims.count()).isZero();
    }

    @Test
    void competingOfficersCanAssignClaimOnlyOnce() throws Exception {
        String location = submitClaim(claimant());
        String pickup = location.replace("/api/claims/", "/api/officer/claims/") + "/pickup";
        mvc.perform(get("/api/officer/claims").with(officer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        var ready = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> pickUp(pickup, officer(), ready));
            var second = executor.submit(() -> pickUp(pickup, user("other-officer").roles("OFFICER"), ready));
            var a = first.get(15, TimeUnit.SECONDS);
            var b = second.get(15, TimeUnit.SECONDS);
            assertThat(a.getStatus()).isIn(200, 409);
            assertThat(b.getStatus()).isEqualTo(a.getStatus() == 200 ? 409 : 200);
            String winner = a.getStatus() == 200 ? "officer" : "other-officer";

            mvc.perform(get(location).with(claimant()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.claim.status").value("UNDER_REVIEW"))
                    .andExpect(jsonPath("$.claim.assignedOfficer").value(winner))
                    .andExpect(jsonPath("$.history.length()").value(2))
                    .andExpect(jsonPath("$.history[1].status").value("UNDER_REVIEW"))
                    .andExpect(jsonPath("$.history[1].actor").value(winner));
        }

        mvc.perform(get("/api/officer/claims").with(officer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void ownerCanReadAndRespondToAnInformationRequest() throws Exception {
        String location = submitClaim(claimant());
        String officerClaim = pickUp(location);
        String requestPath = officerClaim + "/information-requests";
        String responsePath = location + "/information-responses";

        mvc.perform(action(requestPath, officer(), "{\"message\":\"Please describe the damage.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claim.status").value("AWAITING_INFORMATION"))
                .andExpect(jsonPath("$.history[2].actor").value("officer"));

        var details = mvc.perform(get(location).with(claimant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingInformationRequest.message").value("Please describe the damage."))
                .andReturn().getResponse();
        int requestId = json.readTree(details.getContentAsString()).get("pendingInformationRequest")
                .get("requestId").asInt();
        String response = informationResponse(requestId);

        mvc.perform(action(responsePath, user("other").roles("CLAIMANT"), response))
                .andExpect(status().isNotFound());
        mvc.perform(action(responsePath, officer(), response)).andExpect(status().isForbidden());
        mvc.perform(action(requestPath, officer(), "{\"message\":\"Too early\"}"))
                .andExpect(status().isConflict());
        mvc.perform(action(responsePath, claimant(), response))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claim.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.pendingInformationRequest").isEmpty())
                .andExpect(jsonPath("$.history[3].note").value("The rear bumper was damaged."))
                .andExpect(jsonPath("$.history[3].actor").value("claimant"));
        mvc.perform(action(responsePath, claimant(), response)).andExpect(status().isConflict());

        mvc.perform(action(requestPath, officer(), "{\"message\":\"When did it happen?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingInformationRequest.requestId").value(requestId + 2));
        mvc.perform(action(responsePath, claimant(), response)).andExpect(status().isConflict());
        mvc.perform(action(responsePath, claimant(), informationResponse(requestId + 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(6));
    }

    @Test
    void workflowActionsEnforceAssignmentAndValidStates() throws Exception {
        String location = submitClaim(claimant());
        String officerClaim = officerClaimPath(location);
        String request = "{\"message\":\"Please describe the damage.\"}";
        String reject = "{\"reason\":\"Damage was outside the policy term.\"}";
        String settlement = "{\"settlementAmount\":200,\"reason\":\"Damage verified.\"}";
        RequestPostProcessor otherOfficer = user("other-officer").roles("OFFICER");

        mvc.perform(action(officerClaim + "/information-requests", officer(), request))
                .andExpect(status().isForbidden());
        pickUp(location);
        mvc.perform(action(officerClaim + "/information-requests", otherOfficer, request))
                .andExpect(status().isForbidden());
        mvc.perform(action(officerClaim + "/rejection", otherOfficer, reject))
                .andExpect(status().isForbidden());
        mvc.perform(action(officerClaim + "/settlement", otherOfficer, settlement))
                .andExpect(status().isForbidden());
        mvc.perform(action(location + "/information-responses", claimant(), informationResponse(3)))
                .andExpect(status().isConflict());
        mvc.perform(action(officerClaim + "/information-requests", officer(), "{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(action(officerClaim + "/information-requests", officer(), request))
                .andExpect(status().isOk());
        mvc.perform(action(officerClaim + "/rejection", officer(), reject))
                .andExpect(status().isConflict());
        mvc.perform(action(officerClaim + "/settlement", officer(), settlement))
                .andExpect(status().isConflict());
    }

    @Test
    void settlementValidatesAmountAndReasonAndClosesTheClaim() throws Exception {
        String location = submitClaim("VIETNAM", "250");
        String officerClaim = pickUp(location);
        String path = officerClaim + "/settlement";

        for (String amount : new String[]{"0", "-10", "20.50", "251", "null"}) {
            mvc.perform(action(path, officer(), "{\"settlementAmount\":" + amount + ",\"reason\":\"Verified\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(action(path, officer(), "{\"settlementAmount\":250}"))
                .andExpect(status().isBadRequest());
        String valid = "{\"settlementAmount\":250,\"reason\":\"Verified damage.\"}";
        mvc.perform(action(path, officer(), valid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claim.status").value("SETTLEMENT_DECIDED"))
                .andExpect(jsonPath("$.claim.currency").value("VND"))
                .andExpect(jsonPath("$.decision.settlementAmount").value(250))
                .andExpect(jsonPath("$.decision.reason").value("Verified damage."))
                .andExpect(jsonPath("$.history[2].note").value("Verified damage."));
        mvc.perform(action(path, officer(), valid)).andExpect(status().isConflict());
        mvc.perform(action(officerClaim + "/information-requests", officer(), "{\"message\":\"More details?\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get(location).with(claimant()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(3));
    }

    @Test
    void rejectionRequiresAReasonAndClosesTheClaim() throws Exception {
        String location = submitClaim(claimant());
        String officerClaim = pickUp(location);
        String path = officerClaim + "/rejection";

        mvc.perform(action(path, officer(), "{}")).andExpect(status().isBadRequest());
        mvc.perform(action(path, officer(), "{\"reason\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(action(path, officer(), "{\"reason\":\"Policy had expired.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claim.status").value("REJECTED"))
                .andExpect(jsonPath("$.decision.reason").value("Policy had expired."))
                .andExpect(jsonPath("$.decision.settlementAmount").isEmpty());
        mvc.perform(action(officerClaim + "/settlement", officer(),
                        "{\"settlementAmount\":100,\"reason\":\"Verified damage.\"}"))
                .andExpect(status().isConflict());
        mvc.perform(action(location + "/information-responses", claimant(), informationResponse(3)))
                .andExpect(status().isConflict());
    }

    @Test
    void dashboardReportsOpenWorkAndExposureSeparatelyByCurrency() throws Exception {
        submitClaim("MALAYSIA", "100.10");
        String awaiting = pickUp(submitClaim("MALAYSIA", "50.20"));
        mvc.perform(action(awaiting + "/information-requests", officer(), "{\"message\":\"Send details.\"}"))
                .andExpect(status().isOk());
        String other = officerClaimPath(submitClaim("SINGAPORE", "200.30"));
        mvc.perform(post(other + "/pickup").with(user("other-officer").roles("OFFICER")).with(csrf()))
                .andExpect(status().isOk());
        String rejected = pickUp(submitClaim("MALAYSIA", "999"));
        mvc.perform(action(rejected + "/rejection", officer(), "{\"reason\":\"Policy expired.\"}"))
                .andExpect(status().isOk());
        String settled = pickUp(submitClaim("VIETNAM", "500"));
        mvc.perform(action(settled + "/settlement", officer(), "{\"settlementAmount\":400,\"reason\":\"Verified.\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/officer/dashboard").with(claimant())).andExpect(status().isForbidden());
        mvc.perform(get("/api/officer/dashboard").with(officer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unassignedClaims.length()").value(1))
                .andExpect(jsonPath("$.unassignedClaims[0].status").value("SUBMITTED"))
                .andExpect(jsonPath("$.countsByStatus.SUBMITTED").value(1))
                .andExpect(jsonPath("$.countsByStatus.UNDER_REVIEW").value(1))
                .andExpect(jsonPath("$.countsByStatus.AWAITING_INFORMATION").value(1))
                .andExpect(jsonPath("$.countsByStatus.REJECTED").value(1))
                .andExpect(jsonPath("$.countsByStatus.SETTLEMENT_DECIDED").value(1))
                .andExpect(jsonPath("$.assignedOpenCountsByOfficer.officer").value(1))
                .andExpect(jsonPath("$.assignedOpenCountsByOfficer['other-officer']").value(1))
                .andExpect(jsonPath("$.myAssignedOpenClaims.length()").value(1))
                .andExpect(jsonPath("$.myAssignedOpenClaims[0].status").value("AWAITING_INFORMATION"))
                .andExpect(jsonPath("$.completedDecisions.total").value(2))
                .andExpect(jsonPath("$.completedDecisions.settlements").value(1))
                .andExpect(jsonPath("$.completedDecisions.rejections").value(1))
                .andExpect(jsonPath("$.outstandingClaimedAmountsByCurrency.MYR").value(150.30))
                .andExpect(jsonPath("$.outstandingClaimedAmountsByCurrency.SGD").value(200.30))
                .andExpect(jsonPath("$.outstandingClaimedAmountsByCurrency.VND").doesNotExist());
    }

    private static String informationResponse(int requestId) {
        return """
                {"requestId":%d,"message":"The rear bumper was damaged."}
                """.formatted(requestId);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder action(
            String url, RequestPostProcessor identity, String body) {
        return post(url).with(identity).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String officerClaimPath(String location) {
        return location.replace("/api/claims/", "/api/officer/claims/");
    }

    private String pickUp(String location) throws Exception {
        String path = officerClaimPath(location);
        mvc.perform(post(path + "/pickup").with(officer()).with(csrf())).andExpect(status().isOk());
        return path;
    }

    private String submitClaim(String market, String amount) throws Exception {
        return mvc.perform(action("/api/claims", claimant(), payload("MOTOR", market, amount)))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private org.springframework.mock.web.MockHttpServletResponse pickUp(
            String url, RequestPostProcessor officer, CyclicBarrier ready) throws Exception {
        ready.await(10, TimeUnit.SECONDS);
        return mvc.perform(post(url).with(officer).with(csrf())).andReturn().getResponse();
    }

    private void expectInvalid(String body) throws Exception {
        mvc.perform(post("/api/claims").with(claimant()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private String submitClaim(RequestPostProcessor identity) throws Exception {
        return mvc.perform(post("/api/claims").with(identity).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload("MOTOR", "MALAYSIA", "250.25")))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private static RequestPostProcessor claimant() {
        return httpBasic("claimant", "claimant-demo");
    }

    private static RequestPostProcessor officer() {
        return httpBasic("officer", "officer-demo");
    }

    private static String payload(String type, String market, String amount) {
        return """
                {"type":"%s","market":"%s","claimedAmount":%s,"description":"Fictional accident"}
                """.formatted(type, market, amount);
    }
}
