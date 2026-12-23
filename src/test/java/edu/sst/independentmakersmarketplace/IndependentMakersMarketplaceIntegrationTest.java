package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketplace_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class IndependentMakersMarketplaceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndAllFivePaginatedRoutes() throws Exception {
        long p1 = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\", \"pottery\"]");
        long p2 = createProfile("Earth Kiln", "earth@example.test", "Stoneware bowls and mugs", "[\"ceramics\"]");
        long p3 = createProfile("Loom Craft", "loom@example.test", "Woven cotton table linens", "[\"textiles\"]");

        long l1 = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\", \"ceramics\"]", p1);
        long l2 = createProduct("Matte espresso cup", "Small speckled clay espresso cup", "[\"drinkware\"]", p1);
        long l3 = createProduct("Serving platter", "Wide glazed ceramic platter", "[\"ceramics\", \"tableware\"]", p2);

        // 1. GET /api/profiles (page 0, size 2) sorted by id ASC
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // 2. GET /api/profiles/search (mixed case, distinct count)
        mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // 3. GET /api/listings (page 1, size 2)
        mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(l3))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // 4. GET /api/listings/search (case-insensitive exact tag)
        mockMvc.perform(get("/api/listings/search").param("tag", "DrInKwArE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.content[1].id").value(l2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // 5. GET /api/listings/by-owner/{ownerId}
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].ownerId").value(p1))
                .andExpect(jsonPath("$.content[0].owner").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));

        // Out-of-range page with existing matches preserves totals
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // No matches returns totalPages=0, first=true, last=true even for page > 0
        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Existing owner with no listings returns empty page (200)
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void patchSupportsEmptyNoOpClearsTagsAndRejectsExplicitNull() throws Exception {
        long profileId = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        // Empty PATCH is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("ceramics")));

        // Explicit null on required field is rejected with 400 and leaves stored data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": null, \"description\": \"Updated studio description\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/" + profileId))
                .andExpect(jsonPath("$.errors.shopName").exists());

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"));

        // [] clears categories and omitted fields stay unchanged
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categories\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.categories", hasSize(0)));

        // Product PATCH: explicit null ownerId rejected, empty {} no-op, [] clears tags
        long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", profileId);

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andExpect(jsonPath("$.ownerId").value(profileId));
    }

    @Test
    void validationRulesEnforceTrimmedLengthsEmailAndTagLimits() throws Exception {
        // Trimmed shopName length 1, description length 4, bad email, blank tag -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "  a  ",
                                  "email": "not-an-email",
                                  "description": " hi ",
                                  "categories": ["  "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.shopName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors['categories[0]']").exists());

        // Null tag element and >40-char tag element -> 400 with nested field errors
        String longTag = "t".repeat(41);
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "nested@example.test",
                                  "description": "Makes ceramic kitchenware",
                                  "categories": [null, "%s"]
                                }
                                """.formatted(longTag)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['categories[0]']").exists())
                .andExpect(jsonPath("$.errors['categories[1]']").exists());

        // Missing categories array -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "clay@example.test",
                                  "description": "Makes ceramic kitchenware"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());

        // More than 10 tags -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "clay@example.test",
                                  "description": "Makes ceramic kitchenware",
                                  "categories": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());

        // Email > 254 chars -> 400
        String tooLongEmail = "a".repeat(245) + "@example.test";
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "%s",
                                  "description": "Makes ceramic kitchenware",
                                  "categories": ["ceramics"]
                                }
                                """.formatted(tooLongEmail)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        // Padded name that is 100 chars after trimming succeeds (201)
        String exactMax = "  " + "C".repeat(100) + "  ";
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "%s",
                                  "email": "padded@example.test",
                                  "description": "Makes ceramic kitchenware",
                                  "categories": ["ceramics"]
                                }
                                """.formatted(exactMax)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shopName").value("C".repeat(100)));
    }

    @Test
    void parameterValidationMalformedRequestsAndFrameworkErrorsReturnConsistentErrorResponse() throws Exception {
        // Invalid IDs
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/0"))
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/listings/by-owner/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        // Wrong parameter type
        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.id").exists());

        // Invalid pagination
        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        // Search tag missing, blank, and > 40 chars
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/listings/search").param("tag", "x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        // Malformed JSON
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        // Framework HTTP errors preserved: 405 and 415
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void notFoundAndDuplicateEmailReturnCustomErrorResponses() throws Exception {
        createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        // Duplicate email -> 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Another Studio",
                                  "email": "CLAY@EXAMPLE.TEST",
                                  "description": "Duplicate email test",
                                  "categories": ["pottery"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isMap());

        // Missing profile, listing, and unknown owner -> 404
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void putReplacesFullStateAndPreservesId() throws Exception {
        long profileId = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Collective",
                                  "email": "Clay@Example.test",
                                  "description": "Wheel-thrown kitchenware and planters",
                                  "categories": ["ceramics", "pottery"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio Collective"))
                .andExpect(jsonPath("$.email").value("Clay@Example.test"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("ceramics", "pottery")));
    }

    private long createProfile(String shopName, String email, String description, String categoriesJson) throws Exception {
        String body = """
                {
                  "shopName": "%s",
                  "email": "%s",
                  "description": "%s",
                  "categories": %s
                }
                """.formatted(shopName, email, description, categoriesJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long createProduct(String name, String description, String tagsJson, long ownerId) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(name, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
