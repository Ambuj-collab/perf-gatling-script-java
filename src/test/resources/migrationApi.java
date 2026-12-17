package com.freshworks;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;





public class Main extends Simulation {

    HttpProtocolBuilder httpProtocol = http
            .baseUrl("https://fv-unitedarmy1.freshreportsdev.com")
            .contentTypeHeader("application/json");

    // CSV Feeder
    FeederBuilder.Batchable<String> feeder =
            csv("data/bundle.csv").queue();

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
                            .post("/bundle/v1/migrations")
                            .header("auth", "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJmaXJzdE5hbWUiOiJGcmVzZGVzayIsImxhc3ROYW1lIjoiYW1idWoiLCJ0aW1lem9uZSI6IkFzaWEvS29sa2F0YSIsInRpbWVGb3JtYXQiOjEyLCJzZXNzaW9uRXhwaXJhdGlvbiI6MTcyMTI1MzEzNjEyMTgsInRlbmFudElkIjo2OTExNzM0MjMwOTk1OTY1NjMsImxhbmd1YWdlIjoiZW4iLCJhcHBsaWNhdGlvbklkIjo2LCJ1c2VySWQiOjkxOTkyLCJlbWFpbCI6ImFtYnVqLnNodWtsYUBmcmVzaHdvcmtzLmNvbSJ9.E5eA3Dhe-1OexupD5Vtqkc9Q2gFxr75Fnhiuj9T3j68")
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
                            .body(StringBody(
                                    "{\n" +
                                            "  \"organizationId\": \"#{organizationId}\",\n" +
                                            "  \"bundleId\": \"#{bundleId}\",\n" +
                                            "  \"accountId\": \"#{accountId}\",\n" +
                                            "  \"appName\": \"#{appName}\"\n" +
                                            "}"
                            ))
                            .check(status().is(202))
            );

    {
        setUp(
                scn.injectOpen(atOnceUsers(1000))
        ).protocols(httpProtocol);
    }

//    {
//        setUp(
//                scn.injectOpen(constantUsersPerSec(2).during(60)) // Inject 2 users per second for 60 seconds
//        ).protocols(httpProtocol);
//    }

//    {
//        setUp(
//                scn.injectOpen(atOnceUsers(1))
//        ).protocols(httpProtocol);
//    }



}