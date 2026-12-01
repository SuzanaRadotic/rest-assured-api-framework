package base;

import api.AuthClient;
import api.CategoryClient;
import api.FavoriteClient;
import api.ProductClient;
import io.restassured.response.Response;
import models.CategoryRequest;
import models.FavoriteRequest;
import models.LoginResponse;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeSuite;
import utils.AllureAttachments;
import utils.AllureEnvironment;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Base class for all API tests.
 * <p>
 * Provides the API clients and a per-test cleanup mechanism: anything a test creates on the
 * shared environment is registered for deletion and removed in {@link #cleanUpTestData()},
 * even when the test fails. Cleanup is best-effort and never fails the test itself;
 * a problem during cleanup is attached to the Allure report instead.
 */
public abstract class BaseTest {

    protected final AuthClient auth = new AuthClient();
    protected final CategoryClient categories = new CategoryClient();
    protected final FavoriteClient favorites = new FavoriteClient();
    protected final ProductClient products = new ProductClient();

    private record Cleanup(String description, Runnable action) {
    }

    // ThreadLocal keeps cleanup lists separate if tests are later run in parallel.
    private final ThreadLocal<Deque<Cleanup>> cleanups =
            ThreadLocal.withInitial(ArrayDeque::new);

    /**
     * Registers an action to run after the current test. Actions run in reverse order
     * (last registered, first executed), so dependent resources are removed before their parents.
     */
    protected void runAfterTest(String description, Runnable action) {
        cleanups.get().push(new Cleanup(description, action));
    }

    protected void deleteCategoryAfterTest(int categoryId) {
        runAfterTest("Delete category " + categoryId, () -> {
            int status = categories.delete(categoryId).statusCode();
            // 404 is fine: the test may already have deleted the category itself
            if (status != 204 && status != 404) {
                throw new IllegalStateException("Unexpected status " + status);
            }
        });
    }

    /**
     * Call right after every create request, before asserting anything, so the category is
     * cleaned up even if an assertion fails. Does nothing when the response carries no id
     * (e.g. a 422/409 error response).
     */
    protected void trackCreatedCategory(Response createResponse) {
        try {
            Integer id = createResponse.jsonPath().get("id");
            if (id != null) {
                deleteCategoryAfterTest(id);
            }
        } catch (RuntimeException e) {
            // no JSON body / no usable id -> nothing was created
        }
    }

    /**
     * Arrange step for tests that need an existing category as a precondition.
     * Fails with a clear message if the precondition itself cannot be created.
     */
    protected int createCategoryForTest(CategoryRequest request) {
        Response response = categories.create(request);
        trackCreatedCategory(response);
        response.then().statusCode(201);
        return response.jsonPath().getInt("id");
    }

    /**
     * Arrange step for tests that need a logged-in customer. Every test logs in for itself:
     * the token is deliberately not shared, because a logout in one test invalidates it
     * for every other test that would reuse it.
     */
    protected String loginAsCustomerForTest() {
        Response response = auth.loginAsCustomer();
        response.then().statusCode(200);

        String accessToken = response.as(LoginResponse.class).getAccessToken();
        Assert.assertNotNull(accessToken, "Login should return an access token");
        return accessToken;
    }

    // ---------- favorites ----------

    protected void deleteFavoriteAfterTest(String accessToken, int favoriteId) {
        runAfterTest("Delete favorite " + favoriteId, () -> {
            int status = favorites.delete(accessToken, favoriteId).statusCode();
            // 404 is fine: the test may already have deleted the favorite itself
            if (status != 204 && status != 404) {
                throw new IllegalStateException("Unexpected status " + status);
            }
        });
    }

    /**
     * Call right after every request that may create a favorite, before asserting anything.
     * Does nothing when the response carries no id (e.g. a 401/409/422 error response).
     */
    protected void trackCreatedFavorite(String accessToken, Response createResponse) {
        try {
            Integer id = createResponse.jsonPath().get("id");
            if (id != null) {
                deleteFavoriteAfterTest(accessToken, id);
            }
        } catch (RuntimeException e) {
            // no JSON body / no usable id -> nothing was created
        }
    }

    /**
     * Picks a random product the customer has not favorited yet. The demo account is shared,
     * so a product may already be a favorite (left behind by someone else or by a failed run);
     * Checks product pages sequentially until it finds an available product.
     */

    protected int pickProductForFavoriteTest(String accessToken) {
        Response favoritesResponse = favorites.getAll(accessToken);
        favoritesResponse.then().statusCode(200);

        List<Integer> alreadyFavorite =
                favoritesResponse.jsonPath().getList("product_id", Integer.class);

        Response productsResponse = products.getAll(1);
        productsResponse.then().statusCode(200);

        int lastPage = productsResponse.jsonPath().getInt("last_page");

        Assert.assertTrue(lastPage >= 1,
                "Product response should contain a valid last_page value");

        for (int page = 1; page <= lastPage; page++) {
            if (page > 1) {
                productsResponse = products.getAll(page);
                productsResponse.then().statusCode(200);
            }

            List<Integer> productIds =
                    productsResponse.jsonPath().getList("data.id", Integer.class);

            Assert.assertNotNull(productIds,
                    "Product list should contain products on page " + page);

            List<Integer> candidates = new ArrayList<>(productIds);

            if (alreadyFavorite != null) {
                candidates.removeAll(alreadyFavorite);
            }

            if (!candidates.isEmpty()) {
                return candidates.get(
                        ThreadLocalRandom.current().nextInt(candidates.size())
                );
            }
        }

        Assert.fail("Every available product is already a favorite of this account");
        return -1;
    }


    /**
     * Arrange step: adds the product to the customer's favorites and returns the favorite id.
     */
    protected int addFavoriteForTest(String accessToken, int productId) {
        Response response = favorites.add(accessToken, new FavoriteRequest(productId));
        trackCreatedFavorite(accessToken, response);
        response.then().statusCode(201);
        return response.jsonPath().getInt("id");
    }

    /**
     * Any product id, for tests that do not need a customer.
     */
    protected int anyProductIdForTest() {
        Response response = products.getAll();
        response.then().statusCode(200);

        List<Integer> productIds = response.jsonPath().getList("data.id", Integer.class);
        Assert.assertNotNull(productIds, "Product list should contain products");
        Assert.assertFalse(productIds.isEmpty(), "Product list should not be empty");
        return productIds.get(0);
    }

    @BeforeSuite(alwaysRun = true)
    public void writeAllureEnvironment() {
        AllureEnvironment.write();
    }

    @AfterMethod(alwaysRun = true)
    public void cleanUpTestData() {
        Deque<Cleanup> pending = cleanups.get();
        try {
            while (!pending.isEmpty()) {
                Cleanup cleanup = pending.pop();
                try {
                    cleanup.action().run();
                } catch (RuntimeException e) {
                    AllureAttachments.attachText(
                            "Cleanup failed: " + cleanup.description(),
                            e.toString()
                    );
                }
            }
        } finally {
            cleanups.remove();
        }
    }
}
