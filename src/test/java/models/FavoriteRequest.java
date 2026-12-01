package models;

import com.fasterxml.jackson.annotation.JsonProperty;

public class FavoriteRequest {

    @JsonProperty("product_id")
    private Integer productId;

    public FavoriteRequest() {
    }

    public FavoriteRequest(Integer productId) {
        this.productId = productId;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }
}
