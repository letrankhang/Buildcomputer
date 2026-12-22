package com.buildpc.product.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.common.pages.PageRefresh;
import com.buildpc.image.service.ImageService;
import com.buildpc.product.dto.ImageResponse;
import com.buildpc.product.entity.ProductImage;
import com.buildpc.product.repository.ProductImageRepository;
import com.buildpc.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Service
@RequiredArgsConstructor
public class ProductImageService {

    private static final int MAX_IMAGES = 20;

    private final ProductRepository products;
    private final ProductImageRepository productImages;
    private final ImageService images;
    private final PageRefresh pages;
    private final TransactionOperations transactions;

    public ImageResponse add(long productId, byte[] file) {
        if (!products.existsById(productId)) {
            throw ProductService.missing();
        }
        var key = images.save(file);
        try {
            return transactions.execute(status -> attach(productId, key));
        } catch (RuntimeException e) {
            images.delete(List.of(key));
            throw e;
        }
    }

    @Transactional
    public List<ImageResponse> reorder(long productId, List<Long> ids) {
        products.lockById(productId).orElseThrow(ProductService::missing);
        var current = productImages.findByProductIdOrderByPositionAscIdAsc(productId);
        var known = new HashSet<>(current.stream().map(ProductImage::getId).toList());
        if (ids.size() != current.size() || !known.equals(new HashSet<>(ids))) {
            throw ProductException.conflict("IMAGES_CHANGED", "Ảnh vừa được thay đổi. Hãy tải lại trang");
        }
        current.forEach(image -> image.setPosition(ids.indexOf(image.getId())));
        productImages.flush();
        pages.afterCommit();
        return of(productId);
    }

    @Transactional
    public void delete(long id) {
        var image = productImages.findById(id).orElseThrow(() -> ProductException.notFound("ảnh này"));
        productImages.delete(image);
        images.delete(List.of(image.getFileKey()));
        pages.afterCommit();
    }

    void deleteAll(long productId) {
        var all = productImages.findByProductIdOrderByPositionAscIdAsc(productId);
        productImages.deleteAll(all);
        images.delete(all.stream().map(ProductImage::getFileKey).toList());
    }

    List<ImageResponse> of(long productId) {
        return productImages.findByProductIdOrderByPositionAscIdAsc(productId).stream()
                .map(ProductImageService::toResponse)
                .toList();
    }

    private ImageResponse attach(long productId, String key) {
        products.lockById(productId).orElseThrow(ProductService::missing);
        var current = productImages.findByProductIdOrderByPositionAscIdAsc(productId);
        if (current.size() >= MAX_IMAGES) {
            throw ProductException.conflict("TOO_MANY_IMAGES", "Mỗi sản phẩm có tối đa " + MAX_IMAGES + " ảnh");
        }
        pages.afterCommit();
        var position = current.isEmpty() ? 0 : current.getLast().getPosition() + 1;
        return toResponse(productImages.save(new ProductImage(productId, key, position)));
    }

    Map<Long, String> firstOf(Collection<Long> productIds) {
        return productImages.findByProductIdInOrderByPositionAscIdAsc(productIds).stream()
                .collect(Collectors.toMap(ProductImage::getProductId, image -> ImageService.largeUrl(image.getFileKey()),
                        (first, next) -> first));
    }

    private static ImageResponse toResponse(ProductImage image) {
        return new ImageResponse(image.getId(), ImageService.largeUrl(image.getFileKey()),
                ImageService.smallUrl(image.getFileKey()));
    }
}
