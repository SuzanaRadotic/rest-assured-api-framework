package tests;

import base.BaseTest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.http.Method;
import io.restassured.response.Response;
import models.CategoryRequest;
import models.CategoryResponse;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;
import utils.TestDataGenerator;
import utils.TestGroups;

import java.util.List;
import java.util.Map;

@Epic("Practice Software Testing API")
@Feature("Categories")
public class CategoriesTests extends BaseTest {

    private static final int NON_EXISTENT_CATEGORY_ID = 999_999_999;

    // =======================
    // GET /categories
    // =======================
    @Story("GET /categories")
    @Test(groups = {TestGroups.SMOKE, TestGroups.REGRESSION})
    public void shouldReturn200WhenGettingCategories() {

        Response response = categories.getAll();

        response.then()
                .statusCode(200);
    }

    @Story("GET /categories")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldReturnCategoriesWithValidData() {

        Response response = categories.getAll();

        response.then()
                .statusCode(200);

        // Get response as list of categories
        List<CategoryResponse> categoryList =
                response.jsonPath().getList("$", CategoryResponse.class);

        // Verify response is not empty
        Assert.assertFalse(
                categoryList.isEmpty(),
                "Categories response should not be empty"
        );

        // Validate every category and report ALL violations at once, not only the first
        SoftAssert softly = new SoftAssert();

        for (int i = 0; i < categoryList.size(); i++) {
            CategoryResponse category = categoryList.get(i);
            String position = "Category[" + i + "] (id=" + category.getId() + ")";

            softly.assertNotNull(category.getId(), position + " id should not be null");
            softly.assertNotNull(category.getName(), position + " name should not be null");
            softly.assertNotNull(category.getSlug(), position + " slug should not be null");
        }

        softly.assertAll();
    }

    @Story("GET /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenResourceIsNotFound() {

        Response response = categories.sendRaw(Method.GET, "/category");

        response.then()
                .statusCode(404);
    }

    @Story("GET /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldNotAllowPutMethodOnCategoriesEndpoint() {

        Response response = categories.sendRaw(Method.PUT, "/categories");

        response.then()
                .statusCode(405);
    }

    @Story("GET /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldNotAllowPatchMethodOnCategoriesEndpoint() {

        Response response = categories.sendRaw(Method.PATCH, "/categories");

        response.then()
                .statusCode(405);
    }

    // =======================
    // POST /categories
    // =======================
    @Story("POST /categories")
    @Test(groups = {TestGroups.SMOKE, TestGroups.REGRESSION})
    public void shouldReturn201WhenCreatingCategory() {

        CategoryRequest request =
                TestDataGenerator.createCategoryRequest(null);

        Response response = categories.create(request);
        trackCreatedCategory(response);

        response.then().statusCode(201);

        Assert.assertNotNull(response.jsonPath().get("id"));
    }

    @Story("POST /categories")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldCreateCategoryWithValidResponseData() {

        CategoryRequest request =
                TestDataGenerator.createCategoryRequest(null);

        Response response = categories.create(request);
        trackCreatedCategory(response);

        response.then().statusCode(201);

        CategoryResponse categoryResponse =
                response.as(CategoryResponse.class);

        // Validate generated category data
        Assert.assertNotNull(
                categoryResponse.getId(),
                "Category id should not be null"
        );

        Assert.assertEquals(
                categoryResponse.getName(),
                request.getName(),
                "Category name should match request"
        );

        Assert.assertEquals(
                categoryResponse.getSlug(),
                request.getSlug(),
                "Category slug should match request"
        );

        Assert.assertEquals(
                categoryResponse.getParentId(),
                request.getParentId(),
                "Parent id should match request"
        );
    }

    @Story("POST /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn422WhenCreatingCategoryWithInvalidData() {

        CategoryRequest request = new CategoryRequest();
        request.setSlug("invalid-slug");

        Response response = categories.create(request);
        // safety net: if the API wrongly accepts invalid data, the category is still removed
        trackCreatedCategory(response);

        response.then().statusCode(422);
    }

    @Story("POST /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn422WhenCreatingCategoryWithoutName() {

        // The name field is absent from the JSON (the test above sends it as null)
        Response response = categories.createRaw(
                Map.of("slug", "slug-without-name-" + System.nanoTime())
        );
        trackCreatedCategory(response);

        response.then().statusCode(422);
    }

    @Story("POST /categories")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn409WhenCreatingCategoryWithExistingSlug() {

        CategoryRequest request =
                TestDataGenerator.createCategoryRequest(null);

        // Arrange: the first category is created (and asserted) by the helper
        createCategoryForTest(request);

        Response duplicateResponse = categories.create(request);
        trackCreatedCategory(duplicateResponse);

        duplicateResponse.then().statusCode(409);
    }

    // ==============================
    // PUT /categories/{categoryId}
    // ==============================

    @Story("PUT /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldUpdateCategorySuccessfully() {

        int categoryId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        CategoryRequest updateRequest =
                TestDataGenerator.createUpdatedCategoryRequest(null);

        Response updateResponse =
                categories.update(categoryId, updateRequest);

        updateResponse.then()
                .statusCode(200);

        Assert.assertTrue(
                updateResponse.jsonPath().getBoolean("success")
        );

        // Verify update through GET
        Response getResponse = categories.getTree(categoryId);

        getResponse.then()
                .statusCode(200);

        Assert.assertEquals(
                getResponse.jsonPath().getString("name"),
                updateRequest.getName(),
                "Category name should match updated value"
        );

        Assert.assertEquals(
                getResponse.jsonPath().getString("slug"),
                updateRequest.getSlug(),
                "Category slug should match updated value"
        );
    }

    // ================================
    // DELETE /categories/{categoryId}
    // ================================

    @Story("DELETE /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldDeleteCategorySuccessfully() {

        // Arrange: create category
        int categoryId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        // Act: delete category
        categories.delete(categoryId)
                .then()
                .statusCode(204);

        // Verify deletion
        categories.getTree(categoryId)
                .then()
                .statusCode(404);
    }

    // ===================================
    // GET /categories/tree/{categoryId}
    // ===================================

    @Story("GET /categories/tree/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenGettingNonExistentCategory() {

        categories.getTree(NON_EXISTENT_CATEGORY_ID)
                .then()
                .statusCode(404);
    }

    // ===================================
    // GET /categories/tree
    // ===================================

    @Story("GET /categories/tree")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldReturnCategoryTree() {

        Response response = categories.getTree();

        response.then()
                .statusCode(200);

        List<CategoryResponse> tree =
                response.jsonPath().getList("$", CategoryResponse.class);

        Assert.assertFalse(
                tree.isEmpty(),
                "Category tree should not be empty"
        );

        SoftAssert softly = new SoftAssert();

        for (int i = 0; i < tree.size(); i++) {
            CategoryResponse category = tree.get(i);
            String position = "Category[" + i + "] (id=" + category.getId() + ")";

            softly.assertNotNull(category.getId(), position + " id should not be null");
            softly.assertNotNull(category.getName(), position + " name should not be null");
            softly.assertNotNull(category.getSlug(), position + " slug should not be null");
        }

        softly.assertAll();
    }

    // ===================================
    // GET /categories/tree/{categoryId}
    // ===================================

    @Story("GET /categories/tree/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldIncludeSubcategoryInParentTree() {

        int parentId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        int childId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(parentId)
        );

        Response response = categories.getTree(parentId);

        response.then()
                .statusCode(200);

        List<Integer> subcategoryIds =
                response.jsonPath().getList("sub_categories.id", Integer.class);

        Assert.assertNotNull(
                subcategoryIds,
                "Parent category should list its subcategories"
        );

        Assert.assertTrue(
                subcategoryIds.contains(childId),
                "Subcategory " + childId + " should be listed under parent " + parentId
        );
    }

    // ===================================
    // GET /categories/search
    // ===================================

    @Story("GET /categories/search")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldFindCreatedCategoryBySearch() {

        CategoryRequest request =
                TestDataGenerator.createCategoryRequest(null);

        int categoryId = createCategoryForTest(request);

        Response response = categories.search(request.getName());

        response.then()
                .statusCode(200);

        List<Integer> foundIds =
                response.jsonPath().getList("id", Integer.class);

        Assert.assertTrue(
                foundIds.contains(categoryId),
                "Search for '" + request.getName() + "' should return category " + categoryId
        );
    }

    // ===================================
    // POST /categories (subcategory)
    // ===================================

    @Story("POST /categories")
    @Test(groups = {TestGroups.REGRESSION})
    public void shouldCreateSubcategoryWithParentId() {

        int parentId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        CategoryRequest childRequest =
                TestDataGenerator.createCategoryRequest(parentId);

        Response response = categories.create(childRequest);
        trackCreatedCategory(response);

        response.then()
                .statusCode(201);

        Assert.assertEquals(
                response.jsonPath().getInt("parent_id"),
                parentId,
                "Subcategory should reference its parent"
        );
    }

    // ==================================
    // PUT /categories/{categoryId}
    // ==================================

    @Story("PUT /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenUpdatingNonExistentCategory() {

        categories.update(
                        NON_EXISTENT_CATEGORY_ID,
                        TestDataGenerator.createUpdatedCategoryRequest(null)
                )
                .then()
                .statusCode(404);
    }

    @Story("PUT /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn422WhenUpdatingCategoryWithoutName() {

        int categoryId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        CategoryRequest invalidRequest = new CategoryRequest();
        invalidRequest.setSlug("slug-without-name-" + System.nanoTime());

        categories.update(categoryId, invalidRequest)
                .then()
                .statusCode(422);
    }

    @Story("PUT /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn409WhenUpdatingCategoryToExistingNameAndSlug() {

        CategoryRequest existing =
                TestDataGenerator.createCategoryRequest(null);

        createCategoryForTest(existing);

        int categoryId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        CategoryRequest duplicate = new CategoryRequest(
                existing.getName(),
                existing.getSlug(),
                null
        );

        categories.update(categoryId, duplicate)
                .then()
                .statusCode(409);
    }

    // ================================
    // DELETE /categories/{categoryId}
    // ================================

    @Story("DELETE /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenDeletingNonExistentCategory() {

        categories.delete(NON_EXISTENT_CATEGORY_ID)
                .then()
                .statusCode(404);
    }

    @Story("DELETE /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn404WhenDeletingCategoryTwice() {

        int categoryId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        categories.delete(categoryId)
                .then()
                .statusCode(204);

        categories.delete(categoryId)
                .then()
                .statusCode(404);
    }

    @Story("DELETE /categories/{categoryId}")
    @Test(groups = {TestGroups.REGRESSION, TestGroups.NEGATIVE})
    public void shouldReturn409WhenDeletingCategoryWithSubcategory() {

        int parentId = createCategoryForTest(
                TestDataGenerator.createCategoryRequest(null)
        );

        // Registered after the parent, so cleanup removes the child first
        createCategoryForTest(
                TestDataGenerator.createCategoryRequest(parentId)
        );

        categories.delete(parentId)
                .then()
                .statusCode(409);
    }
}
