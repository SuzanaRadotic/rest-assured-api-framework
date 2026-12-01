package api;

import io.restassured.http.Method;
import io.restassured.response.Response;
import models.CategoryRequest;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Category endpoints. Returns raw responses so each test decides what to assert.
 */
public class CategoryClient {

    private static final String CATEGORIES = "/categories";

    public Response getAll() {
        return given(ApiSpecs.base())
                .get(CATEGORIES);
    }

    public Response getTree() {
        return given(ApiSpecs.base())
                .get(CATEGORIES + "/tree");
    }

    public Response getTree(int categoryId) {
        return given(ApiSpecs.base())
                .get(CATEGORIES + "/tree/" + categoryId);
    }

    public Response search(String query) {
        return given(ApiSpecs.base())
                .queryParam("q", query)
                .get(CATEGORIES + "/search");
    }

    public Response create(CategoryRequest request) {
        return given(ApiSpecs.base())
                .body(request)
                .post(CATEGORIES);
    }

    /**
     * Sends exactly the given fields. Unlike {@link #create(CategoryRequest)} a field that is
     * not in the map is really absent from the JSON (the DTO would send it as null).
     */
    public Response createRaw(Map<String, Object> body) {
        return given(ApiSpecs.base())
                .body(body)
                .post(CATEGORIES);
    }

    public Response update(int categoryId, CategoryRequest request) {
        return given(ApiSpecs.base())
                .body(request)
                .put(CATEGORIES + "/" + categoryId);
    }

    public Response delete(int categoryId) {
        return given(ApiSpecs.base())
                .delete(CATEGORIES + "/" + categoryId);
    }

    /**
     * For protocol-level negative tests (unknown path, unsupported HTTP method)
     * where no typed endpoint method makes sense.
     */
    public Response sendRaw(Method method, String path) {
        return given(ApiSpecs.base())
                .request(method, path);
    }
}
