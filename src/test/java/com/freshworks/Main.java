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
                            .header("auth", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE4MDMyMjAyMTAsImlhdCI6MTc3MTY4NDIxMCwic2Vzc2lvbkV4cGlyYXRpb24iOjE4MDMyMjAyMTAsInNlc3Npb25FeHBpcmVzQXQiOjE4MDMyMjAyMTAsImZpcnN0TmFtZSI6IlRlc3QiLCJsYXN0TmFtZSI6IlVzZXIiLCJvcmdJZCI6MjIxODM4NDc0MzMyMTg0NTc1LCJ0ZW5hbnRJZCI6MjIxODM4NDc0MzMyMTg0NTc1LCJ0aW1lem9uZSI6IlVUQyIsImFjY291bnRUaW1lWm9uZSI6IlVUQyIsInVzZXJJZCI6NDgwMTAyMDM5MzMsImVtYWlsIjoib21uaWFnZW50b25lK29tbmlzdGFnaW5nMDJAZ21haWwuY29tIiwiYnVuZGxlSWQiOiIyMjE4Mzg0NzQ1NTQ0ODI2OTEiLCJ1dWlkIjoiMjIxODM4NDc0NTgzODQyODIxIn0.SaU_QrL0SB-L6zYhw0uJ8e68tXF_pBsuqmQuYeJM_Gk")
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
                            .check(
                                    status().is(202),
                                    bodyString().saveAs("responseBody")
                            )
            )
            .exec(session -> {
                System.out.println("Response: " + session.getString("responseBody"));
                return session;
            });

    {
        setUp(
                scn.injectOpen(atOnceUsers(1))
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