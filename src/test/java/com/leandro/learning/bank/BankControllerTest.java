package com.leandro.learning.bank;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
@QuarkusTest
class BankControllerTest {
    private static final String BASE = "/api/v1/bank/transactions";
    private String create(String scenario) {
        String ref=UUID.randomUUID().toString();
        given().contentType("application/json").body(Map.of("reference",ref,"amount",25.50,"currency","VES")).post(BASE).then().statusCode(200).body("statusCode",is("N"));
        given().contentType("application/json").body(Map.of("scenario",scenario,"delayMs",0)).put(BASE+"/"+ref+"/simulation").then().statusCode(200);
        return BASE+"/"+ref;
    }
    @Test void errorAfterDebit() {
        String url=create("ERROR_AFTER_DEBIT");
        given().post(url+"/debit").then().statusCode(500);
        given().get(url).then().statusCode(200).body("statusCode",is("A"));
        given().post(url+"/debit").then().statusCode(200);
        given().get(url+"/inspection").then().body("debitCount",is(1));
    }
    @Test void errorBeforeDebit() {
        String url=create("ERROR_BEFORE_DEBIT");
        given().post(url+"/debit").then().statusCode(500);
        given().get(url).then().body("statusCode",is("N"));
        given().get(url+"/inspection").then().body("debitCount",is(0));
    }
    @Test void pendingResolution() {
        String url=create("PENDING");
        given().post(url+"/debit").then().statusCode(200).body("statusCode",is("C"));
        given().contentType("application/json").body(Map.of("status","APPROVED")).post(url+"/resolve").then().statusCode(200).body("debitCount",is(1));
        given().get(url).then().body("statusCode",is("A"));
    }
    @Test void refused() {
        String url=create("REFUSED");
        given().post(url+"/debit").then().statusCode(200).body("statusCode",is("R"));
        given().get(url+"/inspection").then().body("debited",is(false));
    }
    @Test void genericError() {
        String url=create("GENERIC_ERROR");
        given().post(url+"/debit").then().statusCode(200).body("error",is(true));
        given().get(url).then().body("statusCode",is("C"));
    }
    @Test void debitAcceptsEmptyPostWithFormContentType() {
        String url=create("APPROVED");
        given().contentType("application/x-www-form-urlencoded")
            .post(url+"/debit").then().statusCode(200).body("statusCode",is("A"));
        given().get(url+"/inspection").then().statusCode(200).body("debitCount",is(1));
    }
    @Test void createRejectsUnsupportedContentType() {
        given().contentType("text/plain").body("not json")
            .post(BASE).then().statusCode(415);
    }
    @Test void missing() { given().get(BASE+"/missing").then().statusCode(404); }
}
