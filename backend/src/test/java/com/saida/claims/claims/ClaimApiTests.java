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

@SpringBootTest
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
