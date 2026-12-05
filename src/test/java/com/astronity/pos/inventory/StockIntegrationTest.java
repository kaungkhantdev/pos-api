package com.astronity.pos.inventory;

import com.astronity.pos.inventory.dto.*;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.enums.AdjustReason;
import com.astronity.pos.inventory.enums.MovementType;
import com.astronity.pos.inventory.enums.StockItemKind;
import com.astronity.pos.inventory.exception.InvalidStockChangeException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.inventory.service.StockService;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.kitchen.repository.StationRepository;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.repository.ProductRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/** Stock In, Adjust and Movement History against the real database (flowcharts 08, 09); rolled back. */
@SpringBootTest
@Transactional
class StockIntegrationTest {
    @Autowired StockService stockService;
    @Autowired StoreRepository storeRepository;
    @Autowired IngredientRepository ingredientRepository;
    @Autowired ProductRepository productRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired StationRepository stationRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager em;

    Store store;
    Ingredient chicken;
    Product water;
    Product padThai;

    @BeforeEach
    void setUp() {
        var admin = userRepository.findByUsername("admin").orElseThrow();
        var jwt = Jwt.withTokenValue("test").header("alg", "none").subject("admin").claim("userId", admin.getId()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        store = storeRepository.findAll().getFirst();
        chicken = ingredientRepository.save(Ingredient.builder().store(store).sku("T-CHK-" + System.nanoTime())
                .name("Test chicken").unit("g").reorderLevel(BigDecimal.ZERO).stockQty(800)
                .costPerUnit(new BigDecimal("0.12")).build());
        Category category = categoryRepository.save(Category.builder().store(store).name("Test drinks " + System.nanoTime()).build());
        Station bar = stationRepository.save(Station.builder().store(store).name("Test Bar").type("bar").build());
        water = productRepository.save(Product.builder().store(store).category(category).station(bar)
                .name("Test water").price(BigDecimal.valueOf(20)).costPrice(BigDecimal.valueOf(7))
                .trackStock(true).stockQty(10).imageUrl("x").build());
        padThai = productRepository.save(Product.builder().store(store).category(category).station(bar)
                .name("Test made").price(BigDecimal.valueOf(120)).imageUrl("x").build());
        em.flush();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void stockIn_withThePrice_keepsARunningAverageCost() {
        // 800 g at ฿0.12 + 5000 g for ฿650 (฿0.13 / g) → (96 + 650) / 5800
        StockChangeResponse r = stockService.stockIn(new StockInRequest(store.getId(), StockItemKind.ingredient,
                chicken.getId(), BigDecimal.valueOf(5000), BigDecimal.valueOf(650), "Supplier delivery"));

        assertEquals(5800, r.stockQty());
        assertEquals(new BigDecimal("0.1286"), r.cost());
        assertEquals(MovementType.stock_in, r.movement().type());
        assertEquals(new BigDecimal("0.1300"), r.movement().unitCost());
        assertEquals("Supplier delivery", r.movement().note());
    }

    @Test
    void stockIn_withoutThePrice_keepsTheCost() {
        StockChangeResponse r = stockService.stockIn(new StockInRequest(store.getId(), StockItemKind.product,
                water.getId(), BigDecimal.valueOf(24), null, null));
        assertEquals(34, r.stockQty());
        assertEquals(0, new BigDecimal("7").compareTo(r.cost()));
        assertNull(r.movement().unitCost());
    }

    @Test
    void adjust_setsTheCountedAmount_andRecordsTheDifferenceAndReason() {
        StockChangeResponse r = stockService.adjust(new AdjustStockRequest(store.getId(), StockItemKind.product,
                water.getId(), BigDecimal.valueOf(8), AdjustReason.damaged, "two cracked bottles"));

        assertEquals(8, r.stockQty());
        assertEquals(0, BigDecimal.valueOf(-2).compareTo(r.movement().change()));
        assertEquals("damaged", r.movement().reason());
        assertEquals(MovementType.adjustment, r.movement().type());

        assertThrows(InvalidStockChangeException.class, () -> stockService.adjust(new AdjustStockRequest(
                store.getId(), StockItemKind.product, water.getId(), BigDecimal.valueOf(8), AdjustReason.count_correction, null)));
    }

    @Test
    void madeToOrderProducts_haveNoStockOfTheirOwn() {
        assertThrows(InvalidStockChangeException.class, () -> stockService.stockIn(new StockInRequest(
                store.getId(), StockItemKind.product, padThai.getId(), BigDecimal.TEN, null, null)));
    }

    @Test
    void movementHistory_listsNewestFirst_andFiltersByKind() {
        stockService.stockIn(new StockInRequest(store.getId(), StockItemKind.ingredient, chicken.getId(),
                BigDecimal.valueOf(100), null, null));
        stockService.adjust(new AdjustStockRequest(store.getId(), StockItemKind.product, water.getId(),
                BigDecimal.valueOf(9), AdjustReason.expired, null));
        em.flush();

        var page = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var products = stockService.getMovements(store.getId(), StockItemKind.product, page).getContent();
        assertEquals("Test water", products.getFirst().itemName());
        assertTrue(products.stream().allMatch(m -> m.itemKind() == StockItemKind.product));

        var all = stockService.getMovements(store.getId(), null, page).getContent();
        assertEquals(water.getId(), all.getFirst().itemId()); // the adjustment came last
        assertTrue(all.stream().anyMatch(m -> m.itemId().equals(chicken.getId())));

        var boughtIn = stockService.getBoughtIn(store.getId());
        assertTrue(boughtIn.stream().anyMatch(b -> b.id().equals(water.getId()) && b.stockQty() == 9));
        assertTrue(boughtIn.stream().noneMatch(b -> b.id().equals(padThai.getId())));
    }
}
