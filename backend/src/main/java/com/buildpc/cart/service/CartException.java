package com.buildpc.cart.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class CartException extends ApiException {

    private CartException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static CartException notSold() {
        return new CartException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Sản phẩm này không còn bán nữa");
    }

    static CartException notEnough(int available, int inCart) {
        var left = available == 0 ? "Sản phẩm này đã hết hàng" : "Chỉ còn " + available + " sản phẩm";
        return new CartException(HttpStatus.CONFLICT, "STOCK_NOT_ENOUGH", "Không đủ hàng",
                inCart == 0 ? left : left + ", giỏ đang có " + inCart);
    }

    static CartException notEnough(String name, int available, int inCart) {
        return new CartException(HttpStatus.CONFLICT, "STOCK_NOT_ENOUGH", "Không đủ hàng",
                "%s chỉ còn %d sản phẩm, giỏ đang có %d".formatted(name, available, inCart));
    }

    static CartException tooMany(int max) {
        return new CartException(HttpStatus.CONFLICT, "CART_FULL", "Giỏ đã đầy",
                "Mỗi sản phẩm mua tối đa " + max + " cái. Cần nhiều hơn, vui lòng liên hệ cửa hàng");
    }

    static CartException noAssembly() {
        return new CartException(HttpStatus.CONFLICT, "ASSEMBLY_CLOSED", "Chưa thực hiện được",
                "Cửa hàng hiện không nhận lắp ráp. Bạn vẫn mua được linh kiện");
    }

    static CartException tooManyAssemblies(int max) {
        return new CartException(HttpStatus.CONFLICT, "CART_FULL", "Giỏ đã đầy",
                "Mỗi đơn lắp ráp tối đa " + max + " bộ. Cần nhiều hơn, vui lòng liên hệ cửa hàng");
    }

    static CartException tooManyLines(int max) {
        return new CartException(HttpStatus.CONFLICT, "CART_FULL", "Giỏ đã đầy",
                "Giỏ chứa tối đa " + max + " loại sản phẩm");
    }
}
