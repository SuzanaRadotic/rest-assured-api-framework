package tests;

import base.BaseTest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import models.LoginRequest;
import models.LoginResponse;
import org.testng.Assert;
import org.testng.annotations.Test;
import utils.ConfigReader;
import utils.TestDataGenerator;
import utils.TestGroups;

@Epic("Practice Software Testing API")
@Feature("Authentication")
public class AuthenticationTests extends BaseTest {

    // =======================
    // POST /users/login
    // =======================
    @Story("POST /users/login")
    @Test(groups = {TestGroups.SMOKE, TestGroups.REGRESSION})
    public void shouldReturnAccessTokenWhenLoggingIn() {

        Response response = auth.loginAsCustomer();

        response.then()
                .statusCode(200);

        LoginResponse loginResponse =
                response.as(LoginResponse.class);

        Assert.assertNotNull(
                loginResponse.getAccessToken(),
                "Access token should not be null"
        );

        Assert.assertEquals(
                loginResponse.getTokenType(),
                "bearer"
        );
    }

    @Story("POST /users/login")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenLoggingInWithUnknownUser() {

        LoginRequest request = TestDataGenerator.createUnknownUserLoginRequest();

        Response response = auth.login(request);

        response.then()
                .statusCode(401);

        Assert.assertNull(
                response.jsonPath().getString("access_token"),
                "No access token should be issued for an unknown user"
        );
    }

    // =======================
    // GET /users/me
    // =======================
    @Story("GET /users/me")
    @Test(groups = {TestGroups.SMOKE, TestGroups.REGRESSION})
    public void shouldReturnCurrentUserWhenAuthenticated() {

        Response loginResponse = auth.loginAsCustomer();

        loginResponse.then()
                .statusCode(200);

        LoginResponse login =
                loginResponse.as(LoginResponse.class);

        Assert.assertNotNull(
                login.getAccessToken(),
                "Access token should not be null"
        );

        Response userResponse =
                auth.getCurrentUser(login.getAccessToken());

        userResponse.then()
                .statusCode(200);

        Assert.assertEquals(
                userResponse.jsonPath().getString("email"),
                ConfigReader.getCustomerEmail()
        );
    }

    @Story("GET /users/me")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenGettingCurrentUserWithoutToken() {

        Response response = auth.getCurrentUserWithoutToken();

        response.then()
                .statusCode(401);
    }

    @Story("GET /users/me")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenGettingCurrentUserWithInvalidToken() {

        Response response = auth.getCurrentUser("not-a-valid-token");

        response.then()
                .statusCode(401);
    }
}