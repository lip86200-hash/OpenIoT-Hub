package io.openiot.app.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.result.Result;
import io.openiot.core.dto.ProductCreateReq;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "产品管理")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "创建产品")
    @PostMapping
    public Result<IotProduct> create(@Valid @RequestBody ProductCreateReq req) {
        return Result.ok(productService.create(req));
    }

    @Operation(summary = "分页查询产品")
    @GetMapping
    public Result<Page<IotProduct>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.ok(productService.page(pageNum, pageSize, keyword));
    }

    @Operation(summary = "获取产品详情")
    @GetMapping("/{id}")
    public Result<IotProduct> getById(@PathVariable Long id) {
        return Result.ok(productService.getById(id));
    }

    @Operation(summary = "更新产品")
    @PutMapping("/{id}")
    public Result<IotProduct> update(@PathVariable Long id, @Valid @RequestBody ProductCreateReq req) {
        return Result.ok(productService.update(id, req));
    }

    @Operation(summary = "删除产品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.ok();
    }
}
