package com.devconnect.DevConnect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class DevConnectApiIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void developerModuleEndToEndFlow() throws Exception {
        // 1. Create developer 1 with skills
        String dev1Payload = """
                {
                  "name": "Alice Verma",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend Java engineer",
                  "githubUrl": "https://github.com/alice",
                  "linkedInUrl": "https://linkedin.com/in/alice",
                  "yearsOfExperience": 3.5,
                  "skills": ["Java", "Spring Boot"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dev1Payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Verma"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.yearsOfExperience").value(3.5))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long dev1Id = createdJson.get("id").asLong();

        // 2. Duplicate email/phone conflict -> 409
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dev1Payload))
                .andExpect(status().isConflict());

        // 3. Get by ID -> 200, unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", dev1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(dev1Id))
                .andExpect(jsonPath("$.name").value("Alice Verma"));

        mockMvc.perform(get("/api/v1/developers/{id}", 99999L))
                .andExpect(status().isNotFound());

        // 4. List all developers -> 200
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 5. Skill search: matching and nonmatching
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(dev1Id));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 6. Full update (PUT)
        String putPayload = """
                {
                  "name": "Alice V.",
                  "email": "alice.v@devconnect.io",
                  "phoneNumber": "+919876543211",
                  "bio": "Senior Java Engineer",
                  "githubUrl": "https://github.com/alice-v",
                  "linkedInUrl": null,
                  "yearsOfExperience": 4.0,
                  "skills": ["Java", "PostgreSQL"]
                }
                """;

        mockMvc.perform(put("/api/v1/developers/{id}", dev1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice V."))
                .andExpect(jsonPath("$.email").value("alice.v@devconnect.io"))
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // 7. Partial update (PATCH): untouched fields stay unchanged; explicit null clears githubUrl
        String patchPayload = """
                {
                  "bio": "Staff Backend Engineer",
                  "githubUrl": null
                }
                """;

        mockMvc.perform(patch("/api/v1/developers/{id}", dev1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice V."))
                .andExpect(jsonPath("$.email").value("alice.v@devconnect.io"))
                .andExpect(jsonPath("$.bio").value("Staff Backend Engineer"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.0));

        // 8. PATCH with explicit null on required field -> 400
        mockMvc.perform(patch("/api/v1/developers/{id}", dev1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void projectModuleEndToEndFlow() throws Exception {
        // Create owner and contributor developers
        long ownerId = createDeveloper("Owner Dev", "owner@devconnect.io", "+919111111111");
        long memberId = createDeveloper("Member Dev", "member@devconnect.io", "+919222222222");

        // 1. Create project -> 201
        String createProjectPayload = """
                {
                  "projectTitle": "DevConnect API",
                  "description": "Developer collaboration platform",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/org/devconnect",
                  "techStack": ["Java", "Spring Boot"],
                  "members": [
                    { "developerId": %d, "role": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(ownerId, memberId);

        MvcResult projectRes = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.owner.name").value("Owner Dev"))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andReturn();

        long projectId = objectMapper.readTree(projectRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Duplicate project title for same owner -> 409
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isConflict());

        // 3. Unknown owner -> 404
        String badOwnerPayload = """
                {
                  "projectTitle": "Orphan Project",
                  "description": "Missing owner",
                  "ownerId": 99999
                }
                """;
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOwnerPayload))
                .andExpect(status().isNotFound());

        // 4. Retrieve by ID and list all
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/{id}", 99999L))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 5. Skill search: matching and nonmatching
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Elixir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 6. Projects by developer ID (for owner and for contributor, plus unknown developer -> 404)
        mockMvc.perform(get("/api/v1/projects/developers/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", 99999L))
                .andExpect(status().isNotFound());

        // 7. Full update (PUT) replaces techStack and members cleanly
        String putProjectPayload = """
                {
                  "projectTitle": "DevConnect Platform v2",
                  "description": "Updated collaboration platform",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/org/devconnect-v2",
                  "techStack": ["PostgreSQL"],
                  "members": []
                }
                """.formatted(ownerId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform v2"))
                .andExpect(jsonPath("$.techStack", contains("PostgreSQL")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(ownerId))
                .andExpect(jsonPath("$.members[0].role").value("OWNER"));

        // 8. Partial update (PATCH) keeps untouched fields and clears githubUrl on explicit null
        String patchProjectPayload = """
                {
                  "description": "Patched description",
                  "githubUrl": null
                }
                """;

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform v2"))
                .andExpect(jsonPath("$.description").value("Patched description"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.techStack", contains("PostgreSQL")));

        // 9. PATCH ownerId transfers ownership and updates membership
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": %d}".formatted(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.id").value(memberId))
                .andExpect(jsonPath("$.members[*].developerId", hasItem((int) memberId)));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));
    }

    @Test
    void skillIdsAndUpdateConflictChecks() throws Exception {
        // Seeded skill IDs 1 ("Java") and 2 ("Spring Boot") exist from SkillDataInitializer
        String devWithSkillIds = """
                {
                  "name": "Dev One",
                  "email": "dev1@devconnect.io",
                  "phoneNumber": "+919333333331",
                  "bio": "Uses seeded skills",
                  "yearsOfExperience": 1.5,
                  "skillIds": [1, 2]
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(devWithSkillIds))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")));

        // Unknown skillId -> 404
        String badSkillIdPayload = """
                {
                  "name": "Dev Bad Skill",
                  "email": "badskill@devconnect.io",
                  "phoneNumber": "+919333333332",
                  "bio": "Bad skill id",
                  "yearsOfExperience": 1.0,
                  "skillIds": [99999]
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badSkillIdPayload))
                .andExpect(status().isNotFound());

        // Update conflict check between two developers
        long dev2Id = createDeveloper("Dev Two", "dev2@devconnect.io", "+919333333333");
        mockMvc.perform(patch("/api/v1/developers/{id}", dev2Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"dev1@devconnect.io\"}"))
                .andExpect(status().isConflict());
    }

    private long createDeveloper(String name, String email, String phone) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Test developer",
                  "yearsOfExperience": 2.0
                }
                """.formatted(name, email, phone);

        MvcResult res = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
