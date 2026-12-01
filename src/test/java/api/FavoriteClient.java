package api;

import io.restassured.response.Response;
import models.FavoriteRequest;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Favorite endpoints. They belong to the logged-in user, so most calls need an access token.
 * Returns raw responses so each test decides what to assert.
 */
public class FavoriteClient {

    private static final String FAVORITES = "/favorites";

    public Response getAll(String accessToken) {
        return ApiSpecs.authenticatedRequest(accessToken)
                .get(FAVORITES);
    }

    public Response getAllWithoutToken() {
        return given(ApiSpecs.base())
                .get(FAVORITES);
    }

    public Response get(String accessToken, int favoriteId) {
        return ApiSpecs.authenticatedRequest(accessToken)
                .get(FAVORITES + "/" + favoriteId);
    }

    public Response add(String accessToken, FavoriteRequest request) {
        return ApiSpecs.authenticatedRequest(accessToken)
                .body(request)
                .post(FAVORITES);
    }

    public Response addWithoutToken(FavoriteRequest request) {
        return given(ApiSpecs.base())
                .body(request)
                .post(FAVORITES);
    }

    /**
     * Sends exactly the given fields, e.g. an empty body to test validation.
     */
    public Response addRaw(String accessToken, Map<String, Object> body) {
        return ApiSpecs.authenticatedRequest(accessToken)
                .body(body)
                .post(FAVORITES);
    }

    public Response delete(String accessToken, int favoriteId) {
        return ApiSpecs.authenticatedRequest(accessToken)
                .delete(FAVORITES + "/" + favoriteId);
    }

    public Response deleteWithoutToken(int favoriteId) {
        return given(ApiSpecs.base())
                .delete(FAVORITES + "/" + favoriteId);
    }
}
