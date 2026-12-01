package api;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import models.LoginRequest;
import utils.ConfigReader;

import static io.restassured.RestAssured.given;

/**
 * Authentication endpoints. Returns raw responses so each test decides what to assert.
 */
public class AuthClient {

    public Response login(LoginRequest request) {
        return given(ApiSpecs.base())
                .body(request)
                .post("/users/login");
    }

    public Response loginAsCustomer() {
        return login(new LoginRequest(
                ConfigReader.getCustomerEmail(),
                ConfigReader.getCustomerPassword()
        ));
    }

    public Response getCurrentUser(String accessToken) {
        return authorized(accessToken)
                .get("/users/me");
    }

    public Response getCurrentUserWithoutToken() {
        return given(ApiSpecs.base())
                .get("/users/me");
    }

    public Response logout(String accessToken) {
        return authorized(accessToken)
                .get("/users/logout");
    }

    public Response refresh(String accessToken) {
        return authorized(accessToken)
                .get("/users/refresh");
    }

    private RequestSpecification authorized(String accessToken) {
        return given(ApiSpecs.base())
                .header("Authorization", "Bearer " + accessToken);
    }
}
