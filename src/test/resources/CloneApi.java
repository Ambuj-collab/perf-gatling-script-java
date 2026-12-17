package com.freshworks;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;





public class Main extends Simulation {

    HttpProtocolBuilder httpProtocol = http
            .baseUrl("https://staging.freshreportsdev.com")
            .contentTypeHeader("application/json");

    // CSV Feeder
    FeederBuilder.Batchable<String> feeder =
            csv("data/bundle.csv").queue();

    String token =
            "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9." +
                    "eyJsYXN0TmFtZSI6InAiLCJzY29wZWRBcHBsaWNhdGlvbklkcyI6WzYsMTVdLCJzaWdudXBEYXRlIjoiMjAyMC8wOC8xOSIsInRpbWV6b25lIjoiQW1lcmljYS9OZXdfWW9yayIsImRpc2NyaW1pbmF0b3JNYXAiOiJ7XCI2XCI6e1wiZGlzY3JpbWluYXRvck1hcFwiOntcImFjY291bnRfaWRcIjp7XCJmb3JjZUpvaW5cIjp0cnVlLFwidmFsdWVcIjoxMTAxMDExMTcxMX19LFwiaXNNYXBwaW5nVGFibGVFbmFibGVkXCI6ZmFsc2V9LFwiMTVcIjp7XCJkaXNjcmltaW5hdG9yTWFwXCI6e1wiYWNjb3VudF9pZFwiOntcImZvcmNlSm9pblwiOnRydWUsXCJ2YWx1ZVwiOjM4OTQyOTYzNTg3NzQ1Nn19LFwiaXNNYXBwaW5nVGFibGVFbmFibGVkXCI6ZmFsc2V9fSIs" +
                    "Imxhbmd1YWdlIjoiZW4iLCJ1c2VySWQiOjI2MDY3LCJidW5kbGVUeXBlSWQiOjEsIm9yZ0lkIjozMjcwLCJmaXJzdE5hbWUiOiJzaGFuayIsInNlc3Npb25FeHBpcmVzQXQiOjE4MDMyMjAwNjAsInBvcnRhbFVybCI6InN3YXRrYXRzYnJhbmNoZnJlc2h3b3Jrc3RlYW01MzguZnJlc2hwby5jb20iLCJ0aW1lRm9ybWF0IjoxMiwidGVuYW50SWQiOjExMDEwMTExNzExLCJidW5kbGVNYXBwaW5nSWQiOjEyMzUsImFwcGxpY2F0aW9uSWQiOjYsImJ1bmRsZVVzZXJJZHMiOlsyNjA2NywyNjA2OV0s" +
                    "ImVtYWlsIjoic2hhbmthcmt1bWFyLnBhbGF2ZXNhbW9vcnRoeSthdHpAZnJlc2h3b3Jrcy5jb20ifQ." +
                    "IYrw4ZCQYiz7_6-rTxL9MISwpiE7a69iWhKyAlAS4C0";

    ScenarioBuilder scn = scenario("POST API with Dynamic Data")
            .feed(feeder)
//            .exec(session -> {
//                String body = "{\n" +
//                        "  \"organizationId\": \"" + session.getString("organizationId") + "\",\n" +
//                        "  \"bundleId\": \"" + session.getString("bundleId") + "\",\n" +
//                        "  \"accountId\": \"" + session.getString("accountId") + "\",\n" +
//                        "  \"appName\": \"" + session.getString("appName") + "\"\n" +
//                        "}";
//                System.out.println("Request Body: " + body);
//                return session;
//            })

            .exec(
                    http("Start migration")
                            .post("/api/v1/reportgroups/450130/clone")
                            .header("x-auth-token", token)
                            .header("buName", "support360")
                            .header("Accept", "application/json")
//                            .body(StringBody("""
//                                    {
//                                      "organizationId": "#{organizationId}",
//                                      "bundleId": "#{bundleId}",
//                                      "accountId": "#{accountId}",
//                                      "appName": "#{appName}"
//                                    }
//                                    """))
                            .body(ElFileBody("data/clone.json")).asJson()
                            .check(status().is(200))
            );

    {
        setUp(
                scn.injectOpen(atOnceUsers(1))
        ).protocols(httpProtocol);
    }



}