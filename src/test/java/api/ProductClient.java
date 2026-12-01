package api;

import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

/**
 * Product endpoints. Returns raw responses so each test decides what to assert.
 */
public class ProductClient {

    private static final String PRODUCTS = "/products";

    public Response getAll() {
        return getAll(1);
    }

    public Response getAll(int page) {
        return given(ApiSpecs.base())
                .queryParam("page", page)
                .get(PRODUCTS);
    }
}
