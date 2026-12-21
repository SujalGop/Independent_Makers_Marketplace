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
    void sampleWalkthroughAndMixedCaseTagSearch() throws Exception {
        long profileId = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\"]"
        );

        long productId = createProduct(
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                "[\"drinkware\", \"stoneware\"]",
                profileId
        );

        mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId))
                .andExpect(jsonPath("$[0].shopName").value("Clay Studio"))
                .andExpect(jsonPath("$[0].email").value("clay@example.test"))
                .andExpect(jsonPath("$[0].categories", containsInAnyOrder("ceramics")));

        mockMvc.perform(get("/api/listings/search").param("tag", "DrInKwArE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(productId))
                .andExpect(jsonPath("$[0].name").value("Glazed tea mug"))
                .andExpect(jsonPath("$[0].ownerId").value(profileId))
                .andExpect(jsonPath("$[0].tags", containsInAnyOrder("drinkware", "stoneware")));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(productId))
                .andExpect(jsonPath("$[0].owner").doesNotExist())
                .andExpect(jsonPath("$[0].ownerId").value(profileId));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "woodwork"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void putReplacesFullStateAndPatchPreservesOmittedOrNullFields() throws Exception {
        long profileId = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\"]"
        );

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

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": null,
                                  "description": "Small-batch ceramics from Bengaluru"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio Collective"))
                .andExpect(jsonPath("$.email").value("Clay@Example.test"))
                .andExpect(jsonPath("$.description").value("Small-batch ceramics from Bengaluru"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("ceramics", "pottery")));

        long productId = createProduct(
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                "[\"drinkware\"]",
                profileId
        );

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "tags": ["drinkware", "gift"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("drinkware", "gift")))
                .andExpect(jsonPath("$.ownerId").value(profileId));
    }

    @Test
    void duplicateEmailReturnsConflictCaseInsensitively() throws Exception {
        createProfile("Clay Studio", "clay@example.test", "Ceramics", "[\"ceramics\"]");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Another Studio",
                                  "email": "CLAY@EXAMPLE.TEST",
                                  "description": "Copycat email",
                                  "categories": ["pottery"]
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void missingRecordsAndUnknownOwnersReturnNotFound() throws Exception {
        long emptyOwnerId = createProfile("Loom Craft", "loom@example.test", "Woven textiles", "[\"textiles\"]");

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/{id}", 9999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 9999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 9999))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan mug",
                                  "description": "Missing owner",
                                  "tags": ["drinkware"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidInputsReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "   ",
                                  "email": "not-an-email",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Valid Name",
                                  "tags": ["drinkware"],
                                  "ownerId": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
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
