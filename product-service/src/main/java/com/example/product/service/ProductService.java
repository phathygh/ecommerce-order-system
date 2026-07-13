package com.example.product.service;

import com.example.product.dto.PurchaseRequestedMessage;
import com.example.product.messaging.OrderPublisher;
import com.example.product.model.Product;
import com.example.product.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final OrderPublisher orderPublisher;

    public ProductService(ProductRepository repository, OrderPublisher orderPublisher) {
        this.repository = repository;
        this.orderPublisher = orderPublisher;
    }

    public List<Product> findAll() {
        return repository.findAll();
    }

    public Product findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
    }

    public Product create(Product product) {
        return repository.save(product);
    }

    public Product update(Long id, Product updated) {
        Product product = findById(id);
        product.setName(updated.getName());
        product.setDescription(updated.getDescription());
        product.setPrice(updated.getPrice());
        product.setStock(updated.getStock());
        return repository.save(product);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public void buy(Long id, int quantity) {
        Product product = findById(id);
        if (product.getStock() < quantity) {
            throw new IllegalStateException("Insufficient stock for product: " + id);
        }
        orderPublisher.publishPurchaseRequested(new PurchaseRequestedMessage(id, quantity));
    }
}
