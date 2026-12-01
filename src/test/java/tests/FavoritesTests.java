package tests;

import base.BaseTest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import models.FavoriteRequest;
import models.FavoriteResponse;
import org.testng.Assert;
import org.testng.annotations.Test;
import utils.TestGroups;

import java.util.List;
import java.util.Map;

@Epic("Customer")
@Feature("Favorites")
public class FavoritesTests extends BaseTest {

    private static final int NON_EXISTENT_FAVORITE_ID = 999_999_999;

    // =======================
    // POST /favorites
    // =======================

    @Story("POST /favorites")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldAddProductToFavorites() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);

        Response response = favorites.add(accessToken, new FavoriteRequest(productId));
        trackCreatedFavorite(accessToken, response);

        response.then()
                .statusCode(201);

        FavoriteResponse favorite = response.as(FavoriteResponse.class);

        Assert.assertNotNull(
                favorite.getId(),
                "Favorite id should not be null"
        );

        Assert.assertEquals(
                favorite.getProductId(),
                Integer.valueOf(productId),
                "Favorite should reference the requested product"
        );
    }

    @Story("POST /favorites")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn409WhenAddingSameProductTwice() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);

        addFavoriteForTest(accessToken, productId);

        Response duplicateResponse =
                favorites.add(accessToken, new FavoriteRequest(productId));
        trackCreatedFavorite(accessToken, duplicateResponse);

        duplicateResponse.then()
                .statusCode(409);
    }

    @Story("POST /favorites")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn422WhenAddingFavoriteWithoutProductId() {

        String accessToken = loginAsCustomerForTest();

        // Empty body: the product_id field is really absent
        Response response = favorites.addRaw(accessToken, Map.of());
        trackCreatedFavorite(accessToken, response);

        response.then()
                .statusCode(422);
    }

    @Story("POST /favorites")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenAddingFavoriteWithoutToken() {

        int productId = anyProductIdForTest();

        favorites.addWithoutToken(new FavoriteRequest(productId))
                .then()
                .statusCode(401);
    }

    // =======================
    // GET /favorites
    // =======================

    @Story("GET /favorites")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldListAddedFavorite() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);

        addFavoriteForTest(accessToken, productId);

        Response response = favorites.getAll(accessToken);

        response.then()
                .statusCode(200);

        List<Integer> favoriteProductIds =
                response.jsonPath().getList("product_id", Integer.class);

        Assert.assertNotNull(
                favoriteProductIds,
                "Favorites response should be a list"
        );

        Assert.assertTrue(
                favoriteProductIds.contains(productId),
                "Favorites should contain product " + productId
        );
    }

    @Story("GET /favorites")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenGettingFavoritesWithoutToken() {

        favorites.getAllWithoutToken()
                .then()
                .statusCode(401);
    }

    // ===============================
    // GET /favorites/{favoriteId}
    // ===============================

    @Story("GET /favorites/{favoriteId}")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldReturnFavoriteById() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);
        int favoriteId = addFavoriteForTest(accessToken, productId);

        Response response = favorites.get(accessToken, favoriteId);

        response.then()
                .statusCode(200);

        Assert.assertEquals(
                response.jsonPath().getInt("id"),
                favoriteId,
                "Favorite id should match"
        );

        Assert.assertEquals(
                response.jsonPath().getInt("product_id"),
                productId,
                "Favorite should reference the added product"
        );
    }

    @Story("GET /favorites/{favoriteId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenGettingNonExistentFavorite() {

        String accessToken = loginAsCustomerForTest();

        favorites.get(accessToken, NON_EXISTENT_FAVORITE_ID)
                .then()
                .statusCode(404);
    }

    // ===============================
    // DELETE /favorites/{favoriteId}
    // ===============================

    @Story("DELETE /favorites/{favoriteId}")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldDeleteFavorite() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);
        int favoriteId = addFavoriteForTest(accessToken, productId);

        favorites.delete(accessToken, favoriteId)
                .then()
                .statusCode(204);

        // Verify deletion
        favorites.get(accessToken, favoriteId)
                .then()
                .statusCode(404);
    }

    @Story("DELETE /favorites/{favoriteId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn401WhenDeletingFavoriteWithoutToken() {

        String accessToken = loginAsCustomerForTest();
        int productId = pickProductForFavoriteTest(accessToken);
        int favoriteId = addFavoriteForTest(accessToken, productId);

        // The favorite exists, but the caller is not authenticated
        favorites.deleteWithoutToken(favoriteId)
                .then()
                .statusCode(401);
    }
}
