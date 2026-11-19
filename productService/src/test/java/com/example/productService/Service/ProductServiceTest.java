package com.example.productService.Service;

import com.example.productService.Dao.ProductRepo;
import com.example.productService.Exception.ProductNotFoundException;
import com.example.productService.Model.Products;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepo productRepo;

    @InjectMocks
    private ProductService productService;

    @Test
    void getProduct_whenProductExists_returnsProduct() {
        Products product = new Products();
        product.setProductId(1L);
        product.setName("Rose Plant");

        when(productRepo.findById(1L)).thenReturn(Optional.of(product));

        Products result = productService.getProduct(1L);

        assertThat(result.getName()).isEqualTo("Rose Plant");
        verify(productRepo, times(1)).findById(1L);
    }

    @Test
    void getProduct_whenProductDoesNotExist_throwsProductNotFoundException() {
        when(productRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProduct(999L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void deleteProduct_whenProductDoesNotExist_throwsProductNotFoundException() {
        when(productRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(999L))
                .isInstanceOf(ProductNotFoundException.class);

        verify(productRepo, never()).delete(any());
    }
}