package com.astronity.pos.common.security;

import com.astronity.pos.auth.controller.AuthController;
import com.astronity.pos.common.storage.ImageStorage;
import com.astronity.pos.customer.entity.Customer;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.kitchen.entity.KitchenTicket;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.entity.Station;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.entity.Product;
import com.astronity.pos.order.entity.Order;
import com.astronity.pos.order.enums.DiscountType;
import com.astronity.pos.order.enums.OrderStatus;
import com.astronity.pos.order.enums.OrderType;
import com.astronity.pos.store.entity.Printer;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.enums.PrinterConnection;
import com.astronity.pos.store.enums.PrinterPurpose;
import com.astronity.pos.table.entity.DiningTable;
import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.user.entity.*;
import com.astronity.pos.user.enums.UserStatus;
import com.astronity.pos.user.repository.PermissionRepository;
import com.astronity.pos.user.repository.RoleRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Who may call which endpoint, over HTTP and against the real database (rolled back).
 * A new endpoint fails {@link #everyEndpointHasARule_andIsInTheTable()} until it has a @PreAuthorize rule and a row here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EndpointPermissionTest {
    private static final Set<String> ALL = Set.of(
            "pos", "kitchen", "discount", "void", "menu", "reports", "staff", "settings", "inventory");
    /** the request never got as far as the rule, or the server broke */
    private static final Set<String> BAD_CODES = Set.of(
            "VALIDATION_FAILED", "BAD_REQUEST", "UNAUTHORIZED", "NOT_FOUND", "METHOD_NOT_ALLOWED", "REQUEST_FAILED", "INTERNAL_ERROR");

    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired PermissionRepository permissionRepository;
    @Autowired RequestMappingHandlerMapping requestMappingHandlerMapping;
    @MockitoBean ImageStorage imageStorage;

    final String tag = Long.toString(System.nanoTime(), 36);
    /** {name} in a URL or body → the id of a record at store A ({b…}: at store B) */
    final Map<String, Object> ids = new HashMap<>();
    int seq;

    Store storeA;
    Store storeB;
    Role adminRole;
    User admin;

    // =================== The table ===================

    /** @param allowed permissions that are each enough; everyone = any role at the store; empty = Admin only */
    record Rule(String handler, HttpMethod method, String url, String body, Set<String> allowed, boolean everyone,
                boolean anyStore) {
        @Override
        public String toString() {
            return handler;
        }

        /** the data belongs to no store, so a permission at another store counts too */
        Rule atAnyStore() {
            return new Rule(handler, method, url, body, allowed, everyone, true);
        }
    }

    private static Rule get(String handler, String url, String... allowed) {
        return rule(handler, HttpMethod.GET, url, null, allowed);
    }

    private static Rule rule(String handler, HttpMethod method, String url, String body, String... allowed) {
        return new Rule(handler, method, url, body, Set.of(allowed), false, false);
    }

    private static Rule everyone(String handler, String url) {
        return new Rule(handler, HttpMethod.GET, url, null, ALL, true, false);
    }

    static Stream<Rule> rules() {
        HttpMethod post = HttpMethod.POST, put = HttpMethod.PUT, delete = HttpMethod.DELETE;
        String order = "{'storeId':{a},'orderType':'takeaway','items':[{'productId':{product},'qty':1}]}";
        String table = "{'storeId':{a},'name':'X{n}','section':'main_hall','seats':4,'posX':1,'posY':1}";
        String customer = "{'storeId':{a},'fullName':'New','phone':'081-234-5678'}";
        String printer = "{'storeId':{a},'name':'P','connection':'{connection}','purpose':'{purpose}'}";
        String station = "{'storeId':{a},'name':'S{n}','type':'bar','printerId':{printer}}";
        String category = "{'storeId':{a},'name':'C{n}','description':'d','sortOrder':1,'isActive':true}";
        String modifier = "{'storeId':{a},'name':'M{n}','priceDelta':5,'isAvailable':true}";
        String product = "{'storeId':{a},'categoryId':{category},'stationId':{station},'name':'P{n}','price':10,"
                + "'costPrice':5,'trackStock':true,'recipe':[],'modifierIds':[]}";
        String ingredient = "{'storeId':{a},'name':'I{n}','sku':'SKU-{n}','unit':'g','reorderLevel':1,'costPerUnit':1}";
        String store = "{'name':'S','address':'Somewhere','phone':'02-123-4567','taxId':'0000000000000','currency':'THB',"
                + "'taxRate':7,'pricesIncludeTax':true,'receiptHeader':'h','receiptFooter':'f','paperSize':'80mm',"
                + "'receiptCopies':1,'autoPrintTicket':false,'autoPrintReceipt':false,'openDrawerOnCash':false}";
        String staff = "{'storeId':{a},'name':'New','username':'new{n}','email':'new{n}@test.local',"
                + "'roleId':{plainRole},'password':'Temp1234'}";
        String role = "{'name':'Role {n}','description':'','permissions':['pos']}";
        String reason = "{'reason':'mistake'}";

        return Stream.of(
                // staff and roles
                get("StaffController.getStaff", "/users?storeId={a}", "staff"),
                everyone("StaffController.myPermissions", "/users/me/permissions?storeId={a}"),
                rule("StaffController.createStaff", post, "/users", staff, "staff"),
                rule("StaffController.updateStaff", put, "/users/{person}", staff, "staff"),
                rule("StaffController.resetPassword", post, "/users/{person}/reset-password?storeId={a}", "{'password':'NewPass99'}", "staff"),
                rule("StaffController.unlock", post, "/users/{person}/unlock?storeId={a}", null, "staff"),
                rule("StaffController.disable", post, "/users/{person}/disable?storeId={a}", null, "staff"),
                rule("StaffController.enable", post, "/users/{person}/enable?storeId={a}", null, "staff"),
                rule("StaffController.removeFromStore", delete, "/users/{person}?storeId={a}", null, "staff"),
                get("RoleController.getPermissions", "/permissions", "staff").atAnyStore(),
                get("RoleController.getRoles", "/roles?storeId={a}", "staff"),
                rule("RoleController.createRole", post, "/roles?storeId={a}", role),
                rule("RoleController.updateRole", put, "/roles/{plainRole}?storeId={a}", role),
                rule("RoleController.deleteRole", delete, "/roles/{unusedRole}", null).atAnyStore(),
                everyone("UserController.me", "/users/me"),
                get("AuditLogController.search", "/audit-logs", "staff").atAnyStore(),
                // orders
                get("OrderController.getOrders", "/order?storeId={a}", "pos", "void"),
                get("OrderController.getOrder", "/order/{order}", "pos", "void"),
                rule("OrderController.createOrder", post, "/order", order, "pos"),
                rule("OrderController.updateOrder", put, "/order/{order}", order, "pos"),
                rule("OrderController.send", post, "/order/{order}/send", null, "pos"),
                rule("OrderController.hold", post, "/order/{order}/hold", null, "pos"),
                rule("OrderController.resume", post, "/order/{order}/resume", null, "pos"),
                rule("OrderController.requestBill", post, "/order/{order}/bill", null, "pos"),
                rule("OrderController.pay", post, "/order/{order}/payments", "{'method':'cash','amount':1}", "pos"),
                rule("OrderController.refund", post, "/order/{order}/refunds", "{'method':'cash','amount':1,'reason':'cold food'}", "void"),
                rule("OrderController.voidItem", post, "/order/{order}/items/1/void", reason, "void"),
                rule("OrderController.voidOrder", post, "/order/{order}/void", reason, "void"),
                // tables
                get("DiningTableController.getFloor", "/dining-table?storeId={a}", "pos", "settings"),
                get("DiningTableController.getDiningTable", "/dining-table/{table}", "pos", "settings"),
                rule("DiningTableController.createDiningTable", post, "/dining-table", table, "settings"),
                rule("DiningTableController.updateDiningTable", put, "/dining-table/{table}", table, "settings"),
                rule("DiningTableController.deleteDiningTable", delete, "/dining-table/{table}", null, "settings"),
                rule("DiningTableController.reserve", post, "/dining-table/{table}/reserve", "{'reservedFor':'{later}','customerId':{customer}}", "pos"),
                rule("DiningTableController.free", post, "/dining-table/{table}/free", null, "pos"),
                rule("DiningTableController.transfer", post, "/dining-table/{table}/transfer", "{'toTableId':{table2}}", "pos"),
                rule("DiningTableController.merge", post, "/dining-table/merge?storeId={a}", "{'tableIds':[{table},{table2}]}", "pos"),
                // customers
                get("CustomerController.getCustomers", "/customer?storeId={a}", "pos"),
                get("CustomerController.getCustomer", "/customer/{customer}", "pos"),
                get("CustomerController.getCustomerOrders", "/customer/{customer}/orders", "pos"),
                rule("CustomerController.createCustomer", post, "/customer", customer, "pos"),
                rule("CustomerController.updateCustomer", put, "/customer/{customer}", customer, "pos"),
                rule("CustomerController.deleteCustomer", delete, "/customer/{customer}", null, "pos"),
                // kitchen
                get("KitchenTicketController.getBoard", "/kitchen-ticket?storeId={a}", "kitchen"),
                rule("KitchenTicketController.moveTo", post, "/kitchen-ticket/{ticket}/status", "{'status':'ready'}", "kitchen"),
                rule("KitchenTicketController.setPriority", post, "/kitchen-ticket/{ticket}/priority", "{'isPriority':true}", "kitchen"),
                // menu
                everyone("ProductController.getProducts", "/product?storeId={a}"),
                everyone("ProductController.getProduct", "/product/{product}"),
                rule("ProductController.createProduct", post, "/product", product, "menu"),
                rule("ProductController.updateProduct", put, "/product/{product}", product, "menu"),
                rule("ProductController.deleteProduct", delete, "/product/{product}", null, "menu"),
                everyone("CategoryController.getCategories", "/category?storeId={a}"),
                everyone("CategoryController.getCategory", "/category/{category}"),
                everyone("CategoryController.getCategoryOptions", "/category/options?storeId={a}"),
                rule("CategoryController.createCategory", post, "/category", category, "menu"),
                rule("CategoryController.updateCategory", put, "/category/{category}", category, "menu"),
                rule("CategoryController.deleteCategory", delete, "/category/{unusedCategory}", null, "menu"),
                everyone("ModifierController.getModifiers", "/modifier?storeId={a}"),
                everyone("ModifierController.getModifier", "/modifier/{modifier}"),
                rule("ModifierController.createModifier", post, "/modifier", modifier, "menu"),
                rule("ModifierController.updateModifier", put, "/modifier/{modifier}", modifier, "menu"),
                rule("ModifierController.deleteModifier", delete, "/modifier/{modifier}", null, "menu"),
                rule("UploadController.uploadImage", post, "/upload/image", null, "menu", "settings").atAnyStore(),
                // inventory
                get("IngredientController.getIngredients", "/ingredient?storeId={a}", "inventory"),
                get("IngredientController.getIngredient", "/ingredient/{ingredient}", "inventory"),
                everyone("IngredientController.getIngredientOptionsByStoreId", "/ingredient/options?storeId={a}"),
                rule("IngredientController.createIngredient", post, "/ingredient", ingredient, "inventory"),
                rule("IngredientController.updateIngredient", put, "/ingredient/{ingredient}", ingredient, "inventory"),
                rule("IngredientController.deleteIngredient", delete, "/ingredient/{ingredient}", null, "inventory"),
                get("StockController.getBoughtIn", "/stock/bought-in?storeId={a}", "inventory"),
                get("StockController.getMovements", "/stock/movements?storeId={a}", "inventory"),
                rule("StockController.stockIn", post, "/stock/stock-in", "{'storeId':{a},'itemKind':'ingredient','itemId':{ingredient},'quantity':5}", "inventory"),
                rule("StockController.adjust", post, "/stock/adjust", "{'storeId':{a},'itemKind':'ingredient','itemId':{ingredient},'countedQty':{n},'reason':'{adjustReason}'}", "inventory"),
                // reports
                get("ReportController.dashboard", "/dashboard?storeId={a}", "reports"),
                get("ReportController.report", "/reports?storeId={a}", "reports"),
                // store settings
                everyone("StoreController.getStore", "/store/{a}"),
                rule("StoreController.createStore", post, "/store", store).atAnyStore(),
                rule("StoreController.updateStore", put, "/store/{a}", store, "settings"),
                everyone("PrinterController.getPrinters", "/printer?storeId={a}"),
                everyone("PrinterController.getPrinter", "/printer/{printer}"),
                rule("PrinterController.createPrinter", post, "/printer", printer, "settings"),
                rule("PrinterController.updatePrinter", put, "/printer/{printer}", printer, "settings"),
                rule("PrinterController.deletePrinter", delete, "/printer/{unusedPrinter}", null, "settings"),
                everyone("StationController.getStations", "/station?storeId={a}"),
                everyone("StationController.getStation", "/station/{station}"),
                everyone("StationController.getStationOptions", "/station/options?storeId={a}"),
                rule("StationController.createStation", post, "/station", station, "settings"),
                rule("StationController.updateStation", put, "/station/{station}", station, "settings"),
                rule("StationController.deleteStation", delete, "/station/{unusedStation}", null, "settings"));
    }

    @Test
    void everyEndpointHasARule_andIsInTheTable() {
        Set<String> endpoints = new TreeSet<>();
        for (HandlerMethod handler : requestMappingHandlerMapping.getHandlerMethods().values()) {
            if (!handler.getBeanType().getPackageName().startsWith("com.astronity.pos")) continue;
            assertTrue(handler.hasMethodAnnotation(PreAuthorize.class), handler + " has no @PreAuthorize");
            if (handler.getBeanType() != AuthController.class) {
                endpoints.add(handler.getBeanType().getSimpleName() + "." + handler.getMethod().getName());
            }
        }
        assertEquals(rules().map(Rule::handler).collect(Collectors.toCollection(TreeSet::new)), endpoints);
        assertEquals(ALL, permissionRepository.findAll().stream().map(Permission::getName).collect(Collectors.toSet()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rules")
    void onlyTheRightPeopleGetIn(Rule rule) throws Exception {
        // refused first, so an allowed call can't change what they are refused
        List<String> refused = ALL.stream().filter(p -> !rule.allowed().contains(p)).sorted().toList();
        for (String permission : refused) {
            assertRefused(rule, userWith(storeA, permission), "someone with only " + permission);
        }
        if (!refused.isEmpty()) {
            assertRefused(rule, userWith(storeA, refused.toArray(String[]::new)), "someone with everything else");
        }
        User noPermissions = userWith(storeA);
        User otherAdmin = user(storeB, adminRole);
        boolean aboutMe = rule.handler().endsWith(".me") || rule.handler().endsWith(".myPermissions");
        if (!rule.everyone()) assertRefused(rule, noPermissions, "someone without permissions");
        if (!rule.anyStore() && !aboutMe) assertRefused(rule, otherAdmin, "an Admin of another store");
        assertEquals(401, mvc.perform(build(rule)).andReturn().getResponse().getStatus(), "not signed in");

        for (String permission : rule.allowed()) {
            assertAllowed(rule, userWith(storeA, permission), "someone with only " + permission);
        }
        if (rule.everyone()) assertAllowed(rule, noPermissions, "anyone at the store");
        if (rule.anyStore()) assertAllowed(rule, otherAdmin, "an Admin of another store");
        assertAllowed(rule, admin, "Admin");
    }

    // =================== Special cases ===================

    @Test
    void aRefusalNamesThePermission() throws Exception {
        MvcResult result = call(HttpMethod.POST, "/order/{order}/void", "{'reason':'mistake'}", userWith(storeA, "pos"));
        assertEquals(403, result.getResponse().getStatus());
        assertEquals("MISSING_PERMISSION", code(result));
        assertTrue(body(result).contains("\\\"void\\\""), body(result));
    }

    @Test
    void aMissingRecordIsNotFound() throws Exception {
        assertEquals("ORDER_NOT_FOUND", code(call(HttpMethod.GET, "/order/999999999", null, admin)));
        assertEquals("USER_NOT_FOUND", code(call(HttpMethod.POST, "/users/999999999/unlock?storeId={a}", null, admin)));
    }

    @Test
    void aNewOrChangedDiscountNeedsTheDiscountPermission() throws Exception {
        String discounted = "{'storeId':{a},'orderType':'takeaway','items':[{'productId':{product},'qty':1}],"
                + "'discountType':'percent','discountValue':%s}";
        User cashier = userWith(storeA, "pos");
        User senior = userWith(storeA, "pos", "discount");

        assertEquals(403, status(HttpMethod.POST, "/order", discounted.formatted(10), cashier));
        assertEquals(200, status(HttpMethod.POST, "/order", discounted.formatted(0), cashier));
        assertEquals(200, status(HttpMethod.POST, "/order", discounted.formatted(10), senior));

        assertEquals(403, status(HttpMethod.PUT, "/order/{order}", discounted.formatted(10), cashier));
        assertEquals(200, status(HttpMethod.PUT, "/order/{order}", discounted.formatted(10), senior));
        assertEquals(200, status(HttpMethod.PUT, "/order/{order}", discounted.formatted(10), cashier), "unchanged");
        assertEquals(403, status(HttpMethod.PUT, "/order/{order}", discounted.formatted(11), cashier));
        assertEquals(403, status(HttpMethod.PUT, "/order/{order}",
                discounted.formatted(10).replace("percent", "amount"), cashier));
    }

    @Test
    void nobodyGivesOutMoreAccessThanTheyHave() throws Exception {
        User manager = userWith(storeA, "staff", "pos");
        User everythingButAdmin = userWith(storeA, ALL.toArray(String[]::new));
        String staff = "{'storeId':{a},'name':'N','username':'new{n}','email':'new{n}@test.local','roleId':%s,'password':'Temp1234'}";
        Long posRole = role("pos").getId(), voidRole = role("pos", "void").getId();

        assertEquals(200, status(HttpMethod.POST, "/users", staff.formatted(posRole), manager));
        assertEquals(403, status(HttpMethod.POST, "/users", staff.formatted(voidRole), manager));
        assertEquals(403, status(HttpMethod.POST, "/users", staff.formatted(adminRole.getId()), manager));
        assertEquals(403, status(HttpMethod.POST, "/users", staff.formatted(adminRole.getId()), everythingButAdmin));
        assertEquals(200, status(HttpMethod.POST, "/users", staff.formatted(adminRole.getId()), admin));
        // nor to themselves
        assertEquals(403, status(HttpMethod.PUT, "/users/" + manager.getId(), staff.formatted(adminRole.getId()), manager));
    }

    @Test
    void nobodyTakesOverAnAccountWithMoreAccess() throws Exception {
        User manager = userWith(storeA, "staff", "pos");
        User supervisor = userWith(storeA, "pos", "void");
        User everythingButAdmin = userWith(storeA, ALL.toArray(String[]::new));
        String edit = "{'storeId':{a},'name':'N','username':'new{n}','email':'new{n}@test.local','roleId':{plainRole}}";

        for (User target : List.of(supervisor, admin)) {
            for (String action : List.of("reset-password", "unlock", "enable", "disable")) {
                assertEquals(403, status(HttpMethod.POST, "/users/" + target.getId() + "/" + action + "?storeId={a}",
                        "{'password':'NewPass99'}", manager), action);
            }
            assertEquals(403, status(HttpMethod.PUT, "/users/" + target.getId(), edit, manager));
            assertEquals(403, status(HttpMethod.DELETE, "/users/" + target.getId() + "?storeId={a}", null, manager));
        }
        assertEquals(403, status(HttpMethod.POST, "/users/" + admin.getId() + "/reset-password?storeId={a}",
                "{'password':'NewPass99'}", everythingButAdmin));
    }

    @Test
    void someoneWhoAlsoWorksAtAnotherStoreIsProtectedByThatStore() throws Exception {
        User shared = userWith(storeA, "pos");
        grant(shared, adminRole, storeB);
        em.flush();
        String reset = "/users/" + shared.getId() + "/reset-password?storeId=";

        assertEquals(403, status(HttpMethod.POST, reset + "{a}", "{'password':'NewPass99'}", admin));
        // only taking away store A is fine
        assertEquals(200, status(HttpMethod.DELETE, "/users/" + shared.getId() + "?storeId={a}", null, admin));

        // naming your own store doesn't open an account of another store
        User stranger = userWith(storeB, "pos");
        assertEquals("USER_NOT_FOUND", code(call(HttpMethod.POST, "/users/" + stranger.getId() + "/reset-password?storeId={a}",
                "{'password':'NewPass99'}", admin)));
        assertEquals(403, status(HttpMethod.PUT, "/users/" + stranger.getId(),
                "{'storeId':{a},'name':'N','username':'new{n}','email':'new{n}@test.local','roleId':{plainRole}}", admin));
    }

    @Test
    void whoeverOpensAStoreCanSetItUp() throws Exception {
        String store = rules().filter(r -> r.handler().equals("StoreController.createStore")).findFirst().orElseThrow().body();
        assertEquals(200, status(HttpMethod.POST, "/store", store, admin));
        Long id = em.createQuery("SELECT max(s.id) FROM Store s", Long.class).getSingleResult();

        assertEquals(200, status(HttpMethod.GET, "/store/" + id, null, admin));
        assertEquals(200, status(HttpMethod.POST, "/users", ("{'storeId':%d,'name':'New','username':'new{n}',"
                + "'email':'new{n}@test.local','roleId':{plainRole},'password':'Temp1234'}").formatted(id), admin));
        assertEquals(403, status(HttpMethod.GET, "/store/" + id, null, user(storeA, adminRole)), "another Admin of store A");
    }

    @Test
    void aRoleUsedAtAnotherStoreNeedsAnAdminThereToo() throws Exception {
        Role shared = role("pos");
        user(storeB, shared);
        em.flush();
        String edit = "{'name':'Shared {n}','description':'','permissions':['pos','void']}";
        assertEquals(403, status(HttpMethod.PUT, "/roles/" + shared.getId() + "?storeId={a}", edit, admin));
        grant(admin, adminRole, storeB);
        em.flush();
        assertEquals(200, status(HttpMethod.PUT, "/roles/" + shared.getId() + "?storeId={a}", edit, admin));
    }

    @Test
    void recordsCantBeMovedToOrLinkedWithAnotherStore() throws Exception {
        Printer printerB = printer(storeB);
        Ingredient ingredientB = ingredient(storeB);
        Customer customerB = customer(storeB);
        em.flush();

        assertEquals(403, status(HttpMethod.PUT, "/printer/{printer}",
                "{'storeId':{b},'name':'Moved P','connection':'{connection}','purpose':'{purpose}'}", admin));
        assertEquals(403, status(HttpMethod.PUT, "/station/{station}",
                "{'storeId':{b},'name':'Moved S','type':'bar','printerId':{printer}}", admin));
        assertEquals(403, status(HttpMethod.PUT, "/category/{category}",
                "{'storeId':{b},'name':'Moved C','description':'d','sortOrder':1,'isActive':true}", admin));
        assertEquals(403, status(HttpMethod.PUT, "/modifier/{modifier}",
                "{'storeId':{b},'name':'Moved M','priceDelta':5,'isAvailable':true}", admin));

        assertEquals("PRINTER_NOT_FOUND", code(call(HttpMethod.POST, "/station",
                "{'storeId':{a},'name':'Moved S','type':'bar','printerId':" + printerB.getId() + "}", admin)));
        assertEquals("INGREDIENT_NOT_FOUND", code(call(HttpMethod.POST, "/modifier",
                "{'storeId':{a},'name':'Moved M','priceDelta':5,'isAvailable':true,'ingredientQty':1,'ingredientId':" + ingredientB.getId() + "}", admin)));
        assertEquals("CUSTOMER_NOT_FOUND", code(call(HttpMethod.POST, "/dining-table/{table}/reserve",
                "{'reservedFor':'{later}','customerId':" + customerB.getId() + "}", admin)));
    }

    @Test
    void aDisabledAccountCanDoNothing_evenWithAValidToken() throws Exception {
        User cashier = userWith(storeA, "pos");
        assertEquals(200, status(HttpMethod.GET, "/order?storeId={a}", null, cashier));
        cashier.setStatus(UserStatus.disabled);
        em.flush();
        assertEquals(403, status(HttpMethod.GET, "/order?storeId={a}", null, cashier));
        assertEquals(403, status(HttpMethod.GET, "/product?storeId={a}", null, cashier));
    }

    // =================== Calling ===================

    private void assertRefused(Rule rule, User user, String who) throws Exception {
        MvcResult result = call(rule, user);
        assertEquals(403, result.getResponse().getStatus(), who + " got in: " + body(result));
        assertEquals("MISSING_PERMISSION", code(result), who);
    }

    /** past the rule: the call may still be refused for what it asks, e.g. a refund of an unpaid order */
    private void assertAllowed(Rule rule, User user, String who) throws Exception {
        MvcResult result = call(rule, user);
        assertNotEquals(403, result.getResponse().getStatus(), who + " was refused: " + body(result));
        assertFalse(BAD_CODES.contains(String.valueOf(code(result))), who + ": " + body(result));
        assertEquals(rule.handler(), result.getHandler() instanceof HandlerMethod h
                ? h.getBeanType().getSimpleName() + "." + h.getMethod().getName() : null);
    }

    private int status(HttpMethod method, String url, String body, User user) throws Exception {
        return call(method, url, body, user).getResponse().getStatus();
    }

    private MvcResult call(HttpMethod method, String url, String body, User user) throws Exception {
        return call(new Rule("", method, url, body, Set.of(), false, false), user);
    }

    private MvcResult call(Rule rule, User user) throws Exception {
        return mvc.perform(build(rule).with(jwt().jwt(j -> j.subject(user.getUsername()).claim("userId", user.getId()))))
                .andReturn();
    }

    private AbstractMockHttpServletRequestBuilder<?> build(Rule rule) {
        String url = "/api/v1" + fill(rule.url());
        if (url.endsWith("/upload/image")) {
            return multipart(url).file(new MockMultipartFile("file", "a.png", "image/png", new byte[]{1})).param("folder", "product");
        }
        var builder = request(rule.method(), url);
        return rule.body() == null ? builder
                : builder.contentType(MediaType.APPLICATION_JSON).content(fill(rule.body()).replace('\'', '"'));
    }

    private String fill(String template) {
        String text = template.replace("{n}", String.valueOf(++seq));
        for (var id : ids.entrySet()) {
            text = text.replace("{" + id.getKey() + "}", String.valueOf(id.getValue()));
        }
        return text;
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    /** error.code of the response, or null */
    private static String code(MvcResult result) throws Exception {
        var m = java.util.regex.Pattern.compile("\"code\"\\s*:\\s*\"([A-Z_]+)\"").matcher(body(result));
        return m.find() ? m.group(1) : null;
    }

    // =================== Data ===================

    @BeforeEach
    void setUp() {
        adminRole = roleRepository.findByNameIgnoreCase("Admin").orElseThrow();
        storeA = store("A");
        storeB = store("B");
        admin = user(storeA, adminRole);

        ids.put("a", storeA.getId());
        ids.put("b", storeB.getId());
        ids.put("connection", PrinterConnection.values()[0].name());
        ids.put("purpose", PrinterPurpose.values()[0].name());
        ids.put("adjustReason", com.astronity.pos.inventory.enums.AdjustReason.values()[0].name());
        ids.put("later", LocalDateTime.now().plusHours(3).withNano(0));
        Role plain = role();
        ids.put("plainRole", plain.getId());
        ids.put("unusedRole", role().getId());
        ids.put("person", user(storeA, plain).getId());

        Category category = save(Category.builder().store(storeA).name("Mains " + tag).build());
        ids.put("category", category.getId());
        ids.put("unusedCategory", save(Category.builder().store(storeA).name("Empty " + tag).build()).getId());
        Printer printer = printer(storeA);
        ids.put("printer", printer.getId());
        ids.put("unusedPrinter", printer(storeA).getId());
        Station station = save(Station.builder().store(storeA).printer(printer).name("Kitchen").type("kitchen").build());
        ids.put("station", station.getId());
        ids.put("unusedStation", save(Station.builder().store(storeA).printer(printer).name("Bar").type("bar").build()).getId());
        ids.put("ingredient", ingredient(storeA).getId());
        ids.put("modifier", save(Modifier.builder().store(storeA).name("Spicy").priceDelta(BigDecimal.ONE).isAvailable(true).build()).getId());
        ids.put("product", save(Product.builder().store(storeA).category(category).station(station).name("Tea " + tag)
                .price(BigDecimal.TEN).costPrice(BigDecimal.ONE).trackStock(true).stockQty(100).build()).getId());
        ids.put("customer", customer(storeA).getId());
        ids.put("table", table("T1").getId());
        ids.put("table2", table("T2").getId());
        Order order = save(Order.builder().store(storeA).orderType(OrderType.takeaway).status(OrderStatus.open).user(admin)
                .orderNo("T-" + tag).discountType(null).discountValue(BigDecimal.ZERO).taxRate(BigDecimal.ZERO).build());
        ids.put("order", order.getId());
        ids.put("ticket", save(KitchenTicket.builder().order(order).station(station).ticketNo("K-" + tag).build()).getId());
        em.flush();
    }

    private <T> T save(T entity) {
        em.persist(entity);
        return entity;
    }

    private Store store(String name) {
        return save(Store.builder().name(name + " " + tag).address("x").phone("x").taxId("x").currency("THB")
                .taxRate(BigDecimal.valueOf(7)).pricesIncludeTax(true).receiptCopies(1).autoPrintTicket(false)
                .autoPrintReceipt(false).openDrawerOnCash(false).build());
    }

    private Printer printer(Store store) {
        return save(Printer.builder().store(store).name("P" + ++seq).connection(PrinterConnection.values()[0])
                .purpose(PrinterPurpose.values()[0]).build());
    }

    private Ingredient ingredient(Store store) {
        return save(Ingredient.builder().store(store).sku("I-" + tag + ++seq).name("Rice").unit("g")
                .reorderLevel(BigDecimal.ZERO).costPerUnit(BigDecimal.ONE).stockQty(100000).build());
    }

    private Customer customer(Store store) {
        return save(Customer.builder().store(store).fullName("Anong").phone("08" + ++seq).totalSpent(BigDecimal.ZERO).build());
    }

    private DiningTable table(String name) {
        return save(DiningTable.builder().store(storeA).name(name).section("main_hall").seat("4")
                .status(DiningTableStatus.available).build());
    }

    private Role role(String... permissions) {
        Role role = save(Role.builder().name("R" + ++seq + " " + tag).description("").isSystem(false).build());
        for (Permission permission : permissionRepository.findByNameIn(Set.of(permissions))) {
            RolePermission rp = new RolePermission();
            rp.setRole(role);
            rp.setPermission(permission);
            em.persist(rp);
        }
        return role;
    }

    private User userWith(Store store, String... permissions) {
        User user = user(store, role(permissions));
        em.flush();
        return user;
    }

    private User user(Store store, Role role) {
        String name = "u" + ++seq + tag;
        User user = save(User.builder().name(name).username(name).email(name + "@test.local").passwordHash("x")
                .status(UserStatus.active).failedLoginAttempts(0).build());
        grant(user, role, store);
        return user;
    }

    private void grant(User user, Role role, Store store) {
        UserRole ur = new UserRole();
        ur.setUser(user);
        ur.setRole(role);
        ur.setStore(store);
        em.persist(ur);
    }
}
